import SwiftUI

/// Owns request state and retry actions. SwiftUI task cancellation prevents publishing obsolete results.
///
/// - Author: Stefan Bayne
/// - Since: 2026-12-05
@MainActor
final class OriginRecipesViewModel: ObservableObject {
    @Published private(set) var state = ScreenLoadState<[MealSummaryUiModel]>(value: [])
    @Published private(set) var requestRevision = 0
    private let fetch: () async throws -> ScreenLoadState<[MealSummaryUiModel]>

    init(fetch: @escaping () async throws -> ScreenLoadState<[MealSummaryUiModel]>) {
        self.fetch = fetch
    }

    func retry() {
        state.loading = true
        requestRevision += 1
    }

    func load() async {
        guard state.loading else { return }
        let revision = requestRevision
        do {
            let response = try await fetch()
            guard !Task.isCancelled, revision == requestRevision else { return }
            state = response
        } catch {
            guard !Task.isCancelled, revision == requestRevision else { return }
            state = ScreenLoadState(value: [], loading: false, error: "Couldn’t load recipes from this country.")
        }
    }
}
