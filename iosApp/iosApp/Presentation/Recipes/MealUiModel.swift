/// Recipe content owned by the iOS presentation layer.
///
/// - Author: Stefan Bayne
/// - Since: 2026-12-05
struct MealUiModel: Hashable, Identifiable {
    let id: String
    let name: String
    let imageUrl: String
    let category: String
    let cuisine: String
    let sourceUrl: String
    let youtubeUrl: String
    let instructions: String
    let ingredients: [String]
    let origin: String
}
