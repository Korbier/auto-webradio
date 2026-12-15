package fr.korbier.autowebradio

import org.junit.Assert.assertEquals
import org.junit.Test

class StationOrderTest {
    private val items = listOf("a", "b", "c", "d")

    @Test
    fun `deplacer vers le bas`() = assertEquals(listOf("b", "c", "a", "d"), moveItem(items, 0, 2))

    @Test
    fun `deplacer vers le haut`() = assertEquals(listOf("a", "d", "b", "c"), moveItem(items, 3, 1))

    @Test
    fun `index identiques ou hors limites laissent la liste intacte`() {
        assertEquals(items, moveItem(items, 1, 1))
        assertEquals(items, moveItem(items, -1, 2))
        assertEquals(items, moveItem(items, 0, 4))
    }
}
