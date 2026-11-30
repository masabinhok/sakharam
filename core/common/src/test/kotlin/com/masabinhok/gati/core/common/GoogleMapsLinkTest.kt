package com.masabinhok.gati.core.common

import com.masabinhok.gati.core.model.LatLng
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GoogleMapsLinkTest {

    @Test
    fun `dir link with coordinates and named stops`() {
        val url = "https://www.google.com/maps/dir/27.7172,85.324/Boudhanath+Stupa,+Kathmandu/Bhaktapur+Durbar+Square/@27.69,85.38,13z/" +
            "data=!3m1!4b1!4m15!4m14!1m0!1m5!1m1!1s0x39eb1bb2!2m2!1d85.3620!2d27.7215!1m5!1m1!1s0x39eb1ab!2m2!1d85.4280!2d27.6722!3e0"
        val stops = GoogleMapsLink.parse(url)
        assertEquals(3, stops.size)
        assertEquals(LatLng(27.7172, 85.324), stops[0].position)
        assertEquals("Boudhanath Stupa, Kathmandu", stops[1].name)
        assertEquals(LatLng(27.7215, 85.362), stops[1].position)
        assertEquals(LatLng(27.6722, 85.428), stops[2].position)
        assertTrue(GoogleMapsLink.isComplete(stops))
    }

    @Test
    fun `dir link whose named stop uses the place pin format`() {
        // Same shape as a real "Share > Copy link" result (start coordinates changed).
        val url = "https://www.google.com/maps/dir/27.7172,85.3240/Jarsing+Pauwa+View+Point/" +
            "data=!4m12!4m11!1m1!4e1!1m5!1m4!1s0x39eb05da0357a347:0x7ca0b66c31bd8687!8m2!3d27.758039!4d85.49929019999999!2m1!11b1!3e0" +
            "?utm_source=mstt_0&g_st=acm"
        val stops = GoogleMapsLink.parse(url)
        assertEquals(2, stops.size)
        assertEquals(LatLng(27.7172, 85.324), stops[0].position)
        assertEquals("Jarsing Pauwa View Point", stops[1].name)
        assertEquals(27.758039, stops[1].position!!.lat, 1e-6)
        assertEquals(85.49929, stops[1].position!!.lng, 1e-5)
        assertTrue(GoogleMapsLink.isComplete(stops))
    }

    @Test
    fun `api 1 link with waypoints`() {
        val url = "https://www.google.com/maps/dir/?api=1&origin=27.70,85.31&destination=27.67,85.43&waypoints=27.72,85.36%7C27.71,85.40"
        val stops = GoogleMapsLink.parse(url)
        assertEquals(listOf(LatLng(27.70, 85.31), LatLng(27.72, 85.36), LatLng(27.71, 85.40), LatLng(27.67, 85.43)), stops.map { it.position })
    }

    @Test
    fun `old saddr daddr link`() {
        val stops = GoogleMapsLink.parse("https://maps.google.com/maps?saddr=27.70,85.31&daddr=27.72,85.36+to:27.67,85.43")
        assertEquals(3, stops.size)
        assertEquals(LatLng(27.67, 85.43), stops.last().position)
    }

    @Test
    fun `names without positions are reported as incomplete`() {
        val stops = GoogleMapsLink.parse("https://www.google.com/maps/dir/Thamel/Patan/")
        assertEquals(listOf("Thamel", "Patan"), stops.map { it.name })
        assertFalse(GoogleMapsLink.isComplete(stops))
    }

    @Test
    fun `short links and shared text`() {
        assertTrue(GoogleMapsLink.isShortLink("https://maps.app.goo.gl/AbCdEf123"))
        assertEquals("https://maps.app.goo.gl/x1", GoogleMapsLink.extractUrl("Directions to Nagarkot https://maps.app.goo.gl/x1"))
        assertEquals(emptyList<LinkStop>(), GoogleMapsLink.parse("https://example.com/"))
    }
}
