package com.eduresearchhub.app

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray

@Entity(tableName = "saved_drafts")
data class SavedDraftEntity(
    @PrimaryKey val id: Long,
    val tool: String,
    val title: String,
    val body: String,
    val updatedAt: Long,
    val favorite: Boolean
)

@Entity(tableName = "app_migrations")
data class MigrationStateEntity(
    @PrimaryKey val migrationKey: String,
    val completed: Boolean
)

@Dao
abstract class SavedDraftDao {
    @Query("SELECT * FROM saved_drafts ORDER BY updatedAt DESC")
    abstract suspend fun getAll(): List<SavedDraftEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertAll(items: List<SavedDraftEntity>)

    @Query("DELETE FROM saved_drafts")
    abstract suspend fun deleteAll()

    @Query("SELECT completed FROM app_migrations WHERE migrationKey = :key LIMIT 1")
    abstract suspend fun isMigrationComplete(key: String): Boolean?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun setMigrationState(state: MigrationStateEntity)

    @Transaction
    open suspend fun replaceAll(items: List<SavedDraftEntity>) {
        deleteAll()
        if (items.isNotEmpty()) insertAll(items)
    }

    /** The marker and imported rows commit together, so interrupted migrations safely retry. */
    @Transaction
    open suspend fun migrateLegacy(items: List<SavedDraftEntity>) {
        deleteAll()
        if (items.isNotEmpty()) insertAll(items)
        val stored = getAll()
        check(stored.size == items.size && stored.toSet() == items.toSet()) {
            "Legacy project migration verification failed"
        }
        setMigrationState(MigrationStateEntity("legacy_preferences", true))
    }
}

@Database(entities = [SavedDraftEntity::class, MigrationStateEntity::class], version = 1, exportSchema = false)
abstract class RoomDraftDatabase : RoomDatabase() {
    abstract fun drafts(): SavedDraftDao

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

/**
 * Imports the previous SharedPreferences store once. The old JSON is retained as a
 * recovery source; the Room migration marker is written in the same DB transaction.
 */
suspend fun migrateLegacyDrafts(context: Context, database: RoomDraftDatabase): List<SavedDraft> =
    withContext(Dispatchers.IO) {
        val dao = database.drafts()
        try {
            if (dao.isMigrationComplete("legacy_preferences") == true) {
                return@withContext dao.getAll().map { it.toDraft() }
            }
            // Validate the JSON container before accepting loadDrafts' safe empty fallback.
            // Otherwise malformed legacy JSON could be mistaken for a legitimate empty store.
            val preferences = context.getSharedPreferences("eduresearch_local", Context.MODE_PRIVATE)
            val raw = preferences.getString("drafts", "[]") ?: "[]"
            check(isLocalDraftPayloadWithinLimits(raw.length, 0)) {
                "Legacy projects exceed the supported recovery limits"
            }
            val legacyArray = JSONArray(raw)
            check(isLocalDraftPayloadWithinLimits(raw.length, legacyArray.length())) {
                "Legacy project count exceeds the supported recovery limits"
            }
            val legacy = loadDrafts(context)
            dao.migrateLegacy(legacy.map { it.toEntity() })
            dao.getAll().map { it.toDraft() }
        } catch (_: Exception) {
            // A database error must never prevent access to preserved legacy projects.
            loadDrafts(context)
        }
    }

/** Atomically replaces projects and verifies the committed rows. */
suspend fun saveDraftsToRoom(database: RoomDraftDatabase, drafts: List<SavedDraft>): Boolean =
    withContext(Dispatchers.IO) {
        if (validateDraftCollectionForStorage(drafts) != null) return@withContext false
        val estimated = drafts.sumOf { estimateDraftJsonChars(it.tool, it.title, it.body) }
        if (!canStoreDraftCollection(drafts.size, estimated)) return@withContext false
        try {
            val dao = database.drafts()
            if (dao.isMigrationComplete("legacy_preferences") != true) return@withContext false
            dao.replaceAll(drafts.map { it.toEntity() })
            val stored = dao.getAll()
            stored.size == drafts.size && stored.toSet() == drafts.map { it.toEntity() }.toSet()
        } catch (_: Exception) { false }
    }
