# Crumbtrail

Crumbtrail is a food discovery app for deciding what to eat. Browse for a dish, save the recipe for later, or look for a nearby restaurant when you feel like going out. In V2, **Browse crumbs from…** lets you discover recipes by country.

The project began as Recipe Compose, a way to learn Jetpack Compose. Today, Android uses Jetpack Compose and iOS uses SwiftUI. Shared Kotlin code handles onboarding, TheMealDB and Yelp requests, search, and saved dishes. Platform code handles permissions, location, maps, and directions.

## App demos

Open a walkthrough to see dish discovery and expandable recipe details.

- [Watch the Android walkthrough](docs/demo/recipe-compose-android.mp4)
- [Watch the iOS walkthrough](docs/demo/recipe-compose-ios.mp4)
- [See the Android info-button animation](docs/demo/recipe-compose-android-info.mp4)
- [See one-tap saving and its animated feedback](docs/demo/crumbtrail-android-saving.mp4)
- [See the first-run carousel on iOS](docs/screenshots/ios-onboarding.png)
- See the Crumbs country picker on [Android](docs/demo/crumbtrail-android-cuisine-demo.mp4) and [iOS](docs/demo/crumbtrail-ios-cuisine-demo.mov).

## Features

- An animated first-run carousel introduces recipe discovery, saved dishes, and restaurant search.
- Use the navigation bar to switch between recipes, search, nearby restaurants, and saved dishes.
- Browse recipes by cuisine or search for dishes by name. Explore offers quick country shortcuts and a searchable country list under **All crumbs**.
- Expand ingredients and cooking instructions, open the original recipe or video, and save recipes locally with one tap.
- Remove one recipe from its details or by swiping a row. Clearing the collection from Saved help requires confirmation.
- Find Yelp restaurants using the device's current location or a city or ZIP code. The app remembers a successful device-location choice for later visits.
- Search the loaded area by restaurant name or cuisine.
- View a selected restaurant on an interactive Google Map on Android or native MapKit map on iOS.
- Move the destination marker and open driving directions to that location.
- Animated dots indicate loading and save or remove activity. The app also shows error and connectivity states.

## Implementation

- Jetpack Compose with Material 3 on Android and native SwiftUI screens on iOS.
- Shared stores and Android ViewModels expose UI state through `StateFlow`.
- Android collects flows with its lifecycle APIs. The iOS app model receives shared store updates on the main thread.
- UI events handle retries, searches, refreshes, dialogs, favorites, and navigation.
- Remote search uses debounce and cancels outdated requests.
- Shared Ktor clients with `kotlinx.serialization` and Ktor `MockEngine` contract tests.
- Navigation Compose routes on Android and SwiftUI navigation stacks and tabs on iOS.
- Shared Compose components for dialogs, media cards, links, lists, and navigation controls.
- Each platform reuses its recipe details layout for featured, searched, and saved dishes.
- A debug-only preview catalog with sample data and light and dark previews.
- Feeds, galleries, and saved-dish lists use layouts suited to their content.
- Material 3 themes on Android and adaptive SwiftUI colors and typography on iOS.
- Each platform has a branded splash and onboarding transition.
- Room KMP stores favorites locally, with database construction in each platform's source set.
- Preferences DataStore stores onboarding completion and the user's choice to use device location.
- Driving directions use the selected map marker.
- Foreground-only location access with support for approximate and precise permission.
- Location permission is requested after the user chooses device location. The app tries a recent coordinate, then requests a new location with a timeout. Manual search remains available if location lookup fails.
- Build-time credential injection, redacted authorization headers, and debug-only HTTP body logging.
- Companion documentation for the UI redesign, Gradle Kotlin DSL migration, KMP assessment, and Compose Multiplatform migration path.

## Restaurant navigation

The restaurant search follows these steps:

```text
User chooses current location or enters an area
        ↓
Foreground permission when needed (approximate or precise)
        ↓
Nearby Yelp restaurant discovery
        ↓
Restaurant selection
        ↓
Interactive map and destination marker
        ↓
Optional marker adjustment
        ↓
Platform driving directions
```

Location access is requested after the user chooses **Use my location**. After a successful request, Preferences DataStore saves that choice for later Nearby visits. The app checks the operating system's permission grant each time. If access is revoked, it returns to the permission or manual-search option.

The app uses a recent coordinate when available. Otherwise, it requests a new location with a timeout. Users can enter a city or ZIP code if access is declined or a location is unavailable. The app stores neither exact coordinates nor location history and does not request background location.

The directions action uses either the restaurant marker or the user-adjusted marker as its destination. Android hands the destination to Google Maps-compatible navigation; iOS opens Apple Maps for driving directions. The navigation app manages the route origin after the handoff.

## Architecture

The Android and iOS apps use a Kotlin Multiplatform `:shared` library. The library contains the shared stores, repositories, networking, and persistence. It also provides Compose screens and resources used by Android. The iOS host renders SwiftUI screens and connects to the shared stores through `IosRecipeServices`. SwiftUI owns navigation and safe-area layout. The Kotlin bridge delivers store updates on the main thread.

```mermaid
flowchart TD
    AndroidHost["Android host<br/>:app"]
    IOSHost["SwiftUI screens and navigation<br/>iosApp"]
    IOSServices["iOS store bridge<br/>IosRecipeServices"]

    subgraph Shared["Kotlin Multiplatform library"]
        UI["Compose screens and resources used by Android"]
        Stores["StateFlow stores and UI state"]
        Contracts["Domain, repository, and platform contracts"]
        Data["Ktor repositories, Room KMP, and DataStore"]

        UI --> Stores
        Stores --> Contracts
        Contracts --> Data
    end

    AndroidHost --> UI
    IOSHost --> IOSServices --> Stores

    subgraph Remote["Remote services"]
        MealDb["TheMealDB API"]
        Yelp["Yelp Fusion API"]
    end

    Data --> MealDb
    Data --> Yelp

    subgraph AndroidAdapters["androidMain adapters"]
        AndroidBridge["Android platform implementations"]
        AndroidLocation["Fused Location Provider"]
        GoogleMaps["Google Maps Compose"]
        AndroidDirections["Google Maps directions"]
        AndroidStorage["Android Room database path"]

        AndroidBridge --> AndroidLocation
        AndroidBridge --> GoogleMaps
        AndroidBridge --> AndroidDirections
        AndroidBridge --> AndroidStorage
    end

    subgraph IOSAdapters["iosMain adapters"]
        IOSBridge["iOS platform implementations"]
        IOSLocation["Core Location"]
        MapKit["Native MapKit"]
        IOSDirections["Apple Maps directions"]
        IOSStorage["iOS Room database path"]

        IOSBridge --> IOSLocation
        IOSHost --> MapKit
        MapKit --> IOSDirections
        IOSBridge --> IOSStorage
    end

    Contracts -.->|expect/actual and interfaces| AndroidBridge
    Contracts -.->|expect/actual and interfaces| IOSBridge
```

```text
RecipeCompose/
├── app/                         Installable Android host and Android configuration
├── shared/
│   └── src/
│       ├── commonMain/          Compose components, shared state, domain, and data
│       ├── androidMain/         Android location, maps, storage, and back handling
│       ├── iosMain/             Swift bridge, Core Location, and storage
│       └── commonTest/          Shared repository, state, persistence, and contract tests
├── iosApp/                      SwiftUI screens, navigation, and MapKit
├── docs/                        Migration decisions, implementation notes, and screenshots
└── gradle/                      Version catalog and shared build configuration
```

SwiftUI screens live in `iosApp/iosApp`. Kotlin stores live under `presentation`, domain models and contracts under `domain`, and Ktor and Room implementations under `data`. Koin supplies the stores and persistence bindings used by the iOS bridge.

## Technology

| Area | Implementation |
| --- | --- |
| User interface | Jetpack Compose and Material 3 on Android, SwiftUI on iOS |
| State and lifecycle | Shared stores, ViewModel adapters, StateFlow, lifecycle-aware collection |
| Navigation | Navigation Compose on Android, SwiftUI on iOS |
| Networking | Ktor Client, OkHttp/Darwin engines, kotlinx.serialization |
| Local persistence | Room KMP, Preferences DataStore |
| Recipe data | TheMealDB API |
| Restaurant discovery | Yelp Fusion API |
| Location and mapping | Fused Location Provider/Google Maps on Android; Core Location/MapKit on iOS |
| Dependency injection | Koin |
| Build tooling | Kotlin Multiplatform, Kotlin DSL, version catalogs, KSP, Secrets Gradle Plugin, Xcode |

## Project setup

### Prerequisites

- Android Studio and a compatible Android SDK.
- Xcode with the iOS simulator runtime for iOS development.
- An Apple development team configured in Xcode when running on a physical iPhone.
- A Google Maps Platform API key with Maps SDK for Android enabled.
- A Yelp Fusion API key.

### Installation

1. Clone the repository:

   ```bash
   git clone git@github.com:GetRighhttt/RecipeCompose.git
   cd RecipeCompose
   ```

2. Add the following values to the root `local.properties` file:

   ```properties
   MAPS_API_KEY=your_google_maps_key
   YELP_API_KEY=your_yelp_fusion_key
   YELP_BASE_URL=https://api.yelp.com/v3/
   BASE_URL=https://www.themealdb.com/api/json/v1/1/
   ```

   `local.properties` is excluded from version control. The checked-in `local.defaults.properties` supplies defaults for project sync and CI builds without credentials.

3. Build the debug application:

   ```bash
   ./gradlew :app:assembleDebug
   ```

4. Run the `app` configuration on an Android device or emulator with Google APIs. For iOS, open `iosApp/iosApp.xcodeproj` in Xcode or use the checked-in `iosApp` Xcode Application configuration in Android Studio. Select a development team under **Signing & Capabilities** before installing on a physical iPhone.

On the first Nearby visit, choose **Use my location** and grant foreground access, or enter a city or ZIP code. After a successful device-location request, the app remembers that choice. **Choose another location** resets it.

## Credential handling

Android receives credentials through generated `BuildConfig` fields and manifest placeholders. The iOS framework receives Yelp configuration from ignored build output, with an optional Xcode build-setting override.

Build-time configuration keeps credentials out of Git. Credentials can still be extracted from a compiled app. For deployment:

- Restrict the Maps key to the application ID and signing-certificate fingerprint.
- Use separate development and production credentials.
- Keep real credentials out of `local.defaults.properties`.
- Route Yelp requests through a backend service if the credential must remain confidential.

## Verification

Run the Android build, Android checks, and shared test suite with:

```bash
./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :shared:allTests
```

Compile the shared UI for the Apple simulator target with:

```bash
./gradlew :shared:compileKotlinIosSimulatorArm64
```

Additional engineering notes are tracked in [`docs/`](docs), including the [cleanup audit](docs/CODE_CLEANUP_AUDIT.md), [retained location preference implementation](docs/LOCATION_PREFERENCE_PLAN.md), [theme and UI redesign](docs/THEME_AND_UI_REDESIGN.md), [Gradle Kotlin DSL migration notes](docs/GRADLE_KOTLIN_DSL_MIGRATION.md), [KMP migration assessment](docs/KMP_MIGRATION_ASSESSMENT.md), and [Compose Multiplatform migration plan](docs/COMPOSE_MULTIPLATFORM_MIGRATION_PLAN.md).

For visual iteration, open `app/src/debug/java/com/example/recipe_app_compose/preview/ScreenPreviews.kt` with the Debug build variant selected. Android Studio can render the main screens in light and dark mode without launching the app. Shared fixtures live beside it in `PreviewData.kt` and are excluded from release builds.

## Screenshots

Android uses Jetpack Compose. iOS uses SwiftUI. Both apps share the Kotlin data and feature state.

<table>
  <tr>
    <th scope="col">Android</th>
    <th scope="col">iOS</th>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/explore.png" width="260" alt="Explore with Italy, Mexico, and Japan cuisine shortcuts on Android" /></td>
    <td align="center"><img src="docs/screenshots/ios-explore.png" width="260" alt="Explore with Italy, Mexico, and Japan cuisine shortcuts on iOS" /></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/android-crumbs.png" width="260" alt="Crumbs picker with the Search by country field on Android" /></td>
    <td align="center"><img src="docs/screenshots/ios-crumbs.png" width="260" alt="Crumbs picker with the Search by country field on iOS" /></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/recipe-details.png" width="260" alt="Flan recipe details on Android" /></td>
    <td align="center"><img src="docs/screenshots/ios-featured-dish.png" width="260" alt="Featured Dish on iOS with a refresh icon in the top bar and a heart beside the dish name" /></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/android-saved-help.png" width="260" alt="Saved help and the bulk remove action on Android" /></td>
    <td align="center"><img src="docs/screenshots/ios-saved-help.png" width="260" alt="Saved help and the bulk remove action on iOS" /></td>
  </tr>
</table>

## Contributing

1. Fork the repository and create a focused branch.
2. Implement and test the change.
3. Run the verification commands above.
4. Open a pull request. GitHub automatically loads the repository's [pull request template](.github/pull_request_template.md); complete its summary, platform-impact, verification, and screenshot sections.

## Contact

Questions and feedback: stefanbusiness95@gmail.com
