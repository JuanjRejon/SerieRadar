package com.juanjoserejon.serieradar.data.local.room

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "search_cache")
internal data class SearchCacheEntity(
    @PrimaryKey val query: String,
    val updatedAtMillis: Long,
)
