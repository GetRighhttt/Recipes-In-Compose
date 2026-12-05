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
    @StateObject private var model = RecipeViewModel(services: IosRecipeServices())
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    var body: some View {
        ZStack {
            Color.recipeBackground.ignoresSafeArea()

            switch model.startup {
            case .splash, .onboarding:
                ZStack {
                    OnboardingView {
                        withAnimation(reduceMotion ? nil : .easeInOut(duration: 0.32)) {
                            model.showWelcome()
                        }
                    }
                    .opacity(model.startup == .onboarding ? 1 : 0)
                    .allowsHitTesting(model.startup == .onboarding)
                    .accessibilityHidden(model.startup != .onboarding)
                    if model.startup == .splash {
                        BrandScreen(
                            title: appDisplayName,
                            subtitle: nil,
                            showsProgress: true
                        )
                        .transition(.opacity)
                        .task { await model.start(reduceMotion: reduceMotion) }
                    }
                }
            case .welcome:
                BrandScreen(
                    title: "You’re all set.",
                    subtitle: "Let’s find something worth cooking."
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
    @State private var explorePath: [ExploreDestination] = []
    @State private var infoPage: RecipeTab?

    var body: some View {
        TabView(selection: $tab) {
            NavigationStack(path: $explorePath) {
                ExploreView(path: $explorePath)
                .navigationTitle("Explore")
                .navigationBarTitleDisplayMode(.inline)
                .recipeNavigationBar()
                .toolbar {
                    ToolbarItem(placement: .navigationBarLeading) {
                        NavigationLink(value: ExploreDestination.visitedCountries) {
                            Label("Visited countries", systemImage: "book")
                                .labelStyle(.iconOnly)
                        }
                    }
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
    var showsProgress = false
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var entered = false

    var body: some View {
        let visible = !showsProgress || reduceMotion || entered
        VStack(spacing: showsProgress ? 8 : 16) {
            Group {
                if showsProgress {
                    CrumbLoadingIndicator(label: "Following the crumbs…", size: 44)
                } else {
                    Image("CrumbMark").resizable().scaledToFit()
                        .frame(width: 48, height: 48)
                        .accessibilityHidden(true)
                }
            }
            .frame(width: 72, height: 72)
            Text(title)
                .font(showsProgress ? .title.bold() : .largeTitle.bold())
                .accessibilityAddTraits(.isHeader)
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

private struct OnboardingView: View {
    let onFinish: () -> Void
    @State private var page = Page.discover
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    private enum Page: Int, CaseIterable {
        case discover, collect, save

        var copy: (eyebrow: LocalizedStringKey, title: LocalizedStringKey,
                   description: LocalizedStringKey, tip: LocalizedStringKey, icon: String) {
            switch self {
            case .discover:
                ("A taste of somewhere new", "Follow the crumbs. Find your next favorite.",
                 "Pick a country and open a recipe to start your trail.",
                 "Feeling spontaneous? Try Surprise me.", "shuffle")
            case .collect:
                ("One recipe. One new stamp.", "A small discovery. A stamp to keep.",
                 "Open a crumb to collect its country stamp. Every six stamps starts a fresh round.",
                 "Revisit every stamp in Visited countries.", "book")
            case .save:
                ("Good finds are worth keeping", "Save a little inspiration for later.",
                 "Tap the heart on a recipe to keep it in Saved.",
                 "Going out instead? Find a bite in Nearby.", "mappin")
            }
        }
    }

    var body: some View {
        VStack(spacing: 0) {
            HStack {
                Image("CrumbMark").resizable().scaledToFit()
                    .frame(width: 22, height: 22).accessibilityHidden(true)
                Text(appDisplayName).font(.custom("Inter-SemiBold", size: 19, relativeTo: .title3))
                Spacer()
                if page != .save {
                    Button("Skip", action: onFinish)
                        .font(.body.weight(.regular))
                        .frame(minWidth: 44, minHeight: 44)
                }
            }
            .padding(.horizontal, 24)
            .frame(minHeight: 56)

            TabView(selection: $page) {
                ForEach(Page.allCases, id: \.self) { item in
                    Slide(page: item).tag(item)
                }
            }
            .tabViewStyle(.page(indexDisplayMode: .never))

            HStack {
                Button("Back") {
                    if let previous = Page(rawValue: page.rawValue - 1) { show(previous) }
                }
                .frame(minWidth: 44, minHeight: 44)
                .font(.body.weight(.regular))
                .disabled(page == .discover)
                .opacity(page == .discover ? 0 : 1)
                .accessibilityHidden(page == .discover)
                Spacer(minLength: 0)
                HStack(spacing: 0) {
                    ForEach(Page.allCases, id: \.self) { item in
                        Button { show(item) } label: {
                            Capsule()
                                .fill(item == page ? Color.recipeAccent : Color.secondary.opacity(0.3))
                                .frame(width: item == page ? 22 : 7, height: 7)
                                .frame(width: 44, height: 44)
                                .contentShape(Rectangle())
                        }
                        .buttonStyle(.plain)
                        .accessibilityLabel("Page \(item.rawValue + 1) of \(Page.allCases.count)")
                        .accessibilityAddTraits(item == page ? .isSelected : [])
                    }
                }
                Spacer(minLength: 0)
                Text("\(page.rawValue + 1) / \(Page.allCases.count)")
                    .font(.footnote).foregroundStyle(.secondary).accessibilityHidden(true)
            }
            .padding(.horizontal, 24)

            Button {
                if let next = Page(rawValue: page.rawValue + 1) { show(next) }
                else { onFinish() }
            } label: {
                HStack(spacing: 8) {
                    Text(page == .save ? "Start exploring" : "Next")
                    Image(systemName: "arrow.right").accessibilityHidden(true)
                }
                .font(.body.weight(.semibold))
                .frame(maxWidth: .infinity, minHeight: 52)
                .background(Color.recipeAccent, in: RoundedRectangle(cornerRadius: 14))
            }
            .buttonStyle(.plain)
            .foregroundStyle(buttonInk)
            .padding(.horizontal, 24)
            .padding(.bottom, 12)
        }
        .frame(maxWidth: 480)
        .frame(maxWidth: .infinity)
    }

    @Environment(\.colorScheme) private var colorScheme

    private var buttonInk: Color {
        colorScheme == .dark ? Color(red: 0.32, green: 0.10, blue: 0.07) : .white
    }

    private func show(_ item: Page) {
        withAnimation(reduceMotion ? nil : .easeInOut(duration: 0.24)) { page = item }
    }

    private struct Slide: View {
        let page: Page
        @Environment(\.colorScheme) private var colorScheme

        private let countries = ["Italy", "Mexico", "Japan", "France", "India", "Greece"]
        private let flags = ["🇮🇹", "🇲🇽", "🇯🇵"]
        private let card = RoundedRectangle(cornerRadius: 20)
        private var paper: Color {
            colorScheme == .dark ? Color(red: 0.26, green: 0.20, blue: 0.13)
                : Color(red: 0.95, green: 0.87, blue: 0.71)
        }

        var body: some View {
            let copy = page.copy
            ScrollView {
                VStack(alignment: .leading, spacing: 0) {
                    Text(copy.eyebrow)
                        .font(.caption.weight(.semibold))
                        .tracking(1.2).textCase(.uppercase).foregroundStyle(Color.recipeAccent)
                    Text(copy.title)
                        .font(.custom("Inter-SemiBold", size: 30, relativeTo: .largeTitle))
                        .accessibilityAddTraits(.isHeader)
                        .padding(.top, 6)
                    Text(copy.description)
                        .font(.custom("Inter-Regular", size: 15, relativeTo: .body))
                        .foregroundStyle(.secondary)
                        .padding(.top, 10)
                    Group {
                        switch page {
                        case .discover: passport
                        case .collect: stampSheet
                        case .save: recipeCard
                        }
                    }
                    .frame(maxWidth: .infinity, minHeight: 242)
                    .padding(.top, 22)
                    Label { Text(copy.tip) } icon: {
                        Image(systemName: copy.icon).foregroundStyle(Color.recipeAccent)
                    }
                    .font(.subheadline)
                    .foregroundStyle(.secondary)
                    .padding(.top, 16)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                .padding(.horizontal, 24)
                .padding(.vertical, 12)
            }
        }

        private var passport: some View {
            VStack(alignment: .leading, spacing: 12) {
                HStack {
                    Text("Your flavor passport").textCase(.uppercase).tracking(1)
                    Spacer()
                    Image(systemName: "globe").accessibilityHidden(true)
                }
                .font(.caption.weight(.semibold))
                HStack(spacing: 8) {
                    ForEach(flags.indices, id: \.self) { index in
                        VStack(spacing: 5) {
                            Text(flags[index]).font(.title2).accessibilityHidden(true)
                            Text(LocalizedStringKey(countries[index])).font(.caption.weight(.semibold))
                        }
                        .padding(.vertical, 12)
                        .frame(maxWidth: .infinity)
                        .background(index == 0 ? Color.recipeCard : .clear, in: shapeForPassport)
                        .overlay { shapeForPassport.strokeBorder(.primary.opacity(0.3)) }
                        .rotationEffect(.degrees([-7.0, 3.0, 8.0][index]))
                    }
                }
                .padding(.vertical, 8)
                Divider()
                Text("Italy, Mexico, and Japan").font(.caption).foregroundStyle(.secondary)
            }
            .padding(12)
            .overlay { RoundedRectangle(cornerRadius: 13).strokeBorder(.primary.opacity(0.15)) }
            .padding(10)
            .background(paper, in: card)
        }

        private var shapeForPassport: RoundedRectangle { RoundedRectangle(cornerRadius: 22) }

        private var stampSheet: some View {
            VStack(spacing: 10) {
                HStack {
                    Text("Crumbtrail").font(.headline)
                    Spacer()
                    Text("1 of 6 stamps").font(.caption).foregroundStyle(.secondary)
                }
                LazyVGrid(columns: Array(repeating: GridItem(.flexible(), spacing: 9), count: 3), spacing: 10) {
                    ForEach(countries.indices, id: \.self) { index in
                        VStack(spacing: 4) {
                            if index == 0 { Text(flags[0]).font(.title3).accessibilityHidden(true) }
                            else { Image(systemName: "plus").accessibilityHidden(true).font(.footnote) }
                            Text(LocalizedStringKey(countries[index])).font(.caption)
                        }
                        .multilineTextAlignment(.center)
                        .padding(.vertical, 7)
                        .frame(maxWidth: .infinity, minHeight: 54)
                        .foregroundStyle(index == 0 ? Color.recipeAccent : Color.secondary)
                        .background(index == 0 ? Color.recipeAccent.opacity(0.12) : .clear, in: Capsule())
                        .overlay {
                            Capsule().strokeBorder(index == 0 ? Color.recipeAccent : Color.secondary.opacity(0.4),
                                style: StrokeStyle(lineWidth: 1, dash: index == 0 ? [] : [3, 3]))
                        }
                    }
                }
                Divider()
                Label("Italy stamp collected", systemImage: "checkmark")
                    .font(.footnote.weight(.semibold)).foregroundStyle(Color.recipeAccent)
            }
            .padding(14)
            .background(Color.recipeCard, in: card)
            .overlay { card.strokeBorder(.secondary.opacity(0.25)) }
        }

        private var recipeCard: some View {
            VStack(alignment: .leading, spacing: 8) {
                HStack {
                    Text("A keeper from Italy").textCase(.uppercase).tracking(1).font(.caption.weight(.semibold))
                    Spacer()
                    Image(systemName: "heart.fill").foregroundStyle(Color.recipeAccent).accessibilityHidden(true)
                }
                Text("🍝")
                    .font(.system(size: 58))
                    .frame(width: 104, height: 104)
                    .background(paper, in: Circle())
                    .frame(maxWidth: .infinity)
                    .accessibilityHidden(true)
                Text("Spaghetti Carbonara").font(.headline)
                Label("Added to Saved", systemImage: "checkmark")
                    .font(.footnote.weight(.semibold)).foregroundStyle(Color.recipeAccent)
            }
            .padding(14)
            .background(Color.recipeCard, in: card)
            .overlay { card.strokeBorder(.secondary.opacity(0.25)) }
            .background { card.fill(paper).rotationEffect(.degrees(4)) }
            .padding(6)
        }
    }
}

private struct ScreenHelpView: View {
    @Environment(\.dismiss) private var dismiss
    @EnvironmentObject private var model: RecipeViewModel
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
            Button("Remove all", role: .destructive, action: model.removeAllDishes)
            Button("Cancel", role: .cancel) {}
        } message: {
            Text("This will clear your saved recipe collection.")
        }
    }
}

private struct AboutView: View {
    @Environment(\.dismiss) private var dismiss
    @State private var showingDemo = false
    @State private var showingDemoLoader = false

    var body: some View {
        NavigationStack {
            List {
                Section(appDisplayName) {
                    if let version = Bundle.main.infoDictionary?["CFBundleShortVersionString"] as? String {
                        LabeledContent("Version", value: version)
                    }
                }
                Section("Demo") {
                    Button("Reinstall") { showingDemo = true }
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
        .fullScreenCover(isPresented: $showingDemo, onDismiss: { showingDemoLoader = false }) {
            Group {
                if showingDemoLoader {
                    CrumbLoadingIndicator(label: "Following the crumbs…", size: 44)
                        .frame(maxWidth: .infinity, maxHeight: .infinity)
                } else {
                    OnboardingView { showingDemoLoader = true }
                }
            }
            .background(Color.recipeBackground)
            .tint(.recipeAccent)
            .task(id: showingDemoLoader) {
                guard showingDemoLoader else { return }
                do {
                    try await Task.sleep(for: .milliseconds(1_200))
                    showingDemo = false
                } catch {
                    return
                }
            }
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
        light: UIColor(red: 153.0 / 255, green: 41.0 / 255, blue: 28.0 / 255, alpha: 1),
        dark: UIColor(red: 1, green: 179.0 / 255, blue: 158.0 / 255, alpha: 1)
    )

    private static func adaptiveColor(light: UIColor, dark: UIColor) -> Color {
        Color(uiColor: UIColor { $0.userInterfaceStyle == .dark ? dark : light })
    }
}
