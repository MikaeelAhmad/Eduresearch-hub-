package com.eduresearchhub.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DraftValidationTest {
    @Test
    fun duplicateProjectTitleAlwaysFitsTheStorageLimit() {
        assertEquals("My project (Copy)", duplicateProjectTitle("My project"))
        assertEquals(300, duplicateProjectTitle("x".repeat(300)).length)
        assertEquals(" (Copy)", duplicateProjectTitle("   "))
    }


    @Test
    fun validatesProjectRenameTitles() {
        assertEquals(null, validateProjectTitle("My project"))
        assertEquals(null, validateProjectTitle("  My project  "))
        assertEquals("Project title is required", validateProjectTitle("   "))
        assertEquals("Project title must be 300 characters or fewer", validateProjectTitle("x".repeat(301)))
    }

    @Test
    fun mergedProjectCountMustStayWithinLocalLimit() {
        assertEquals(true, canMergeDraftCounts(9_999, 1))
        assertEquals(false, canMergeDraftCounts(9_999, 2))
        assertEquals(false, canMergeDraftCounts(-1, 1))
    }

    @Test
    fun localDraftCollectionMustStayWithinStorageLimits() {
        assertEquals(true, canStoreDraftCollection(10_000, 5_000_000L))
        assertEquals(false, canStoreDraftCollection(10_001, 10L))
        assertEquals(false, canStoreDraftCollection(1, 5_000_001L))
        assertEquals(false, canStoreDraftCollection(-1, 0L))
        assertEquals(false, canStoreDraftCollection(1, -1L))
        assertEquals(true, canStoreDraftCollection(0, 0L))
        assertEquals(true, canStoreDraftCollection(10_000, 5_000_000L))
        assertEquals(false, canStoreDraftCollection(10_000, Long.MAX_VALUE))
    }

    @Test
    fun estimatesWorstCaseJsonEscapingAndOverhead() {
        assertEquals(256L, estimateDraftJsonChars("", "", ""))
        assertEquals(262L, estimateDraftJsonChars("x", "", ""))
        assertEquals(262L, estimateDraftJsonChars("", "", "x"))
    }

    @Test
    fun acceptsValidProject() {
        assertNull(validateImportedDraft(1L, "Hausa Translator", "Fassara", "Sannu ƙ, ɗ, ɓ"))
    }

    @Test
    fun rejectsNonPositiveIds() {
        assertEquals("Project ID must be positive", validateImportedDraft(0L, "Tool", "Title", "Body"))
        assertEquals("Project ID must be positive", validateImportedDraft(-1L, "Tool", "Title", "Body"))
    }

    @Test
    fun rejectsBlankOrOversizedToolAndTitle() {
        assertEquals("Project tool is invalid", validateImportedDraft(1L, " ", "Title", "Body"))
        assertEquals("Project tool is invalid", validateImportedDraft(1L, "t".repeat(121), "Title", "Body"))
        assertEquals("Project title is invalid", validateImportedDraft(1L, "Tool", " ", "Body"))
        assertEquals("Project title is invalid", validateImportedDraft(1L, "Tool", "x".repeat(301), "Body"))
    }

    @Test
    fun rejectsOversizedContent() {
        assertEquals("Project content is too large", validateImportedDraft(1L, "Tool", "Title", "x".repeat(1_000_001)))
    }

    @Test
    fun acceptsValidStoredRecord() {
        assertEquals(true, isValidStoredDraftRecord(7L, "Lesson Creator", "Lesson 1", "Body", 100L, setOf(1L, 2L)))
    }

    @Test
    fun rejectsInvalidStoredRecordFieldsAndTimestamp() {
        assertEquals(false, isValidStoredDraftRecord(0L, "Tool", "Title", "Body", 100L, emptySet()))
        assertEquals(false, isValidStoredDraftRecord(7L, "Tool", "Title", "Body", -1L, emptySet()))
        assertEquals(false, isValidStoredDraftRecord(7L, " ", "Title", "Body", 100L, emptySet()))
    }

    @Test
    fun rejectsDuplicateStoredIds() {
        assertEquals(false, isValidStoredDraftRecord(7L, "Tool", "Title", "Body", 100L, setOf(7L)))
    }

    @Test
    fun acceptsLocalDraftPayloadWithinLimits() {
        assertEquals(true, isLocalDraftPayloadWithinLimits(5_000_000, 10_000))
        assertEquals(true, isLocalDraftPayloadWithinLimits(0, 0))
    }

    @Test
    fun rejectsLocalDraftPayloadOverEitherLimit() {
        assertEquals(false, isLocalDraftPayloadWithinLimits(5_000_001, 1))
        assertEquals(false, isLocalDraftPayloadWithinLimits(100, 10_001))
        assertEquals(false, isLocalDraftPayloadWithinLimits(-1, 1))
    }

    @Test
    fun acceptsValidBackupRecord() {
        assertNull(validateBackupDraftRecord(8L, "Book Creator", "My Book", "Chapter", 500L, setOf(1L, 2L)))
    }

    @Test
    fun rejectsInvalidBackupTimestampAndDuplicateIds() {
        assertEquals("Project timestamp is invalid", validateBackupDraftRecord(8L, "Tool", "Title", "Body", -1L, emptySet()))
        assertEquals("Project ID is duplicated", validateBackupDraftRecord(8L, "Tool", "Title", "Body", 10L, setOf(8L)))
    }

    @Test
    fun rejectsOversizedBackupFieldsInsteadOfTruncating() {
        assertEquals("Project tool is invalid", validateBackupDraftRecord(8L, "t".repeat(121), "Title", "Body", 10L, emptySet()))
        assertEquals("Project title is invalid", validateBackupDraftRecord(8L, "Tool", "x".repeat(301), "Body", 10L, emptySet()))
    }
    @Test
    fun acceptsValidDraftCollectionForStorage() {
        val records = listOf(
            SavedDraft(1L, "Book Creator", "Book", "Chapter", 10L),
            SavedDraft(2L, "Lesson Creator", "Lesson", "Plan", 20L)
        )
        assertNull(validateDraftCollectionForStorage(records))
    }

    @Test
    fun rejectsDuplicateIdsAndInvalidLocalFieldsBeforeSaving() {
        val duplicateIds = listOf(
            SavedDraft(1L, "Tool", "One", "Body", 10L),
            SavedDraft(1L, "Tool", "Two", "Body", 20L)
        )
        assertEquals("Project ID is duplicated", validateDraftCollectionForStorage(duplicateIds))
        val oversizedTitle = listOf(SavedDraft(2L, "Tool", "x".repeat(301), "Body", 10L))
        assertEquals("Project title is invalid", validateDraftCollectionForStorage(oversizedTitle))
        val negativeTimestamp = listOf(SavedDraft(3L, "Tool", "Title", "Body", -1L))
        assertEquals("Project timestamp is invalid", validateDraftCollectionForStorage(negativeTimestamp))
    }

}
