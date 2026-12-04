import ImageIO
import RecipeComposeShared
import SwiftUI
import UIKit

/// Shows the featured dish and cuisine shortcuts from the shared recipe store.
///
/// - Author: Stefan Bayne
/// - Since: 2026-12-04
struct ExploreView: View {
    @EnvironmentObject private var model: RecipeModel
    @ScaledMetric(relativeTo: .subheadline) private var shortcutWidth = 96.0
    @State private var showCrumbs = false
    let onSearch: () -> Void
    let onNearby: () -> Void
    let onSaved: () -> Void

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 22) {
                Text("Discover your next meal").foregroundStyle(.secondary)

                Text("What would you like to do?").font(.title2.bold())
                LazyVGrid(columns: [GridItem(.adaptive(minimum: shortcutWidth), spacing: 8)], spacing: 8) {
                    shortcut("Search", icon: "magnifyingglass", action: onSearch)
                    shortcut("Nearby", icon: "storefront", action: onNearby)
                    shortcut("Saved", icon: "heart", action: onSaved)
                }

                Text("Featured crumb").font(.title2.bold())
                if let meal = model.featured.value {
                    let subtitle = [meal.cuisine, meal.category]
                        .filter { !$0.isEmpty }
                        .joined(separator: " · ")
                    NavigationLink {
                        FeaturedDishView(initialMeal: meal)
                    } label: {
                        VStack(alignment: .leading, spacing: 10) {
                            RecipePhoto(rawURL: meal.imageUrl, maxPixels: 1_280)
                                .frame(height: 200)
                            HStack(spacing: 12) {
                                VStack(alignment: .leading, spacing: 4) {
                                    Text(meal.name.isEmpty ? "Unknown" : meal.name)
                                        .font(.headline)
                                    if !subtitle.isEmpty {
                                        Text(subtitle)
                                            .font(.subheadline)
                                            .foregroundStyle(.secondary)
                                    }
                                }
                                .frame(maxWidth: .infinity, alignment: .leading)

                                Image(systemName: "fork.knife")
                                    .font(.title3)
                                    .foregroundStyle(Color.recipeAccent)
                                    .accessibilityHidden(true)
                            }
                            .padding([.horizontal, .bottom], 12)
                        }
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .background(Color.recipeCard)
                        .clipShape(RoundedRectangle(cornerRadius: 18))
                    }
                    .buttonStyle(.plain)
                } else if model.featured.loading {
                    LoadingDots(label: "Loading featured dish", showsLabel: true)
                } else if let error = model.featured.error {
                    RetryView(message: error, retry: model.services.refreshFeatured)
                }

                originBrowser
            }
            .frame(maxWidth: 740, alignment: .leading)
            .padding(16)
            .frame(maxWidth: .infinity)
        }
        .background(Color.recipeBackground)
    }

    private var originBrowser: some View {
        let origins = model.origins
        let featured = model.services.featuredOrigins.filter(origins.value.contains)
        let shortcuts = Array((featured + origins.value.filter { !featured.contains($0) }).prefix(3))

        return VStack(alignment: .leading, spacing: 8) {
            Text("Browse crumbs from…")
                .font(.title2.bold())
                .accessibilityAddTraits(.isHeader)

            if origins.loading {
                LoadingDots(label: "Loading crumbs", showsLabel: true)
            } else if origins.value.isEmpty {
                RetryView(message: "Couldn’t load crumbs.", retry: model.services.retryOrigins)
            } else {
                HStack(spacing: 0) {
                    ForEach(shortcuts, id: \.self) { country in
                        if country != shortcuts.first { Divider().padding(.vertical, 8) }
                        NavigationLink {
                            OriginRecipesView(origin: country)
                        } label: {
                            Text(country)
                                .font(.subheadline.weight(.semibold))
                                .multilineTextAlignment(.center)
                                .frame(maxWidth: .infinity, minHeight: 52)
                                .padding(.horizontal, 4)
                                .contentShape(Rectangle())
                        }
                        .buttonStyle(.plain)
                    }
                }
                .fixedSize(horizontal: false, vertical: true)
                .background(Color.recipeCard, in: RoundedRectangle(cornerRadius: 16))

                if origins.value.count > shortcuts.count {
                    Button("All crumbs") { showCrumbs = true }
                        .font(.subheadline.weight(.semibold))
                        .frame(minHeight: 44)
                }
            }
        }
        .sheet(isPresented: $showCrumbs) {
            OriginPickerView(origins: origins.value)
        }
    }

    private func shortcut(
        _ title: LocalizedStringKey, icon: String, action: @escaping () -> Void
    ) -> some View {
        Button(action: action) {
            VStack(spacing: 8) {
                Image(systemName: icon)
                    .font(.title3)
                    .foregroundStyle(Color.recipeAccent)
                    .accessibilityHidden(true)
                Text(title)
                    .font(.subheadline.weight(.semibold))
                    .multilineTextAlignment(.center)
            }
            .frame(maxWidth: .infinity)
            .padding(.vertical, 12)
            .background(Color.recipeCard, in: RoundedRectangle(cornerRadius: 14))
        }
        .buttonStyle(.plain)
    }
}

private struct OriginPickerView: View {
    @Environment(\.dismiss) private var dismiss
    @State private var query = ""
    let origins: [String]

    var body: some View {
        let search = query.trimmingCharacters(in: .whitespacesAndNewlines)
        let matches = search.isEmpty ? origins : origins.filter { $0.localizedCaseInsensitiveContains(search) }

        NavigationStack {
            List {
                if matches.isEmpty {
                    Text("No countries match your search.").foregroundStyle(.secondary)
                }
                ForEach(matches, id: \.self) { country in
                    NavigationLink(country) { OriginRecipesView(origin: country) }
                }
            }
            .searchable(text: $query, placement: .navigationBarDrawer(displayMode: .always),
                        prompt: "Search by country")
            .navigationTitle("Crumbs")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .confirmationAction) {
                    Button("Done") { dismiss() }
                }
            }
        }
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
                    LoadingDots(label: "Loading recipes", showsLabel: true).frame(maxWidth: .infinity).padding(24)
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
                        NavigationLink {
                            OriginRecipeView(mealId: meal.id)
                        } label: {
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

    var body: some View {
        Group {
            if let meal = result.value {
                DishDetailsView(meal: meal)
            } else {
                Group {
                    if result.loading {
                        LoadingDots(label: "Loading recipe", showsLabel: true)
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
        }
    }
}

struct DishSearchView: View {
    @EnvironmentObject private var model: RecipeModel
    @ScaledMetric(relativeTo: .body) private var tileWidth = 106.0

    var body: some View {
        ScrollView {
            if model.search.loading {
                LoadingDots(label: "Loading dishes", showsLabel: true).padding(32)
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
                LoadingDots(label: "Loading saved dishes", showsLabel: true).frame(maxWidth: .infinity, maxHeight: .infinity)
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
        DishDetailsView(
            meal: model.featured.value ?? initialMeal,
            onRefresh: model.services.refreshFeatured,
            refreshing: model.featured.loading,
            refreshError: model.featured.error
        )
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
                LoadingDots(label: "Loading another dish", dotSize: 4)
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
        LoadingDots(label: label, inline: true)
            .frame(minHeight: 44)
    }
}

struct LoadingDots: View {
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    let label: LocalizedStringKey
    var showsLabel = false
    var inline = false
    var dotSize: CGFloat = 6

    private let stepDuration = 0.13

    var body: some View {
        TimelineView(.animation(minimumInterval: stepDuration, paused: reduceMotion)) { context in
            let activeDot = Int(context.date.timeIntervalSinceReferenceDate / stepDuration) % 3
            if inline {
                HStack(spacing: 0) {
                    Text(label)
                    ForEach(0..<3) { dot in
                        Text(".").opacity(dotOpacity(dot, activeDot: activeDot))
                    }
                }
                .font(.subheadline.weight(.semibold))
                .foregroundStyle(Color.recipeAccent)
            } else {
                VStack(spacing: 8) {
                    HStack(spacing: dotSize) {
                        ForEach(0..<3) { dot in
                            Circle()
                                .fill(Color.recipeAccent)
                                .frame(width: dotSize, height: dotSize)
                                .opacity(dotOpacity(dot, activeDot: activeDot))
                        }
                    }
                    if showsLabel {
                        Text(label)
                            .font(.subheadline)
                            .foregroundStyle(.secondary)
                    }
                }
            }
        }
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(Text(label))
    }

    private func dotOpacity(_ dot: Int, activeDot: Int) -> Double {
        reduceMotion || dot == activeDot ? 1 : 0.36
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
