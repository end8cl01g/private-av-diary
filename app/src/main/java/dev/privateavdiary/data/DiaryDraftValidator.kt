package dev.privateavdiary.data

object DiaryDraftValidator {
    const val MAX_TITLE_LENGTH = 120
    const val MAX_NOTE_LENGTH = 10_000

    fun errorFor(title: String, note: String, hasVisual: Boolean, hasAudio: Boolean): String? = when {
        title.trim().isEmpty() && note.trim().isEmpty() && !hasVisual && !hasAudio ->
            "請加入標題、文字或媒體其中一項"
        title.trim().length > MAX_TITLE_LENGTH -> "標題不可超過 $MAX_TITLE_LENGTH 字"
        note.trim().length > MAX_NOTE_LENGTH -> "文字不可超過 $MAX_NOTE_LENGTH 字"
        else -> null
    }
}
