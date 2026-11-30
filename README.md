<p align="center">
  <img src="docs/logo.svg" width="80" alt="Gati" />
</p>

<h1 align="center">Gati</h1>

<p align="center">
  Offline-first Android app for scooter riders in Kathmandu.
</p>

<p align="center">
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-MIT-0F8B8D.svg" alt="MIT License" /></a>
  <img src="https://img.shields.io/badge/Android-8.0%2B-0F8B8D.svg" alt="Android 8.0+" />
  <img src="https://img.shields.io/badge/Kotlin-Jetpack%20Compose-0F8B8D.svg" alt="Kotlin, Jetpack Compose" />
</p>

<p align="center">
  <img src="docs/screenshots/home.webp" width="200" alt="Home" />
  <img src="docs/screenshots/map.webp" width="200" alt="Offline map" />
  <img src="docs/screenshots/plan-route.webp" width="200" alt="Route from a Google Maps link" />
  <img src="docs/screenshots/riding.webp" width="200" alt="Turn-by-turn riding mode" />
</p>

Gati brings route planning, turn-by-turn navigation, ride recording and
vehicle upkeep together in one app. Maps, routing data and all records live on
the device, so every core feature works without a connection. The network is
only used for optional services: downloading the map pack, weather,
place search, expanding short links and backups.

The app is available in English and Nepali, shows dates in both Bikram Sambat
and the Gregorian calendar, and has light and dark themes.

## Features

**Navigation**
- Offline vector map of the Kathmandu valley and its surroundings.
- On-device routing and map matching using Valhalla's `motor_scooter` profile.
- Turn-by-turn riding mode with English voice prompts, screen-off operation and offline re-routing.
- Route planning by place search, by tapping points on the map, or by sharing a Google Maps link to the app. Only the waypoints are read; the route is calculated locally.

**Rides**
- GPS ride recording, matched to the road network to produce turn-by-turn steps.
- Routes are grouped into trips by start and end point and can be compared by distance, time and number of turns.
- A pinned daily trip that starts in one tap and learns your typical travel time.
- A bucket list of places with packing checklists, photos and notes.
- Map error reports that can be shared as OpenStreetMap notes.

**Vehicle**
- Profile, photo gallery and document records with expiry reminders.
- Fuel log with mileage calculated between full-tank fills, and an alert when it drops.
- Running costs by category and cost per kilometre.
- Part wear tracking by distance and time, service history and reminders.

**More**
- Parking location saver.
- Home-screen widgets for the daily trip, the next reminder and this month's fuel spend.
- A yearly summary with badges.
- Weather before you ride, when online.
- Encrypted backup and restore, to a file or Google Drive.

## Installation

Download the latest APK from [Releases](../../releases) and install it on your device.

After installing:

1. Open **Me > Offline map** and download the map pack (about 75 MB), or import the files manually.
2. On Samsung devices, open **Me > Background running** and set battery usage to *Unrestricted*, so ride recording and reminders are not paused in the background.

## Building

Requirements:

- Android SDK with platform 37.1
- JDK 21 (downloaded automatically by the Gradle toolchain if it is not installed)

If the SDK is not detected automatically, create `local.properties`:

```properties
sdk.dir=/path/to/Android/Sdk
```

Build and test:

```bash
./gradlew testDebugUnitTest :core:common:test
./gradlew :app:assembleDebug
./gradlew :app:assembleRelease
```

APKs are written to `app/build/outputs/apk/`. Release builds are signed with
the debug key unless a `keystore.properties` file is present.

## Project structure

```text
app/                 Screens, navigation and widgets
core/model           Data models
core/common          Platform-independent logic and unit tests
core/database        Room database, DAOs and schema history
core/data            Repositories, background work, notifications and backup
core/designsystem    Theme, typography and shared UI components
map/                 Map rendering, routing, location, recording and navigation
tools/mapdata        Map pack build script
```

The app follows MVVM with unidirectional data flow. Room is the single source
of truth; network results are stored locally before the UI reads them.

Main dependencies: Jetpack Compose, Material 3, Room, Hilt, WorkManager,
Glance, MapLibre Native, valhalla-mobile, Coil and Tink.

## Map data

The map pack has two parts: a PMTiles vector basemap (OpenMapTiles schema,
built with Planetiler) and a Valhalla routing graph. Both are produced by
`tools/mapdata/build.sh`, which requires curl, Java 21 and Podman or Docker.

The routing graph must be built with the same Valhalla version that
valhalla-mobile bundles (currently 3.9.2).

The app downloads the pack from the `mappack` release, checks every file
against the checksums in the manifest, and only then replaces the installed
pack. The `mappack` workflow rebuilds it monthly from fresh OpenStreetMap data.

## Privacy

Gati has no accounts, analytics or advertising, and keeps its data in the
app's private storage. Weather is requested for a fixed point in the valley
rather than your location. Place search sends only the text you type to
[Photon](https://photon.komoot.io), an OpenStreetMap search service; your own
saved places are searched on the device. Backups are encrypted on the device with a
passphrase you choose (PBKDF2, AES-256-GCM) before they are saved or
uploaded. Google Drive backups use the hidden app data folder only; see
[BACKUP.md](BACKUP.md) for setup.

## Contributing

Issues and pull requests are welcome. Before submitting, run the unit tests,
add any new strings to both `values/strings.xml` and `values-ne/strings.xml`,
and include a Room migration for any schema change.

Map errors are best fixed directly on [OpenStreetMap](https://www.openstreetmap.org);
the next map pack build picks them up.

## Acknowledgements

Map data © [OpenStreetMap contributors](https://www.openstreetmap.org/copyright), available under the ODbL.
Built with [MapLibre Native](https://github.com/maplibre/maplibre-native),
[Valhalla](https://github.com/valhalla/valhalla),
[valhalla-mobile](https://github.com/Rallista/valhalla-mobile) and
[Planetiler](https://github.com/onthegomap/planetiler).
Fonts: [Poppins](https://github.com/itfoundry/Poppins) and Noto Sans map glyphs from
[protomaps/basemaps-assets](https://github.com/protomaps/basemaps-assets), both under the OFL.
Calendar data from [nepali-datetime](https://github.com/amitgaru2/nepali-datetime) (MIT).
Weather from [Open-Meteo](https://open-meteo.com).

## License

[MIT](LICENSE)
