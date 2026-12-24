package com.ahsanibnewalid.launcherapp

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

@Composable
fun AlphabetScroller(
    entries: List<String>,
    accent: Color,
    onLetterChanged: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var activeIndex by remember { mutableIntStateOf(-1) }
    var previewLetter by remember { mutableStateOf("") }
    Box(modifier.width(48.dp).fillMaxHeight().pointerInput(entries) {
        detectDragGestures(
            onDragStart = { offset ->
                activeIndex = (offset.y / size.height.coerceAtLeast(1) * entries.size).toInt().coerceIn(0, entries.lastIndex)
                previewLetter = entries.getOrNull(activeIndex).orEmpty()
                onLetterChanged(previewLetter)
            },
            onDrag = { change, _ ->
                val next = (change.position.y / size.height.coerceAtLeast(1) * entries.size).toInt().coerceIn(0, entries.lastIndex)
                if (next != activeIndex) {
                    activeIndex = next
                    previewLetter = entries.getOrNull(next).orEmpty()
                    onLetterChanged(previewLetter)
                }
                change.consume()
            },
            onDragEnd = { activeIndex = -1; previewLetter = "" },
            onDragCancel = { activeIndex = -1; previewLetter = "" }
        )
    }) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            entries.forEachIndexed { index, entry ->
                Text(entry, color = if (index == activeIndex) accent else Color.White.copy(alpha = .8f),
                    fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            }
        }
        if (activeIndex >= 0) {
            Box(Modifier.align(Alignment.Center).offset(x = (-72).dp)
                .clip(RoundedCornerShape(18.dp)).background(Color(0xE9262D38))) {
                Text(previewLetter, color = accent, fontSize = 32.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.align(Alignment.Center))
            }
        }
    }
}
