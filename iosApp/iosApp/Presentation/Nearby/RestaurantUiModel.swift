/// Restaurant display values and coordinates used by the list and native map.
///
/// - Author: Stefan Bayne
/// - Since: 2026-12-05
struct RestaurantUiModel: Equatable, Identifiable {
    let id: String
    let name: String
    let imageUrl: String
    let address: String
    let style: String
    let rating: String
    let phone: String
    let latitude: Double
    let longitude: Double
}
