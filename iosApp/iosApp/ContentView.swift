import RecipeComposeShared
import SwiftUI
import UIKit

private let appDisplayName = Bundle.main.object(forInfoDictionaryKey: "CFBundleDisplayName") as? String
    ?? "Crumbtrail"

/// Selects the iOS launch experience and lets each screen use the system safe area.
///
/// - Author: Stefan Bayne
/// - Since: 2026-08-22
struct ContentView: View {
    @StateObject private var model = RecipeModel()
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    var body: some View {
        ZStack {
            Color.recipeBackground.ignoresSafeArea()

            switch model.startup {
            case .splash:
                BrandScreen(
                    title: appDisplayName,
                    subtitle: nil,
                    icon: "fork.knife",
                    showsProgress: true
                )
                .task { await model.start(reduceMotion: reduceMotion) }
            case .onboarding:
                OnboardingView {
                    withAnimation(reduceMotion ? nil : .easeInOut(duration: 0.32)) {
                        model.showWelcome()
                    }
                }
            case .welcome:
                BrandScreen(
                    title: "You’re all set.",
                    subtitle: "Let’s find something worth cooking.",
                    icon: "checkmark"
                )
                .task { await model.finishWelcome(reduceMotion: reduceMotion) }
            case .ready:
                RecipeTabs()
                    .environmentObject(model)
                    .onAppear(perform: model.observeRecipes)
            }
        }
        .tint(.recipeAccent)
    }
}

private enum RecipeTab: String, Identifiable {
    case explore, search, nearby, saved

    var id: Self { self }

    var infoLabel: LocalizedStringKey {
        switch self {
        case .explore: "About \(appDisplayName)"
        case .search: "Search help"
        case .nearby: "Nearby help"
        case .saved: "Saved help"
        }
    }
}

private struct RecipeTabs: View {
    @State private var tab = RecipeTab.explore
    @State private var infoPage: RecipeTab?

    var body: some View {
        TabView(selection: $tab) {
            NavigationStack {
                ExploreView(
                    onSearch: { tab = .search },
                    onNearby: { tab = .nearby },
                    onSaved: { tab = .saved }
                )
                .navigationTitle("Explore")
                .navigationBarTitleDisplayMode(.inline)
                .recipeNavigationBar()
                .toolbar {
                    ToolbarItem(placement: .navigationBarTrailing) {
                        infoButton(for: .explore)
                    }
                }
            }
            .tabItem { tabLabel("Explore", icon: tab == .explore ? "house.fill" : "house") }
            .tag(RecipeTab.explore)

            NavigationStack {
                DishSearchView()
                    .navigationTitle("Search")
                    .recipeNavigationBar()
                    .toolbar {
                        ToolbarItem(placement: .navigationBarTrailing) { infoButton(for: .search) }
                    }
            }
            .tabItem { Label("Search", systemImage: "magnifyingglass") }
            .tag(RecipeTab.search)

            NavigationStack {
                NearbyView()
                    .navigationTitle("Nearby")
                    .recipeNavigationBar()
                    .toolbar {
                        ToolbarItem(placement: .navigationBarTrailing) { infoButton(for: .nearby) }
                    }
            }
            .tabItem { tabLabel("Nearby", icon: tab == .nearby ? "storefront.fill" : "storefront") }
            .tag(RecipeTab.nearby)

            NavigationStack {
                SavedDishesView(onShowHelp: { infoPage = .saved })
                    .navigationTitle("Saved")
                    .recipeNavigationBar()
            }
            .tabItem { tabLabel("Saved", icon: tab == .saved ? "heart.fill" : "heart") }
            .tag(RecipeTab.saved)
        }
        .sheet(item: $infoPage) { page in
            if page == .explore {
                AboutView()
            } else {
                ScreenHelpView(page: page)
            }
        }
    }

    private func infoButton(for page: RecipeTab) -> some View {
        Button { infoPage = page } label: {
            Label(page.infoLabel, systemImage: "info.circle")
        }
    }

    private func tabLabel(_ title: LocalizedStringKey, icon: String) -> some View {
        Label {
            Text(title)
        } icon: {
            Image(systemName: icon)
                .environment(\.symbolVariants, .none)
        }
    }
}

private struct BrandScreen: View {
    let title: String
    let subtitle: String?
    let icon: String
    var showsProgress = false
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var entered = false

    var body: some View {
        let visible = !showsProgress || reduceMotion || entered
        VStack(spacing: showsProgress ? 8 : 16) {
            Image(systemName: icon)
                .font(.largeTitle.weight(.semibold))
                .foregroundStyle(Color.recipeAccent)
                .frame(width: showsProgress ? 72 : 92, height: showsProgress ? 72 : 92)
                .background(Color.recipeCard, in: Circle())
                .accessibilityHidden(true)
            Text(title)
                .font(showsProgress ? .title.bold() : .largeTitle.bold())
                .accessibilityAddTraits(.isHeader)
            if showsProgress {
                SplashProgress()
                    .padding(.top, 8)
            }
            if let subtitle {
                Text(subtitle).foregroundStyle(.secondary)
            }
        }
        .multilineTextAlignment(.center)
        .padding(24)
        .scaleEffect(visible ? 1 : 0.92)
        .opacity(visible ? 1 : 0)
        .onAppear {
            guard showsProgress else { return }
            let entrance = Double(SplashTiming.shared.entranceMillis) / 1_000
            withAnimation(reduceMotion ? nil : .easeInOut(duration: entrance)) { entered = true }
        }
    }
}

private struct SplashProgress: View {
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    var body: some View {
        TimelineView(.animation(paused: reduceMotion)) { context in
            let seconds = context.date.timeIntervalSinceReferenceDate
            let rotation = reduceMotion ? -90 : seconds.truncatingRemainder(dividingBy: 1.1) / 1.1 * 360
            Circle()
                .trim(from: 0, to: 0.28)
                .stroke(Color.recipeAccent, style: StrokeStyle(lineWidth: 3, lineCap: .round))
                .rotationEffect(.degrees(rotation))
                .frame(width: 24, height: 24)
        }
        .accessibilityElement(children: .ignore)
        .accessibilityLabel("Loading Crumbtrail")
    }
}

private struct OnboardingView: View {
    let onFinish: () -> Void
    @State private var page = 0
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    private struct Page {
        let section: String
        let title: String
        let description: String
        let icon: String
    }

    private let pages = [
        Page(section: "Discover", title: "Follow the crumbs",
             description: "Explore cuisines, search by dish name, and open complete recipes whenever inspiration strikes.",
             icon: "fork.knife"),
        Page(section: "Save", title: "Keep your favorite crumbs",
             description: "Build a personal collection of favorites so your best discoveries are always easy to find.",
             icon: "heart.fill"),
        Page(section: "Explore nearby", title: "Turn appetite into a destination",
             description: "Find shops near you, inspect their location, and open driving directions when you are ready to go.",
             icon: "map.fill")
    ]

    var body: some View {
        VStack(spacing: 12) {
            HStack {
                Spacer()
                Button("Skip", action: onFinish)
            }
            .padding(.horizontal, 24)

            TabView(selection: $page) {
                ForEach(pages.indices, id: \.self) { index in
                    Slide(page: pages[index], active: index == page)
                        .tag(index)
                }
            }
            .tabViewStyle(.page(indexDisplayMode: .never))

            HStack(spacing: 8) {
                ForEach(pages.indices, id: \.self) { index in
                    Capsule()
                        .fill(index == page ? Color.recipeAccent : Color.secondary.opacity(0.3))
                        .frame(width: index == page ? 22 : 8, height: 8)
                }
            }
            .accessibilityLabel("Page \(page + 1) of \(pages.count)")
            .animation(reduceMotion ? nil : .easeInOut(duration: 0.24), value: page)

            Button {
                if page == pages.count - 1 {
                    onFinish()
                } else {
                    withAnimation(reduceMotion ? nil : .easeInOut) { page += 1 }
                }
            } label: {
                Text(page == pages.count - 1 ? "Get started" : "Next")
                    .frame(maxWidth: 460)
            }
            .buttonStyle(.borderedProminent)
            .controlSize(.large)
            .padding(.horizontal, 24)
            .padding(.bottom, 12)
        }
    }

    private struct Slide: View {
        let page: Page
        let active: Bool

        @Environment(\.accessibilityReduceMotion) private var reduceMotion
        @State private var revealed = false

        var body: some View {
            let visible = revealed || reduceMotion
            ScrollView {
                VStack(alignment: .leading, spacing: 20) {
                    Image(systemName: page.icon)
                        .font(.system(size: 56, weight: .semibold))
                        .foregroundStyle(Color.recipeAccent)
                        .frame(maxWidth: .infinity, minHeight: 150)
                        .background(Color.recipeCard, in: RoundedRectangle(cornerRadius: 28))
                        .accessibilityHidden(true)
                        .opacity(visible ? 1 : 0.82)
                        .scaleEffect(visible ? 1 : 0.96)
                        .animation(active && !reduceMotion ? .easeInOut(duration: 0.32) : nil, value: visible)

                    VStack(alignment: .leading, spacing: 20) {
                        Text(page.section)
                            .textCase(.uppercase)
                            .font(.caption.weight(.semibold))
                            .foregroundStyle(Color.recipeAccent)
                        Text(page.title)
                            .font(.largeTitle.bold())
                            .accessibilityAddTraits(.isHeader)
                        Text(page.description)
                            .font(.body)
                            .foregroundStyle(.secondary)
                    }
                    .opacity(visible ? 1 : 0.80)
                    .offset(y: visible ? 0 : 8)
                    .animation(active && !reduceMotion ? .easeOut(duration: 0.26).delay(0.09) : nil, value: visible)
                }
                .frame(maxWidth: 540)
                .padding(24)
                .frame(maxWidth: .infinity)
            }
            .task(id: active) { revealed = active }
        }
    }
}

private struct ScreenHelpView: View {
    @Environment(\.dismiss) private var dismiss
    @EnvironmentObject private var model: RecipeModel
    @State private var showingRemoveAll = false
    let page: RecipeTab

    var body: some View {
        NavigationStack {
            List {
                switch page {
                case .search:
                    Section("Find a recipe") {
                        Text("Type a dish name or part of one. Results update as you type.")
                    }
                    Section("Open a result") {
                        Text("Tap a dish for ingredients, cooking instructions, and available recipe links. Tap the heart to save it.")
                    }
                case .nearby:
                    Section("Choose an area") {
                        Text("Use your current location or enter a city or ZIP code. Location access is requested only when you choose to use it.")
                    }
                    Section("Find a place") {
                        Text("Search for a restaurant or type of food. Tap a result to see it on the map and open driving directions.")
                    }
                case .saved:
                    Section("Keep your crumbs handy") {
                        Text("Tap the heart on a recipe to add it here. Tap a saved dish to open it.")
                    }
                    Section("Remove a dish") {
                        Text("Swipe a row or use Remove from saved in the recipe. Remove all saved dishes clears the list after you confirm.")
                    }
                    if !model.saved.value.isEmpty {
                        Section {
                            Button(role: .destructive) {
                                showingRemoveAll = true
                            } label: {
                                Label("Remove all saved dishes", systemImage: "trash")
                            }
                        }
                    }
                case .explore:
                    EmptyView()
                }
            }
            .navigationTitle(page.infoLabel)
            .toolbar { ToolbarItem { Button("Done") { dismiss() } } }
        }
        .alert("Remove all saved dishes?", isPresented: $showingRemoveAll) {
            Button("Remove all", role: .destructive, action: model.services.removeAllDishes)
            Button("Cancel", role: .cancel) {}
        } message: {
            Text("This will clear your saved recipe collection.")
        }
    }
}

private struct AboutView: View {
    @Environment(\.dismiss) private var dismiss

    var body: some View {
        NavigationStack {
            List {
                Section(appDisplayName) {
                    if let version = Bundle.main.infoDictionary?["CFBundleShortVersionString"] as? String {
                        LabeledContent("Version", value: version)
                    }
                }
                Section("Data and source") {
                    AboutLink(title: "TheMealDB", url: "https://www.themealdb.com/api.php")
                    AboutLink(title: "Yelp", url: "https://docs.developer.yelp.com/reference/v3_business_search")
                    AboutLink(title: "GitHub", url: "https://github.com/GetRighhttt/RecipeCompose")
                }
            }
            .navigationTitle("About")
            .toolbar { ToolbarItem { Button("Done") { dismiss() } } }
        }
    }
}

private struct AboutLink: View {
    let title: String
    let url: String

    var body: some View {
        if let destination = URL(string: url) {
            Link(title, destination: destination)
        }
    }
}

extension View {
    @ViewBuilder
    func recipeNavigationBar() -> some View {
        if #available(iOS 26.0, *) {
            // Let the system render the glass and strengthen the top edge over photos.
            scrollEdgeEffectStyle(.hard, for: .top)
        } else {
            toolbarBackground(.regularMaterial, for: .navigationBar)
        }
    }
}

extension Color {
    static let recipeBackground = adaptiveColor(
        light: UIColor(red: 0.99, green: 0.97, blue: 0.95, alpha: 1),
        dark: .systemBackground
    )
    static let recipeCard = adaptiveColor(
        light: UIColor(red: 0.99, green: 0.94, blue: 0.91, alpha: 1),
        dark: .secondarySystemBackground
    )
    static let recipeAccent = adaptiveColor(
        light: UIColor(red: 0.60, green: 0.16, blue: 0.11, alpha: 1),
        dark: UIColor(red: 1, green: 0.70, blue: 0.62, alpha: 1)
    )

    private static func adaptiveColor(light: UIColor, dark: UIColor) -> Color {
        Color(uiColor: UIColor { $0.userInterfaceStyle == .dark ? dark : light })
    }
}
