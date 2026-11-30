package com.masabinhok.gati.core.common

import com.masabinhok.gati.core.model.LatLng
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GeoTest {
    @Test
    fun `distance Kathmandu to Nagarkot is about 22 km straight line`() {
        val nagarkot = LatLng(27.7172, 85.5204)
        assertEquals(20_300.0, Geo.distanceM(Geo.KATHMANDU, nagarkot), 600.0)
    }

    @Test
    fun `parses plain pairs and map links`() {
        assertEquals(LatLng(27.7172, 85.324), Geo.parseCoordinate("27.7172, 85.3240"))
        assertEquals(LatLng(27.6727, 85.4298), Geo.parseCoordinate("https://www.google.com/maps/place/Bhaktapur/@27.6727,85.4298,14z"))
        assertEquals(LatLng(27.7, 85.3), Geo.parseCoordinate("https://maps.google.com/?q=27.7,85.3"))
        assertEquals(LatLng(27.71, 85.31), Geo.parseCoordinate("geo:27.71,85.31?z=15"))
        // The exact pin (!3d/!4d) wins over the camera position (@).
        assertEquals(
            LatLng(27.7149, 85.2904),
            Geo.parseCoordinate("https://www.google.com/maps/place/Swayambhu/@27.7, 85.28,15z/data=!3m1!4b1!4m6!3m5!8m2!3d27.7149!4d85.2904"),
        )
        assertNull(Geo.parseCoordinate("Nagarkot"))
        assertNull(Geo.parseCoordinate("99.5, 85.3"))
    }
}
