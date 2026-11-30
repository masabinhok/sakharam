package com.masabinhok.gati.core.common

import com.masabinhok.gati.core.model.LatLng
import java.net.URLDecoder

/** A stop taken from a Google Maps link: a name, a position, or both. */
data class LinkStop(val name: String?, val position: LatLng?)

/**
 * Reads start, via and end points out of a (full, already expanded) Google
 * Maps directions link. Only the points are kept; the route itself is
 * recalculated on the phone with Valhalla, so no Google route data is copied.
 *
 * Understands:
 * - /maps/dir/A/B/C/@lat,lng,z/data=…!1d<lng>!2d<lat>… or …!3d<lat>!4d<lng>…
 * - /maps?api=1&origin=…&destination=…&waypoints=a|b
 * - old style ?saddr=…&daddr=…+to:…
 * - /maps/place/Name/@lat,lng (a single place: treated as the destination)
 *
 * Google changes these formats now and then. Anything we can't read comes
 * back as name-only stops (or an empty list) and the app asks you to tap the
 * points instead.
 */
object GoogleMapsLink {

    fun parse(url: String): List<LinkStop> {
        val decoded = decode(url)
        val query = decoded.substringAfter('?', "").split('&').mapNotNull { kv ->
            val i = kv.indexOf('=')
            if (i <= 0) null else kv.substring(0, i) to decode(kv.substring(i + 1))
        }.toMap()

        // 1. Official "api=1" links.
        if (query.containsKey("destination")) {
            return buildList {
                query["origin"]?.let { add(stop(it)) }
                query["waypoints"]?.split('|')?.filter { it.isNotBlank() }?.forEach { add(stop(it)) }
                add(stop(query.getValue("destination")))
            }
        }
        // 2. Old saddr/daddr links ("daddr=B+to:C").
        if (query.containsKey("daddr")) {
            return buildList {
                query["saddr"]?.let { add(stop(it)) }
                query.getValue("daddr").split(" to:", "+to:").forEach { add(stop(it)) }
            }
        }

        val path = decoded.substringBefore('?')
        // 3. /maps/dir/A/B/…
        if ("/maps/dir/" in path) {
            val segments = path.substringAfter("/maps/dir/").split('/')
                .takeWhile { !it.startsWith("@") && !it.startsWith("data=") }
                .filter { it.isNotBlank() }
            val stops = segments.map { stop(it) }.toMutableList()
            // Named stops get their positions from the "data=" part, in order.
            // Google uses two pin formats there:
            //   !1d<lng>!2d<lat>  (waypoint)   and   !3d<lat>!4d<lng>  (place)
            val pins = Regex("""!1d(-?\d+\.\d+)!2d(-?\d+\.\d+)|!3d(-?\d+\.\d+)!4d(-?\d+\.\d+)""").findAll(decoded)
                .map { m ->
                    val g = m.groupValues
                    if (g[1].isNotEmpty()) LatLng(g[2].toDouble(), g[1].toDouble()) else LatLng(g[3].toDouble(), g[4].toDouble())
                }.toMutableList()
            for (i in stops.indices) {
                if (stops[i].position == null && pins.isNotEmpty()) stops[i] = stops[i].copy(position = pins.removeAt(0))
            }
            return stops
        }
        // 4. A single place.
        if ("/maps/place/" in path || "/maps/search/" in path) {
            val name = path.substringAfter("/place/").substringAfter("/search/").substringBefore('/').let(::clean)
            return listOf(LinkStop(name.ifBlank { null }, Geo.parseCoordinate(decoded)))
        }
        return emptyList()
    }

    /** True when every stop has a position and there are at least two. */
    fun isComplete(stops: List<LinkStop>) = stops.size >= 2 && stops.all { it.position != null }

    private fun stop(text: String): LinkStop {
        val t = clean(text)
        val pos = Regex("""^\s*(-?\d{1,2}\.\d+)\s*,\s*(-?\d{1,3}\.\d+)\s*$""").find(t)
            ?.let { LatLng(it.groupValues[1].toDouble(), it.groupValues[2].toDouble()) }
        return if (pos != null) LinkStop(null, pos) else LinkStop(t.ifBlank { null }, null)
    }

    private fun clean(s: String) = decode(s).replace('+', ' ').trim()

    private fun decode(s: String) = runCatching { URLDecoder.decode(s, "UTF-8") }.getOrDefault(s)

    /** Hosts of Google's short share links, which must be expanded online first. */
    fun isShortLink(url: String): Boolean =
        Regex("""^https?://(maps\.app\.goo\.gl|goo\.gl/maps|g\.co/kgs)/""").containsMatchIn(url.trim())

    /** Finds the first http(s) link inside shared text ("Check this out https://…"). */
    fun extractUrl(text: String): String? = Regex("""https?://\S+""").find(text)?.value
}
