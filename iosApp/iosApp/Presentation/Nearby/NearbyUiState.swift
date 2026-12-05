/// The nearby screen state published to SwiftUI.
///
/// - Author: Stefan Bayne
/// - Since: 2026-12-05
struct NearbyUiState {
    let searchArea: NearbySearchAreaUiModel
    let list: [RestaurantUiModel]
    let loading: Bool
    let error: String?
}
