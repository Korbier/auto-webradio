package fr.korbier.autowebradio.ui

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import fr.korbier.autowebradio.Station
import fr.korbier.autowebradio.moveItem

/** État du glisser-déposer : ordre affiché pendant le geste, enregistré seulement au relâchement (ST-07). */
internal class ReorderState(private val listState: LazyListState, private val original: List<Station>) {
    var items by mutableStateOf(original)
        private set
    var draggingId by mutableStateOf<String?>(null)
        private set
    var dragOffset by mutableFloatStateOf(0f)
        private set

    fun start(id: String) {
        draggingId = id
        dragOffset = 0f
    }

    fun drag(id: String, deltaY: Float) {
        dragOffset += deltaY
        val visible = listState.layoutInfo.visibleItemsInfo
        val dragged = visible.firstOrNull { it.key == id } ?: return
        val center = dragged.offset + dragged.size / 2f + dragOffset
        val target = visible.firstOrNull { it.key != id && center >= it.offset && center < it.offset + it.size } ?: return
        val from = items.indexOfFirst { it.id == id }
        val to = items.indexOfFirst { it.id == target.key }
        if (from >= 0 && to >= 0) {
            items = moveItem(items, from, to)
            dragOffset -= (target.offset - dragged.offset).toFloat()
        }
    }

    fun end(onReorder: (List<String>) -> Unit) {
        draggingId = null
        dragOffset = 0f
        val ids = items.map { it.id }
        if (ids != original.map { it.id }) onReorder(ids)
    }

    /** Poignée de la ligne [id] : le glissement démarre au toucher, sans appui long. */
    fun handle(id: String, onReorder: (List<String>) -> Unit): Modifier = Modifier.pointerInput(id, this) {
        detectDragGestures(
            onDragStart = { start(id) },
            onDrag = { change, amount ->
                change.consume()
                drag(id, amount.y)
            },
            onDragEnd = { end(onReorder) },
            onDragCancel = { end(onReorder) }
        )
    }
}
