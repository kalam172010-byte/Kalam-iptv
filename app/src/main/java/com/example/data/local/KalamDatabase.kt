package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        ChannelEntity::class,
        ChannelUserStateEntity::class,
        LocalMediaEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class KalamDatabase : RoomDatabase() {

    abstract fun channelDao(): ChannelDao
    abstract fun localMediaDao(): LocalMediaDao

    companion object {
        @Volatile
        private var INSTANCE: KalamDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE channels ADD COLUMN userAgent TEXT")
                db.execSQL("ALTER TABLE channels ADD COLUMN referrer TEXT")
                // Clear any previously mis-cached raw .m3u entry so fresh playlist loads cleanly
                db.execSQL("DELETE FROM channels WHERE LOWER(streamUrl) LIKE '%.m3u'")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS local_media (
                        id TEXT NOT NULL PRIMARY KEY,
                        uriString TEXT NOT NULL,
                        title TEXT NOT NULL,
                        subtitle TEXT NOT NULL,
                        mediaTypeKey TEXT NOT NULL,
                        mimeType TEXT NOT NULL,
                        durationMs INTEGER NOT NULL,
                        sizeBytes INTEGER NOT NULL,
                        addedAt INTEGER NOT NULL,
                        lastPlayedAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): KalamDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    KalamDatabase::class.java,
                    "kalam_iptv.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
