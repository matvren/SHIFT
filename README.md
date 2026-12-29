# SHIFT

**Move your location.**

SHIFT is a native Android app that sets your phone's location to another place. Pick a place on the map or from the list, then start. Apps that read location through Android get the new coordinates. You can also move along a real walking, jogging, running or driving route.

Built with Kotlin, Jetpack Compose, Material 3 and MapLibre. Android 8.0+.

## Features

- Real mock location through Android `LocationManager` test providers
- Interactive map with a draggable target pin and search
- Quick locations: 15 Popular, 5 Luxury, 5 Beaches, plus search results
- Movement modes: Walking, Jogging, Running, Driving and Custom
- Real routes from public OSRM and Valhalla servers for walking and driving
- Favourites, recents, custom places with your own coordinates
- Foreground service with a status notification (Pause / Resume / Stop)
- Settings: theme, language (English, Spanish), update interval, accuracy, units
- Diagnostics screen that reads live state from Android
- Onboarding guide and setup check
- No API keys needed

## Install the APK

1. Open the [Releases](../../releases) page.
2. Download `app-release.apk` from the latest release.
3. Open the file on your phone and allow install from this source.
4. Start SHIFT and follow the onboarding steps.

## Set up mock location

SHIFT must be your selected mock location app. Android allows one app only.

1. Open Android Settings > About phone and tap **Build number** 7 times. This turns on Developer options.
2. Open Settings > System > Developer options > **Select mock location app**.
3. Pick **SHIFT**. If SHIFT is not in the list, close and reopen the picker.
4. Turn on **Location** on the phone.
5. Open SHIFT and check the setup card. It shows "Configured" when it is ready.

You can also open Developer options from the SHIFT onboarding screen.

Notes:

- On some phones, **Developer options > Mock location** must be on.
- If you reinstall SHIFT, you may need to pick it again in the picker.
- Apps that detect mock locations can still reject SHIFT's coordinates. SHIFT cannot bypass that check.
- Phone vendors may use different menu names.

## Use SHIFT

- **Home**: quick cards, recents and current status.
- **Map**: search a place, tap the map, or drag the pin. Then press **Set** and **Start**.
- **Quick**: tap a location and press **Start** to jump there.
- **Move**: choose **From** and **To**, choose a mode, press **Calculate route**, then **Start movement**. SHIFT sends new coordinates along the route until you arrive. You can pause, resume or stop at any time.
- **Settings**: theme, language, update interval, accuracy, units, favourites, recents, diagnostics and setup.

## Data sources and attribution

No API keys are needed. All services are public and free.

- Map tiles: OpenFreeMap vector tiles, based on OpenMapTiles and OpenStreetMap data. The app bundles its own Dark and Bright styles (built by tools/build_map_style.py). Both show roads, labels and points of interest such as shops, cafes, banks and pharmacies from zoom 13-16. Map data (c) OpenStreetMap contributors.
- Display font: Doto (SIL Open Font License, see tools/OFL-Doto.txt).
- Place search: Photon by Komoot (OpenStreetMap data).
- Reverse geocoding: Nominatim (OpenStreetMap contributors, ODbL).
- Routing: OSRM (routing.openstreetmap.de foot and car), Valhalla (valhalla1.openstreetmap.de pedestrian and auto) and router.project-osrm.org (worldwide car) as fallbacks. Map data (c) OpenStreetMap contributors, ODbL.

Please respect the usage policies of these public services.

## Build from source

Requirements: JDK 17, Android SDK with platform 35, and Android Studio or the Gradle wrapper.

```bash
# Debug APK
./gradlew assembleDebug
# -> app/build/outputs/apk/debug/app-debug.apk

# Release APK
./gradlew assembleRelease
# -> app/build/outputs/apk/release/app-release.apk
```

Release signing:

- The release APK on the Releases page is signed with a private keystore that is not in this repository.
- `keystore.properties` and `*.jks` are ignored by git. Copy `keystore.properties.example` data into a local `keystore.properties` with `storeFile`, `storePassword`, `keyAlias` and `keyPassword` to sign your own release. Without that file, `assembleRelease` makes an unsigned APK.
- Because the original signing key is private, a build made by you is signed with a different key. It can install and run, but Android will not let it update over the released APK. Uninstall the released APK first.

## Project structure

```
app/src/main/java/com/shift/app/
  MainActivity.kt, ShiftApp.kt   entry point and splash
  data/                          models, places, geo helpers, HTTP API, repository
  location/                      MockController and MockLocationService
  ui/                            screens, map view, view model, strings, theme
app/src/main/res/                icons, mipmaps, themes, strings
tools/make_icons.py              generates launcher PNGs and the Play icon
```

## Limits

- This app is for testing and development. Use it only where you have permission.
- Apps that detect mock locations (for example some games and some banking apps) may reject the coordinates.
- Mock location needs the phone's Developer options. Some locked phones or company phones block it.
- Routes are real paths from a public routing server. SHIFT sends positions on the route geometry. It does not add fake turns the route does not have.
- Public routing, search and tile servers may be slow or rate limited. If routing fails, SHIFT can fall back to a straight line and shows a warning.
- Passing SHIFT's coordinates to another app is not guaranteed on every phone vendor.
