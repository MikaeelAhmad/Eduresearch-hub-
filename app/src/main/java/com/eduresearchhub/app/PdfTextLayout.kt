package com.eduresearchhub.app

/**
 * Moves a measured PDF line break back to the last whitespace when possible,
 * so words are kept together. Long unbroken words still split at the measured
 * boundary to ensure the line always makes progress.
 */
internal fun pdfLineBreakIndex(text: String, measuredCharCount: Int): Int {
    if (text.isEmpty()) return 0
    val limit = measuredCharCount.coerceIn(1, text.length)
    if (limit == text.length) return text.length
    val boundary = (limit - 1 downTo 1).firstOrNull { text[it].isWhitespace() }
    return if (boundary != null) boundary + 1 else limit
}
