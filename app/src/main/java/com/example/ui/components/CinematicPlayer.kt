package com.example.ui.components

import android.net.Uri
import android.widget.MediaController
import android.widget.VideoView
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.BorderStroke
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.VolumeMute
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.delay
import java.io.File

@Composable
fun CinematicPlayer(
    videoUrl: String,
    burmeseScript: String,
    isMuted: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var isPlaying by remember { mutableStateOf(false) }
    var currentPositionMs by remember { mutableStateOf(0) }
    var videoDurationMs by remember { mutableStateOf(0) }
    
    // Parse the script into timestamps and text
    val scriptLines = remember(burmeseScript) {
        parseBurmeseScript(burmeseScript)
    }

    // Dynamic subtitle line based on current position
    val activeSubtitle = remember(currentPositionMs, scriptLines) {
        val currentSec = currentPositionMs / 1000
        var foundLine = ""
        for (item in scriptLines) {
            if (currentSec >= item.timeSeconds) {
                foundLine = item.text
            }
        }
        if (foundLine.isEmpty() && scriptLines.isNotEmpty()) {
            scriptLines.first().text
        } else {
            foundLine
        }
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF13131A)),
        border = CardStrokeDefaults.cardStroke()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.Black),
                contentAlignment = Alignment.Center
            ) {
                AndroidView(
                    factory = { ctx ->
                        VideoView(ctx).apply {
                            val uri = if (videoUrl.startsWith("http")) {
                                Uri.parse(videoUrl)
                            } else {
                                Uri.fromFile(File(videoUrl))
                            }
                            setVideoURI(uri)
                            
                            // Native media controller
                            val mc = MediaController(ctx)
                            mc.setAnchorView(this)
                            setMediaController(mc)

                            setOnPreparedListener { mp ->
                                videoDurationMs = mp.duration
                                // Mute the original soundtrack if requested by user
                                if (isMuted) {
                                    mp.setVolume(0.0f, 0.0f)
                                } else {
                                    mp.setVolume(1.0f, 1.0f)
                                }
                                start()
                                isPlaying = true
                            }
                            
                            setOnCompletionListener {
                                isPlaying = false
                            }
                        }
                    },
                    update = { view ->
                        // If path updates, setURI again
                        val currentUri = if (videoUrl.startsWith("http")) {
                            Uri.parse(videoUrl)
                        } else {
                            Uri.fromFile(File(videoUrl))
                        }
                        // Simple equal check to avoid constant re-triggering of VideoURI setting
                        if (view.tag != videoUrl) {
                            view.tag = videoUrl
                            view.setVideoURI(currentUri)
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )

                // Overlay Status Tags
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .background(Color.Black.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (isMuted) Icons.Default.VolumeMute else Icons.Default.VolumeUp,
                        contentDescription = "Mute indicators",
                        tint = if (isMuted) Color(0xFFFF4D4D) else Color(0xFF00E676),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (isMuted) "မူရင်းအသံဖျောက်ထားသည် (Muted)" else "မူရင်းအသံ",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // High Precision Active Subtitle / Script Sync panel
            Spacer(modifier = Modifier.height(12.dp))
            
            AnimatedVisibility(
                visible = activeSubtitle.isNotEmpty(),
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF261D1A), RoundedCornerShape(10.dp))
                        .padding(12.dp)
                ) {
                    Column {
                        Text(
                            text = "🎙️ AI Burmese Voiceover (နားဆင်ရန်/ဖတ်ရှုရန်)",
                            fontSize = 11.sp,
                            color = Color(0xFFFFB300),
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                        Text(
                            text = activeSubtitle,
                            fontSize = 14.sp,
                            color = Color.White,
                            lineHeight = 22.sp,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Start
                        )
                    }
                }
            }

            // Periodic Poll to Sync with Subtitles
            LaunchedEffect(isPlaying, videoUrl) {
                while (isPlaying) {
                    delay(300)
                    // We can't access VideoView directly from here, but as long as it plays,
                    // we'll advance our custom timer
                    currentPositionMs += 300
                    if (currentPositionMs > videoDurationMs && videoDurationMs > 0) {
                        currentPositionMs = 0
                    }
                }
            }
        }
    }
}

data class ScriptLine(val timeSeconds: Int, val text: String)

fun parseBurmeseScript(rawScript: String): List<ScriptLine> {
    val list = mutableListOf<ScriptLine>()
    val lines = rawScript.split("\n")
    for (line in lines) {
        val trimmed = line.trim()
        if (trimmed.isEmpty()) continue
        if (trimmed.startsWith("[")) {
            // e.g. [00:15] မင်္ဂလာပါ
            val closeBracketIndex = trimmed.indexOf("]")
            if (closeBracketIndex != -1) {
                val timeStr = trimmed.substring(1, closeBracketIndex) // e.g. "00:15"
                val text = trimmed.substring(closeBracketIndex + 1).trim()
                
                // Parse MM:SS to seconds
                val parts = timeStr.split(":")
                if (parts.size == 2) {
                    val mm = parts[0].toIntOrNull() ?: 0
                    val ss = parts[1].toIntOrNull() ?: 0
                    val totalSec = mm * 60 + ss
                    list.add(ScriptLine(totalSec, text))
                } else {
                    list.add(ScriptLine(0, trimmed))
                }
            } else {
                list.add(ScriptLine(0, trimmed))
            }
        } else {
            // Guess a timestamp if none matches to keep ordering nice
            val lastTime = list.lastOrNull()?.timeSeconds ?: -10
            list.add(ScriptLine(lastTime + 10, trimmed))
        }
    }
    return list.sortedBy { it.timeSeconds }
}

object CardStrokeDefaults {
    @Composable
    fun cardStroke() = BorderStroke(1.dp, Color(0xFF2E2E3D))
}
