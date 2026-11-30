package com.masabinhok.gati.core.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Turns a short share link (maps.app.goo.gl/…) into the full Google Maps URL
 * by following its redirects. Only the headers are read; the page itself is
 * never downloaded. Needs internet; returns null when offline or on failure.
 */
@Singleton
class LinkExpander @Inject constructor() {
    suspend fun expand(url: String): String? = withContext(Dispatchers.IO) {
        var current = url.trim()
        repeat(6) {
            val conn = runCatching { URL(current).openConnection() as HttpURLConnection }.getOrNull() ?: return@withContext null
            try {
                conn.instanceFollowRedirects = false
                conn.requestMethod = "HEAD"
                conn.connectTimeout = 8_000
                conn.readTimeout = 8_000
                conn.setRequestProperty("User-Agent", "Gati")
                val code = runCatching { conn.responseCode }.getOrNull() ?: return@withContext null
                val next = conn.getHeaderField("Location")
                if (code in 300..399 && next != null) {
                    current = URL(URL(current), next).toString()
                    // Stop once we've reached a full maps URL.
                    if ("/maps/" in current || "maps?" in current) return@withContext current
                } else {
                    return@withContext current
                }
            } finally {
                conn.disconnect()
            }
        }
        current
    }
}
