import ImageIO
import RecipeComposeShared
import SwiftUI
import UIKit

enum ExploreDestination: Hashable {
    case featured
    case countries
    case visitedCountries
    case country(String)
    case crumb(id: String, country: String)
}

private enum ExploreType {
    static let headline = Font.custom("Inter-SemiBold", size: 28, relativeTo: .title)
    static let section = Font.custom("Inter-SemiBold", size: 19, relativeTo: .title3)
    static let body = Font.custom("Inter-Regular", size: 13, relativeTo: .subheadline)
    static let label = Font.custom("Inter-SemiBold", size: 13, relativeTo: .subheadline)
    static let small = Font.custom("Inter-Regular", size: 12, relativeTo: .footnote)
}

/// Connects the country trail, country picker, and featured crumb.
struct ExploreView: View {
    @EnvironmentObject private var model: RecipeModel
    @Environment(\.dynamicTypeSize) private var dynamicTypeSize
    @Environment(\.colorScheme) private var colorScheme
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var seenRounds: Int?
    @State private var trailOpacity = 1.0
    @State private var initialLoadComplete = false
    @Binding var path: [ExploreDestination]

    private var collected: [String] { model.exploredCountries }
    private var goal: Int { Int(model.services.cuisineTrailGoal) }
    private var completedRounds: Int { collected.count / goal }
    private var showingMilestone: Bool { seenRounds.map { $0 < completedRounds } ?? false }
    private var catalogComplete: Bool {
        !model.origins.value.isEmpty && model.origins.value.allSatisfy { collected.contains($0) }
    }
    private var roundStamps: [String] {
        let remaining = collected.count % goal
        let size = showingMilestone || (catalogComplete && remaining == 0) ? goal : remaining
        return Array(collected.suffix(size))
    }
    private var stops: [OriginShortcut] {
        model.services.trailStops(countries: model.origins.value, explored: collected, round: roundStamps)
    }

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 20) {
                trailCard.opacity(trailOpacity)
                countryBrowser.opacity(trailOpacity)
                featuredCrumb
            }
            .frame(maxWidth: 740, alignment: .leading)
            .padding(.horizontal, 16)
            .padding(.top, 12)
            .padding(.bottom, 24)
            .frame(maxWidth: .infinity)
        }
        .opacity(initialLoadComplete ? 1 : 0)
        .allowsHitTesting(initialLoadComplete)
        .accessibilityHidden(!initialLoadComplete)
        .overlay {
            if !initialLoadComplete {
                CrumbLoadingIndicator(label: "Loading Crumbtrail", size: 44)
                    .frame(maxWidth: .infinity, maxHeight: .infinity)
                    .background(Color.recipeBackground)
            }
        }
        .background(Color.recipeBackground)
        .task {
            guard !initialLoadComplete else { return }
            do {
                try await Task.sleep(for: .milliseconds(1_200))
                withAnimation(reduceMotion ? nil : .easeOut(duration: 0.18)) {
                    initialLoadComplete = true
                }
            } catch {
                return
            }
        }
        .navigationDestination(for: ExploreDestination.self) { destination in
            switch destination {
            case .featured:
                if let meal = model.featured.value { FeaturedDishView(initialMeal: meal) }
            case .countries:
                CountriesView(countries: model.origins.value, loading: model.origins.loading,
                              stamped: Set(roundStamps), onRetry: model.services.retryOrigins)
            case .visitedCountries:
                CountriesView(countries: Array(collected.reversed()), loading: model.trailStamps == nil,
                              stamped: Set(collected), visitedOnly: true)
            case .country(let country):
                OriginRecipesView(origin: country)
            case .crumb(let id, let country):
                OriginRecipeView(mealId: id, origin: country)
            }
        }
        .task(id: path.isEmpty ? model.trailStamps?.count : nil) { await advanceRound() }
    }

    private func advanceRound() async {
        guard path.isEmpty, model.trailStamps != nil else { return }
        guard showingMilestone else {
            seenRounds = completedRounds
            return
        }
        if !reduceMotion && !catalogComplete {
            do {
                try await Task.sleep(for: .milliseconds(650))
                withAnimation(.easeIn(duration: 0.16)) { trailOpacity = 0.15 }
                try await Task.sleep(for: .milliseconds(160))
            } catch {
                trailOpacity = 1
                return
            }
        }
        seenRounds = completedRounds
        withAnimation(reduceMotion ? nil : .easeOut(duration: 0.22)) { trailOpacity = 1 }
    }

    private var trailCard: some View {
        let complete = showingMilestone || catalogComplete
        let nextCountry = stops.first { !collected.contains($0.country) }?.country
        let ink = colorScheme == .dark
            ? Color(red: 1, green: 226.0 / 255, blue: 176.0 / 255)
            : Color(red: 62.0 / 255, green: 40.0 / 255, blue: 22.0 / 255)
        let accent = colorScheme == .dark
            ? Color(red: 1, green: 180.0 / 255, blue: 119.0 / 255)
            : Color(red: 152.0 / 255, green: 66.0 / 255, blue: 31.0 / 255)
        let onAccent = colorScheme == .dark
            ? Color(red: 54.0 / 255, green: 24.0 / 255, blue: 2.0 / 255)
            : .white
        let background = colorScheme == .dark
            ? Color(red: 54.0 / 255, green: 41.0 / 255, blue: 26.0 / 255)
            : Color(red: 246.0 / 255, green: 228.0 / 255, blue: 191.0 / 255)

        return VStack(alignment: .leading, spacing: 10) {
            HStack(spacing: 12) {
                Text("Crumb trail")
                    .font(ExploreType.headline)
                    .accessibilityAddTraits(.isHeader)
                    .frame(maxWidth: .infinity, alignment: .leading)
                Image(systemName: complete ? "checkmark" : "globe")
                    .font(.system(size: 23, weight: .medium))
                    .foregroundStyle(accent)
                    .frame(width: 44, height: 44)
                    .background(accent.opacity(0.12), in: Circle())
                    .accessibilityHidden(true)
            }
            if catalogComplete {
                Text("You’ve collected every country stamp.").font(ExploreType.body)
            } else if showingMilestone {
                Text("Round complete!").font(ExploreType.body)
            } else {
                Text("Follow a crumb to collect its country stamp.").font(ExploreType.body)
            }
            HStack(spacing: 6) {
                ForEach(0..<goal, id: \.self) { step in
                    Capsule().fill(complete || step < roundStamps.count ? accent : ink.opacity(0.18))
                        .frame(height: 6)
                }
            }
            .accessibilityHidden(true)
            Group {
                if catalogComplete {
                    Text("\(collected.count) cuisines explored")
                } else {
                    Text("\(roundStamps.count) of \(goal) stamps · \(collected.count) total")
                }
            }
            .font(ExploreType.label)
            .monospacedDigit()
            .foregroundStyle(accent)

            if let nextCountry {
                NavigationLink(value: ExploreDestination.country(nextCountry)) {
                    HStack(spacing: 10) {
                        Text("Next stop · \(nextCountry)")
                            .font(ExploreType.label)
                            .frame(maxWidth: .infinity, alignment: .leading)
                        Image(systemName: "chevron.forward")
                            .font(.footnote.weight(.semibold))
                            .accessibilityHidden(true)
                    }
                    .foregroundStyle(onAccent)
                    .multilineTextAlignment(.leading)
                    .padding(.horizontal, 16)
                    .padding(.vertical, 10)
                    .frame(minHeight: 44)
                    .background(accent, in: RoundedRectangle(cornerRadius: 12))
                    .contentShape(Rectangle())
                }
                .buttonStyle(CrumbPressStyle())
                .padding(.top, 4)
            }
        }
        .foregroundStyle(ink)
        .padding(16)
        .background(background, in: RoundedRectangle(cornerRadius: 20))
    }

    private var countryBrowser: some View {
        let origins = model.origins
        let shortcuts = stops
        let columnCount = dynamicTypeSize >= .accessibility4 ? 1 : (dynamicTypeSize.isAccessibilitySize ? 2 : 3)
        let columns = Array(repeating: GridItem(.flexible(), spacing: 8), count: columnCount)

        return VStack(alignment: .leading, spacing: 8) {
            sectionHeader("Explore by country") {
                if !origins.loading && !origins.value.isEmpty {
                    NavigationLink(value: ExploreDestination.countries) {
                        Text("All countries")
                            .font(ExploreType.label)
                            .frame(minHeight: 44)
                            .padding(.horizontal, 8)
                            .contentShape(Rectangle())
                    }
                }
            }

            if origins.loading {
                CrumbLoadingIndicator(label: "Loading countries", showsLabel: true)
            } else if origins.value.isEmpty {
                RetryView(message: "Couldn’t load countries.", retry: model.services.retryOrigins)
            } else {
                LazyVGrid(columns: columns, spacing: 8) {
                    ForEach(shortcuts, id: \.country) { shortcut in
                        let explored = roundStamps.contains(shortcut.country)
                        NavigationLink(value: ExploreDestination.country(shortcut.country)) {
                            VStack(spacing: 4) {
                                if shortcut.flag.isEmpty {
                                    Image(systemName: "globe")
                                        .font(.system(size: 22))
                                        .frame(height: 28)
                                        .foregroundStyle(Color.recipeAccent)
                                        .accessibilityHidden(true)
                                } else {
                                    Text(shortcut.flag)
                                        .font(.system(size: 24))
                                        .accessibilityHidden(true)
                                }
                                Text(shortcut.country)
                                    .font(ExploreType.label)
                                    .multilineTextAlignment(.center)
                                    .fixedSize(horizontal: false, vertical: true)
                            }
                            .padding(8)
                            .frame(maxWidth: .infinity, minHeight: 76)
                            .background(
                                explored ? Color.recipeAccent.opacity(0.15) : Color.recipeCard,
                                in: RoundedRectangle(cornerRadius: 14)
                            )
                            .overlay(alignment: .topTrailing) {
                                if explored {
                                    Image(systemName: "checkmark")
                                        .font(.system(size: 9, weight: .bold))
                                        .foregroundStyle(colorScheme == .dark ? .black : .white)
                                        .frame(width: 16, height: 16)
                                        .background(Color.recipeAccent, in: Circle())
                                        .padding(6)
                                        .accessibilityHidden(true)
                                }
                            }
                            .contentShape(Rectangle())
                        }
                        .buttonStyle(CrumbPressStyle())
                        .accessibilityValue(explored ? Text("Explored") : Text(""))
                    }
                }
            }
        }
    }

    private var featuredCrumb: some View {
        let state = model.featured
        return VStack(alignment: .leading, spacing: 8) {
            sectionHeader("A crumb to follow") {
                if state.loading {
                    CrumbLoadingIndicator(label: "Finding another crumb").frame(width: 100, height: 44)
                } else if state.value != nil {
                    Button(action: model.services.refreshFeatured) {
                        Label("Surprise me", systemImage: "arrow.clockwise")
                            .font(ExploreType.label)
                            .frame(minHeight: 44)
                            .padding(.horizontal, 8)
                            .contentShape(Rectangle())
                    }
                }
            }
            if let meal = state.value {
                NavigationLink(value: ExploreDestination.featured) {
                    featuredCard(meal)
                }
                .buttonStyle(CrumbPressStyle())
                .disabled(state.loading)
            }
            if !state.loading && (state.value == nil || state.error != nil) {
                Text("Couldn’t find a new crumb.").font(ExploreType.body).foregroundStyle(.secondary)
                if state.value == nil {
                    Button("Try again", action: model.services.refreshFeatured)
                        .frame(minHeight: 44)
                }
            }
        }
    }

    private func sectionHeader<Trailing: View>(
        _ title: LocalizedStringKey,
        @ViewBuilder trailing: () -> Trailing
    ) -> some View {
        let layout = dynamicTypeSize >= .xxxLarge
            ? AnyLayout(VStackLayout(alignment: .leading, spacing: 0))
            : AnyLayout(HStackLayout(spacing: 8))
        return layout {
            Text(title)
                .font(ExploreType.section)
                .accessibilityAddTraits(.isHeader)
                .frame(maxWidth: .infinity, alignment: .leading)
            trailing()
        }
    }

    private func featuredCard(_ meal: MealDetails) -> some View {
        let metadata = [meal.category, meal.origin]
            .map { $0.trimmingCharacters(in: .whitespacesAndNewlines) }
            .filter { !$0.isEmpty }
            .joined(separator: " · ")
        return VStack(alignment: .leading, spacing: 0) {
            RecipePhoto(rawURL: meal.imageUrl, maxPixels: 1_280)
                .aspectRatio(16.0 / 9.0, contentMode: .fit)
            VStack(alignment: .leading, spacing: 4) {
                Text(meal.name.isEmpty ? "Unknown" : meal.name)
                    .font(ExploreType.section)
                if !metadata.isEmpty {
                    Text(metadata).font(ExploreType.body).foregroundStyle(.secondary)
                }
                HStack(spacing: 6) {
                    Text("Follow this crumb").font(ExploreType.label)
                    Image(systemName: "chevron.forward").font(.caption.weight(.semibold))
                        .accessibilityHidden(true)
                }
                .foregroundStyle(Color.recipeAccent)
            }
            .padding(14)
        }
        .multilineTextAlignment(.leading)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(Color.recipeCard, in: RoundedRectangle(cornerRadius: 18))
        .clipShape(RoundedRectangle(cornerRadius: 18))
        .contentShape(Rectangle())
        .accessibilityElement(children: .combine)
    }
}

private struct CrumbPressStyle: ButtonStyle {
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    func makeBody(configuration: Configuration) -> some View {
        configuration.label
            .scaleEffect(configuration.isPressed && !reduceMotion ? 0.94 : 1)
            .opacity(configuration.isPressed && reduceMotion ? 0.72 : 1)
            .contentShape(Rectangle())
            .animation(reduceMotion ? nil : .easeOut(duration: 0.12), value: configuration.isPressed)
    }
}

private struct CountriesView: View {
    @State private var query = ""
    let countries: [String]
    let loading: Bool
    let stamped: Set<String>
    var visitedOnly = false
    var onRetry: (() -> Void)?

    private var title: LocalizedStringKey { visitedOnly ? "Visited countries" : "All countries" }

    var body: some View {
        let search = query.trimmingCharacters(in: .whitespacesAndNewlines)
        let matches = search.isEmpty ? countries : countries.filter { $0.localizedCaseInsensitiveContains(search) }

        ScrollView {
            LazyVStack(alignment: .leading, spacing: 8) {
                if loading {
                    CrumbLoadingIndicator(label: "Loading countries", showsLabel: true)
                } else if countries.isEmpty {
                    if let onRetry {
                        RetryView(message: "Couldn’t load countries.", retry: onRetry)
                    } else {
                        Text("Open a crumb on your trail to collect your first country stamp.")
                            .font(ExploreType.body)
                            .foregroundStyle(.secondary)
                    }
                } else if matches.isEmpty {
                    Text("No countries match your search.").font(ExploreType.body).foregroundStyle(.secondary)
                }
                ForEach(matches, id: \.self) { country in
                    let explored = stamped.contains(country)
                    NavigationLink(value: ExploreDestination.country(country)) {
                        HStack(spacing: 8) {
                            Text(country).font(ExploreType.body)
                                .frame(maxWidth: .infinity, alignment: .leading)
                            if explored {
                                Image(systemName: "checkmark")
                                    .foregroundStyle(Color.recipeAccent)
                                    .accessibilityHidden(true)
                            }
                            Image(systemName: "chevron.forward")
                                .font(.footnote.weight(.semibold))
                                .foregroundStyle(Color.secondary)
                                .accessibilityHidden(true)
                        }
                        .padding(.horizontal, 12)
                        .padding(.vertical, 8)
                        .frame(minHeight: 48)
                        .background(explored ? Color.recipeAccent.opacity(0.15) : Color.recipeCard,
                                    in: RoundedRectangle(cornerRadius: 14))
                        .contentShape(Rectangle())
                    }
                    .buttonStyle(CrumbPressStyle())
                    .accessibilityValue(explored ? Text("Explored") : Text(""))
                }
            }
            .frame(maxWidth: 740, alignment: .leading)
            .padding(16)
            .frame(maxWidth: .infinity)
        }
        .background(Color.recipeBackground)
        .searchable(text: $query, placement: .navigationBarDrawer(displayMode: .always),
                    prompt: "Search by country")
        .navigationTitle(title)
        .navigationBarTitleDisplayMode(.inline)
        .recipeNavigationBar()
        .toolbar(.hidden, for: .tabBar)
    }
}

private struct RecipeBrowseRow: View {
    let name: String
    let imageUrl: String

    var body: some View {
        HStack(spacing: 12) {
            RecipePhoto(rawURL: imageUrl, maxPixels: 240)
                .frame(width: 56, height: 56)
                .clipShape(RoundedRectangle(cornerRadius: 10))
            Text(name)
                .font(.headline)
                .frame(maxWidth: .infinity, alignment: .leading)
            Image(systemName: "chevron.forward")
                .font(.footnote.weight(.semibold))
                .foregroundStyle(.secondary)
                .accessibilityHidden(true)
        }
        .padding(.horizontal, 12)
        .padding(.vertical, 8)
        .background(Color.recipeCard, in: RoundedRectangle(cornerRadius: 16))
    }
}

private struct OriginRecipesView: View {
    @EnvironmentObject private var model: RecipeModel
    @State private var meals = RecipeModel.LoadState(value: [MealSummary]())
    @State private var attempt = 0
    let origin: String

    var body: some View {
        ScrollView {
            LazyVStack(alignment: .leading, spacing: 12) {
                if meals.loading {
                    CrumbLoadingIndicator(label: "Loading recipes", showsLabel: true).frame(maxWidth: .infinity).padding(24)
                } else if let error = meals.error {
                    RetryView(message: error) {
                        meals.loading = true
                        attempt += 1
                    }
                    .frame(maxWidth: .infinity)
                } else if meals.value.isEmpty {
                    EmptyMessage(icon: "book", title: "No crumbs here yet", detail: "Try another country.")
                        .padding(.vertical, 24)
                } else {
                    ForEach(meals.value, id: \.id) { meal in
                        NavigationLink(value: ExploreDestination.crumb(id: meal.id, country: origin)) {
                            RecipeBrowseRow(name: meal.name, imageUrl: meal.imageUrl)
                        }
                        .buttonStyle(.plain)
                    }
                }
            }
            .frame(maxWidth: 680)
            .padding(16)
            .frame(maxWidth: .infinity)
        }
        .background(Color.recipeBackground)
        .navigationTitle(origin)
        .navigationBarTitleDisplayMode(.inline)
        .recipeNavigationBar()
        .toolbar(.hidden, for: .tabBar)
        .task(id: attempt) {
            guard meals.loading else { return }
            let result = try? await model.services.originMeals(origin: origin)
            guard !Task.isCancelled else { return }
            meals = RecipeModel.LoadState(
                value: result?.meals ?? [], loading: false,
                error: result == nil ? "Couldn’t load recipes from this country." : result?.error
            )
        }
    }
}

private struct OriginRecipeView: View {
    @EnvironmentObject private var model: RecipeModel
    @State private var result = RecipeModel.LoadState<MealDetails?>(value: nil)
    @State private var attempt = 0
    let mealId: String
    let origin: String

    var body: some View {
        Group {
            if let meal = result.value {
                DishDetailsView(meal: meal, trailCountry: origin)
            } else {
                Group {
                    if result.loading {
                        CrumbLoadingIndicator(label: "Loading recipe", showsLabel: true)
                    } else {
                        RetryView(message: result.error ?? "This recipe is unavailable.") {
                            result.loading = true
                            attempt += 1
                        }
                    }
                }
                .frame(maxWidth: .infinity, maxHeight: .infinity)
                .navigationTitle("Details")
                .navigationBarTitleDisplayMode(.inline)
                .recipeNavigationBar()
            }
        }
        .background(Color.recipeBackground)
        .toolbar(.hidden, for: .tabBar)
        .task(id: attempt) {
            guard result.loading else { return }
            let response = try? await model.services.mealDetails(id: mealId)
            guard !Task.isCancelled else { return }
            result = RecipeModel.LoadState(value: response?.meal, loading: false, error: response?.error)
            if response?.meal != nil { model.services.stampCountry(country: origin) }
        }
    }
}

struct DishSearchView: View {
    @EnvironmentObject private var model: RecipeModel
    @ScaledMetric(relativeTo: .body) private var tileWidth = 106.0

    var body: some View {
        ScrollView {
            if model.search.loading {
                CrumbLoadingIndicator(label: "Loading dishes", showsLabel: true).padding(32)
            } else if let error = model.search.error {
                RetryView(message: error, retry: model.services.retrySearch).padding(24)
            } else if model.search.value.isEmpty {
                EmptyMessage(icon: "magnifyingglass", title: "No crumbs found",
                             detail: "Try another dish name.").padding(24)
            } else {
                LazyVGrid(columns: [GridItem(.adaptive(minimum: tileWidth), spacing: 12)],
                          alignment: .leading, spacing: 16) {
                    ForEach(model.search.value, id: \.id) { meal in
                        NavigationLink {
                            DishDetailsView(meal: meal)
                        } label: {
                            VStack(alignment: .leading, spacing: 6) {
                                RecipePhoto(rawURL: meal.imageUrl, maxPixels: 480)
                                    .aspectRatio(1, contentMode: .fit)
                                    .clipShape(RoundedRectangle(cornerRadius: 14))
                                Text(meal.name).font(.subheadline.weight(.semibold)).lineLimit(2)
                            }
                            .frame(maxWidth: .infinity, alignment: .leading)
                        }
                        .buttonStyle(.plain)
                    }
                }
                .padding(16)
            }
        }
        .frame(maxWidth: .infinity)
        .background(Color.recipeBackground)
        .searchable(text: $model.searchQuery, placement: .navigationBarDrawer(displayMode: .always),
                    prompt: "Search dishes by name")
    }
}

struct SavedDishesView: View {
    @EnvironmentObject private var model: RecipeModel
    let onShowHelp: () -> Void

    var body: some View {
        Group {
            if model.saved.loading {
                CrumbLoadingIndicator(label: "Loading saved dishes", showsLabel: true).frame(maxWidth: .infinity, maxHeight: .infinity)
            } else if model.saved.value.isEmpty {
                if let error = model.saved.error {
                    RetryView(message: error, retry: model.services.retrySaved)
                        .frame(maxWidth: .infinity, maxHeight: .infinity)
                } else {
                    EmptyMessage(icon: "heart", title: "No saved crumbs yet",
                                 detail: "Save a recipe and it will appear here.")
                        .padding(24)
                        .frame(maxWidth: .infinity, maxHeight: .infinity)
                }
            } else {
                List {
                    if let error = model.saved.error {
                        RetryView(message: error, retry: model.services.retrySaved)
                    }
                    Section {
                        ForEach(model.saved.value, id: \.id) { meal in
                            let subtitle = [meal.cuisine, meal.category]
                                .filter { !$0.isEmpty }
                                .joined(separator: " · ")
                            NavigationLink(value: SavedDishDestination(meal: meal)) {
                                HStack(spacing: 12) {
                                    RecipePhoto(rawURL: meal.imageUrl, maxPixels: 360)
                                        .frame(width: 54, height: 54)
                                        .clipShape(RoundedRectangle(cornerRadius: 10))
                                    VStack(alignment: .leading, spacing: 3) {
                                        Text(meal.name.isEmpty ? "Unknown" : meal.name)
                                            .font(.headline)
                                        if !subtitle.isEmpty {
                                            Text(subtitle)
                                                .font(.subheadline)
                                                .foregroundStyle(.secondary)
                                        }
                                    }
                                }
                                .padding(.vertical, 2)
                            }
                            .swipeActions(edge: .trailing) {
                                Button(role: .destructive) {
                                    model.services.removeDish(meal: meal)
                                } label: {
                                    Label("Remove", systemImage: "trash")
                                }
                            }
                            .listRowBackground(Color.recipeCard)
                        }
                    }
                }
                .listStyle(.insetGrouped)
                .scrollContentBackground(.hidden)
            }
        }
        .background(Color.recipeBackground)
        .navigationDestination(for: SavedDishDestination.self) { destination in
            DishDetailsView(meal: destination.meal, fromSaved: true)
        }
        .toolbar {
            ToolbarItem(placement: .navigationBarTrailing) {
                Button(action: onShowHelp) {
                    Label("Saved help", systemImage: "info.circle")
                }
            }
        }
    }
}

private struct SavedDishDestination: Hashable {
    let meal: MealDetails

    static func == (lhs: Self, rhs: Self) -> Bool { lhs.meal.id == rhs.meal.id }
    func hash(into hasher: inout Hasher) { hasher.combine(meal.id) }
}

private struct FeaturedDishView: View {
    @EnvironmentObject private var model: RecipeModel
    let initialMeal: MealDetails

    var body: some View {
        let meal = model.featured.value ?? initialMeal
        let country = model.origins.value.first { $0.caseInsensitiveCompare(meal.origin) == .orderedSame }
        DishDetailsView(
            meal: meal,
            onRefresh: model.services.refreshFeatured,
            refreshing: model.featured.loading,
            refreshError: model.featured.error,
            trailCountry: country
        )
        .task(id: country) {
            if let country { model.services.stampCountry(country: country) }
        }
    }
}

private struct TrailStampBanner: View {
    let country: String
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var visible = false

    var body: some View {
        Group {
            if visible {
                HStack(spacing: 10) {
                    Image(systemName: "checkmark").accessibilityHidden(true)
                    Text("\(country) stamp collected")
                        .font(ExploreType.label)
                        .frame(maxWidth: .infinity, alignment: .leading)
                }
                .multilineTextAlignment(.leading)
                .foregroundStyle(Color.recipeAccent)
                .padding(12)
                .overlay {
                    RoundedRectangle(cornerRadius: 14)
                        .strokeBorder(Color.recipeAccent.opacity(0.4), lineWidth: 1)
                }
                .padding(.bottom, 12)
                .transition(reduceMotion ? .opacity : .opacity.combined(with: .scale(scale: 0.94)))
            }
        }
        .task(id: country) {
            withAnimation(reduceMotion ? nil : .easeOut(duration: 0.22)) { visible = true }
            do {
                try await Task.sleep(for: .milliseconds(3_200))
                withAnimation(reduceMotion ? nil : .easeOut(duration: 0.32)) { visible = false }
            } catch {
                visible = false
            }
        }
    }
}

private struct DishDetailsView: View {
    @EnvironmentObject private var model: RecipeModel
    @Environment(\.dismiss) private var dismiss
    @Environment(\.colorScheme) private var colorScheme
    @State private var showingAlreadySaved = false
    @State private var saveRequestedFor: String?
    @State private var removeFailed = false

    let meal: MealDetails
    var fromSaved = false
    var onRefresh: (() -> Void)? = nil
    var refreshing = false
    var refreshError: String? = nil
    var trailCountry: String? = nil

    private let cardShape = RoundedRectangle(cornerRadius: 18)

    private var screenTitle: LocalizedStringKey {
        onRefresh == nil ? "Details" : "Featured"
    }

    private var actionFill: Color {
        colorScheme == .dark
            ? Color(red: 57.0 / 255, green: 35.0 / 255, blue: 30.0 / 255)
            : Color(red: 1, green: 218.0 / 255, blue: 210.0 / 255)
    }

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 0) {
                if let trailCountry, model.exploredCountries.contains(trailCountry) {
                    TrailStampBanner(country: trailCountry)
                }
                photoAndCaption

                if !meal.ingredients.isEmpty || !meal.instructions.isEmpty {
                    cookingGroup
                        .id(meal.id)
                        .padding(.top, 18)
                }
                if !meal.sourceUrl.isEmpty || !meal.youtubeUrl.isEmpty {
                    resources.padding(.top, 16)
                }
            }
            .frame(maxWidth: 680, alignment: .leading)
            .padding(.horizontal, 12)
            .padding(.bottom, 18)
            .frame(maxWidth: .infinity)
        }
        .background(Color.recipeBackground)
        .navigationTitle(screenTitle)
        .navigationBarTitleDisplayMode(.inline)
        .recipeNavigationBar()
        .toolbar(.hidden, for: .tabBar)
        .toolbar {
            ToolbarItem(placement: .principal) {
                Text(screenTitle)
                    .font(.callout.weight(.semibold))
                    .accessibilityAddTraits(.isHeader)
            }
            if let onRefresh {
                ToolbarItem(placement: .navigationBarTrailing) {
                    refreshButton(action: onRefresh)
                }
            }
        }
        .alert("\(meal.name) is already saved", isPresented: $showingAlreadySaved) {
            Button("OK", role: .cancel) {}
        }
    }

    private var photoAndCaption: some View {
        VStack(spacing: -18) {
            RecipePhoto(rawURL: meal.imageUrl, maxPixels: 1_280)
                .aspectRatio(1.64, contentMode: .fit)
                .clipShape(cardShape)

            VStack(alignment: .leading, spacing: 4) {
                HStack(spacing: 8) {
                    dishTitle.frame(maxWidth: .infinity, alignment: .leading)
                    if fromSaved {
                        if model.removingMealIds.contains(meal.id) {
                            RecipeChangeLabel(label: "Removing")
                        } else {
                            removeButton
                        }
                    } else if model.savingMealIds.contains(meal.id) {
                        RecipeChangeLabel(label: "Saving")
                    } else {
                        saveButton
                    }
                }

                ViewThatFits(in: .horizontal) {
                    HStack(spacing: 16) { mealMetadata }
                        .fixedSize(horizontal: true, vertical: false)
                    VStack(alignment: .leading, spacing: 4) { mealMetadata }
                }

                if saveRequestedFor == meal.id, let error = model.saved.error {
                    Text(error).font(.footnote).foregroundStyle(.secondary)
                }
                if removeFailed {
                    Text("Couldn’t remove this dish. Try again.")
                        .font(.footnote)
                        .foregroundStyle(.secondary)
                }
                if onRefresh != nil, let refreshError {
                    Text(refreshError).font(.footnote).foregroundStyle(.secondary)
                }
            }
            .padding(.horizontal, 12)
            .padding(.top, 10)
            .background(Color.recipeBackground, in: cardShape)
            .padding(.horizontal, 8)
        }
    }

    private var dishTitle: some View {
        Text(meal.name)
            .font(.title2.bold())
            .fixedSize(horizontal: false, vertical: true)
            .accessibilityAddTraits(.isHeader)
    }

    private var saveButton: some View {
        let saved = model.isSaved(meal)
        let icon = saved ? "heart.fill" : "heart"
        let isDisabled = meal.id.isEmpty || refreshing || model.saved.loading

        return Button(action: save) {
            Image(systemName: icon)
                .modifier(RecipeDetailAction(fill: actionFill))
        }
        .buttonStyle(.plain)
        .foregroundStyle(Color.recipeAccent)
        .opacity(isDisabled ? 0.55 : 1)
        .disabled(isDisabled)
        .accessibilityLabel(saved ? "Saved" : "Save dish")
    }

    private var removeButton: some View {
        Button(role: .destructive) {
            removeFailed = false
            model.services.removeDishWithFeedback(meal: meal) { removed in
                if removed.boolValue {
                    dismiss()
                } else {
                    removeFailed = true
                }
            }
        } label: {
            Image(systemName: "xmark")
                .modifier(RecipeDetailAction(fill: .clear))
                .overlay { Circle().strokeBorder(Color.recipeAccent.opacity(0.5)).allowsHitTesting(false) }
        }
        .buttonStyle(.plain)
        .foregroundStyle(Color.recipeAccent)
        .disabled(meal.id.isEmpty || model.saved.loading)
        .accessibilityLabel("Remove from saved")
    }

    private func refreshButton(action: @escaping () -> Void) -> some View {
        Button(action: action) {
            if refreshing {
                CrumbLoadingIndicator(label: "Loading another dish", size: 16)
            } else {
                Image(systemName: "arrow.clockwise")
                    .font(.subheadline.weight(.semibold))
            }
        }
        .disabled(refreshing)
        .accessibilityLabel(refreshing ? "Loading another dish" : "Another dish")
    }

    @ViewBuilder private var mealMetadata: some View {
        mealFact("Category", value: meal.category, icon: "fork.knife")
        mealFact("Cuisine", value: meal.cuisine, icon: "globe")
    }

    private func mealFact(_ label: LocalizedStringKey, value: String, icon: String) -> some View {
        HStack(alignment: .firstTextBaseline, spacing: 8) {
            Image(systemName: icon).foregroundStyle(.primary).accessibilityHidden(true)
            Text(label).foregroundStyle(.secondary)
            Text(value.isEmpty ? "Unknown" : value).fontWeight(.semibold)
        }
        .font(.footnote)
        .accessibilityElement(children: .combine)
    }

    private var cookingGroup: some View {
        VStack(alignment: .leading, spacing: 0) {
            if !meal.ingredients.isEmpty {
                RecipeDetailDisclosure(title: "Ingredients", icon: "list.number") {
                    VStack(alignment: .leading, spacing: 5) {
                        ForEach(Array(meal.ingredients.enumerated()), id: \.offset) { index, ingredient in
                            HStack(alignment: .firstTextBaseline, spacing: 8) {
                                Text("\(index + 1).")
                                    .monospacedDigit()
                                    .foregroundStyle(.secondary)
                                Text(ingredient)
                            }
                            .accessibilityElement(children: .combine)
                        }
                    }
                }
            }
            if !meal.ingredients.isEmpty && !meal.instructions.isEmpty { Divider() }
            if !meal.instructions.isEmpty {
                RecipeDetailDisclosure(title: "Cooking instructions", icon: "book") {
                    Text(meal.instructions)
                }
            }
        }
        .padding(.horizontal, 12)
        .background(Color.recipeCard, in: cardShape)
    }

    private var resources: some View {
        let source = resourceURL(meal.sourceUrl)
        let video = resourceURL(meal.youtubeUrl)

        return VStack(alignment: .leading, spacing: 6) {
            Text("Resources")
                .font(.subheadline.weight(.semibold))
                .accessibilityAddTraits(.isHeader)
                .padding(.leading, 4)

            if source != nil || video != nil {
                VStack(spacing: 0) {
                    if let source {
                        recipeLink("View original recipe", icon: "arrow.up.right.square", url: source)
                    }
                    if source != nil && video != nil { Divider() }
                    if let video {
                        recipeLink("Watch video instructions", icon: "play.fill", url: video)
                    }
                }
                .padding(.horizontal, 12)
                .background(Color.recipeCard, in: cardShape)
            }
        }
    }

    private func resourceURL(_ address: String) -> URL? {
        guard let url = URL(string: address),
              ["http", "https"].contains(url.scheme?.lowercased() ?? "") else { return nil }
        return url
    }

    private func recipeLink(_ title: LocalizedStringKey, icon: String, url: URL) -> some View {
        Link(destination: url) {
            RecipeDetailRow(title: title, icon: icon) {
                Image(systemName: "chevron.forward")
            }
        }
        .buttonStyle(.plain)
    }

    private func save() {
        guard !model.saved.loading, !model.savingMealIds.contains(meal.id) else { return }
        if model.isSaved(meal) {
            showingAlreadySaved = true
        } else {
            saveRequestedFor = meal.id
            model.services.saveDish(meal: meal)
        }
    }
}

private struct RecipeChangeLabel: View {
    let label: LocalizedStringKey

    var body: some View {
        CrumbLoadingIndicator(label: label, inline: true)
            .frame(minHeight: 44)
    }
}

struct CrumbLoadingIndicator: View {
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    let label: LocalizedStringKey
    var showsLabel = false
    var inline = false
    var size: CGFloat = 24

    var body: some View {
        TimelineView(.animation(minimumInterval: 1.0 / 30, paused: reduceMotion)) { context in
            let phase = context.date.timeIntervalSinceReferenceDate.truncatingRemainder(dividingBy: 1.23)
            let angle = phase < 0.81 ? -12 * sin(phase / 0.81 * 2 * .pi) : 0
            let crumb = Image("CrumbMark")
                .resizable()
                .scaledToFit()
                .frame(width: size, height: size)
                .rotationEffect(.degrees(reduceMotion ? 0 : angle))
                .accessibilityHidden(true)
            if inline {
                HStack(spacing: 6) {
                    Text(label).font(.subheadline.weight(.semibold))
                    crumb
                }
                .foregroundStyle(Color.recipeAccent)
            } else {
                VStack(spacing: 8) {
                    crumb
                    if showsLabel {
                        Text(label).font(.subheadline).foregroundStyle(.secondary)
                    }
                }
            }
        }
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(Text(label))
    }
}

private struct RecipeDetailAction: ViewModifier {
    let fill: Color

    func body(content: Content) -> some View {
        content
            .font(.subheadline.weight(.semibold))
            .frame(minWidth: 44, minHeight: 44)
            .background(fill, in: Circle())
            .contentShape(Circle())
    }
}

private struct RecipeDetailRow<Trailing: View>: View {
    let title: LocalizedStringKey
    let icon: String
    var emphasized = false
    @ViewBuilder let trailing: () -> Trailing

    var body: some View {
        HStack(spacing: 8) {
            Image(systemName: icon)
                .foregroundStyle(Color.recipeAccent)
                .frame(minWidth: 20)
                .accessibilityHidden(true)
            Text(title)
                .fontWeight(emphasized ? .semibold : .regular)
                .fixedSize(horizontal: false, vertical: true)
            Spacer(minLength: 2)
            trailing()
                .font(.footnote.weight(.semibold))
                .foregroundStyle(.secondary)
                .accessibilityHidden(true)
        }
        .font(.subheadline)
        .foregroundStyle(.primary)
        .padding(.vertical, 8)
        .frame(minHeight: 48)
        .contentShape(Rectangle())
    }
}

private struct RecipeDetailDisclosure<Content: View>: View {
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var expanded = false

    let title: LocalizedStringKey
    let icon: String
    @ViewBuilder let content: () -> Content

    var body: some View {
        VStack(alignment: .leading, spacing: 0) {
            Button {
                withAnimation(reduceMotion ? nil : .easeOut(duration: 0.18)) {
                    expanded.toggle()
                }
            } label: {
                RecipeDetailRow(title: title, icon: icon, emphasized: true) {
                    Image(systemName: "chevron.down")
                        .rotationEffect(.degrees(expanded ? 180 : 0))
                }
            }
            .buttonStyle(.plain)
            .accessibilityValue(expanded ? "Expanded" : "Collapsed")

            if expanded {
                content()
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .padding(.horizontal, 2)
                    .padding(.bottom, 12)
                    .transition(reduceMotion ? .identity : .opacity)
            }
        }
    }
}

struct EmptyMessage: View {
    let icon: String
    let title: String
    let detail: String

    var body: some View {
        VStack(spacing: 10) {
            Image(systemName: icon)
                .font(.largeTitle)
                .foregroundStyle(Color.recipeAccent)
                .accessibilityHidden(true)
            Text(title).font(.title3.bold())
            Text(detail).foregroundStyle(.secondary)
        }
        .multilineTextAlignment(.center)
        .frame(maxWidth: .infinity)
    }
}

struct RetryView: View {
    let message: String
    let retry: () -> Void

    var body: some View {
        VStack(spacing: 12) {
            Text(message).foregroundStyle(.secondary).multilineTextAlignment(.center)
            Button("Try again", action: retry).buttonStyle(.bordered)
        }
    }
}

struct RecipePhoto: View {
    let rawURL: String?
    let maxPixels: Int
    var fit = false
    @State private var thumbnail: UIImage?

    var body: some View {
        GeometryReader { geometry in
            ZStack {
                Color.recipeCard
                if let thumbnail {
                    Image(uiImage: thumbnail)
                        .resizable()
                        .aspectRatio(contentMode: fit ? .fit : .fill)
                } else {
                    Image(systemName: "fork.knife").foregroundStyle(.secondary)
                }
            }
            .frame(width: geometry.size.width, height: geometry.size.height)
            .clipped()
        }
        .accessibilityHidden(true)
        .task(id: rawURL) {
            thumbnail = nil
            guard let rawURL, let url = URL(string: rawURL), url.host != nil else { return }
            let image = await RecipePhotoCache.load(url, maxPixels: maxPixels)
            if !Task.isCancelled { thumbnail = image }
        }
    }
}

private enum RecipePhotoCache {
    private static let cache: NSCache<NSString, UIImage> = {
        let cache = NSCache<NSString, UIImage>()
        cache.totalCostLimit = 32 * 1_024 * 1_024
        return cache
    }()

    static func load(_ url: URL, maxPixels: Int) async -> UIImage? {
        let key = "\(maxPixels):\(url.absoluteString)" as NSString
        if let cached = cache.object(forKey: key) { return cached }

        guard let (data, response) = try? await URLSession.shared.data(from: url),
              let response = response as? HTTPURLResponse, (200..<300).contains(response.statusCode),
              !Task.isCancelled,
              let source = CGImageSourceCreateWithData(data as CFData, nil),
              let thumbnail = CGImageSourceCreateThumbnailAtIndex(source, 0, [
                kCGImageSourceCreateThumbnailFromImageAlways: true,
                kCGImageSourceThumbnailMaxPixelSize: maxPixels,
                kCGImageSourceCreateThumbnailWithTransform: true,
                kCGImageSourceShouldCacheImmediately: true
              ] as CFDictionary) else { return nil }

        let image = UIImage(cgImage: thumbnail)
        cache.setObject(image, forKey: key, cost: thumbnail.bytesPerRow * thumbnail.height)
        return image
    }
}
