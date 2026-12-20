package dev.privateavdiary.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.privateavdiary.data.DiaryEntryEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private data class ArtworkPalette(val start: Color, val end: Color, val accent: Color)

private val palettes = listOf(
    ArtworkPalette(Color(0xFF3B0B4F), Color(0xFFCF3A6B), Color(0xFFFFD6A5)),
    ArtworkPalette(Color(0xFF061C36), Color(0xFF127C8C), Color(0xFFB8FFF3)),
    ArtworkPalette(Color(0xFF291708), Color(0xFFC46A2D), Color(0xFFFFE0B2)),
    ArtworkPalette(Color(0xFF102A23), Color(0xFF4F8A6B), Color(0xFFE4FFD9)),
    ArtworkPalette(Color(0xFF251034), Color(0xFF5647A8), Color(0xFFE0D8FF)),
)

internal fun DiaryEntryEntity.hasVideoVisual(): Boolean =
    visualPath?.let { path ->
        visualMimeType?.startsWith("video/") == true ||
            path.substringAfterLast('.').lowercase() in setOf("mp4", "mov", "mkv", "webm", "3gp")
    } == true

@Composable
internal fun DiaryArtwork(
    entry: DiaryEntryEntity,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val imageBitmap by produceState<Bitmap?>(null, entry.visualPath) {
        value = withContext(Dispatchers.IO) {
            entry.visualPath?.let { path ->
                if (entry.hasVideoVisual()) videoFrame(path) else decodeSampledBitmap(path)
            }
        }
    }
    Box(modifier = modifier.background(IgPanel)) {
        val bitmap = imageBitmap
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = if (entry.hasVideoVisual()) "日記短片" else "日記相片",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            QuoteArtwork(entry = entry, compact = compact, modifier = Modifier.fillMaxSize())
        }
        if (entry.hasVideoVisual()) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(if (compact) 32.dp else 54.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.38f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(if (compact) 22.dp else 36.dp),
                )
            }
        }
    }
}

@Composable
private fun QuoteArtwork(entry: DiaryEntryEntity, compact: Boolean, modifier: Modifier = Modifier) {
    val palette = palettes[(entry.id.mod(palettes.size.toLong())).toInt()]
    val locale = LocalLocale.current.platformLocale
    val date = Instant.ofEpochMilli(entry.createdAt).atZone(ZoneId.systemDefault()).toLocalDate()
    val dateLabel = date.format(
        DateTimeFormatter.ofPattern(if (compact) "dd MMM" else "dd MMMM yyyy", Locale.ENGLISH),
    ).uppercase(Locale.ENGLISH)
    val headline = entry.title.ifBlank {
        entry.note.lineSequence().firstOrNull()?.take(42)?.ifBlank { "私人記憶" } ?: "私人記憶"
    }
    val supporting = if (entry.title.isNotBlank()) entry.note.take(96) else ""

    Box(
        modifier = modifier
            .background(Brush.linearGradient(listOf(palette.start, palette.end, palette.end)))
            .padding(if (compact) 8.dp else 22.dp),
    ) {
        Text(
            text = "“",
            color = palette.accent.copy(alpha = 0.22f),
            fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.Bold,
            fontSize = if (compact) 38.sp else 92.sp,
            lineHeight = if (compact) 36.sp else 82.sp,
            modifier = Modifier.align(Alignment.TopStart),
        )
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (compact) 3.dp else 9.dp),
        ) {
            if (!compact) {
                Text(
                    text = dateLabel,
                    color = palette.accent.copy(alpha = 0.88f),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 2.sp,
                )
            }
            Text(
                text = headline,
                color = Color.White,
                fontFamily = FontFamily.Serif,
                fontStyle = FontStyle.Italic,
                fontWeight = FontWeight.Bold,
                fontSize = if (compact) 14.sp else 30.sp,
                lineHeight = if (compact) 16.sp else 36.sp,
                textAlign = TextAlign.Center,
                maxLines = if (compact) 3 else 3,
                overflow = TextOverflow.Ellipsis,
            )
            if (supporting.isNotBlank()) {
                Text(
                    text = supporting,
                    color = Color.White.copy(alpha = 0.78f),
                    fontSize = if (compact) 8.sp else 13.sp,
                    lineHeight = if (compact) 10.sp else 18.sp,
                    textAlign = TextAlign.Center,
                    maxLines = if (compact) 2 else 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (!compact) {
            Text(
                text = "PRIVÉ",
                color = Color.White.copy(alpha = 0.42f),
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 3.sp,
                modifier = Modifier.align(Alignment.BottomEnd),
            )
        }
    }
}

@Composable
internal fun UriImagePreview(uri: Uri, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val bitmap by produceState<Bitmap?>(null, uri) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val source = ImageDecoder.createSource(context.contentResolver, uri)
                ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    val maxDimension = maxOf(info.size.width, info.size.height)
                    var sample = 1
                    while (maxDimension / (sample * 2) >= 1600) sample *= 2
                    decoder.setTargetSampleSize(sample)
                }
            }.getOrNull()
        }
    }
    Box(modifier = modifier.background(IgPanel), contentAlignment = Alignment.Center) {
        bitmap?.let {
            Image(
                bitmap = it.asImageBitmap(),
                contentDescription = "已選媒體預覽",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } ?: Text("媒體預覽", color = IgMuted, fontSize = 13.sp)
    }
}

@Composable
internal fun ComposerPlaceholder(mode: ComposerMode, modifier: Modifier = Modifier) {
    val palette = palettes[mode.ordinal.mod(palettes.size)]
    Box(
        modifier = modifier.background(Brush.linearGradient(listOf(palette.start, palette.end))),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "＋",
                color = Color.White.copy(alpha = 0.9f),
                fontSize = 44.sp,
                fontWeight = FontWeight.Light,
            )
            Text(
                text = when (mode) {
                    ComposerMode.POST -> "建立你的私人貼文"
                    ComposerMode.CLIP -> "建立全屏片段"
                    ComposerMode.TODAY -> "把今天留給自己"
                },
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
            )
            Text(
                text = "相片、短片、聲音，或只是一句話",
                color = Color.White.copy(alpha = 0.7f),
                fontSize = 12.sp,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
    }
}

private fun decodeSampledBitmap(path: String): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    var sample = 1
    while (bounds.outWidth / (sample * 2) >= 1600 || bounds.outHeight / (sample * 2) >= 1600) sample *= 2
    return BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })
}

private fun videoFrame(path: String): Bitmap? {
    val retriever = MediaMetadataRetriever()
    return try {
        retriever.setDataSource(path)
        retriever.getFrameAtTime(0, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
    } catch (_: RuntimeException) {
        null
    } finally {
        runCatching { retriever.release() }.getOrDefault(Unit)
    }
}
