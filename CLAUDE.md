# Notes for AI assistants working on Gati

- Owner is a beginner: explain decisions simply; keep code well commented.
- Build: `./gradlew :app:assembleDebug` (JDK 21 toolchain is auto-provisioned; system Java is a JRE).
  AGP 9.5 needs Gradle ≥ 9.6 (wrapper 9.9.3) and compileSdk 37.1 (`compileSdk { version = release(37) { minorApiLevel = 1 } }`).
- Tests: `./gradlew testDebugUnitTest :core:common:test`. Put new pure logic in `core:common` with a test.
- Database: bump `GatiDatabase.version` and add an `AutoMigration`; never destructive migrations. Schemas in `core/database/schemas`.
- Strings: every user-facing string in `app/src/main/res/values/strings.xml` AND `values-ne/strings.xml`.
- Screens use `GatiScaffold` (compact top bar) + `rememberListPadding(padding)`; bottom actions go in `BottomActionBar`.
- Look: light-first, teal accent `#0F8B8D` (`GatiTeal`), Poppins font, Pathao-inspired Home (search bar + service grid).
- Map: `OfflineMap` (app) wraps `GatiMap` (map module). Routing goes through `Router` (Valhalla with a fallback); steps are stored when a route is saved, riding mode only reads stored steps.
- Valhalla tiles must be built with the exact Valhalla version bundled by valhalla-mobile (0.6.6 → 3.9.2).
- Scooter: 125 cc, drum brakes front and rear (combined braking), kick + self start. Never name the make or model anywhere in the repo.
- Commit messages: plain, no Co-Authored-By or other trailers.
- Testing on the emulator: AVD `gati_test_api36`; install the map pack with
  `adb push` to /data/local/tmp then `run-as com.masabinhok.gati.debug cp … files/mappack/`.
- Don't commit/push unless the owner asks. `scooty-photos/` images are third-party photos: git-ignored.
