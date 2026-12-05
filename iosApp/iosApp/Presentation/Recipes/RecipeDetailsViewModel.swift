import SwiftUI

/// Owns request state and retry actions. SwiftUI task cancellation prevents publishing obsolete results.
///
/// - Author: Stefan Bayne
/// - Since: 2026-12-05
@MainActor
final class RecipeDetailsViewModel: ObservableObject {
    @Published private(set) var state = ScreenLoadState<MealUiModel?>(value: nil)
    @Published private(set) var requestRevision = 0
    private let fetch: () async throws -> ScreenLoadState<MealUiModel?>

    init(fetch: @escaping () async throws -> ScreenLoadState<MealUiModel?>) {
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
            state = ScreenLoadState(value: nil, loading: false, error: "This recipe is unavailable.")
        }
    }
}
