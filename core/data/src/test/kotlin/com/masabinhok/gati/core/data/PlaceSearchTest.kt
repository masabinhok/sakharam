package com.masabinhok.gati.core.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaceSearchTest {
    @Test
    fun `parses Photon results`() {
        val json = """
            {"type":"FeatureCollection","features":[
              {"geometry":{"type":"Point","coordinates":[85.5199997,27.692055]},
               "properties":{"name":"Nagarkot","osm_value":"peak","city":"Banepa"}},
              {"geometry":{"type":"Point","coordinates":[85.3240,27.7172]},
               "properties":{"street":"Durbar Marg","housenumber":"12","osm_value":"house","district":"Kathmandu"}},
              {"geometry":{"type":"Point","coordinates":[85.1,27.5]},"properties":{}}
            ]}
        """.trimIndent()
        val results = PlaceSearch.parsePhoton(json)
        assertEquals(2, results.size)
        assertEquals("Nagarkot", results[0].name)
        assertEquals("Peak · Banepa", results[0].detail)
        assertEquals(27.692055, results[0].position.lat, 1e-6)
        assertEquals(85.5199997, results[0].position.lng, 1e-6)
        assertEquals("Durbar Marg 12", results[1].name)
        assertTrue(!results[1].saved)
    }

    @Test
    fun `empty or odd answers give no results`() {
        assertEquals(0, PlaceSearch.parsePhoton("""{"features":[]}""").size)
        assertEquals(0, PlaceSearch.parsePhoton("""{"type":"FeatureCollection"}""").size)
    }
}
