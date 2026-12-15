package fr.korbier.autowebradio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StationsTest {
    @Test
    fun `find retourne la station correspondant a identifiant`() {
        val station = Stations.find("algorythme")
        assertNotNull(station)
        assertEquals("Algorythme Drum n Bass", station?.name)
    }

    @Test
    fun `find retourne null pour un identifiant inconnu`() {
        assertNull(Stations.find("inexistante"))
    }

    @Test
    fun `les identifiants de stations sont uniques`() {
        val ids = Stations.all.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
    }

    @Test
    fun `les flux sont en https`() {
        assertTrue(Stations.all.all { it.url.startsWith("https://") })
    }
}
