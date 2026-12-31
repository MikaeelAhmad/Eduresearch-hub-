package com.eduresearchhub.app

/**
 * Validates imported local project fields before they are accepted from a backup.
 * Returns a readable validation error, or null when the fields are valid.
 */
internal fun validateImportedDraft(id: Long, tool: String, title: String, body: String): String? {
    return when {
        id <= 0L -> "Project ID must be positive"
        tool.isBlank() || tool.length > 120 -> "Project tool is invalid"
        title.isBlank() || title.length > 300 -> "Project title is invalid"
        body.length > 1_000_000 -> "Project content is too large"
        else -> null
    }
}

/**
 * Checks a persisted draft record while loading local data. Existing IDs are supplied
 * by the caller so duplicate records can be rejected without discarding valid siblings.
 */
internal fun isValidStoredDraftRecord(
    id: Long,
    tool: String,
    title: String,
    body: String,
    updatedAt: Long,
    existingIds: Set<Long>
): Boolean {
    return validateImportedDraft(id, tool, title, body) == null &&
        updatedAt >= 0L &&
        id !in existingIds
}
