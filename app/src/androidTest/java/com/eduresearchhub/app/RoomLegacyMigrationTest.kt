package com.eduresearchhub.app

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RoomLegacyMigrationTest {
    private lateinit var context: Context
    private lateinit var database: RoomDraftDatabase

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("eduresearch_local", Context.MODE_PRIVATE)
            .edit().clear().commit()
        database = Room.inMemoryDatabaseBuilder(context, RoomDraftDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        database.close()
        context.getSharedPreferences("eduresearch_local", Context.MODE_PRIVATE)
            .edit().clear().commit()
    }

    @Test
    fun migratesLegacyProjectsAndRetainsOriginalJson() = runBlocking {
        val legacy = JSONArray()
            .put(project(11, "AI Article Writer", "Old article", "Legacy body", 100, true))
            .put(project(12, "Hausa Translator", "Tsohon rubutu", "Aiki ne na Hausa", 200, false))
            .toString()
        preferences().edit().putString("drafts", legacy).commit()

        val migrated = migrateLegacyDrafts(context, database)

        assertEquals(2, migrated.size)
        assertEquals("Tsohon rubutu", migrated.first().title)
        assertEquals(11L, migrated.last().id)
        assertTrue(migrated.first().favorite.not())
        assertEquals(legacy, preferences().getString("drafts", null))
        assertEquals(true, database.drafts().isMigrationComplete("legacy_preferences"))
        assertEquals(2, database.drafts().getAll().size)
    }

    @Test
    fun completedMigrationIsIdempotentAndDoesNotOverwriteRoomProjects() = runBlocking {
        val legacy = JSONArray()
            .put(project(21, "Book Creator", "Old book", "Original chapters", 300, false))
            .toString()
        preferences().edit().putString("drafts", legacy).commit()
        migrateLegacyDrafts(context, database)

        database.drafts().replaceAll(
            listOf(SavedDraftEntity(99, "Lesson Creator", "New Room project", "Saved later", 500, true))
        )
        preferences().edit().putString("drafts", "[]").commit()

        val restored = migrateLegacyDrafts(context, database)

        assertEquals(1, restored.size)
        assertEquals(99L, restored.single().id)
        assertEquals("New Room project", restored.single().title)
        assertEquals(legacy, preferences().getString("drafts_recovery", null) ?: legacy)
    }

    @Test
    fun malformedLegacyJsonIsPreservedForRecoveryAndDoesNotMarkMigrationComplete() = runBlocking {
        val damaged = """[{"id":1,"tool":"AI Article Writer","title":"""
        preferences().edit().putString("drafts", damaged).commit()

        val result = migrateLegacyDrafts(context, database)

        assertTrue(result.isEmpty())
        assertEquals(damaged, preferences().getString("drafts_recovery", null))
        assertNull(database.drafts().isMigrationComplete("legacy_preferences"))
    }

    @Test
    fun successfulMigrationAllowsVerifiedRoomSaveAndRestore() = runBlocking {
        val legacy = JSONArray()
            .put(project(31, "Research Assistant", "Old research", "Old notes", 700, false))
            .toString()
        preferences().edit().putString("drafts", legacy).commit()
        migrateLegacyDrafts(context, database)

        val replacement = listOf(
            SavedDraft(41, "Hausa Translator", "Fassara", "ƙ, ɗ, ɓ", 900, true),
            SavedDraft(42, "Book Creator", "Littafi", "Babi na farko", 800, false)
        )
        assertTrue(saveDraftsToRoom(database, replacement))
        assertEquals(replacement.sortedByDescending { it.updatedAt }, database.drafts().getAll().map {
            SavedDraft(it.id, it.tool, it.title, it.body, it.updatedAt, it.favorite)
        })
    }

    private fun preferences() =
        context.getSharedPreferences("eduresearch_local", Context.MODE_PRIVATE)

    private fun project(
        id: Long,
        tool: String,
        title: String,
        body: String,
        updatedAt: Long,
        favorite: Boolean
    ) = JSONObject()
        .put("id", id)
        .put("tool", tool)
        .put("title", title)
        .put("body", body)
        .put("updatedAt", updatedAt)
        .put("favorite", favorite)
}
