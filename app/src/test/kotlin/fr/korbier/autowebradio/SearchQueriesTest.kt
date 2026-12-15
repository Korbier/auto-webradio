package fr.korbier.autowebradio

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SearchQueriesTest {
    private fun collect(scope: kotlinx.coroutines.CoroutineScope, input: MutableSharedFlow<String>): MutableList<String> {
        val out = mutableListOf<String>()
        scope.launch { input.searchQueries(debounceMs = 400).collect { out += it } }
        return out
    }

    @Test
    fun `n emet que la derniere frappe apres le delai`() = runTest {
        val input = MutableSharedFlow<String>()
        val out = collect(this, input)
        runCurrent()
        input.emit("no")
        advanceTimeBy(200)
        input.emit("nov")
        advanceTimeBy(200)
        input.emit("nova")
        advanceTimeBy(399)
        assertEquals(emptyList<String>(), out)
        advanceTimeBy(2)
        assertEquals(listOf("nova"), out)
        coroutineContext.cancelChildren()
    }

    @Test
    fun `texte trop court ou efface donne tout de suite une requete vide`() = runTest {
        val input = MutableSharedFlow<String>()
        val out = collect(this, input)
        runCurrent()
        input.emit("nova")
        advanceTimeBy(401)
        input.emit("n")
        runCurrent()
        assertEquals(listOf("nova", ""), out)
        coroutineContext.cancelChildren()
    }

    @Test
    fun `ne repete pas la meme requete espaces ignores`() = runTest {
        val input = MutableSharedFlow<String>()
        val out = collect(this, input)
        runCurrent()
        input.emit("nova")
        advanceTimeBy(401)
        input.emit("nova ")
        advanceTimeBy(401)
        assertEquals(listOf("nova"), out)
        coroutineContext.cancelChildren()
    }
}
