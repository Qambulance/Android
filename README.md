# Qambulance for Android

Qambulance helps people find nearby hospitals on an interactive map or in a list. You can search from your current location, enter a location manually, or look up a place and find hospitals around it. The app also provides hospital details, calling and directions actions, map appearance controls, and multiple app themes.

## Features

- Browse nearby hospital markers on a pan-and-zoom map, or open the hospital list.
- Search for a place to use as the hospital-search origin; device location is optional.
- View hospital details and launch available phone and directions actions.
- Choose road, light, dark, or satellite map styles and configure map controls.
- Choose among ten theme options, including following the system appearance.
- View animated, Markdown-based credits and data attributions.

Hospital search uses the Qambulance backend. Place search uses Photon and OpenStreetMap. Road map styles use OpenFreeMap and CARTO; satellite imagery is provided by Esri. These services require an internet connection. See [`app/src/main/assets/credits.md`](app/src/main/assets/credits.md) for attribution details.

## Tech stack

- Kotlin and Jetpack Compose with Material 3
- MapLibre Android for the interactive map
- OkHttp and Kotlin Coroutines for network requests
- Gradle Kotlin DSL and the version catalog in `gradle/libs.versions.toml`

The Android application ID is `com.qambulance.androidapp`. The app supports Android 9 (API 28) and later; it compiles against Android API 37.

## Build and test

Open the project in Android Studio and allow Gradle sync to finish, or use the Gradle wrapper from the repository root:

```shell
./gradlew assembleDebug
./gradlew testDebugUnitTest
./gradlew lintDebug
./gradlew ktlintCheck
```

On Windows, run the same tasks with `gradlew.bat`. Install the Android SDK platform and build tools required by the project before building.

## Project layout

- `app/src/main/java/com/qambulance/androidapp/ui` — Compose screens, UI state, and reusable components.
- `app/src/main/java/com/qambulance/androidapp/ui/theme` — theme definitions and color palettes.
- `app/src/main/java/com/qambulance/androidapp/data` — hospital models and backend repository.
- `app/src/main/java/com/qambulance/androidapp/location` — device location and location preferences.
- `app/src/main/java/com/qambulance/androidapp/maps` — map preferences and place search.
- `app/src/main/assets/credits.md` — credits content and third-party attributions.
- `app/src/test` — unit tests for repositories, UI state, themes, and Markdown rendering.
