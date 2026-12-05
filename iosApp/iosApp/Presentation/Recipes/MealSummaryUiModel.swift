/// A country-result row before its recipe details are requested.
///
/// - Author: Stefan Bayne
/// - Since: 2026-12-05
struct MealSummaryUiModel: Equatable, Identifiable {
    let id: String
    let name: String
    let imageUrl: String
}
