package com.masabinhok.gati.map

import org.json.JSONArray
import org.json.JSONObject

/**
 * Builds the MapLibre style (the "look" of the map) for the OpenMapTiles data
 * in our offline pack, in Gati's light or dark palette.
 *
 * Kept deliberately lean for 60 fps on a mid-range phone: no 3D buildings,
 * no hillshade, no icons, and few label layers.
 */
object MapStyle {

    private data class Palette(
        val background: String, val water: String, val waterway: String, val wood: String, val park: String,
        val residential: String, val building: String, val minor: String, val casing: String,
        val secondary: String, val primary: String, val motorway: String, val path: String,
        val label: String, val labelHalo: String, val roadLabel: String,
    )

    private val dark = Palette(
        background = "#0D1214", water = "#152A33", waterway = "#1C3A45", wood = "#101A17", park = "#12201B",
        residential = "#11181A", building = "#1A2326", minor = "#2A3539", casing = "#0D1214",
        secondary = "#3A474C", primary = "#2E6A6B", motorway = "#3C8A8B", path = "#2A3539",
        label = "#E8EEF0", labelHalo = "#0D1214", roadLabel = "#9DAAB1",
    )

    private val light = Palette(
        background = "#F4F6F7", water = "#C6E2EA", waterway = "#B5D0DF", wood = "#E1EAD9", park = "#D9E9D1",
        residential = "#F1EEE7", building = "#E6E1D6", minor = "#FFFFFF", casing = "#D9D2C4",
        secondary = "#FFFFFF", primary = "#F7D9A8", motorway = "#F2B867", path = "#D9D2C4",
        label = "#12181C", labelHalo = "#FFFFFF", roadLabel = "#5F6B73",
    )

    /** [tilesUrl] e.g. "pmtiles://file:///data/.../kathmandu.pmtiles". */
    fun build(tilesUrl: String, darkTheme: Boolean): String {
        val c = if (darkTheme) dark else light
        val layers = JSONArray()
        fun layer(json: String) = layers.put(JSONObject(json))
        val name = """["coalesce",["get","name:latin"],["get","name_en"],["get","name"]]"""

        layer("""{"id":"bg","type":"background","paint":{"background-color":"${c.background}"}}""")
        layer("""{"id":"landuse","type":"fill","source":"omt","source-layer":"landuse","filter":["in",["get","class"],["literal",["residential","suburb","neighbourhood"]]],"paint":{"fill-color":"${c.residential}"}}""")
        layer("""{"id":"wood","type":"fill","source":"omt","source-layer":"landcover","filter":["in",["get","class"],["literal",["wood","forest","grass","farmland"]]],"paint":{"fill-color":"${c.wood}"}}""")
        layer("""{"id":"park","type":"fill","source":"omt","source-layer":"park","paint":{"fill-color":"${c.park}"}}""")
        layer("""{"id":"water","type":"fill","source":"omt","source-layer":"water","paint":{"fill-color":"${c.water}"}}""")
        layer("""{"id":"waterway","type":"line","source":"omt","source-layer":"waterway","minzoom":10,"paint":{"line-color":"${c.waterway}","line-width":["interpolate",["linear"],["zoom"],10,0.5,16,3]}}""")
        layer("""{"id":"building","type":"fill","source":"omt","source-layer":"building","minzoom":14,"paint":{"fill-color":"${c.building}"}}""")

        // Roads: casing (outline) below, fill on top. Widths grow with zoom.
        fun width(base: Double) = """["interpolate",["exponential",1.5],["zoom"],8,${base * 0.3},12,${base},16,${base * 5},19,${base * 14}]"""
        layer("""{"id":"path","type":"line","source":"omt","source-layer":"transportation","minzoom":14,"filter":["in",["get","class"],["literal",["path","track"]]],"paint":{"line-color":"${c.path}","line-width":1,"line-dasharray":[2,2]}}""")
        layer("""{"id":"road-casing","type":"line","source":"omt","source-layer":"transportation","minzoom":12,"filter":["in",["get","class"],["literal",["minor","service","tertiary","secondary","primary","trunk","motorway"]]],"layout":{"line-cap":"round","line-join":"round"},"paint":{"line-color":"${c.casing}","line-width":${width(1.6)}}}""")
        layer("""{"id":"road-minor","type":"line","source":"omt","source-layer":"transportation","minzoom":12,"filter":["in",["get","class"],["literal",["minor","service"]]],"layout":{"line-cap":"round","line-join":"round"},"paint":{"line-color":"${c.minor}","line-width":${width(0.9)}}}""")
        layer("""{"id":"road-secondary","type":"line","source":"omt","source-layer":"transportation","filter":["in",["get","class"],["literal",["secondary","tertiary"]]],"layout":{"line-cap":"round","line-join":"round"},"paint":{"line-color":"${c.secondary}","line-width":${width(1.2)}}}""")
        layer("""{"id":"road-primary","type":"line","source":"omt","source-layer":"transportation","filter":["in",["get","class"],["literal",["primary","trunk"]]],"layout":{"line-cap":"round","line-join":"round"},"paint":{"line-color":"${c.primary}","line-width":${width(1.5)}}}""")
        layer("""{"id":"road-motorway","type":"line","source":"omt","source-layer":"transportation","filter":["==",["get","class"],"motorway"],"layout":{"line-cap":"round","line-join":"round"},"paint":{"line-color":"${c.motorway}","line-width":${width(1.7)}}}""")

        layer("""{"id":"road-label","type":"symbol","source":"omt","source-layer":"transportation_name","minzoom":14,"layout":{"symbol-placement":"line","text-field":$name,"text-font":["NotoSansMedium"],"text-size":12},"paint":{"text-color":"${c.roadLabel}","text-halo-color":"${c.labelHalo}","text-halo-width":1.5}}""")
        layer("""{"id":"place-minor","type":"symbol","source":"omt","source-layer":"place","minzoom":12,"filter":["in",["get","class"],["literal",["suburb","neighbourhood","quarter","village","hamlet"]]],"layout":{"text-field":$name,"text-font":["NotoSansMedium"],"text-size":12,"text-max-width":8},"paint":{"text-color":"${c.roadLabel}","text-halo-color":"${c.labelHalo}","text-halo-width":1.5}}""")
        layer("""{"id":"place-major","type":"symbol","source":"omt","source-layer":"place","filter":["in",["get","class"],["literal",["city","town"]]],"layout":{"text-field":$name,"text-font":["NotoSansMedium"],"text-size":["interpolate",["linear"],["zoom"],8,12,14,18]},"paint":{"text-color":"${c.label}","text-halo-color":"${c.labelHalo}","text-halo-width":2}}""")

        return JSONObject()
            .put("version", 8)
            .put("name", "Gati")
            .put("glyphs", "asset://map/glyphs/{fontstack}/{range}.pbf")
            .put("sources", JSONObject().put("omt", JSONObject().put("type", "vector").put("url", tilesUrl).put("attribution", "© OpenStreetMap contributors")))
            .put("layers", layers)
            .toString()
    }
}
