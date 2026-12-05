import MapKit
import RecipeComposeShared
import SwiftUI

/// Renders the shared Nearby state and opens restaurant locations in MapKit.
///
/// - Author: Stefan Bayne
/// - Since: 2026-12-04
struct NearbyView: View {
    @EnvironmentObject private var model: RecipeModel
    @State private var locationQuery = ""

    var body: some View {
        Group {
            if let state = model.nearby {
                switch state.searchArea {
                case is YelpSearchAreaCurrentLocation, is YelpSearchAreaNamedLocation:
                    results(state)
                case is YelpSearchAreaRestoringPreference:
                    loading("Loading nearby preferences")
                case is YelpSearchAreaResolvingCurrentLocation:
                    loading("Finding shops near you…")
                case is YelpSearchAreaPermissionRequired:
                    locationForm(
                        title: "Find shops near you",
                        message: "Allow location access to load shops near your current area. Approximate location works too.",
                        actionTitle: "App settings",
                        action: model.services.openLocationSettings
                    )
                case is YelpSearchAreaLocationUnavailable:
                    locationForm(
                        title: "Location unavailable",
                        message: "We couldn’t determine your current location. Try again or search using a city or ZIP code.",
                        actionTitle: "Try again",
                        action: model.services.useCurrentLocation
                    )
                default:
                    locationForm(
                        title: "Find shops near you",
                        message: "Use your current location or search by city or ZIP code. Location access is requested only when you choose it.",
                        actionTitle: "Use my location",
                        action: model.services.useCurrentLocation
                    )
                }
            } else {
                loading("Loading nearby preferences")
            }
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .background(Color.recipeBackground)
        .onAppear(perform: model.observeNearby)
    }

    private func loading(_ title: LocalizedStringKey) -> some View {
        CrumbLoadingIndicator(label: title, showsLabel: true).frame(maxWidth: .infinity, maxHeight: .infinity)
    }

    private func locationForm(
        title: LocalizedStringKey, message: LocalizedStringKey,
        actionTitle: LocalizedStringKey, action: @escaping () -> Void
    ) -> some View {
        GeometryReader { geometry in
            ScrollView {
                VStack(spacing: 14) {
                    Image(systemName: "location")
                        .font(.largeTitle)
                        .foregroundStyle(Color.recipeAccent)
                        .accessibilityHidden(true)

                    VStack(alignment: .leading, spacing: 14) {
                        Text(title).font(.title3.bold())
                        Text(message).foregroundStyle(.secondary)
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .multilineTextAlignment(.leading)

                    Button(actionTitle, action: action)
                        .buttonStyle(.borderedProminent)

                    Text("Or enter a location manually")
                        .font(.subheadline.weight(.semibold))
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .multilineTextAlignment(.leading)

                    TextField("City or ZIP code", text: $locationQuery)
                        .textFieldStyle(.roundedBorder)
                        .textContentType(.addressCity)
                        .submitLabel(.search)
                        .onSubmit(searchArea)
                    Button(action: searchArea) {
                        Text("Search this area").frame(minHeight: 44)
                    }
                    .buttonStyle(.borderless)
                    .disabled(locationQuery.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty)
                }
                .padding(20)
                .background(Color.recipeCard, in: RoundedRectangle(cornerRadius: 20))
                .frame(maxWidth: 480)
                .padding(16)
                .frame(maxWidth: .infinity, minHeight: geometry.size.height)
            }
        }
    }

    private func results(_ state: YelpUiState) -> some View {
        let area = (state.searchArea as? YelpSearchAreaNamedLocation)?.value
        return VStack(spacing: 0) {
            HStack {
                if let area {
                    Text("Near \(area)")
                } else {
                    Text("Near your location")
                }
                Spacer()
                Button("Choose another location", action: model.chooseAnotherLocation)
            }
            .font(.subheadline)
            .padding(.horizontal, 16)
            .padding(.vertical, 8)

            if state.loading {
                loading("Searching nearby")
            } else if let error = state.error {
                VStack(spacing: 12) {
                    Text("Unable to load shops").font(.title3.bold())
                    RetryView(message: error, retry: model.services.retryNearby)
                }
                .padding(20)
                .frame(maxHeight: .infinity)
            } else if state.list.isEmpty {
                EmptyMessage(icon: "storefront", title: "No results found",
                             detail: "Try another search or change the area.")
                    .padding(20)
                    .frame(maxHeight: .infinity)
            } else {
                List(state.list, id: \.id) { shop in
                    NavigationLink {
                        RestaurantMapView(shop: shop)
                    } label: {
                        RestaurantRow(shop: shop)
                    }
                    .listRowBackground(Color.recipeCard)
                }
                .scrollContentBackground(.hidden)
            }
        }
        .searchable(text: $model.restaurantQuery, placement: .navigationBarDrawer(displayMode: .always),
                    prompt: "Search nearby shops")
    }

    private func searchArea() {
        model.services.searchLocation(query: locationQuery)
    }
}

private struct RestaurantRow: View {
    let shop: YelpShop

    private var address: String {
        [shop.location.address1, shop.location.city, shop.location.state]
            .filter { !$0.isEmpty }
            .joined(separator: ", ")
    }

    var body: some View {
        HStack(spacing: 14) {
            RecipePhoto(rawURL: shop.imageUrl, maxPixels: 420)
                .frame(width: 92, height: 92)
                .clipShape(RoundedRectangle(cornerRadius: 12))
            VStack(alignment: .leading, spacing: 4) {
                Text(shop.name).font(.headline)
                let style = shop.displayRestaurantStyle()
                if !style.isEmpty { Text(style).font(.subheadline) }
                Label(shop.displayRating(), systemImage: "star.fill")
                    .font(.caption.weight(.semibold))
                    .foregroundStyle(Color.recipeAccent)
                if !address.isEmpty { Text(address).foregroundStyle(.secondary) }
                let phone = shop.displayPhoneNumber()
                if !phone.isEmpty { Text(phone).foregroundStyle(.secondary) }
            }
            .font(.subheadline)
        }
        .padding(.vertical, 5)
    }
}

private struct RestaurantMapView: View {
    let shop: YelpShop
    @State private var selectedCoordinate: CLLocationCoordinate2D?

    private var coordinate: CLLocationCoordinate2D {
        CLLocationCoordinate2D(latitude: shop.coordinates.latitude, longitude: shop.coordinates.longitude)
    }

    private var hasLocation: Bool {
        CLLocationCoordinate2DIsValid(coordinate) && (coordinate.latitude != 0 || coordinate.longitude != 0)
    }

    var body: some View {
        Group {
            if hasLocation {
                RestaurantMap(coordinate: coordinate, name: shop.name) {
                    selectedCoordinate = $0
                }
            } else {
                EmptyMessage(icon: "map", title: "Location unavailable",
                             detail: "This business does not have a valid map location.")
                    .padding(24)
                    .frame(maxHeight: .infinity)
            }
        }
        .background(Color.recipeBackground)
        .navigationTitle("Location")
        .navigationBarTitleDisplayMode(.inline)
        .toolbar(.hidden, for: .tabBar)
        .toolbar {
            if hasLocation {
                ToolbarItem(placement: .navigationBarTrailing) {
                    Button(action: openDirections) {
                        Label("Directions", systemImage: "arrow.triangle.turn.up.right.diamond")
                    }
                }
            }
        }
    }

    private func openDirections() {
        let location = selectedCoordinate ?? coordinate
        let destination: MKMapItem
        if #available(iOS 26.0, *) {
            destination = MKMapItem(
                location: CLLocation(latitude: location.latitude, longitude: location.longitude),
                address: nil
            )
        } else {
            destination = MKMapItem(placemark: MKPlacemark(coordinate: location))
        }
        destination.name = shop.name
        destination.openInMaps(launchOptions: [MKLaunchOptionsDirectionsModeKey: MKLaunchOptionsDirectionsModeDriving])
    }
}

private struct RestaurantMap: UIViewRepresentable {
    let coordinate: CLLocationCoordinate2D
    let name: String
    let onDestinationChanged: (CLLocationCoordinate2D) -> Void

    func makeCoordinator() -> Coordinator {
        Coordinator(onDestinationChanged: onDestinationChanged)
    }

    func makeUIView(context: Context) -> MKMapView {
        let map = MKMapView()
        map.delegate = context.coordinator
        let marker = context.coordinator.marker
        marker.coordinate = coordinate
        marker.title = name
        map.addAnnotation(marker)
        map.setRegion(
            MKCoordinateRegion(center: coordinate, latitudinalMeters: 1_600, longitudinalMeters: 1_600),
            animated: false
        )
        let tap = UITapGestureRecognizer(target: context.coordinator, action: #selector(Coordinator.moveMarker(_:)))
        tap.cancelsTouchesInView = false
        map.addGestureRecognizer(tap)
        return map
    }

    func updateUIView(_ map: MKMapView, context: Context) {
        context.coordinator.onDestinationChanged = onDestinationChanged
    }

    final class Coordinator: NSObject, MKMapViewDelegate {
        let marker = MKPointAnnotation()
        var onDestinationChanged: (CLLocationCoordinate2D) -> Void

        init(onDestinationChanged: @escaping (CLLocationCoordinate2D) -> Void) {
            self.onDestinationChanged = onDestinationChanged
        }

        @objc func moveMarker(_ recognizer: UITapGestureRecognizer) {
            guard let map = recognizer.view as? MKMapView else { return }
            let point = recognizer.location(in: map)
            if let markerView = map.view(for: marker),
               markerView.bounds.contains(recognizer.location(in: markerView)) { return }
            marker.coordinate = map.convert(point, toCoordinateFrom: map)
            onDestinationChanged(marker.coordinate)
        }

        func mapView(_ mapView: MKMapView, viewFor annotation: MKAnnotation) -> MKAnnotationView? {
            guard annotation === marker else { return nil }
            let view = mapView.dequeueReusableAnnotationView(withIdentifier: "restaurant") as? MKMarkerAnnotationView
                ?? MKMarkerAnnotationView(annotation: annotation, reuseIdentifier: "restaurant")
            view.annotation = annotation
            view.isDraggable = true
            view.canShowCallout = true
            return view
        }

        func mapView(
            _ mapView: MKMapView, annotationView view: MKAnnotationView,
            didChange newState: MKAnnotationView.DragState, fromOldState oldState: MKAnnotationView.DragState
        ) {
            if newState == .ending {
                onDestinationChanged(marker.coordinate)
            }
        }
    }
}
