package com.eduresearchhub.app

internal const val MAX_LOCAL_DRAFTS_JSON_CHARS = 5_000_000
internal const val MAX_LOCAL_DRAFT_RECORDS = 10_000

internal fun isLocalDraftPayloadWithinLimits(characterCount: Int, recordCount: Int): Boolean =
    characterCount in 0..MAX_LOCAL_DRAFTS_JSON_CHARS && recordCount in 0..MAX_LOCAL_DRAFT_RECORDS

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


/**
 * Validates a backup record without silently truncating malformed fields.
 * Duplicate IDs and negative timestamps are rejected before a restore is merged.
 */
internal fun validateBackupDraftRecord(
    id: Long,
    tool: String,
    title: String,
    body: String,
    updatedAt: Long,
    existingIds: Set<Long>
): String? {
    return validateImportedDraft(id, tool, title, body)
        ?: if (updatedAt < 0L) "Project timestamp is invalid"
        else if (id in existingIds) "Project ID is duplicated"
        else null
}

/** Prevents a backup merge from exceeding the local project cap. */
internal fun canMergeDraftCounts(existingCount: Int, incomingCount: Int): Boolean =
    existingCount >= 0 && incomingCount >= 0 && existingCount <= MAX_LOCAL_DRAFT_RECORDS &&
        incomingCount <= MAX_LOCAL_DRAFT_RECORDS - existingCount

/** Pre-checks local draft text size before JSON is assembled or persisted. */
internal fun canStoreDraftCollection(recordCount: Int, estimatedTextChars: Long): Boolean =
    recordCount in 0..MAX_LOCAL_DRAFT_RECORDS && estimatedTextChars in 0L..MAX_LOCAL_DRAFTS_JSON_CHARS.toLong()


/** Conservative pre-allocation estimate for JSON strings, including worst-case escaping. */
internal fun estimateDraftJsonChars(tool: String, title: String, body: String): Long =
    (tool.length.toLong() + title.length.toLong() + body.length.toLong()) * 6L + 256L


/** Validates every record and enforces unique IDs before a local collection is saved. */
internal fun validateDraftCollectionForStorage(records: List<SavedDraft>): String? {
    if (records.size > MAX_LOCAL_DRAFT_RECORDS) return "Too many projects"
    val ids = mutableSetOf<Long>()
    for (record in records) {
        val error = validateBackupDraftRecord(
            record.id, record.tool, record.title, record.body, record.updatedAt, ids
        )
        if (error != null) return error
        ids.add(record.id)
    }
    return null
}


/** Project titles are trimmed and must contain 1–300 characters. */
internal fun validateProjectTitle(title: String): String? = when {
    title.isBlank() -> "Project title is required"
    title.trim().length > 300 -> "Project title must be 300 characters or fewer"
    else -> null
}


/** Creates a valid duplicate title without exceeding the persisted 300-character limit. */
internal fun duplicateProjectTitle(original: String): String {
    val suffix = " (Copy)"
    return original.trim().take(300 - suffix.length) + suffix
}
