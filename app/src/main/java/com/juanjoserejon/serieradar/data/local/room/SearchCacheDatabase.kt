package com.juanjoserejon.serieradar.data.local.room

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [SearchCacheEntity::class, SearchCacheResultEntity::class],
    version = 2,
    exportSchema = false,
)
internal abstract class SearchCacheDatabase : RoomDatabase() {
    abstract fun searchCacheDao(): SearchCacheDao
}
