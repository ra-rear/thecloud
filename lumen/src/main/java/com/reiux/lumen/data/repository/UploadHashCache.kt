package com.reiux.lumen.data.repository

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.reiux.lumen.util.LumenLogger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

data class CachedMediaCounts(
    val photos: Int,
    val videos: Int,
    val other: Int
) {
    val total: Int get() = photos + videos + other
}

class UploadHashCache(context: Context) : SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(CREATE_FILE_HASHES_V2_SQL)
        db.execSQL(CREATE_FILE_HASHES_ACC_INDEX_SQL)
        db.execSQL(CREATE_PENDING_QUEUE_SQL)
        db.execSQL(CREATE_PENDING_QUEUE_INDEX_SQL)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Forward-only fall-through migration: never DROP file_hashes so dedup cache survives updates.
        if (oldVersion < 2) {
            migrateV1ToV2(db)
        }
    }

    private fun migrateV1ToV2(db: SQLiteDatabase) {
        val existingCols = mutableSetOf<String>()
        db.rawQuery("PRAGMA table_info(file_hashes)", null).use { cursor ->
            while (cursor.moveToNext()) {
                existingCols.add(cursor.getString(1).lowercase(Locale.ROOT))
            }
        }
        if ("media_type" !in existingCols) {
            db.execSQL("ALTER TABLE file_hashes ADD COLUMN media_type TEXT NOT NULL DEFAULT 'UNKNOWN'")
        }
        if ("source_kind" !in existingCols) {
            db.execSQL("ALTER TABLE file_hashes ADD COLUMN source_kind TEXT NOT NULL DEFAULT 'UPLOADED'")
        }
        db.execSQL(CREATE_FILE_HASHES_ACC_INDEX_SQL)
        db.execSQL(CREATE_PENDING_QUEUE_SQL)
        db.execSQL(CREATE_PENDING_QUEUE_INDEX_SQL)
        LumenLogger.i(TAG) { "Migrated UploadHashCache schema v1 -> v2 preserving existing hashes" }
    }

    suspend fun get(accountEmail: String, sha1B64: String, fileSize: Long): String? = withContext(Dispatchers.IO) {
        val normalizedEmail = accountEmail.trim().lowercase(Locale.ROOT)
        if (normalizedEmail.isEmpty() || sha1B64.isBlank()) return@withContext null
        try {
            readableDatabase.rawQuery(
                "SELECT media_key FROM file_hashes WHERE LOWER(account_email) = ? AND sha1_b64 = ? AND file_size = ?",
                arrayOf(normalizedEmail, sha1B64, fileSize.toString())
            ).use { cursor ->
                if (cursor.moveToFirst()) {
                    return@withContext cursor.getString(0)
                }
            }
            // Fallback: match by account and SHA-1 hash alone if file size metadata differs
            readableDatabase.rawQuery(
                "SELECT media_key FROM file_hashes WHERE LOWER(account_email) = ? AND sha1_b64 = ?",
                arrayOf(normalizedEmail, sha1B64)
            ).use { cursor ->
                if (cursor.moveToFirst()) {
                    cursor.getString(0)
                } else null
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            LumenLogger.w(TAG) { "UploadHashCache.get failed: ${e.javaClass.simpleName}: ${e.message}" }
            null
        }
    }

    suspend fun put(
        accountEmail: String,
        sha1B64: String,
        mediaKey: String,
        fileSize: Long,
        mtime: Long,
        mediaType: String = "UNKNOWN",
        sourceKind: String = "UPLOADED"
    ) = withContext(Dispatchers.IO) {
        val normalizedEmail = accountEmail.trim().lowercase(Locale.ROOT)
        if (normalizedEmail.isEmpty() || sha1B64.isBlank() || mediaKey.isBlank()) return@withContext
        try {
            val db = writableDatabase
            db.delete(
                "file_hashes",
                "LOWER(account_email) = ? AND account_email != ? AND sha1_b64 = ? AND file_size = ?",
                arrayOf(normalizedEmail, normalizedEmail, sha1B64, fileSize.toString())
            )
            val values = ContentValues().apply {
                put("account_email", normalizedEmail)
                put("sha1_b64", sha1B64)
                put("media_key", mediaKey)
                put("file_size", fileSize)
                put("mtime", mtime)
                put("created_at", System.currentTimeMillis() / 1000)
                put("media_type", mediaType.ifBlank { "UNKNOWN" }.uppercase(Locale.ROOT))
                put("source_kind", sourceKind.ifBlank { "UPLOADED" }.uppercase(Locale.ROOT))
            }
            db.insertWithOnConflict(
                "file_hashes",
                null,
                values,
                SQLiteDatabase.CONFLICT_REPLACE
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            LumenLogger.w(TAG) { "UploadHashCache.put failed: ${e.javaClass.simpleName}: ${e.message}" }
        }
    }

    suspend fun getCountsByMediaType(accountEmail: String): CachedMediaCounts = withContext(Dispatchers.IO) {
        val normalizedEmail = accountEmail.trim().lowercase(Locale.ROOT)
        if (normalizedEmail.isEmpty()) return@withContext CachedMediaCounts(0, 0, 0)
        try {
            var photos = 0
            var videos = 0
            var other = 0
            readableDatabase.rawQuery(
                "SELECT media_type, COUNT(*) FROM file_hashes WHERE LOWER(account_email) = ? GROUP BY media_type",
                arrayOf(normalizedEmail)
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    val type = cursor.getString(0)?.uppercase(Locale.ROOT) ?: "UNKNOWN"
                    val count = cursor.getInt(1)
                    when (type) {
                        "PHOTO", "IMAGE" -> photos += count
                        "VIDEO" -> videos += count
                        else -> other += count
                    }
                }
            }
            CachedMediaCounts(photos = photos, videos = videos, other = other)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            LumenLogger.w(TAG) { "UploadHashCache.getCountsByMediaType failed: ${e.javaClass.simpleName}" }
            CachedMediaCounts(0, 0, 0)
        }
    }

    suspend fun hasExactMatch(accountEmail: String, sha1B64: String, fileSize: Long): Boolean = withContext(Dispatchers.IO) {
        val normalizedEmail = accountEmail.trim().lowercase(Locale.ROOT)
        if (normalizedEmail.isEmpty() || sha1B64.isBlank() || fileSize <= 0L) return@withContext false
        try {
            readableDatabase.rawQuery(
                "SELECT 1 FROM file_hashes WHERE LOWER(account_email) = ? AND sha1_b64 = ? AND file_size = ? LIMIT 1",
                arrayOf(normalizedEmail, sha1B64, fileSize.toString())
            ).use { cursor ->
                cursor.moveToFirst()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            LumenLogger.w(TAG) { "UploadHashCache.hasExactMatch failed: ${e.javaClass.simpleName}" }
            false
        }
    }

    suspend fun deleteForAccount(accountEmail: String): Unit = withContext(Dispatchers.IO) {
        val normalizedEmail = accountEmail.trim().lowercase(Locale.ROOT)
        if (normalizedEmail.isEmpty()) return@withContext
        try {
            val deletedRows = writableDatabase.delete(
                "file_hashes",
                "LOWER(account_email) = ?",
                arrayOf(normalizedEmail)
            )
            LumenLogger.i(TAG) { "Deleted $deletedRows cached hash entry(s) for account ${LumenLogger.redact(normalizedEmail)}" }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            LumenLogger.w(TAG) { "UploadHashCache.deleteForAccount failed: ${e.javaClass.simpleName}: ${e.message}" }
        }
    }

    companion object {
        private const val TAG = "HashCache"
        private const val DATABASE_NAME = "lumen_hash_cache.db"
        private const val DATABASE_VERSION = 2

        private val CREATE_FILE_HASHES_V2_SQL = """
            CREATE TABLE IF NOT EXISTS file_hashes (
                account_email TEXT NOT NULL,
                sha1_b64 TEXT NOT NULL,
                media_key TEXT NOT NULL,
                file_size INTEGER NOT NULL,
                mtime INTEGER NOT NULL,
                created_at INTEGER NOT NULL,
                media_type TEXT NOT NULL DEFAULT 'UNKNOWN',
                source_kind TEXT NOT NULL DEFAULT 'UPLOADED',
                PRIMARY KEY (account_email, sha1_b64, file_size)
            );
        """.trimIndent()

        private const val CREATE_FILE_HASHES_ACC_INDEX_SQL =
            "CREATE INDEX IF NOT EXISTS idx_file_hashes_acc ON file_hashes(account_email COLLATE NOCASE);"

        private val CREATE_PENDING_QUEUE_SQL = """
            CREATE TABLE IF NOT EXISTS pending_queue (
                id TEXT PRIMARY KEY,
                account_email TEXT,
                payload_json TEXT NOT NULL,
                created_at INTEGER NOT NULL
            );
        """.trimIndent()

        private const val CREATE_PENDING_QUEUE_INDEX_SQL =
            "CREATE INDEX IF NOT EXISTS idx_pending_queue_acc ON pending_queue(account_email COLLATE NOCASE);"
    }
}
