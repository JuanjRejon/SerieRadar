package com.juanjoserejon.serieradar.data.local.room

import androidx.room.Entity
import androidx.room.ForeignKey

@Entity(
    tableName = "search_cache_results",
    primaryKeys = ["query", "position"],
    foreignKeys = [
        ForeignKey(
            entity = SearchCacheEntity::class,
            parentColumns = ["query"],
            childColumns = ["query"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
internal data class SearchCacheResultEntity(
    val query: String,
    val position: Int,
    val id: Int,
    val name: String,
    val premiereYear: Int?,
)
