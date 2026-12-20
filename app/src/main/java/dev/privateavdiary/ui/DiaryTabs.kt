package dev.privateavdiary.ui

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.privateavdiary.data.DiaryEntryEntity
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
internal fun SearchScreen(
    entries: List<DiaryEntryEntity>,
    query: String,
    favoritesOnly: Boolean,
    onQueryChange: (String) -> Unit,
    onFavoritesOnly: (Boolean) -> Unit,
    onOpen: (DiaryEntryEntity) -> Unit,
) {
    val locale = LocalLocale.current.platformLocale
    val filtered = remember(entries, query, favoritesOnly, locale) {
        entries.filter { entry ->
            val date = Instant.ofEpochMilli(entry.createdAt).atZone(ZoneId.systemDefault())
                .format(DateTimeFormatter.ofPattern("yyyy年M月d日 M月d日", locale))
            matchesDiaryQuery(entry.title, "${entry.note} $date", query) &&
                (!favoritesOnly || entry.isFavorite)
        }
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(IgBlack)
            .statusBarsPadding(),
    ) {
        Text(
            text = "探索",
            color = IgText,
            fontSize = 23.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 16.dp, top = 10.dp, bottom = 6.dp),
        )
        IgSearchField(query = query, onQueryChange = onQueryChange)
        IgFilterTabs(favoritesOnly = favoritesOnly, onFavoritesOnly = onFavoritesOnly)
        if (filtered.isEmpty()) {
            SearchEmpty(hasQuery = query.isNotBlank() || favoritesOnly)
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier.fillMaxSize().diaryTestTag("searchGrid"),
                contentPadding = PaddingValues(start = 2.dp, end = 2.dp, bottom = 86.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                gridItems(filtered, key = { it.id }) { entry ->
                    SearchTile(entry = entry, onClick = { onOpen(entry) })
                }
            }
        }
    }
}

@Composable
private fun IgSearchField(query: String, onQueryChange: (String) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(IgPanel)
            .height(44.dp)
            .padding(horizontal = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.Search, contentDescription = null, tint = IgMuted, modifier = Modifier.size(21.dp))
        BasicTextField(
            value = query,
            onValueChange = onQueryChange,
            singleLine = true,
            textStyle = TextStyle(color = IgText, fontSize = 15.sp),
            cursorBrush = SolidColor(IgBlue),
            modifier = Modifier.weight(1f).padding(horizontal = 9.dp).diaryTestTag("searchInput"),
            decorationBox = { inner ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (query.isEmpty()) Text("搜尋標題、文字或日期", color = IgMuted, fontSize = 15.sp)
                    inner()
                }
            },
        )
        if (query.isNotEmpty()) {
            Text(
                text = "✕",
                color = IgMuted,
                fontSize = 14.sp,
                modifier = Modifier.clickable { onQueryChange("") }.padding(6.dp),
            )
        }
    }
}

@Composable
private fun IgFilterTabs(favoritesOnly: Boolean, onFavoritesOnly: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        horizontalArrangement = Arrangement.Center,
    ) {
        FilterTab(label = "全部", selected = !favoritesOnly, onClick = { onFavoritesOnly(false) }, tag = "allFilter")
        Spacer(Modifier.width(26.dp))
        FilterTab(label = "珍藏", selected = favoritesOnly, onClick = { onFavoritesOnly(true) }, tag = "favoritesFilter")
    }
    HorizontalDivider(color = IgLine, thickness = 1.dp, modifier = Modifier.padding(top = 10.dp))
}

@Composable
private fun FilterTab(label: String, selected: Boolean, onClick: () -> Unit, tag: String) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable(onClick = onClick).diaryTestTag(tag),
    ) {
        Text(
            text = label,
            color = if (selected) IgText else IgMuted,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
        )
        Box(
            modifier = Modifier
                .padding(top = 5.dp)
                .width(44.dp)
                .height(2.dp)
                .background(if (selected) IgText else Color.Transparent),
        )
    }
}

@Composable
private fun SearchTile(entry: DiaryEntryEntity, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .background(IgPanel)
            .clickable(onClick = onClick)
            .diaryTestTag("searchResult-${entry.id}"),
    ) {
        DiaryArtwork(entry, Modifier.fillMaxSize(), compact = true)
        if (entry.isFavorite) {
            Icon(
                Icons.Rounded.Favorite,
                contentDescription = "已珍藏",
                tint = IgHeart,
                modifier = Modifier.align(Alignment.TopEnd).padding(5.dp).size(15.dp),
            )
        }
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.68f))))
                .padding(horizontal = 5.dp, vertical = 5.dp),
        ) {
            Text(
                text = entry.title.ifBlank { "未命名日記" },
                color = Color.White,
                fontSize = 9.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SearchEmpty(hasQuery: Boolean) {
    Column(
        modifier = Modifier.fillMaxSize().padding(top = 110.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(76.dp)
                .border(1.5.dp, IgMuted, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.Search, contentDescription = null, tint = IgMuted, modifier = Modifier.size(36.dp))
        }
        Text(
            text = if (hasQuery) "找不到吻合的私人記憶" else "搜尋你的視聽日記",
            color = IgText,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(top = 18.dp),
        )
        Text(
            text = "試試日期、標題、地點或當天的文字。",
            color = IgMuted,
            fontSize = 13.sp,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}

@Composable
internal fun ArchiveScreen(
    entries: List<DiaryEntryEntity>,
    favoritesOnly: Boolean,
    onFavoritesOnly: (Boolean) -> Unit,
    onOpen: (DiaryEntryEntity) -> Unit,
) {
    val locale = LocalLocale.current.platformLocale
    val favoriteCount = entries.count(DiaryEntryEntity::isFavorite)
    val days = entries.map { it.createdAt.toLocalDate() }.distinct().size
    val filtered = if (favoritesOnly) entries.filter(DiaryEntryEntity::isFavorite) else entries
    val latest = entries.firstOrNull()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(IgBlack)
            .statusBarsPadding(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().height(54.dp).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("私人檔案", color = IgText, fontSize = 21.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            Text(
                text = "只有你看見",
                color = IgMuted,
                fontSize = 11.sp,
                letterSpacing = 0.5.sp,
            )
        }
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(86.dp)
                        .storyGradientRing()
                        .padding(3.dp)
                        .clip(CircleShape)
                        .background(IgBlack)
                        .padding(2.dp)
                        .clip(CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    if (latest != null) {
                        DiaryArtwork(latest, Modifier.fillMaxSize(), compact = true)
                    } else {
                        Box(
                            modifier = Modifier.fillMaxSize().background(IgPanel),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("P", color = IgText, fontFamily = androidx.compose.ui.text.font.FontFamily.Serif, fontStyle = FontStyle.Italic, fontWeight = FontWeight.Bold, fontSize = 36.sp)
                        }
                    }
                }
                Column(modifier = Modifier.padding(start = 18.dp)) {
                    Text("prive.diary", color = IgText, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                    Text("私人視聽日記 · 無帳號 · 無廣告", color = IgMuted, fontSize = 12.sp, modifier = Modifier.padding(top = 3.dp))
                    Text("不表演，只記錄。", color = IgText.copy(alpha = 0.82f), fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                ArchiveStat(entries.size.toString(), "日記")
                ArchiveStat(favoriteCount.toString(), "珍藏")
                ArchiveStat(days.toString(), "日子")
            }
        }
        IgFilterTabs(favoritesOnly = favoritesOnly, onFavoritesOnly = onFavoritesOnly)
        if (filtered.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxSize().padding(top = 80.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = if (favoritesOnly) "還沒有珍藏的日記" else "你的私人檔案仍然空白",
                    color = IgText,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = if (favoritesOnly) "在主頁雙擊或按愛心，把想重看的記憶收藏。"
                    else "第一篇日記會在這裡形成你的記憶九宮格。",
                    color = IgMuted,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier.fillMaxSize().diaryTestTag("archiveGrid"),
                contentPadding = PaddingValues(bottom = 86.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                gridItems(filtered, key = { it.id }) { entry ->
                    ArchiveTile(
                        entry = entry,
                        locale = locale,
                        onClick = { onOpen(entry) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ArchiveStat(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = IgText, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        Text(label, color = IgMuted, fontSize = 12.sp, modifier = Modifier.padding(top = 1.dp))
    }
}

@Composable
private fun ArchiveTile(entry: DiaryEntryEntity, locale: Locale, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .background(IgPanel)
            .clickable(onClick = onClick)
            .diaryTestTag("archiveTile-${entry.id}"),
    ) {
        DiaryArtwork(entry, Modifier.fillMaxSize(), compact = true)
        val day = Instant.ofEpochMilli(entry.createdAt).atZone(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofPattern("M/d", locale))
        Text(
            text = day,
            color = Color.White.copy(alpha = 0.9f),
            fontSize = 8.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(3.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Color.Black.copy(alpha = 0.38f))
                .padding(horizontal = 4.dp, vertical = 2.dp),
        )
        if (entry.isFavorite) {
            Icon(
                Icons.Rounded.Favorite,
                contentDescription = "已珍藏",
                tint = IgHeart,
                modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).size(14.dp),
            )
        }
    }
}

@Composable
internal fun ClipsScreen(
    entries: List<DiaryEntryEntity>,
    initialPage: Int,
    onPageChanged: (Int) -> Unit,
    onOpen: (DiaryEntryEntity) -> Unit,
    onToggleFavorite: (DiaryEntryEntity) -> Unit,
    onShare: (DiaryEntryEntity) -> Unit,
) {
    val startPage = initialPage.coerceIn(0, (entries.size - 1).coerceAtLeast(0))
    val pagerState = rememberPagerState(initialPage = startPage) { entries.size }
    LaunchedEffect(pagerState.currentPage) {
        onPageChanged(pagerState.currentPage)
    }
    Box(modifier = Modifier.fillMaxSize().background(IgBlack)) {
        if (entries.isNotEmpty()) {
            VerticalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize().diaryTestTag("clipsPager"),
                beyondViewportPageCount = 0,
            ) { page ->
                val entry = entries[page]
                ClipsPage(
                    entry = entry,
                    active = pagerState.currentPage == page,
                    onOpen = { onOpen(entry) },
                    onToggleFavorite = { onToggleFavorite(entry) },
                    onShare = { onShare(entry) },
                )
            }
        }
        Column(
            modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = if (entries.isEmpty()) "片段" else "片段 · ${pagerState.currentPage + 1}/${entries.size}",
                color = IgText,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Box(
                modifier = Modifier
                    .padding(top = 5.dp)
                    .width(24.dp)
                    .height(2.dp)
                    .background(IgText),
            )
        }
        if (entries.isEmpty()) {
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("還沒有片段", color = IgText, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                Text(
                    "你新增的每則日記，都會成為可垂直滑動的私人片段。",
                    color = IgMuted,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun ClipsPage(
    entry: DiaryEntryEntity,
    active: Boolean,
    onOpen: () -> Unit,
    onToggleFavorite: () -> Unit,
    onShare: () -> Unit,
) {
    Box(
        modifier = Modifier.fillMaxSize().background(IgBlack).clickable(onClick = onOpen),
    ) {
        if (entry.hasVideoVisual() && entry.visualPath != null) {
            if (active) {
                ReelsVideoSurface(entry.visualPath, active = true, modifier = Modifier.fillMaxSize())
            } else {
                DiaryArtwork(entry, Modifier.fillMaxSize(), compact = false)
            }
        } else {
            DiaryArtwork(entry, Modifier.fillMaxSize(), compact = false)
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.18f),
                        0.55f to Color.Transparent,
                        1f to Color.Black.copy(alpha = 0.92f),
                    ),
                ),
        )
        Column(
            modifier = Modifier.align(Alignment.CenterEnd).padding(end = 8.dp, bottom = 126.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            ClipAction(
                onClick = onToggleFavorite,
                tag = "clipFavoriteButton-${entry.id}",
            ) {
                Icon(
                    if (entry.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = if (entry.isFavorite) "取消珍藏" else "珍藏",
                    tint = if (entry.isFavorite) IgHeart else IgText,
                    modifier = Modifier.size(29.dp),
                )
            }
            ClipAction(onClick = onOpen) {
                Icon(Icons.Rounded.Edit, contentDescription = "回看", tint = IgText, modifier = Modifier.size(26.dp))
            }
            ClipAction(onClick = onShare) {
                Icon(Icons.Rounded.Send, contentDescription = "分享", tint = IgText, modifier = Modifier.size(29.dp))
            }
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 14.dp, end = 72.dp, bottom = 138.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .storyGradientRing()
                        .padding(2.dp)
                        .clip(CircleShape)
                        .background(IgBlack)
                        .padding(1.dp)
                        .clip(CircleShape),
                ) {
                    DiaryArtwork(entry, Modifier.fillMaxSize(), compact = true)
                }
                Text(
                    text = "prive.diary",
                    color = IgText,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(start = 9.dp),
                )
                Text(
                    text = " · 私人",
                    color = IgMuted,
                    fontSize = 12.sp,
                )
            }
            if (entry.title.isNotBlank()) {
                Text(
                    text = entry.title,
                    color = IgText,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
            if (entry.note.isNotBlank()) {
                Text(
                    text = entry.note,
                    color = IgText.copy(alpha = 0.88f),
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            if (entry.audioPath != null) {
                Text(
                    text = "♫ 私人聲音 · 點開回看收聽",
                    color = IgText,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(top = 9.dp),
                )
            }
        }
    }
}

@Composable
private fun ClipAction(
    onClick: () -> Unit,
    tag: String? = null,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .then(if (tag == null) Modifier else Modifier.diaryTestTag(tag))
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { content() }
}

@Composable
internal fun DiaryDetailScreen(
    entry: DiaryEntryEntity,
    busy: Boolean,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onToggleFavorite: () -> Unit,
    onShare: () -> Unit,
) {
    val locale = LocalLocale.current.platformLocale
    var confirmDelete by remember(entry.id) { mutableStateOf(false) }
    val dateText = Instant.ofEpochMilli(entry.createdAt).atZone(ZoneId.systemDefault())
        .format(DateTimeFormatter.ofPattern("yyyy年M月d日 HH:mm", locale))

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(IgBlack)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .diaryTestTag("diaryDetail"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().height(52.dp).padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Rounded.ArrowBack, contentDescription = "返回", tint = IgText)
            }
            Text(
                text = "日記",
                color = IgText,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onEdit, enabled = !busy) {
                Icon(Icons.Rounded.Edit, contentDescription = "編輯", tint = IgText)
            }
            IconButton(onClick = { confirmDelete = true }, enabled = !busy) {
                Icon(Icons.Rounded.Delete, contentDescription = "刪除", tint = IgText)
            }
        }
        if (entry.hasVideoVisual() && entry.visualPath != null) {
            Media3Player(entry.visualPath, Modifier.fillMaxWidth().aspectRatio(4f / 5f))
        } else {
            DiaryArtwork(entry, Modifier.fillMaxWidth().aspectRatio(4f / 5f), compact = false)
        }
        entry.audioPath?.let { AudioPlayerBar(path = it) }
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 4.dp, end = 14.dp, top = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier.diaryTestTag("detailFavoriteButton-${entry.id}"),
            ) {
                Icon(
                    if (entry.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = if (entry.isFavorite) "取消珍藏" else "珍藏",
                    tint = if (entry.isFavorite) IgHeart else IgText,
                )
            }
            IconButton(onClick = onShare) {
                Icon(Icons.Rounded.Send, contentDescription = "分享", tint = IgText)
            }
            Spacer(Modifier.weight(1f))
            Text(dateText, color = IgMuted, fontSize = 11.sp)
        }
        Text(
            text = if (entry.isFavorite) "已珍藏 · 只有你看到" else "私人珍藏",
            color = if (entry.isFavorite) IgText else IgMuted,
            fontSize = 12.sp,
            fontWeight = if (entry.isFavorite) FontWeight.SemiBold else FontWeight.Normal,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 3.dp),
        )
        if (entry.title.isNotBlank()) {
            Text(
                text = entry.title,
                color = IgText,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )
        }
        if (entry.note.isNotBlank()) {
            Text(
                text = entry.note,
                color = IgText,
                fontSize = 15.sp,
                lineHeight = 22.sp,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )
        }
        Spacer(Modifier.height(28.dp))
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            containerColor = IgElevated,
            titleContentColor = IgText,
            textContentColor = IgMuted,
            title = { Text("刪除這則日記？", fontWeight = FontWeight.SemiBold) },
            text = { Text("App 內的媒體複本會一併刪除，原始媒體不受影響。") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    onDelete()
                }) { Text("刪除", color = IgHeart) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("取消", color = IgText) }
            },
        )
    }
}
