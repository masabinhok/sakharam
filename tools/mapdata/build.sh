#!/usr/bin/env bash
# ─────────────────────────────────────────────────────────────────────────────
# Builds Gati's offline map pack for the Kathmandu Valley and nearby rides:
#
#   out/kathmandu.pmtiles     vector map tiles (OpenMapTiles schema) for MapLibre
#   out/valhalla_tiles.tar    routing graph for on-device routing (Valhalla 3.9.2)
#   out/manifest.json         version, OSM date, sizes and sha256 of each file
#
# Runs on a normal Linux PC or in GitHub Actions. Needs: curl, java 21+,
# podman or docker, sha256sum. Nothing here runs on the phone.
#
# Usage:  tools/mapdata/build.sh            (work files go to tools/mapdata/work)
#         WORK=/tmp/w OUT=/tmp/o tools/mapdata/build.sh
# ─────────────────────────────────────────────────────────────────────────────
set -euo pipefail

# Area covered: the valley plus a ride radius (Nagarkot, Dhulikhel, Kakani,
# Chitlang, Daman...). minLon,minLat,maxLon,maxLat. Widen it if a place is missing.
BBOX="${BBOX:-84.85,27.35,85.85,28.05}"

HERE="$(cd "$(dirname "$0")" && pwd)"
WORK="${WORK:-$HERE/work}"
OUT="${OUT:-$HERE/out}"
JAVA="${JAVA:-java}"
CONTAINER="${CONTAINER:-$(command -v podman || command -v docker)}"

# Routing tiles MUST be built with the same Valhalla version that valhalla-mobile
# bundles (0.6.6 -> Valhalla 3.9.2), otherwise the app may not read them.
VALHALLA_IMAGE="ghcr.io/valhalla/valhalla:3.9.2"
PLANETILER_VERSION="0.10.2"

mkdir -p "$WORK" "$OUT"
cd "$WORK"

echo "▶ 1/5 Downloading the Nepal OpenStreetMap extract (Geofabrik)…"
curl -fL --retry 3 -z nepal.osm.pbf -o nepal.osm.pbf https://download.geofabrik.de/asia/nepal-latest.osm.pbf

echo "▶ 2/5 Clipping to $BBOX…"
"$CONTAINER" run --rm -v "$WORK":/data:Z docker.io/library/debian:stable-slim bash -c "
  apt-get update -qq && apt-get install -y -qq osmium-tool >/dev/null &&
  osmium extract --overwrite -b $BBOX /data/nepal.osm.pbf -o /data/valley.osm.pbf &&
  osmium fileinfo -g header.option.osmosis_replication_timestamp /data/nepal.osm.pbf > /data/osm_date.txt || true"

echo "▶ 3/5 Building vector tiles with Planetiler $PLANETILER_VERSION…"
[ -f planetiler.jar ] || curl -fL -o planetiler.jar \
  "https://github.com/onthegomap/planetiler/releases/download/v$PLANETILER_VERSION/planetiler.jar"
# --download fetches Natural Earth + water polygons once (cached in ./data/sources).
"$JAVA" -Xmx4g -jar planetiler.jar \
  --osm-path=valley.osm.pbf --bounds="$BBOX" --maxzoom=14 \
  --download --force --output="$OUT/kathmandu.pmtiles"

echo "▶ 4/5 Building Valhalla routing tiles…"
rm -rf valhalla_tiles valhalla_tiles.tar
"$CONTAINER" run --rm -v "$WORK":/data:Z "$VALHALLA_IMAGE" bash -c "
  valhalla_build_config --mjolnir-tile-dir /data/valhalla_tiles --mjolnir-tile-extract /data/valhalla_tiles.tar > /data/valhalla.json &&
  valhalla_build_tiles -c /data/valhalla.json /data/valley.osm.pbf &&
  valhalla_build_extract -c /data/valhalla.json -v"
cp valhalla_tiles.tar "$OUT/valhalla_tiles.tar"

echo "▶ 5/5 Writing manifest…"
VERSION="${VERSION:-$(date -u +%Y.%m.%d)}"
OSM_DATE="$(tr -d '\n' < osm_date.txt 2>/dev/null || true)"
cd "$OUT"
entry() { printf '{"name":"%s","size":%s,"sha256":"%s"}' "$1" "$(stat -c%s "$1")" "$(sha256sum "$1" | cut -d' ' -f1)"; }
cat > manifest.json <<JSON
{
  "version": "$VERSION",
  "osmDate": "$OSM_DATE",
  "bbox": [${BBOX}],
  "valhalla": "3.9.2",
  "files": [$(entry kathmandu.pmtiles), $(entry valhalla_tiles.tar)]
}
JSON
ls -lh "$OUT"
echo "✔ Done. Upload everything in $OUT to the GitHub release tagged \"mappack\" (replacing the old files)."
echo "  The app always downloads from releases/download/mappack/."
