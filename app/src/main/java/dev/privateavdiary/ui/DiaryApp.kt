package dev.privateavdiary.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.privateavdiary.data.DiaryEntryEntity
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale

@Composable
fun DiaryApp(viewModel: DiaryViewModel) {
    val entries by viewModel.entries.collectAsStateWithLifecycle()
    var uiState by rememberSaveable(
        stateSaver = androidx.compose.runtime.saveable.listSaver(
            save = {
                listOf(
                    it.tab.name,
                    it.previousTab.name,
                    it.openedEntryId ?: -1L,
                    it.composerMode?.name ?: "",
                    it.clipsPage,
                    it.searchQuery,
                    it.favoritesOnly,
                )
            },
            restore = {
                DiaryUiState(
                    tab = DiaryTab.valueOf(it[0] as String),
                    previousTab = DiaryTab.valueOf(it[1] as String),
                    openedEntryId = (it[2] as Long).takeIf { id -> id >= 0 },
                    composerMode = (it[3] as String).takeIf(String::isNotEmpty)?.let(ComposerMode::valueOf),
                    clipsPage = it[4] as Int,
                    searchQuery = it[5] as String,
                    favoritesOnly = it[6] as Boolean,
                )
            },
        ),
    ) { mutableStateOf(DiaryUiState()) }
    var editingId by rememberSaveable { mutableStateOf<Long?>(null) }
    val selectedEntry = entries.firstOrNull { it.id == uiState.openedEntryId }
    val editingEntry = editingId?.let { id -> entries.firstOrNull { it.id == id } }
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    fun dispatch(action: DiaryUiAction) {
        uiState = reduceDiaryState(uiState, action)
    }

    fun shareEntry(entry: DiaryEntryEntity) {
        val message = listOf(entry.title, entry.note)
            .filter { it.isNotBlank() }
            .joinToString("\n\n")
            .ifBlank { "我的私人日記" }
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, entry.title.ifBlank { "私映日記" })
            putExtra(Intent.EXTRA_TEXT, message)
        }
        context.startActivity(Intent.createChooser(send, "分享這則日記"))
    }

    LaunchedEffect(viewModel.error, viewModel.notice) {
        val message = viewModel.error ?: viewModel.notice
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            viewModel.clearMessages()
        }
    }

    val overlayOpen = editingEntry != null || uiState.composerMode != null || selectedEntry != null
    BackHandler(enabled = overlayOpen || uiState.tab != DiaryTab.HOME) {
        when {
            editingEntry != null -> editingId = null
            else -> dispatch(DiaryUiAction.Back)
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = IgBlack,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(IgBlack)
                .padding(padding),
        ) {
            when {
                editingEntry != null -> ComposerScreen(
                    existing = editingEntry,
                    initialMode = ComposerMode.POST,
                    busy = viewModel.busy,
                    onClose = { editingId = null },
                    onModeChange = {},
                    onSave = { title, note, _, _ ->
                        viewModel.updateEntry(editingEntry.id, title, note) { editingId = null }
                    },
                )
                uiState.composerMode != null -> ComposerScreen(
                    existing = null,
                    initialMode = uiState.composerMode ?: ComposerMode.POST,
                    busy = viewModel.busy,
                    onClose = { dispatch(DiaryUiAction.CloseComposer) },
                    onModeChange = { dispatch(DiaryUiAction.ChangeComposerMode(it)) },
                    onSave = { title, note, visual, audio ->
                        viewModel.createEntry(title, note, visual, audio) {
                            editingId = null
                            dispatch(DiaryUiAction.ResetToHomeAfterSave)
                        }
                    },
                )
                selectedEntry != null -> DiaryDetailScreen(
                    entry = selectedEntry,
                    busy = viewModel.busy,
                    onBack = { dispatch(DiaryUiAction.Back) },
                    onEdit = { editingId = selectedEntry.id },
                    onDelete = {
                        viewModel.deleteEntry(selectedEntry) {
                            dispatch(DiaryUiAction.Back)
                        }
                    },
                    onToggleFavorite = { viewModel.toggleFavorite(selectedEntry) },
                    onShare = { shareEntry(selectedEntry) },
                )
                uiState.openedEntryId != null && entries.isEmpty() -> Box(Modifier.fillMaxSize())
                else -> when (uiState.tab) {
                    DiaryTab.HOME -> HomeFeedScreen(
                        entries = entries,
                        busy = viewModel.busy,
                        onAdd = { dispatch(DiaryUiAction.OpenComposer(it)) },
                        onOpen = { dispatch(DiaryUiAction.OpenEntry(it.id)) },
                        onToggleFavorite = viewModel::toggleFavorite,
                        onShare = ::shareEntry,
                        onExport = viewModel::exportBackup,
                        onImport = viewModel::importBackup,
                    )
                    DiaryTab.SEARCH -> SearchScreen(
                        entries = entries,
                        query = uiState.searchQuery,
                        favoritesOnly = uiState.favoritesOnly,
                        onQueryChange = { dispatch(DiaryUiAction.SetSearchQuery(it)) },
                        onFavoritesOnly = { dispatch(DiaryUiAction.SetFavoritesOnly(it)) },
                        onOpen = { dispatch(DiaryUiAction.OpenEntry(it.id)) },
                    )
                    DiaryTab.CLIPS -> ClipsScreen(
                        entries = entries,
                        initialPage = uiState.clipsPage,
                        onPageChanged = { dispatch(DiaryUiAction.SetClipsPage(it)) },
                        onOpen = { dispatch(DiaryUiAction.OpenEntry(it.id)) },
                        onToggleFavorite = viewModel::toggleFavorite,
                        onShare = ::shareEntry,
                    )
                    DiaryTab.ARCHIVE -> ArchiveScreen(
                        entries = entries,
                        favoritesOnly = uiState.favoritesOnly,
                        onFavoritesOnly = { dispatch(DiaryUiAction.SetFavoritesOnly(it)) },
                        onOpen = { dispatch(DiaryUiAction.OpenEntry(it.id)) },
                    )
                }
            }

            if (!overlayOpen) {
                IgBottomBar(
                    currentTab = uiState.tab,
                    onSelectTab = { dispatch(DiaryUiAction.SelectTab(it)) },
                    onCreate = { dispatch(DiaryUiAction.OpenComposer(ComposerMode.POST)) },
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
            }
            if (viewModel.busy) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth().height(1.dp).align(Alignment.TopCenter),
                    color = IgText,
                    trackColor = Color.Transparent,
                )
            }
        }
    }
}

@Composable
private fun HomeFeedScreen(
    entries: List<DiaryEntryEntity>,
    busy: Boolean,
    onAdd: (ComposerMode) -> Unit,
    onOpen: (DiaryEntryEntity) -> Unit,
    onToggleFavorite: (DiaryEntryEntity) -> Unit,
    onShare: (DiaryEntryEntity) -> Unit,
    onExport: (Uri) -> Unit,
    onImport: (Uri) -> Unit,
) {
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip"),
    ) { uri -> uri?.let(onExport) }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(onImport)
    }
    val fileDate = remember { SimpleDateFormat("yyyy-MM-dd-HHmm", Locale.US) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(IgBlack),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .height(54.dp)
                .padding(start = 16.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Privé",
                color = IgText,
                fontSize = 30.sp,
                fontWeight = FontWeight.Black,
                fontStyle = FontStyle.Italic,
                letterSpacing = (-1.2).sp,
            )
            Spacer(Modifier.weight(1f))
            IconButton(
                onClick = { exportLauncher.launch("private-av-diary-${fileDate.format(Date())}.zip") },
                enabled = !busy,
            ) {
                Icon(Icons.Rounded.Share, contentDescription = "備份", tint = IgText)
            }
            IconButton(
                onClick = { importLauncher.launch(arrayOf("application/zip", "application/octet-stream")) },
                enabled = !busy,
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = "還原", tint = IgText)
            }
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize().diaryTestTag("timelineList"),
            contentPadding = PaddingValues(bottom = 86.dp),
        ) {
            item(key = "date-highlights") {
                StoryTray(entries = entries, onAdd = { onAdd(ComposerMode.TODAY) }, onOpen = onOpen)
                HorizontalDivider(color = IgLine, thickness = 1.dp)
            }
            if (entries.isEmpty()) {
                item(key = "empty") { EmptyFeed(onAdd = { onAdd(ComposerMode.POST) }) }
            } else {
                items(entries, key = { "feed-${it.id}" }) { entry ->
                    FeedPost(
                        entry = entry,
                        onOpen = { onOpen(entry) },
                        onToggleFavorite = { onToggleFavorite(entry) },
                        onShare = { onShare(entry) },
                    )
                }
            }
        }
    }
}

@Composable
private fun StoryTray(
    entries: List<DiaryEntryEntity>,
    onAdd: () -> Unit,
    onOpen: (DiaryEntryEntity) -> Unit,
) {
    val locale = LocalLocale.current.platformLocale
    val grouped = remember(entries) {
        entries.groupBy { it.createdAt.toLocalDate() }.toList().sortedByDescending { it.first }
    }
    LazyRow(
        modifier = Modifier.fillMaxWidth().height(116.dp).diaryTestTag("storyTray"),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        item(key = "your-today") {
            StoryBubble(label = "你的今日", add = true, onClick = onAdd)
        }
        items(grouped, key = { "story-${it.first.toEpochDay()}" }) { (date, dayEntries) ->
            val label = if (date == LocalDate.now()) "今日" else date.format(
                DateTimeFormatter.ofPattern("M月d日", locale),
            )
            StoryBubble(label = label, entry = dayEntries.first(), onClick = { onOpen(dayEntries.first()) })
        }
    }
}

@Composable
private fun StoryBubble(
    label: String,
    add: Boolean = false,
    entry: DiaryEntryEntity? = null,
    onClick: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.width(72.dp).clickable(onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .size(70.dp)
                .storyGradientRing()
                .padding(3.dp)
                .clip(CircleShape)
                .background(IgBlack)
                .padding(2.dp)
                .clip(CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (add || entry == null) {
                Box(
                    modifier = Modifier.fillMaxSize().background(IgPanel),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "新增今日日記", tint = IgText)
                }
            } else {
                DiaryArtwork(entry = entry, compact = true, modifier = Modifier.fillMaxSize())
            }
        }
        Text(
            text = label,
            color = IgText,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

@Composable
private fun EmptyFeed(onAdd: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(4f / 5f)
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFF2A0B38), Color(0xFFAA315C), Color(0xFFE88752)),
                    ),
                )
                .clickable(onClick = onAdd),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(58.dp)
                        .border(2.dp, Color.White, CircleShape)
                        .clip(CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = Color.White)
                }
                Spacer(Modifier.height(18.dp))
                Text(
                    text = "你的第一篇私映",
                    color = Color.White,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    fontStyle = FontStyle.Italic,
                )
                Text(
                    text = "把今天留給自己，而不是留給演算法。",
                    color = Color.White.copy(alpha = 0.78f),
                    fontSize = 13.sp,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        }
        Text(
            text = "＋ 建立第一篇日記",
            color = IgText,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(top = 18.dp).clickable(onClick = onAdd),
        )
    }
}

@Composable
private fun FeedPost(
    entry: DiaryEntryEntity,
    onOpen: () -> Unit,
    onToggleFavorite: () -> Unit,
    onShare: () -> Unit,
) {
    val locale = LocalLocale.current.platformLocale
    Column(modifier = Modifier.fillMaxWidth().background(IgBlack).diaryTestTag("feedPost-${entry.id}")) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .storyGradientRing()
                    .padding(2.dp)
                    .clip(CircleShape)
                    .background(IgBlack)
                    .padding(1.dp)
                    .clip(CircleShape),
            ) {
                DiaryArtwork(entry = entry, compact = true, modifier = Modifier.fillMaxSize())
            }
            Column(modifier = Modifier.weight(1f).padding(start = 10.dp)) {
                Text(
                    text = entry.title.ifBlank { "privé.diary" },
                    color = IgText,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "私人日記 · ${formatPostDate(entry.createdAt, locale)}",
                    color = IgMuted,
                    fontSize = 11.sp,
                )
            }
            IconButton(onClick = onOpen) {
                Icon(Icons.Rounded.MoreVert, contentDescription = "開啟日記", tint = IgText)
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(4f / 5f)
                .pointerInput(entry.id, entry.isFavorite) {
                    detectTapGestures(
                        onTap = { onOpen() },
                        onDoubleTap = { onToggleFavorite() },
                    )
                },
        ) {
            DiaryArtwork(entry = entry, compact = false, modifier = Modifier.fillMaxSize())
            if (entry.audioPath != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp)
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.52f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("♫", color = Color.White, fontSize = 15.sp)
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 4.dp, end = 12.dp, top = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier.diaryTestTag("favoriteButton-${entry.id}"),
            ) {
                Icon(
                    imageVector = if (entry.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = if (entry.isFavorite) "取消珍藏" else "珍藏",
                    tint = if (entry.isFavorite) IgHeart else IgText,
                )
            }
            IconButton(onClick = onOpen) { CommentGlyph(tint = IgText) }
            IconButton(onClick = onShare) {
                Icon(Icons.Rounded.Send, contentDescription = "分享", tint = IgText)
            }
            Spacer(Modifier.weight(1f))
            Text(
                text = formatShortDay(entry.createdAt, locale),
                color = IgMuted,
                fontSize = 10.sp,
                letterSpacing = 0.6.sp,
            )
        }
        Text(
            text = if (entry.isFavorite) "已珍藏 · 只有你看到" else "私人珍藏",
            color = if (entry.isFavorite) IgText else IgMuted,
            fontSize = 12.sp,
            fontWeight = if (entry.isFavorite) FontWeight.SemiBold else FontWeight.Normal,
            modifier = Modifier
                .padding(horizontal = 14.dp, vertical = 1.dp)
                .diaryTestTag("favoriteStatus-${entry.id}"),
        )
        val caption = buildAnnotatedString {
            if (entry.title.isNotBlank()) {
                withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append(entry.title) }
                if (entry.note.isNotBlank()) append("  ")
            }
            if (entry.note.isNotBlank()) append(entry.note)
            if (entry.title.isBlank() && entry.note.isBlank()) append("一則私人記憶")
        }
        Text(
            text = caption,
            color = IgText,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            maxLines = 4,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
        )
        Spacer(Modifier.height(10.dp))
        HorizontalDivider(color = IgLine, thickness = 1.dp)
    }
}

@Composable
private fun CommentGlyph(tint: Color) {
    Canvas(modifier = Modifier.size(24.dp)) {
        val stroke = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawOval(
            color = tint,
            topLeft = Offset(size.width * 0.12f, size.height * 0.18f),
            size = Size(size.width * 0.76f, size.height * 0.56f),
            style = stroke,
        )
        val tail = Path().apply {
            moveTo(size.width * 0.28f, size.height * 0.74f)
            lineTo(size.width * 0.2f, size.height * 0.9f)
            lineTo(size.width * 0.43f, size.height * 0.76f)
        }
        drawPath(tail, color = tint, style = stroke)
    }
}

@Composable
private fun IgBottomBar(
    currentTab: DiaryTab,
    onSelectTab: (DiaryTab) -> Unit,
    onCreate: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Color.Black.copy(alpha = 0.97f))
            .navigationBarsPadding(),
    ) {
        HorizontalDivider(color = IgLine, thickness = 1.dp)
        Row(
            modifier = Modifier.fillMaxWidth().height(54.dp).diaryTestTag("bottomNav"),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            NavSlot(
                tag = "homeTab",
                description = "主頁",
                selected = currentTab == DiaryTab.HOME,
                onClick = { onSelectTab(DiaryTab.HOME) },
            ) {
                Icon(
                    Icons.Rounded.Home,
                    contentDescription = "主頁",
                    tint = if (currentTab == DiaryTab.HOME) IgText else IgMuted,
                    modifier = Modifier.size(26.dp),
                )
            }
            NavSlot(
                tag = "searchTab",
                description = "搜尋",
                selected = currentTab == DiaryTab.SEARCH,
                onClick = { onSelectTab(DiaryTab.SEARCH) },
            ) {
                Icon(
                    Icons.Rounded.Search,
                    contentDescription = "搜尋",
                    tint = if (currentTab == DiaryTab.SEARCH) IgText else IgMuted,
                    modifier = Modifier.size(27.dp),
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(54.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onCreate,
                    )
                    .diaryTestTag("addEntryButton"),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .border(2.dp, CreateGradient, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "建立新日記", tint = IgText, modifier = Modifier.size(23.dp))
                }
            }
            NavSlot(
                tag = "clipsTab",
                description = "片段",
                selected = currentTab == DiaryTab.CLIPS,
                onClick = { onSelectTab(DiaryTab.CLIPS) },
            ) {
                ReelsGlyph(tint = if (currentTab == DiaryTab.CLIPS) IgText else IgMuted)
            }
            NavSlot(
                tag = "archiveTab",
                description = "私人檔案",
                selected = currentTab == DiaryTab.ARCHIVE,
                onClick = { onSelectTab(DiaryTab.ARCHIVE) },
            ) {
                ArchiveGlyph(tint = if (currentTab == DiaryTab.ARCHIVE) IgText else IgMuted)
            }
        }
    }
}

@Composable
private fun RowScope.NavSlot(
    tag: String,
    description: String,
    selected: Boolean,
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier
            .weight(1f)
            .height(54.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .diaryTestTag(tag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        content()
        Box(
            modifier = Modifier
                .padding(top = 3.dp)
                .size(3.dp)
                .clip(CircleShape)
                .background(if (selected) IgText else Color.Transparent),
        )
    }
}

@Composable
private fun ReelsGlyph(tint: Color) {
    Canvas(modifier = Modifier.size(26.dp)) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.1f, h * 0.18f),
            size = Size(w * 0.8f, h * 0.72f),
            cornerRadius = CornerRadius(w * 0.2f),
            style = stroke,
        )
        val play = Path().apply {
            moveTo(w * 0.42f, h * 0.38f)
            lineTo(w * 0.68f, h * 0.54f)
            lineTo(w * 0.42f, h * 0.7f)
            close()
        }
        drawPath(play, color = tint)
        drawLine(tint, Offset(w * 0.23f, h * 0.1f), Offset(w * 0.36f, h * 0.25f), strokeWidth = 1.8.dp.toPx(), cap = StrokeCap.Round)
    }
}

@Composable
private fun ArchiveGlyph(tint: Color) {
    Canvas(modifier = Modifier.size(26.dp)) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.14f, h * 0.14f),
            size = Size(w * 0.72f, h * 0.72f),
            cornerRadius = CornerRadius(w * 0.15f),
            style = stroke,
        )
        drawLine(tint, Offset(w * 0.38f, h * 0.15f), Offset(w * 0.38f, h * 0.85f), strokeWidth = 1.6.dp.toPx())
        drawLine(tint, Offset(w * 0.62f, h * 0.15f), Offset(w * 0.62f, h * 0.85f), strokeWidth = 1.6.dp.toPx())
        drawLine(tint, Offset(w * 0.15f, h * 0.5f), Offset(w * 0.85f, h * 0.5f), strokeWidth = 1.6.dp.toPx())
    }
}

internal fun Long.toLocalDate(): LocalDate = Instant.ofEpochMilli(this)
    .atZone(ZoneId.systemDefault())
    .toLocalDate()

private fun formatPostDate(epoch: Long, locale: Locale): String {
    val date = Instant.ofEpochMilli(epoch).atZone(ZoneId.systemDefault())
    val day = date.format(DateTimeFormatter.ofPattern("M月d日", locale))
    val now = LocalDate.now()
    return if (date.toLocalDate() == now) "今日 $day" else day
}

private fun formatShortDay(epoch: Long, locale: Locale): String =
    Instant.ofEpochMilli(epoch).atZone(ZoneId.systemDefault()).format(
        DateTimeFormatter.ofPattern("yyyy年M月d日", locale),
    )

internal fun Modifier.diaryTestTag(value: String): Modifier = semantics { testTag = value }
