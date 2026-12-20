package dev.privateavdiary

import dev.privateavdiary.data.DiaryDraftValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DiaryDraftValidatorTest {
    @Test
    fun `text only draft is valid`() {
        assertNull(DiaryDraftValidator.errorFor("", "一段私人記憶", false, false))
    }

    @Test
    fun `media only draft is valid`() {
        assertNull(DiaryDraftValidator.errorFor("", "", true, false))
        assertNull(DiaryDraftValidator.errorFor("", "", false, true))
    }

    @Test
    fun `empty draft is rejected`() {
        assertEquals(
            "請加入標題、文字或媒體其中一項",
            DiaryDraftValidator.errorFor("  ", "\n", false, false),
        )
    }

    @Test
    fun `oversized title is rejected`() {
        val title = "私".repeat(DiaryDraftValidator.MAX_TITLE_LENGTH + 1)
        assertEquals(
            "標題不可超過 120 字",
            DiaryDraftValidator.errorFor(title, "", false, false),
        )
    }

    @Test
    fun `whitespace is not counted as content`() {
        assertEquals(
            "請加入標題、文字或媒體其中一項",
            DiaryDraftValidator.errorFor("\t", "  \r\n", false, false),
        )
    }
}
