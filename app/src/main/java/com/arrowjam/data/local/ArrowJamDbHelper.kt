package com.arrowjam.data.local

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/**
 * Persistence contract for storing and querying player level completion stats.
 */
interface LevelDao {
    fun getProgress(levelId: Int): LevelProgressEntity?
    fun getAllProgress(): List<LevelProgressEntity>
    fun saveProgress(entity: LevelProgressEntity)
    fun getTotalStars(): Int
    fun getCompletedCount(): Int
}

/**
 * SQLite-backed implementation of [LevelDao] managing the `level_progress` table.
 */
class ArrowJamDbHelper(context: Context) : SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION), LevelDao {

    companion object {
        const val DATABASE_NAME: String = "arrow_jam.db"
        const val DATABASE_VERSION: Int = 1

        const val TABLE_PROGRESS: String = "level_progress"
        const val COL_LEVEL_ID: String = "level_id"
        const val COL_COMPLETED: String = "completed"
        const val COL_STARS: String = "stars"
        const val COL_BEST_TIME: String = "best_time"
        const val COL_BEST_MOVES: String = "best_moves"
    }

    override fun onCreate(db: SQLiteDatabase) {
        val createTable = """
            CREATE TABLE $TABLE_PROGRESS (
                $COL_LEVEL_ID INTEGER PRIMARY KEY,
                $COL_COMPLETED INTEGER NOT NULL DEFAULT 0,
                $COL_STARS INTEGER NOT NULL DEFAULT 0,
                $COL_BEST_TIME INTEGER,
                $COL_BEST_MOVES INTEGER
            )
        """.trimIndent()
        db.execSQL(createTable)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE_PROGRESS")
        onCreate(db)
    }

    /** Returns the saved progress row for [levelId], or `null` if not yet recorded. */
    override fun getProgress(levelId: Int): LevelProgressEntity? {
        val db = readableDatabase
        val cursor = db.query(
            TABLE_PROGRESS,
            null,
            "$COL_LEVEL_ID = ?",
            arrayOf(levelId.toString()),
            null,
            null,
            null
        )
        return cursor.use {
            if (it.moveToFirst()) it.toLevelProgressEntity() else null
        }
    }

    /** Returns all saved progress entries ordered by ascending level ID. */
    override fun getAllProgress(): List<LevelProgressEntity> {
        val db = readableDatabase
        val list = mutableListOf<LevelProgressEntity>()
        val cursor = db.query(TABLE_PROGRESS, null, null, null, null, null, "$COL_LEVEL_ID ASC")
        cursor.use {
            while (it.moveToNext()) {
                list.add(it.toLevelProgressEntity())
            }
        }
        return list
    }

    private fun Cursor.toLevelProgressEntity(): LevelProgressEntity {
        val bestTimeCol = getColumnIndexOrThrow(COL_BEST_TIME)
        val bestMovesCol = getColumnIndexOrThrow(COL_BEST_MOVES)
        return LevelProgressEntity(
            levelId = getInt(getColumnIndexOrThrow(COL_LEVEL_ID)),
            completed = getInt(getColumnIndexOrThrow(COL_COMPLETED)) == 1,
            stars = getInt(getColumnIndexOrThrow(COL_STARS)),
            bestTimeSeconds = if (isNull(bestTimeCol)) null else getLong(bestTimeCol),
            bestMoves = if (isNull(bestMovesCol)) null else getInt(bestMovesCol)
        )
    }

    /**
     * Upserts progress for [entity.levelId], keeping best stars, lowest moves/time, and sticky completion state.
     */
    override fun saveProgress(entity: LevelProgressEntity) {
        val db = writableDatabase
        val existing = getProgress(entity.levelId)

        val bestStars = if (existing != null) maxOf(existing.stars, entity.stars) else entity.stars
        val bestTime = when {
            existing?.bestTimeSeconds == null -> entity.bestTimeSeconds
            entity.bestTimeSeconds == null -> existing.bestTimeSeconds
            else -> minOf(existing.bestTimeSeconds, entity.bestTimeSeconds)
        }
        val bestMoves = when {
            existing?.bestMoves == null -> entity.bestMoves
            entity.bestMoves == null -> existing.bestMoves
            else -> minOf(existing.bestMoves, entity.bestMoves)
        }

        val values = ContentValues().apply {
            put(COL_LEVEL_ID, entity.levelId)
            put(COL_COMPLETED, if (entity.completed || (existing?.completed == true)) 1 else 0)
            put(COL_STARS, bestStars)
            put(COL_BEST_TIME, bestTime)
            put(COL_BEST_MOVES, bestMoves)
        }

        db.insertWithOnConflict(TABLE_PROGRESS, null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    /** Returns the sum of earned stars across all recorded levels. */
    override fun getTotalStars(): Int {
        val db = readableDatabase
        val cursor = db.rawQuery("SELECT SUM($COL_STARS) FROM $TABLE_PROGRESS", null)
        return cursor.use {
            if (it.moveToFirst() && !it.isNull(0)) it.getInt(0) else 0
        }
    }

    /** Returns the total number of levels marked completed. */
    override fun getCompletedCount(): Int {
        val db = readableDatabase
        val cursor = db.rawQuery("SELECT COUNT(*) FROM $TABLE_PROGRESS WHERE $COL_COMPLETED = 1", null)
        return cursor.use {
            if (it.moveToFirst() && !it.isNull(0)) it.getInt(0) else 0
        }
    }
}
