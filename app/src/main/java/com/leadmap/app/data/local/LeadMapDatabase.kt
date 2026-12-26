package com.leadmap.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [SavedLeadEntity::class, CachedPlaceEntity::class],
    version = 1,
    exportSchema = true
)
abstract class LeadMapDatabase : RoomDatabase() {
    abstract fun savedLeadDao(): SavedLeadDao
    abstract fun cachedPlaceDao(): CachedPlaceDao

    companion object {
        const val DATABASE_NAME = "leadmap_db"
    }
}
