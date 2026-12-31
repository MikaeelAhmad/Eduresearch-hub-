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
