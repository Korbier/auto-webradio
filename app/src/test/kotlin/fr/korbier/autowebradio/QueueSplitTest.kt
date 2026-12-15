package fr.korbier.autowebradio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class QueueSplitTest {
    private fun station(id: String) = Station(id, id.uppercase(), "https://$id.example/live", null, 0)

    private val a = station("a")
    private val b = station("b")
    private val c = station("c")

    @Test
    fun `une file a jour n'est pas modifiee`() {
        assertNull(QueueSplit.of(listOf(a, b, c), listOf("a", "b", "c"), "b"))
    }

    @Test
    fun `une station ajoutee apres le choix rejoint la file`() {
        val split = QueueSplit.of(listOf(a, b, c), listOf("a", "b"), "a")
        assertEquals(emptyList<Station>(), split?.before)
        assertEquals(listOf(b, c), split?.after)
    }

    @Test
    fun `une station ajoutee avant la courante est placee avant`() {
        val split = QueueSplit.of(listOf(c, a, b), listOf("a", "b"), "a")
        assertEquals(listOf(c), split?.before)
        assertEquals(listOf(b), split?.after)
    }

    @Test
    fun `un nouvel ordre est repercute`() {
        val split = QueueSplit.of(listOf(b, a, c), listOf("a", "b", "c"), "c")
        assertEquals(listOf(b, a), split?.before)
        assertEquals(emptyList<Station>(), split?.after)
    }

    @Test
    fun `une station supprimee disparait de la file`() {
        val split = QueueSplit.of(listOf(a, c), listOf("a", "b", "c"), "a")
        assertEquals(listOf(c), split?.after)
    }

    @Test
    fun `la station courante supprimee laisse la file telle quelle`() {
        assertNull(QueueSplit.of(listOf(a, c), listOf("a", "b", "c"), "b"))
    }
}
