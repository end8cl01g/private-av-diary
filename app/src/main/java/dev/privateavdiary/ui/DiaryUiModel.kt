package dev.privateavdiary.ui

/** Pure JVM state machine for the modern audiovisual diary experience. */
enum class DiaryTab { HOME, CLIPS, SEARCH, ARCHIVE }

enum class ComposerMode(val label: String) {
    POST("貼文"),
    CLIP("片段"),
    TODAY("今日"),
}

data class DiaryUiState(
    val tab: DiaryTab = DiaryTab.HOME,
    val previousTab: DiaryTab = DiaryTab.HOME,
    val openedEntryId: Long? = null,
    val composerMode: ComposerMode? = null,
    val clipsPage: Int = 0,
    val searchQuery: String = "",
    val favoritesOnly: Boolean = false,
)

sealed interface DiaryUiAction {
    data class SelectTab(val tab: DiaryTab) : DiaryUiAction
    data class OpenComposer(val mode: ComposerMode = ComposerMode.POST) : DiaryUiAction
    data class ChangeComposerMode(val mode: ComposerMode) : DiaryUiAction
    data object CloseComposer : DiaryUiAction
    data class OpenEntry(val id: Long) : DiaryUiAction
    data object CloseEntry : DiaryUiAction
    data class SetClipsPage(val page: Int) : DiaryUiAction
    data class SetSearchQuery(val query: String) : DiaryUiAction
    data class SetFavoritesOnly(val enabled: Boolean) : DiaryUiAction
    data object Back : DiaryUiAction
    data object ResetToHomeAfterSave : DiaryUiAction
}

fun reduceDiaryState(state: DiaryUiState, action: DiaryUiAction): DiaryUiState = when (action) {
    is DiaryUiAction.SelectTab -> state.copy(
        tab = action.tab,
        openedEntryId = null,
        composerMode = null,
        previousTab = action.tab,
    )
    is DiaryUiAction.OpenComposer -> state.copy(
        previousTab = state.tab,
        openedEntryId = null,
        composerMode = action.mode,
    )
    is DiaryUiAction.ChangeComposerMode -> if (state.composerMode == null) state else state.copy(
        composerMode = action.mode,
    )
    DiaryUiAction.CloseComposer -> state.copy(
        tab = state.previousTab,
        composerMode = null,
    )
    is DiaryUiAction.OpenEntry -> state.copy(
        previousTab = state.tab,
        openedEntryId = action.id,
        composerMode = null,
    )
    DiaryUiAction.CloseEntry -> state.copy(
        tab = state.previousTab,
        openedEntryId = null,
    )
    is DiaryUiAction.SetClipsPage -> state.copy(clipsPage = action.page.coerceAtLeast(0))
    is DiaryUiAction.SetSearchQuery -> state.copy(searchQuery = action.query)
    is DiaryUiAction.SetFavoritesOnly -> state.copy(favoritesOnly = action.enabled)
    DiaryUiAction.Back -> when {
        state.composerMode != null -> state.copy(tab = state.previousTab, composerMode = null)
        state.openedEntryId != null -> state.copy(tab = state.previousTab, openedEntryId = null)
        state.tab != DiaryTab.HOME -> state.copy(tab = DiaryTab.HOME, previousTab = DiaryTab.HOME)
        else -> state
    }
    DiaryUiAction.ResetToHomeAfterSave -> state.copy(
        tab = DiaryTab.HOME,
        previousTab = DiaryTab.HOME,
        openedEntryId = null,
        composerMode = null,
        clipsPage = 0,
    )
}

fun matchesDiaryQuery(title: String, note: String, query: String): Boolean {
    val tokens = query.trim().lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }
    if (tokens.isEmpty()) return true
    val haystack = "${title.lowercase()} ${note.lowercase()}"
    return tokens.all(haystack::contains)
}

fun filterFavorites(entries: List<Long>, favoriteIds: Set<Long>, favoritesOnly: Boolean): List<Long> =
    if (favoritesOnly) entries.filter(favoriteIds::contains) else entries
