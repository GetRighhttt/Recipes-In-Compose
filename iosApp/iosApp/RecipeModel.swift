import RecipeComposeShared
import SwiftUI

/// Publishes shared store updates and owns the iOS onboarding sequence.
///
/// - Author: Stefan Bayne
/// - Since: 2026-12-04
@MainActor
final class RecipeModel: ObservableObject {
    enum Startup {
        case splash, onboarding, welcome, ready
    }

    struct LoadState<Value> {
        var value: Value
        var loading = true
        var error: String? = nil
    }

    let services = IosRecipeServices()
    @Published private(set) var startup = Startup.splash
    @Published private(set) var origins = LoadState(value: [String]())
    @Published private(set) var trailStamps: [String]?
    var exploredCountries: [String] { trailStamps ?? [] }
    @Published private(set) var featured = LoadState<MealDetails?>(value: nil)
    @Published private(set) var search = LoadState(value: [MealDetails]())
    @Published private(set) var saved = LoadState(value: [MealDetails]())
    @Published private(set) var savingMealIds: Set<String> = []
    @Published private(set) var removingMealIds: Set<String> = []
    @Published private(set) var nearby: YelpUiState?
    @Published var searchQuery = "" {
        didSet { services.searchDishes(query: searchQuery) }
    }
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
            self?.onboardingCompleted = completed.boolValue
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
            self?.origins = LoadState(value: items, loading: loading.boolValue, error: error)
        } onFeatured: { [weak self] meal, loading, error in
            self?.featured = LoadState(value: meal, loading: loading.boolValue, error: error)
        }
        services.observeSearch { [weak self] items, loading, error in
            self?.search = LoadState(value: items, loading: loading.boolValue, error: error)
        }
        services.observeSaved { [weak self] items, loading, error, savingIds, removingIds in
            self?.saved = LoadState(value: items, loading: loading.boolValue, error: error)
            self?.savingMealIds = Set(savingIds)
            self?.removingMealIds = Set(removingIds)
        }
    }

    func observeNearby() {
        guard !observingNearby else { return }
        observingNearby = true
        services.observeNearby { [weak self] state in self?.nearby = state }
    }

    func isSaved(_ meal: MealDetails) -> Bool {
        !meal.id.isEmpty && saved.value.contains { $0.id == meal.id }
    }

    func chooseAnotherLocation() {
        services.chooseAnotherLocation()
        if !restaurantQuery.isEmpty { restaurantQuery = "" }
    }

    private func finishSplashIfReady(reduceMotion: Bool) {
        guard startup == .splash, splashElapsed, let onboardingCompleted else { return }
        let fade = Double(SplashTiming.shared.fadeMillis) / 1_000
        withAnimation(reduceMotion ? nil : .easeInOut(duration: fade)) {
            startup = onboardingCompleted ? .ready : .onboarding
        }
    }
}
