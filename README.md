# Crumbtrail

A food discovery app for Android and iOS. Find a dish to cook, save its recipe, or look for a nearby restaurant when you feel like going out.

I started this project as Recipe Compose to learn Jetpack Compose. It grew into Crumbtrail, with recipe discovery and Yelp restaurant search in one app. Android uses Compose and iOS uses SwiftUI, with shared Kotlin code for feature state, networking, and persistence.

## Screenshots and demos

| Android | iOS |
| :---: | :---: |
| <img src="docs/screenshots/explore.png" width="260" alt="Android Explore screen with a featured dish and country shortcuts"> | <img src="docs/screenshots/ios-explore.png" width="260" alt="iOS Explore screen with a featured dish and country shortcuts"> |
| <img src="docs/screenshots/android-crumbs.png" width="260" alt="Android country picker with recipe search"> | <img src="docs/screenshots/ios-crumbs.png" width="260" alt="iOS country picker with recipe search"> |

- Watch the [Android walkthrough](docs/demo/recipe-compose-android.mp4) or [iOS walkthrough](docs/demo/recipe-compose-ios.mp4).
- See [one-tap saving](docs/demo/crumbtrail-android-saving.mp4) and the country picker on [Android](docs/demo/crumbtrail-android-cuisine-demo.mp4) and [iOS](docs/demo/crumbtrail-ios-cuisine-demo.mov).
- Browse the [screenshot gallery](docs/screenshots) for recipe details, saved dishes, and restaurant maps.

## Features

- Browse recipes by country or search for a dish by name.
- Read ingredients and cooking instructions, and open the original recipe or video.
- Save recipes locally, remove individual dishes, or clear the collection after confirmation.
- Find Yelp restaurants using device location or a city or ZIP code, then filter the loaded results by name or cuisine.
- View restaurants on Google Maps on Android or MapKit on iOS. Adjust the destination marker and open driving directions.
- First-run onboarding, loading feedback, error states, and retry actions support the discovery flow.

## Architecture and technology

The Kotlin Multiplatform `:shared` library contains StateFlow stores, domain and repository contracts, Ktor networking, Room KMP, and Preferences DataStore. Android renders shared Compose screens through the `:app` host. The iOS app renders native SwiftUI screens and receives store updates through `IosRecipeServices` on the main thread.

| Area | Implementation |
| --- | --- |
| UI and navigation | Compose, Material 3, and Navigation Compose on Android; SwiftUI on iOS |
| Shared state | Kotlin coroutines, StateFlow stores, Android ViewModel adapters |
| Networking | Ktor with OkHttp/Darwin engines and kotlinx.serialization |
| Persistence | Room KMP for saved dishes; Preferences DataStore for onboarding and location choice |
| Services | TheMealDB recipes and Yelp Fusion restaurant search |
| Maps and location | Google Maps Compose and Fused Location Provider on Android; MapKit and Core Location on iOS |
| Dependency injection | Koin |

Remote search delays requests while typing and cancels outdated work. Platform code owns permissions, location, maps, and directions. Location access is requested when the user chooses **Use my location**; manual search remains available. The app remembers a successful device-location choice, checks permission on later visits, and does not store coordinates or location history.

```text
app/                  Android host, navigation, and ViewModel adapters
shared/src/
  commonMain/         Compose UI, stores, domain contracts, networking, and persistence
  androidMain/        Android maps, location, storage, and back handling
  iosMain/            Swift bridge, Core Location, and storage
  commonTest/         Shared store, repository, persistence, and contract tests
iosApp/               SwiftUI screens, navigation, and MapKit
docs/                 Design decisions, migration notes, screenshots, and demos
```

## Run locally

Use Android Studio with Android SDK 37, or macOS and Xcode for iOS. Android supports API 28 and later; iOS targets iOS 16.0 and later on ARM64 devices and Apple Silicon simulators. The Gradle daemon configuration requests JetBrains JDK 25; use the included wrapper.

```sh
git clone https://github.com/GetRighhttt/RecipeCompose.git
cd RecipeCompose
git switch develop
```

The source and screenshots described here are from `develop`. The repository keeps its original RecipeCompose name locally.

Add these values to the root `local.properties` file, alongside Android Studio's `sdk.dir` entry:

```properties
MAPS_API_KEY=your_google_maps_key
YELP_API_KEY=your_yelp_fusion_key
YELP_BASE_URL=https://api.yelp.com/v3/
BASE_URL=https://www.themealdb.com/api/json/v1/1/
```

Enable Maps SDK for Android for the Maps key. `local.properties` is ignored by Git; `local.defaults.properties` supplies checked-in defaults for sync and builds without credentials. Restaurant search needs a Yelp key, and Android maps need a Maps key.

- Android: run the `app` configuration on a device or Google APIs emulator, or build with `./gradlew :app:assembleDebug`.
- iOS: open `iosApp/iosApp.xcodeproj`, select the `iosApp` scheme, and run on an Apple Silicon simulator. Xcode's build phase compiles the Kotlin framework. Set your development team before running on a physical device.

Android receives credentials through generated BuildConfig fields and manifest placeholders. The iOS framework receives Yelp configuration from ignored build output, with an optional Xcode build-setting override. Build-time injection keeps keys out of Git, but compiled apps can expose them. Restrict Android Maps keys to the app and signing certificate; use a backend if the Yelp credential must remain confidential.

## Verification and engineering notes

```sh
./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :shared:allTests
./gradlew :shared:compileKotlinIosSimulatorArm64
```

The shared suite includes Ktor MockEngine contract tests. The simulator compile command checks the Kotlin target; it does not build or run the SwiftUI host.

See the [cleanup audit](docs/CODE_CLEANUP_AUDIT.md), [location preference notes](docs/LOCATION_PREFERENCE_PLAN.md), [UI redesign](docs/THEME_AND_UI_REDESIGN.md), [Gradle migration](docs/GRADLE_KOTLIN_DSL_MIGRATION.md), [KMP assessment](docs/KMP_MIGRATION_ASSESSMENT.md), and [Compose migration plan](docs/COMPOSE_MULTIPLATFORM_MIGRATION_PLAN.md). Some describe earlier stages of the project.

For Android previews, open `app/src/debug/java/com/example/recipe_app_compose/preview/ScreenPreviews.kt` with the Debug variant selected. Contributions can use the [pull request template](.github/pull_request_template.md).

Questions and feedback: stefanbusiness95@gmail.com
