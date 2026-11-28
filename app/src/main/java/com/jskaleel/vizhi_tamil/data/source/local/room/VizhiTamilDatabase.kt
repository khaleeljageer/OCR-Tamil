package com.jskaleel.vizhi_tamil.data.source.local.room

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.jskaleel.vizhi_tamil.data.source.local.room.dao.RecentScanDao
import com.jskaleel.vizhi_tamil.data.source.local.room.entity.RecentScan

@Database(entities = [RecentScan::class], version = 3, exportSchema = false)
abstract class VizhiTamilDatabase : RoomDatabase() {
    abstract fun recentScanDao(): RecentScanDao

    companion object {
        /** Adds per-page PDF data. Existing scans keep their history (single-page layout). */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE recent_scan ADD COLUMN is_pdf INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE recent_scan ADD COLUMN page_images TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE recent_scan ADD COLUMN page_ranges TEXT NOT NULL DEFAULT ''")
            }
        }
    }
}
