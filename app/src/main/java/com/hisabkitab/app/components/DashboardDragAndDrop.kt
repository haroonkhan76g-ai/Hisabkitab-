package com.hisabkitab.app.components

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.LazyListItemInfo
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.zIndex
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@Stable
class DashboardDragState<T : Any>(
    private val listState: LazyListState,
    private val coroutineScope: CoroutineScope,
    private val keyPrefix: String,
    private val keyOf: (T) -> String,
    private val getCurrentItems: () -> List<T>,
    private val onItemsChanged: (List<T>) -> Unit,
    private val onDragFinished: (List<T>) -> Unit
) {
    var draggingKey by mutableStateOf<String?>(null)
        private set

    var draggingOffsetY by mutableFloatStateOf(0f)
        private set

    private var workingList: MutableList<T> = mutableListOf()

    fun isDragging(item: T): Boolean = draggingKey == fullLazyKey(item)

    fun fullLazyKey(item: T): String = "$keyPrefix${keyOf(item)}"

    fun onDragStart(item: T) {
        val fullKey = fullLazyKey(item)
        workingList = getCurrentItems().toMutableList()
        draggingKey = fullKey
        draggingOffsetY = 0f
    }

    fun onDragBy(deltaY: Float) {
        val activeKey = draggingKey ?: return
        draggingOffsetY += deltaY

        val visibleItems = listState.layoutInfo.visibleItemsInfo
        val currentInfo = visibleItems.firstOrNull { it.key == activeKey } ?: return
        val currentWorkIdx = workingList.indexOfFirst { fullLazyKey(it) == activeKey }
        if (currentWorkIdx < 0) return

        val draggedCenterY = currentInfo.offset + draggingOffsetY + (currentInfo.size / 2f)

        // Check swap downward
        if (currentWorkIdx < workingList.lastIndex) {
            val nextKey = fullLazyKey(workingList[currentWorkIdx + 1])
            val nextInfo = visibleItems.firstOrNull { it.key == nextKey }
            if (nextInfo != null) {
                val nextMid = nextInfo.offset + (nextInfo.size / 2f)
                if (draggedCenterY > nextMid) {
                    swapInWorkingList(currentWorkIdx, currentWorkIdx + 1, currentInfo, nextInfo)
                    return
                }
            }
        }

        // Check swap upward
        if (currentWorkIdx > 0) {
            val prevKey = fullLazyKey(workingList[currentWorkIdx - 1])
            val prevInfo = visibleItems.firstOrNull { it.key == prevKey }
            if (prevInfo != null) {
                val prevMid = prevInfo.offset + (prevInfo.size / 2f)
                if (draggedCenterY < prevMid) {
                    swapInWorkingList(currentWorkIdx, currentWorkIdx - 1, currentInfo, prevInfo)
                    return
                }
            }
        }

        // Edge auto-scroll when dragging near top or bottom of LazyColumn viewport
        val viewportStart = listState.layoutInfo.viewportStartOffset
        val viewportEnd = listState.layoutInfo.viewportEndOffset
        val draggedTop = currentInfo.offset + draggingOffsetY
        val draggedBottom = draggedTop + currentInfo.size
        val threshold = 72f
        val scrollDelta = when {
            draggedBottom > viewportEnd - threshold -> 18f
            draggedTop < viewportStart + threshold -> -18f
            else -> 0f
        }
        if (scrollDelta != 0f) {
            coroutineScope.launch {
                listState.scrollBy(scrollDelta)
            }
        }
    }

    private fun swapInWorkingList(
        fromIdx: Int,
        toIdx: Int,
        fromInfo: LazyListItemInfo,
        toInfo: LazyListItemInfo
    ) {
        val item = workingList.removeAt(fromIdx)
        workingList.add(toIdx, item)
        draggingOffsetY += (fromInfo.offset - toInfo.offset).toFloat()
        onItemsChanged(workingList.toList())
    }

    fun onDragEndOrCancel() {
        val committed = if (workingList.isNotEmpty()) workingList.toList() else getCurrentItems()
        draggingKey = null
        draggingOffsetY = 0f
        workingList = mutableListOf()
        onDragFinished(committed)
    }
}

@Composable
fun <T : Any> rememberDashboardDragState(
    listState: LazyListState,
    keyPrefix: String,
    keyOf: (T) -> String,
    items: List<T>,
    onReorderPreview: (List<T>) -> Unit,
    onReorderCommit: (List<T>) -> Unit
): DashboardDragState<T> {
    val scope = rememberCoroutineScope()
    val itemsRef = remember { mutableStateOf(items) }
    itemsRef.value = items

    return remember(listState, keyPrefix) {
        DashboardDragState(
            listState = listState,
            coroutineScope = scope,
            keyPrefix = keyPrefix,
            keyOf = keyOf,
            getCurrentItems = { itemsRef.value },
            onItemsChanged = onReorderPreview,
            onDragFinished = onReorderCommit
        )
    }
}

fun <T : Any> Modifier.dashboardDraggableItem(
    dragState: DashboardDragState<T>,
    item: T
): Modifier {
    val active = dragState.isDragging(item)
    return this
        .zIndex(if (active) 2f else 0f)
        .graphicsLayer {
            translationY = if (active) dragState.draggingOffsetY else 0f
            scaleX = if (active) 1.02f else 1f
            scaleY = if (active) 1.02f else 1f
        }
}

fun <T : Any> Modifier.dashboardDragHandle(
    dragState: DashboardDragState<T>,
    item: T,
    enabled: Boolean = true
): Modifier = composed {
    if (!enabled) return@composed this
    val key = dragState.fullLazyKey(item)
    pointerInput(key, enabled) {
        detectDragGestures(
            onDragStart = { dragState.onDragStart(item) },
            onDrag = { change, dragAmount ->
                change.consume()
                dragState.onDragBy(dragAmount.y)
            },
            onDragEnd = { dragState.onDragEndOrCancel() },
            onDragCancel = { dragState.onDragEndOrCancel() }
        )
    }
}
