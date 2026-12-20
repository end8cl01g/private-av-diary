package dev.privateavdiary.ui

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import dev.privateavdiary.data.DiaryEntryEntity

@Composable
internal fun ComposerScreen(
    existing: DiaryEntryEntity?,
    initialMode: ComposerMode,
    busy: Boolean,
    onClose: () -> Unit,
    onModeChange: (ComposerMode) -> Unit,
    onSave: (String, String, Uri?, Uri?) -> Unit,
) {
    val context = LocalContext.current
    val mode = initialMode
    var title by rememberSaveable(existing?.id) { mutableStateOf(existing?.title.orEmpty()) }
    var note by rememberSaveable(existing?.id) { mutableStateOf(existing?.note.orEmpty()) }
    var visualUriString by rememberSaveable(existing?.id) { mutableStateOf<String?>(null) }
    var audioUriString by rememberSaveable(existing?.id) { mutableStateOf<String?>(null) }
    val visual = visualUriString?.let(Uri::parse)
    val audio = audioUriString?.let(Uri::parse)
    var recording by remember(existing?.id) { mutableStateOf(false) }
    var recordingError by remember(existing?.id) { mutableStateOf<String?>(null) }
    val recorder = remember(existing?.id) { AudioRecorderController(context) }

    DisposableEffect(recorder) { onDispose { recorder.cancel() } }

    val visualLauncher = rememberLauncherForActivityResult(PickVisualMedia()) { uri ->
        visualUriString = uri?.toString()
    }
    val audioLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) audioUriString = uri.toString()
    }
    val startRecording: () -> Unit = {
        runCatching { recorder.start() }
            .onSuccess {
                recording = true
                recordingError = null
            }
            .onFailure { recordingError = it.message ?: "無法開始錄音" }
    }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startRecording() else recordingError = "需要麥克風權限才能錄音"
    }
    val visualIsVideo = remember(visualUriString) {
        visualUriString?.let { raw ->
            val uri = Uri.parse(raw)
            val mime = context.contentResolver.getType(uri)
            mime?.startsWith("video/") == true ||
                raw.substringAfterLast('.').substringBefore('?').lowercase() in setOf("mp4", "mov", "mkv", "webm", "3gp")
        } == true
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(IgBlack)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Box(
            modifier = Modifier.fillMaxWidth().height(54.dp).padding(horizontal = 2.dp),
        ) {
            IconButton(
                onClick = onClose,
                enabled = !busy,
                modifier = Modifier.align(Alignment.CenterStart).diaryTestTag("closeComposerButton"),
            ) {
                Icon(Icons.Rounded.Close, contentDescription = "關閉", tint = IgText)
            }
            Text(
                text = when {
                    existing != null -> "編輯日記"
                    mode == ComposerMode.CLIP -> "新片段"
                    mode == ComposerMode.TODAY -> "你的今日"
                    else -> "新貼文"
                },
                color = IgText,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.align(Alignment.Center),
            )
            TextButton(
                onClick = { onSave(title, note, visual, audio) },
                enabled = !busy && !recording,
                colors = ButtonDefaults.textButtonColors(
                    contentColor = IgBlue,
                    disabledContentColor = IgMuted,
                ),
                modifier = Modifier.align(Alignment.CenterEnd).diaryTestTag("saveEntryButton"),
            ) {
                Text("分享", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .imePadding()
                .verticalScroll(rememberScrollState()),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(4f / 5f)
                    .background(IgPanel),
            ) {
                if (existing != null) {
                    DiaryArtwork(existing, Modifier.fillMaxSize(), compact = false)
                } else if (visual != null) {
                    if (visualIsVideo) {
                        Box(
                            modifier = Modifier.fillMaxSize().background(Color(0xFF14131A)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(
                                    modifier = Modifier
                                        .size(58.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.4f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        Icons.Rounded.PlayArrow,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(38.dp),
                                    )
                                }
                                Text(
                                    "短片已選",
                                    color = Color.White,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(top = 12.dp),
                                )
                            }
                        }
                    } else {
                        UriImagePreview(visual, Modifier.fillMaxSize())
                    }
                } else {
                    ComposerPlaceholder(mode, Modifier.fillMaxSize())
                }
                if (existing == null && (recording || audio != null)) {
                    val label = when {
                        recording -> "● 錄音中…"
                        audio != null -> "♫ 已加入${if (audio.toString().contains("voice-")) "錄音" else "音樂"}"
                        else -> ""
                    }
                    Text(
                        text = label,
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(12.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.Black.copy(alpha = 0.6f))
                            .padding(horizontal = 9.dp, vertical = 5.dp),
                    )
                }
            }

            if (existing == null) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 9.dp, bottom = 4.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ComposerMode.entries.forEach { option ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clickable { onModeChange(option) }
                                .padding(horizontal = 15.dp, vertical = 4.dp)
                                .diaryTestTag("mode-${option.name}"),
                        ) {
                            Text(
                                text = option.label,
                                color = if (mode == option) IgText else IgMuted,
                                fontSize = 13.sp,
                                fontWeight = if (mode == option) FontWeight.SemiBold else FontWeight.Normal,
                            )
                            Box(
                                modifier = Modifier
                                    .padding(top = 5.dp)
                                    .width(22.dp)
                                    .height(2.dp)
                                    .background(if (mode == option) IgText else Color.Transparent),
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    IgComposerTool(
                        symbol = "▣",
                        label = if (visual != null) "已選媒體" else "相片／短片",
                        selected = visual != null,
                        tag = "pickVisualButton",
                        onClick = { visualLauncher.launch(PickVisualMediaRequest(PickVisualMedia.ImageAndVideo)) },
                    )
                    IgComposerTool(
                        symbol = "♫",
                        label = if (audio != null) "已選聲音" else "音樂",
                        selected = audio != null && !recording,
                        tag = "pickAudioButton",
                        onClick = { audioLauncher.launch(arrayOf("audio/*")) },
                    )
                    IgComposerTool(
                        symbol = if (recording) "■" else "●",
                        label = when {
                            recording -> "完成錄音"
                            audio != null -> "重新錄音"
                            else -> "錄音"
                        },
                        selected = recording || audio != null,
                        recording = recording,
                        tag = "recordAudioButton",
                        onClick = {
                            if (recording) {
                                runCatching { recorder.stop() }
                                    .onSuccess { audioUriString = it.toString() }
                                    .onFailure { recordingError = it.message ?: "無法完成錄音" }
                                recording = false
                            } else if (
                                ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                                PackageManager.PERMISSION_GRANTED
                            ) {
                                startRecording()
                            } else {
                                permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                    )
                }
            } else {
                Text(
                    text = "原有相片／短片及聲音會保留；本次只編輯文字。",
                    color = IgMuted,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                )
            }

            IgTextField(
                label = "標題",
                value = title,
                onValueChange = { title = it },
                placeholder = "給這一刻一個名字",
                tag = "titleInput",
                singleLine = true,
            )
            IgTextField(
                label = "文字",
                value = note,
                onValueChange = { note = it },
                placeholder = "今天想記住甚麼？",
                tag = "noteInput",
                minLines = 4,
            )
            recordingError?.let {
                Text(
                    text = it,
                    color = IgHeart,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
            Spacer(Modifier.height(34.dp))
        }
    }
}

@Composable
private fun RowScope.IgComposerTool(
    symbol: String,
    label: String,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit,
    recording: Boolean = false,
) {
    Column(
        modifier = Modifier
            .weight(1f)
            .height(68.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) IgElevated else IgPanel)
            .clickable(onClick = onClick)
            .diaryTestTag(tag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = symbol,
            color = if (recording) IgHeart else if (selected) IgText else IgMuted,
            fontSize = 20.sp,
            lineHeight = 22.sp,
        )
        Text(
            text = label,
            color = if (selected) IgText else IgMuted,
            fontSize = 11.sp,
            maxLines = 1,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

@Composable
private fun IgTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    tag: String,
    singleLine: Boolean = false,
    minLines: Int = 1,
) {
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 3.dp)) {
        Text(
            text = label,
            color = IgMuted,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.2.sp,
            modifier = Modifier.padding(top = 8.dp),
        )
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = singleLine,
            minLines = if (singleLine) 1 else minLines,
            textStyle = TextStyle(color = IgText, fontSize = 16.sp, lineHeight = 23.sp),
            cursorBrush = SolidColor(IgBlue),
            modifier = Modifier.fillMaxWidth().padding(vertical = 9.dp).diaryTestTag(tag),
            decorationBox = { inner ->
                Box(contentAlignment = Alignment.TopStart) {
                    if (value.isEmpty()) Text(placeholder, color = IgMuted, fontSize = 16.sp)
                    inner()
                }
            },
        )
        HorizontalDivider(color = IgLine, thickness = 1.dp)
    }
}
