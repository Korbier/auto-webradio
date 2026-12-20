package fr.korbier.autowebradio

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StationGroupsTest {
    private fun station(id: String, group: String) = Station(id, id, "https://$id.example/s", null, 0, group = group)

    @Test
    fun `les pages suivent l'ordre de la liste, sans groupe en dernier`() {
        val stations = listOf(station("a", ""), station("b", "Metal"), station("c", "Jazz"), station("d", "Metal"))
        assertEquals(listOf("Metal", "Jazz", ""), StationGroups.pages(stations))
    }

    @Test
    fun `sans aucun groupe il n'y a pas de page`() {
        assertEquals(emptyList<String>(), StationGroups.pages(listOf(station("a", ""), station("b", ""))))
    }

    @Test
    fun `la page sans groupe n'existe que s'il reste des stations sans groupe`() {
        assertEquals(listOf("Metal"), StationGroups.pages(listOf(station("a", "Metal"))))
    }

    @Test
    fun `reordonner un groupe laisse les autres stations en place`() {
        val all = listOf(station("a", "X"), station("b", "Y"), station("c", "X"), station("d", "Y"), station("e", "X"))
        assertEquals(listOf("e", "b", "a", "d", "c"), StationGroups.reorderedIds(all, listOf("e", "a", "c")))
    }

    @Test
    fun `le nom d'un groupe est nettoye et borne`() {
        assertEquals("Drum and bass", StationGroups.clean("  Drum   and\tbass "))
        assertEquals(StationGroups.MAX_LENGTH, StationGroups.clean("x".repeat(100)).length)
    }

    @Test
    fun `le groupe d'un fichier vient de son nom`() {
        assertEquals("Drum and bass", StationGroups.fromFileName("01-drum-and-bass.m3u"))
        assertEquals("Mes radios", StationGroups.fromFileName("Mes_radios.m3u8"))
    }

    @Test
    fun `le groupe d'une station de l'annuaire est son premier style`() {
        assertEquals("Jazz", StationGroups.fromTags(listOf("jazz", "blues")))
        assertEquals("", StationGroups.fromTags(emptyList()))
    }

    @Test
    fun `le hasard evite la station en cours`() {
        val stations = listOf(station("a", "X"), station("b", "X"), station("c", "X"))
        repeat(30) { assertNotEquals("b", StationGroups.random(stations, "b", Random(it))?.id) }
    }

    @Test
    fun `le hasard retombe sur l'unique station et gere la liste vide`() {
        assertEquals("a", StationGroups.random(listOf(station("a", "X")), "a")?.id)
        assertNull(StationGroups.random(emptyList(), null))
    }
}
