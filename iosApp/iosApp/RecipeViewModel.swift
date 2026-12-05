import RecipeComposeShared
import SwiftUI

/// Publishes shared store updates and owns the iOS onboarding sequence.
///
/// - Author: Stefan Bayne
/// - Since: 2026-12-04
@MainActor
final class RecipeViewModel: ObservableObject {
    enum Startup {
        case splash, onboarding, welcome, ready
    }

    private let services: IosRecipeServices

    init(services: IosRecipeServices) {
        self.services = services
    }

    @Published private(set) var startup = Startup.splash
    @Published private(set) var origins = ScreenLoadState(value: [String]())
    @Published private(set) var trailStamps: [String]?
    var exploredCountries: [String] { trailStamps ?? [] }
    @Published private(set) var featured = ScreenLoadState<MealUiModel?>(value: nil)
    @Published private(set) var search = ScreenLoadState(value: [MealUiModel]())
    @Published private(set) var saved = ScreenLoadState(value: [MealUiModel]())
    @Published private(set) var savingMealIds: Set<String> = []
    @Published private(set) var removingMealIds: Set<String> = []
    @Published private(set) var nearby: NearbyUiState?
    @Published var searchQuery = "" {
        didSet { services.searchDishes(query: searchQuery) }
    }
    @Published var locationQuery = ""
    var canSearchLocation: Bool { !locationQuery.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty }
    @Published var restaurantQuery = "" {
        didSet { services.searchRestaurants(query: restaurantQuery) }
    }

    private var onboardingCompleted: Bool?
    private var splashElapsed = false
    private var observingRecipes = false
    private var observingNearby = false

    deinit { services.close() }

    func start(reduceMotion: Bool) async {
        guard startup == .splash else { return }
        services.checkOnboarding { [weak self] completed in
            #if DEBUG
            let replayOnboarding = ProcessInfo.processInfo.arguments.contains("--replay-onboarding")
            #else
            let replayOnboarding = false
            #endif
            self?.onboardingCompleted = completed.boolValue && !replayOnboarding
            self?.finishSplashIfReady(reduceMotion: reduceMotion)
        }
        do {
            let splash = SplashTiming.shared
            let dwell = splash.entranceMillis + splash.holdMillis
            try await Task.sleep(for: .milliseconds(reduceMotion ? 450 : dwell))
            splashElapsed = true
            finishSplashIfReady(reduceMotion: reduceMotion)
        } catch {
            return
        }
    }

    func showWelcome() { startup = .welcome }

    func finishWelcome(reduceMotion: Bool) async {
        do {
            try await Task.sleep(for: .milliseconds(reduceMotion ? 450 : 1_050))
            services.completeOnboarding()
            withAnimation(reduceMotion ? nil : .easeInOut(duration: 0.32)) { startup = .ready }
        } catch {
            return
        }
    }

    func observeRecipes() {
        guard !observingRecipes else { return }
        observingRecipes = true
        services.observeCuisineTrail { [weak self] countries in
            self?.trailStamps = countries
        }
        services.observeExplore { [weak self] items, loading, error in
            self?.origins = ScreenLoadState(value: items, loading: loading.boolValue, error: error)
        } onFeatured: { [weak self] meal, loading, error in
            self?.featured = ScreenLoadState(value: meal.map(MealUiModel.init), loading: loading.boolValue, error: error)
        }
        services.observeSearch { [weak self] items, loading, error in
            self?.search = ScreenLoadState(value: items.map(MealUiModel.init), loading: loading.boolValue, error: error)
        }
        services.observeSaved { [weak self] items, loading, error, savingIds, removingIds in
            self?.saved = ScreenLoadState(value: items.map(MealUiModel.init), loading: loading.boolValue, error: error)
            self?.savingMealIds = Set(savingIds)
            self?.removingMealIds = Set(removingIds)
        }
    }

    func observeNearby() {
        guard !observingNearby else { return }
        observingNearby = true
        services.observeNearby { [weak self] state in self?.nearby = NearbyUiState(state) }
    }

    func isSaved(_ meal: MealUiModel) -> Bool {
        !meal.id.isEmpty && saved.value.contains { $0.id == meal.id }
    }

    func chooseAnotherLocation() {
        services.chooseAnotherLocation()
        if !restaurantQuery.isEmpty { restaurantQuery = "" }
    }

    var cuisineTrailGoal: Int { Int(services.cuisineTrailGoal) }

    func trailStops(countries: [String], explored: [String], round: [String]) -> [TrailStopUiModel] {
        services.trailStops(countries: countries, explored: explored, round: round).map(TrailStopUiModel.init)
    }

    func retryOrigins() { services.retryOrigins() }
    func refreshFeatured() { services.refreshFeatured() }
    func retrySearch() { services.retrySearch() }
    func retrySaved() { services.retrySaved() }
    func retryNearby() { services.retryNearby() }
    func useCurrentLocation() { services.useCurrentLocation() }
    func openLocationSettings() { services.openLocationSettings() }
    func searchLocation() { services.searchLocation(query: locationQuery) }
    func featuredCountry(for meal: MealUiModel) -> String? {
        origins.value.first { $0.caseInsensitiveCompare(meal.origin) == .orderedSame }
    }

    func recordFeaturedDiscovery(meal: MealUiModel) {
        if let country = featuredCountry(for: meal) { services.stampCountry(country: country) }
    }
    func saveDish(meal: MealUiModel) { services.saveDish(meal: meal.sharedMeal()) }
    func removeDish(meal: MealUiModel) { services.removeDish(meal: meal.sharedMeal()) }
    func removeAllDishes() { services.removeAllDishes() }

    func removeDishWithFeedback(meal: MealUiModel, onComplete: @escaping (Bool) -> Void) {
        services.removeDishWithFeedback(meal: meal.sharedMeal()) { onComplete($0.boolValue) }
    }

    func makeOriginRecipesViewModel(origin: String) -> OriginRecipesViewModel {
        OriginRecipesViewModel { [services] in
            let response = try await services.originMeals(origin: origin)
            return ScreenLoadState(value: response.meals.map(MealSummaryUiModel.init),
                                   loading: false, error: response.error)
        }
    }

    func makeRecipeDetailsViewModel(id: String, origin: String) -> RecipeDetailsViewModel {
        RecipeDetailsViewModel { [services] in
            let response = try await services.mealDetails(id: id)
            try Task.checkCancellation()
            if response.meal != nil { services.stampCountry(country: origin) }
            return ScreenLoadState(value: response.meal.map(MealUiModel.init),
                                   loading: false, error: response.error)
        }
    }

    private func finishSplashIfReady(reduceMotion: Bool) {
        guard startup == .splash, splashElapsed, let onboardingCompleted else { return }
        let fade = Double(SplashTiming.shared.fadeMillis) / 1_000
        withAnimation(reduceMotion ? nil : .easeInOut(duration: fade)) {
            startup = onboardingCompleted ? .ready : .onboarding
        }
    }
}
