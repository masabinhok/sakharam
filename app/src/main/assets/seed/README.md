# Bucket-list seed

`places.json` is imported into the Rides → Bucket list the first time the app
runs (and again whenever `version` goes up). Places that already exist by name
are skipped, so edits you make in the app are never overwritten.

```json
{
  "version": 1,
  "places": [
    { "name": "Nagarkot", "lat": 27.7172, "lng": 85.5204, "difficulty": "MEDIUM",
      "distanceKm": 32, "notes": "Sunrise view", "guide": "Via Bhaktapur" }
  ]
}
```

`difficulty` is one of `EASY`, `MEDIUM`, `HARD`, `OFFROAD`. Everything except
`name` is optional.
