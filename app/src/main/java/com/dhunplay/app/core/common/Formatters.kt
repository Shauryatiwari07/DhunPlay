package com.dhunplay.app.core.common

import java.util.Locale

fun formatDuration(durationMs: Long): String {
    if (durationMs <= 0L) return "0:00"
    val totalSeconds = durationMs / 1000L
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%d:%02d", minutes, seconds)
    }
}

fun extractFirstUrl(text: String): String? {
    val trimmed = text.trim()
    if (trimmed.startsWith("spotify:", ignoreCase = true)) {
        return trimmed.substringBefore(' ').trim()
    }
    val regex = Regex("""https?://[^\s<>"{}|\\^`\[\]]+""", RegexOption.IGNORE_CASE)
    return regex.find(trimmed)?.value?.trimEnd('.', ',', ')', ']', ';')
}

fun sanitizeDisplayText(raw: String?): String =
    raw?.replace(Regex("\\s+"), " ")?.trim().orEmpty()
