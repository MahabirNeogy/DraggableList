package com.example.draggablelist

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListItemInfo
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.List
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.draggablelist.ui.theme.DraggableListTheme
import kotlinx.coroutines.channels.Channel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DraggableListTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    DraggableListScreen()
                }
            }
        }
    }
}

@Composable
fun DraggableListScreen(
    modifier: Modifier = Modifier
) {
    val items = remember {
        mutableStateListOf(
            "Item 1", "Item 2", "Item 3",
            "Item 4", "Item 5", "Item 6",
            "Item 7", "Item 8", "Item 9", "Item 10",
            "Item 11", "Item 12", "Item 13",
            "Item 14", "Item 15", "Item 16"
        )
    }

    fun moveItem(from: Int, to: Int) {
        if (from == to) return
        val item = items.removeAt(from)
        items.add(to, item)
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = Color(0xFFF4F4F6)
    ) {
        DraggableLazyColumn(
            items = items,
            onMove = ::moveItem
        )
    }
}

@Composable
fun DraggableLazyColumn(
    items: List<String>,
    onMove: (Int, Int) -> Unit
) {
    val listState = rememberLazyListState()

    var draggingItemIndex by remember { mutableStateOf<Int?>(null) }
    var draggingItem by remember { mutableStateOf<LazyListItemInfo?>(null) }
    var dragDelta by remember { mutableFloatStateOf(0f) }

    val scrollChannel = remember { Channel<Float>() }

    LaunchedEffect(Unit) {
        for (scroll in scrollChannel) {
            listState.scrollBy(scroll)
        }
    }

    val dragModifier = Modifier.pointerInput(Unit) {
        detectDragGesturesAfterLongPress(

            onDragStart = { offset ->
                listState.layoutInfo.visibleItemsInfo
                    .firstOrNull {
                        offset.y.toInt() in it.offset..(it.offset + it.size)
                    }
                    ?.let {
                        draggingItem = it
                        draggingItemIndex = it.index
                    }
            },

            onDrag = { change, dragAmount ->
                change.consume()
                dragDelta += dragAmount.y

                val currentIndex = draggingItemIndex ?: return@detectDragGesturesAfterLongPress
                val currentItem = draggingItem ?: return@detectDragGesturesAfterLongPress

                val start = currentItem.offset + dragDelta
                val end = start + currentItem.size
                val middle = (start + end) / 2

                val targetItem = listState.layoutInfo.visibleItemsInfo
                    .firstOrNull {
                        middle.toInt() in it.offset..(it.offset + it.size)
                                && it.index != currentItem.index
                    }

                if (targetItem != null) {
                    onMove(currentIndex, targetItem.index)
                    draggingItemIndex = targetItem.index
                    dragDelta += currentItem.offset - targetItem.offset
                    draggingItem = targetItem
                } else {
                    val viewportStart = listState.layoutInfo.viewportStartOffset
                    val viewportEnd = listState.layoutInfo.viewportEndOffset

                    val scroll = when {
                        start < viewportStart -> start - viewportStart
                        end > viewportEnd -> end - viewportEnd
                        else -> 0f
                    }

                    if (scroll != 0f) {
                        scrollChannel.trySend(scroll)
                    }
                }
            },

            onDragEnd = {
                draggingItemIndex = null
                draggingItem = null
                dragDelta = 0f
            },

            onDragCancel = {
                draggingItemIndex = null
                draggingItem = null
                dragDelta = 0f
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .then(dragModifier),
        state = listState,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {

        itemsIndexed(items) { index, item ->

            val isDragging = draggingItemIndex == index

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .zIndex(if (isDragging) 1f else 0f)
                    .graphicsLayer {
                        if (isDragging) {
                            translationY = dragDelta
                            shadowElevation = 16f
                        }
                    },
                shape = RoundedCornerShape(14.dp),
                elevation = CardDefaults.cardElevation(
                    defaultElevation = if (isDragging) 8.dp else 2.dp
                ),
                colors = CardDefaults.cardColors(
                    containerColor = if (isDragging) Color(0xFFECECEC) else Color.White
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {

                    Icon(
                        imageVector = Icons.Default.List,
                        contentDescription = null,
                        tint = Color.Gray
                    )

                    Spacer(Modifier.width(12.dp))

                    Text(
                        text = item,
                        color = Color.Black,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
fun Greeting(name: String, modifier: Modifier = Modifier) {
    Text(
        text = "Hello $name!",
        modifier = modifier
    )
}

@Preview(showBackground = true)
@Composable
fun GreetingPreview() {
    DraggableListTheme {
        Greeting("Android")
    }
}