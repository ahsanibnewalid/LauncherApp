package com.ahsanibnewalid.launcherapp

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun MediaWidget() {
    val context = LocalContext.current
    val tracker = remember(context) { MediaSessionTracker(context) }
    val media by tracker.state.collectAsState()
    DisposableEffect(tracker) {
        tracker.start()
        onDispose { tracker.stop() }
    }
    val current = media
    if (current == null) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
            Text("MEDIA", color = Color.White.copy(alpha = .55f), fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(7.dp))
            Text("Nothing playing", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Text("Start music or video to show playback controls", color = Color.White.copy(alpha = .58f), fontSize = 11.sp)
        }
        return
    }
    Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
        if (current.artwork != null) {
            Image(current.artwork, contentDescription = "Album artwork",
                modifier = Modifier.size(66.dp).clip(RoundedCornerShape(13.dp)),
                contentScale = ContentScale.Crop)
            Spacer(Modifier.width(12.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
            Text("NOW PLAYING", color = Color.White.copy(alpha = .55f), fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(4.dp))
            Text(current.title.ifBlank { current.packageName }, color = Color.White, fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(current.artist.ifBlank { current.album }, color = Color.White.copy(alpha = .65f), fontSize = 11.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(9.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("◀", color = Color.White, fontSize = 20.sp, modifier = Modifier.clickableNoRipple { tracker.previous() })
                Text(if (current.playing) "Ⅱ" else "▶", color = Color.White, fontSize = 23.sp,
                    modifier = Modifier.clickableNoRipple { tracker.playPause() })
                Text("▶|", color = Color.White, fontSize = 20.sp, modifier = Modifier.clickableNoRipple { tracker.next() })
            }
        }
    }
}

private fun Modifier.clickableNoRipple(onClick: () -> Unit): Modifier =
    this.clickable(onClick = onClick)
