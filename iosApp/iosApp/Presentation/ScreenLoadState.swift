/// Keeps the displayed value, loading state, and retry message together.
///
/// - Author: Stefan Bayne
/// - Since: 2026-12-05
struct ScreenLoadState<Value> {
    var value: Value
    var loading = true
    var error: String? = nil
}
