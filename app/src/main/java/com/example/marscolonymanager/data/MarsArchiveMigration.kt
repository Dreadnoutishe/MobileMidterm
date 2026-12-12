package com.example.marscolonymanager.data

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

internal val MigrateArchiveFrom1To2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS mars_photos (
                id TEXT NOT NULL PRIMARY KEY,
                title TEXT NOT NULL,
                description TEXT,
                date TEXT,
                credit TEXT NOT NULL,
                thumbnailUrl TEXT,
                archiveRank INTEGER
            )
        """.trimIndent())
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS archive_refresh (
                id INTEGER NOT NULL PRIMARY KEY,
                lastAttemptAt INTEGER NOT NULL,
                lastSuccessAt INTEGER,
                lastError TEXT
            )
        """.trimIndent())
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS field_notes (
                userId TEXT NOT NULL,
                photoId TEXT NOT NULL,
                note TEXT NOT NULL,
                savedAt INTEGER NOT NULL,
                PRIMARY KEY (userId, photoId),
                FOREIGN KEY (photoId) REFERENCES mars_photos(id) ON UPDATE NO ACTION ON DELETE CASCADE
            )
        """.trimIndent())
        db.execSQL("CREATE INDEX IF NOT EXISTS index_field_notes_photoId ON field_notes(photoId)")
    }
}
