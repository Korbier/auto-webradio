package fr.korbier.autowebradio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SimilarStationsTest {
    private fun dir(uuid: String, name: String, tags: List<String>, clicks: Int = 0, url: String = "https://$uuid.example/s") =
        DirectoryStation(uuid, name, url, null, "", "MP3", 128, tags, clicks)

    @Test
    fun `reference retrouvee par flux puis par nom`() {
        val station = Station("1", "FIP Radio", "https://fip.example/live")
        val byUrl = dir("a", "Autre nom", emptyList(), url = "https://fip.example/live")
        val byName = dir("b", "fip  radio !", emptyList())
        assertEquals(byUrl, SimilarStations.reference(station, listOf(byName, byUrl)))
        assertEquals(byName, SimilarStations.reference(station, listOf(dir("c", "Nova", emptyList()), byName)))
        assertNull(SimilarStations.reference(station, listOf(dir("c", "Nova", emptyList()))))
    }

    @Test
    fun `classe par styles communs puis popularite et ecarte la reference et les doublons`() {
        val ref = dir("r", "Ref", listOf("jazz", "soul", "funk"))
        val two = dir("t", "Deux", listOf("jazz", "soul"), clicks = 5)
        val oneBig = dir("b", "Un gros", listOf("jazz"), clicks = 900)
        val oneSmall = dir("s", "Un petit", listOf("soul"), clicks = 3)
        val none = dir("n", "Aucun", listOf("rock"), clicks = 9999)
        val sameName = dir("x", "REF", listOf("jazz", "soul", "funk"), clicks = 1)
        val sameStream = dir("y", "Autre", listOf("jazz"), url = ref.streamUrl)
        val duplicate = dir("d", "deux", listOf("jazz"), clicks = 1)
        val ranked = SimilarStations.rank(ref, listOf(oneSmall, none, oneBig, sameName, two, ref, sameStream, duplicate))
        assertEquals(listOf("t", "b", "s"), ranked.map { it.uuid })
    }

    @Test
    fun `nombre de resultats borne`() {
        val ref = dir("r", "Ref", listOf("jazz"))
        val many = (1..50).map { dir("u$it", "Station $it", listOf("jazz"), clicks = it) }
        assertEquals(SimilarStations.MAX_RESULTS, SimilarStations.rank(ref, many).size)
        assertEquals("u50", SimilarStations.rank(ref, many).first().uuid)
    }
}
