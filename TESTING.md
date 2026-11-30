# Testing checklist

Automated: `./gradlew testDebugUnitTest :core:common:test` (date conversion,
mileage, costs, health, coordinates, Google link parsing, route maths, the
navigation engine, badges/recap and backup encryption).

Manual checks on the phone (release build), per phase:

## Phase 1: Foundation
- [ ] Fresh install opens in under a second; setup shows the default scooter photo.
- [ ] Switch language to नेपाली (Me → Language); dates show Nepali digits.
- [ ] Profile: edit plate, purchase date (picker shows BS), cover photo; it survives killing the app.
- [ ] Papers: add an insurance photo and an expiry 10 days away → amber "Expires in 10 days".
- [ ] Battery guide reaches "Unrestricted: all set".

## Phase 2: Tracker
- [ ] Home → Log fuel: amount, odometer, Save (price is remembered).
- [ ] Two full-tank fills → Mileage shows km/l; a much worse third fill shows the 15 % alert.
- [ ] Costs: add a parking expense; monthly chart and cost/km update.
- [ ] Health: enter odometer, mark engine oil changed → ring fills.
- [ ] Reminders: change a due date to today → a notification arrives next morning (~8:30).
- [ ] Long-press the app icon → "Log fuel" shortcut works.

## Phase 3: Bucket list
- [ ] Add a place by pasting a Google Maps place link → pin and distance estimate.
- [ ] Tick packing items; untick all.
- [ ] Mark visited with photos and stars → appears in Memories.

## Phase 4: Map and routes (install the map pack first)
- [ ] Rides → map button shows your places on the offline map in airplane mode.
- [ ] Record a short ride, Stop and save → "Matched to roads", steps listed with street names.
- [ ] Record the same trip again → offered "Add to <trip>"; Trip shows the comparison table.
- [ ] Long-press a route map → report a mistake; Me → Map reports → Share opens an OSM note link.

## Phase 5: Riding mode
- [ ] Route → Ride this route: big arrow, distance, voice at ~300 m and ~50 m, screen off still talks.
- [ ] Take a wrong turn → "Rerouting", a sage line leads back to the route.
- [ ] Share a Google Maps directions link to Gati → route rebuilt offline.
- [ ] Pin a trip (pin icon) → Home shows Daily trip with "Usually N min"; add the Daily route widget.

## Phase 6: Polish
- [ ] Park here (Home) → map with P; walk away → distance grows.
- [ ] Me → Year in review: totals and badges.
- [ ] Me → Backup → Export, uninstall, reinstall, "Restoring from a backup?" → everything returns.
- [ ] Ride a saved route over 15 km → papers checklist first.
