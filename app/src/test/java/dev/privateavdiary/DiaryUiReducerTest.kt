package dev.privateavdiary

import dev.privateavdiary.ui.ComposerMode
import dev.privateavdiary.ui.DiaryTab
import dev.privateavdiary.ui.DiaryUiAction
import dev.privateavdiary.ui.DiaryUiState
import dev.privateavdiary.ui.filterFavorites
import dev.privateavdiary.ui.matchesDiaryQuery
import dev.privateavdiary.ui.reduceDiaryState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DiaryUiReducerTest {
    @Test
    fun `selecting tabs tracks previous tab and clears overlays`() {
        val state = reduceDiaryState(DiaryUiState(), DiaryUiAction.SelectTab(DiaryTab.ARCHIVE))
        assertEquals(DiaryTab.ARCHIVE, state.tab)
        assertEquals(DiaryTab.ARCHIVE, state.previousTab)
        assertNull(state.composerMode)
        assertNull(state.openedEntryId)
    }

    @Test
    fun `closing composer returns to originating tab`() {
        val archive = reduceDiaryState(DiaryUiState(), DiaryUiAction.SelectTab(DiaryTab.ARCHIVE))
        val composing = reduceDiaryState(archive, DiaryUiAction.OpenComposer(ComposerMode.CLIP))
        assertEquals(ComposerMode.CLIP, composing.composerMode)
        assertEquals(DiaryTab.ARCHIVE, composing.previousTab)
        val closed = reduceDiaryState(composing, DiaryUiAction.CloseComposer)
        assertNull(closed.composerMode)
        assertEquals(DiaryTab.ARCHIVE, closed.tab)
    }

    @Test
    fun `composer mode can change only while composer is open`() {
        val idle = DiaryUiState()
        assertEquals(idle, reduceDiaryState(idle, DiaryUiAction.ChangeComposerMode(ComposerMode.CLIP)))
        val composing = reduceDiaryState(idle, DiaryUiAction.OpenComposer(ComposerMode.POST))
        val changed = reduceDiaryState(composing, DiaryUiAction.ChangeComposerMode(ComposerMode.TODAY))
        assertEquals(ComposerMode.TODAY, changed.composerMode)
    }

    @Test
    fun `opening and closing detail restores originating tab`() {
        val search = reduceDiaryState(DiaryUiState(), DiaryUiAction.SelectTab(DiaryTab.SEARCH))
        val detail = reduceDiaryState(search, DiaryUiAction.OpenEntry(42))
        assertEquals(42L, detail.openedEntryId)
        val closed = reduceDiaryState(detail, DiaryUiAction.CloseEntry)
        assertNull(closed.openedEntryId)
        assertEquals(DiaryTab.SEARCH, closed.tab)
    }

    @Test
    fun `back prioritizes composer then detail then home`() {
        val detail = reduceDiaryState(
            reduceDiaryState(DiaryUiState(), DiaryUiAction.SelectTab(DiaryTab.CLIPS)),
            DiaryUiAction.OpenEntry(7),
        )
        val composer = reduceDiaryState(detail, DiaryUiAction.OpenComposer())
        val closedComposer = reduceDiaryState(composer, DiaryUiAction.Back)
        assertNull(closedComposer.composerMode)
        assertEquals(DiaryTab.CLIPS, closedComposer.tab)
        val closedDetail = reduceDiaryState(closedComposer, DiaryUiAction.Back)
        assertNull(closedDetail.openedEntryId)
        val home = reduceDiaryState(closedDetail, DiaryUiAction.Back)
        assertEquals(DiaryTab.HOME, home.tab)
        assertEquals(home, reduceDiaryState(home, DiaryUiAction.Back))
    }

    @Test
    fun `reset after save returns home and clears overlays`() {
        val state = reduceDiaryState(
            DiaryUiState(tab = DiaryTab.SEARCH, clipsPage = 4, searchQuery = "海", favoritesOnly = true),
            DiaryUiAction.OpenComposer(ComposerMode.TODAY),
        )
        val reset = reduceDiaryState(state, DiaryUiAction.ResetToHomeAfterSave)
        assertEquals(DiaryTab.HOME, reset.tab)
        assertEquals(0, reset.clipsPage)
        assertNull(reset.composerMode)
        assertNull(reset.openedEntryId)
        assertTrue(reset.searchQuery == "海")
    }

    @Test
    fun `clips page cannot go negative`() {
        val state = reduceDiaryState(DiaryUiState(), DiaryUiAction.SetClipsPage(-9))
        assertEquals(0, state.clipsPage)
        assertEquals(3, reduceDiaryState(state, DiaryUiAction.SetClipsPage(3)).clipsPage)
    }

    @Test
    fun `search requires all tokens in title or note ignoring case`() {
        assertTrue(matchesDiaryQuery("海邊日落", "與朋友的笑聲", "海邊 笑聲"))
        assertTrue(matchesDiaryQuery("Sunday Market", "Coffee and rain", "market RAIN"))
        assertFalse(matchesDiaryQuery("海邊日落", "與朋友的笑聲", "沙灘"))
        assertTrue(matchesDiaryQuery("任何", "日記", "   "))
    }

    @Test
    fun `favorite filter only hides entries when enabled`() {
        val ids = listOf(1L, 2L, 3L)
        assertEquals(ids, filterFavorites(ids, setOf(2L), favoritesOnly = false))
        assertEquals(listOf(2L), filterFavorites(ids, setOf(2L), favoritesOnly = true))
    }
}
