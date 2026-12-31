package com.eduresearchhub.app

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Entity(tableName = "saved_drafts")
data class SavedDraftEntity(
    @PrimaryKey val id: Long,
    val tool: String,
    val title: String,
    val body: String,
    val updatedAt: Long,
    val favorite: Boolean
)

@Dao
abstract class SavedDraftDao {
    @Query("SELECT * FROM saved_drafts ORDER BY updatedAt DESC")
    abstract suspend fun getAll(): List<SavedDraftEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertAll(items: List<SavedDraftEntity>)

    @Query("DELETE FROM saved_drafts")
    abstract suspend fun deleteAll()

    @Transaction
    open suspend fun replaceAll(items: List<SavedDraftEntity>) {
        deleteAll()
        if (items.isNotEmpty()) insertAll(items)
    }
}

@Database(entities = [SavedDraftEntity::class], version = 1, exportSchema = false)
abstract class RoomDraftDatabase : RoomDatabase() {
    abstract fun drafts(): SavedDraftDao()

    companion object {
        @Volatile private var INSTANCE: RoomDraftDatabase? = null
        fun get(context: Context): RoomDraftDatabase = INSTANCE ?: synchronized(this) {
            INSTANCE ?: Room.databaseBuilder(context.applicationContext, RoomDraftDatabase::class.java, "eduresearch-hub.db")
                .build().also { INSTANCE = it }
        }
    }
}

private fun SavedDraftEntity.toDraft() = SavedDraft(id, tool, title, body, updatedAt, favorite)
private fun SavedDraft.toEntity() = SavedDraftEntity(id, tool, title, body, updatedAt, favorite)

suspend fun migrateLegacyDrafts(context: Context, database: RoomDraftDatabase): List<SavedDraft> =
    withContext(Dispatchers.IO) {
        val preferences = context.getSharedPreferences("eduresearch_local", Context.MODE_PRIVATE)
        val dao = database.drafts()
        if (preferences.getBoolean("room_migration_complete", false)) return@withContext dao.getAll().map { it.toDraft() }

        // loadDrafts also preserves a recovery copy if the old JSON is damaged.
        val legacy = loadDrafts(context)
        dao.replaceAll(legacy.map { it.toEntity() })
        val stored = dao.getAll()
        val verified = stored.size == legacy.size &&
            stored.map { it.id }.toSet() == legacy.map { it.id }.toSet() &&
            stored.all { row -> legacy.any { item -> item.id == row.id && item.tool == row.tool &&
                item.title == row.title && item.body == row.body && item.updatedAt == row.updatedAt &&
                item.favorite == row.favorite } }

        if (verified && preferences.edit().putBoolean("room_migration_complete", true).commit()) {
            stored.map { it.toDraft() }
        } else {
            // Keep the flag unset and the original preferences untouched for safe retry.
            legacy
        }
    }

suspend fun saveDraftsToRoom(database: RoomDraftDatabase, drafts: List<SavedDraft>): Boolean =
    withContext(Dispatchers.IO) {
        if (validateDraftCollectionForStorage(drafts) != null) return@withContext false
        val estimated = drafts.sumOf { estimateDraftJsonChars(it.tool, it.title, it.body) }
        if (!canStoreDraftCollection(drafts.size, estimated)) return@withContext false
        try {
            val dao = database.drafts()
            dao.replaceAll(drafts.map { it.toEntity() })
            val stored = dao.getAll()
            stored.size == drafts.size && stored.all { row ->
                drafts.any { item -> item.id == row.id && item.tool == row.tool && item.title == row.title &&
                    item.body == row.body && item.updatedAt == row.updatedAt && item.favorite == row.favorite }
            }
        } catch (_: Exception) { false }
    }
