/// The iOS location-choice states, independent of the shared bridge.
///
/// - Author: Stefan Bayne
/// - Since: 2026-12-05
enum NearbySearchAreaUiModel: Equatable {
    case currentLocation
    case namedLocation(String)
    case restoringPreference
    case resolvingCurrentLocation
    case permissionRequired
    case locationUnavailable
    case locationChoiceRequired
}
