import RecipeComposeShared

/// Maps shared feature values into Swift UI models and saved-recipe commands.
///
/// - Author: Stefan Bayne
/// - Since: 2026-12-05
extension MealUiModel {
    init(_ meal: MealDetails) {
        self.init(id: meal.id, name: meal.name, imageUrl: meal.imageUrl,
                  category: meal.category, cuisine: meal.cuisine,
                  sourceUrl: meal.sourceUrl, youtubeUrl: meal.youtubeUrl,
                  instructions: meal.instructions, ingredients: meal.ingredients, origin: meal.origin)
    }

    func sharedMeal() -> MealDetails {
        MealDetails(id: id, name: name, imageUrl: imageUrl, category: category, cuisine: cuisine,
                    sourceUrl: sourceUrl, youtubeUrl: youtubeUrl,
                    instructions: instructions, ingredients: ingredients, origin: origin)
    }
}

extension MealSummaryUiModel {
    init(_ meal: MealSummary) {
        self.init(id: meal.id, name: meal.name, imageUrl: meal.imageUrl)
    }
}

extension TrailStopUiModel {
    init(_ stop: OriginShortcut) {
        self.init(country: stop.country, flag: stop.flag)
    }
}

extension NearbyUiState {
    init(_ state: YelpUiState) {
        let area: NearbySearchAreaUiModel
        switch state.searchArea {
        case is YelpSearchAreaCurrentLocation: area = .currentLocation
        case let named as YelpSearchAreaNamedLocation: area = .namedLocation(named.value)
        case is YelpSearchAreaRestoringPreference: area = .restoringPreference
        case is YelpSearchAreaResolvingCurrentLocation: area = .resolvingCurrentLocation
        case is YelpSearchAreaPermissionRequired: area = .permissionRequired
        case is YelpSearchAreaLocationUnavailable: area = .locationUnavailable
        default: area = .locationChoiceRequired
        }
        self.init(searchArea: area, list: state.list.map(RestaurantUiModel.init),
                  loading: state.loading, error: state.error)
    }
}

extension RestaurantUiModel {
    init(_ shop: YelpShop) {
        self.init(
            id: shop.id, name: shop.name, imageUrl: shop.imageUrl ?? "",
            address: [shop.location.address1, shop.location.city, shop.location.state]
                .filter { !$0.isEmpty }.joined(separator: ", "),
            style: shop.displayRestaurantStyle(), rating: shop.displayRating(),
            phone: shop.displayPhoneNumber(),
            latitude: shop.coordinates.latitude, longitude: shop.coordinates.longitude
        )
    }
}
