package com.aistudio.mazcoloringworld.kxmpzq.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "saved_drawings")
data class SavedDrawingEntity(
    @PrimaryKey val id: String,
    val pageId: String,
    val categoryId: String,
    val sourceAssetPath: String,
    val titleEn: String,
    val titleAr: String,
    val thumbnailPath: String,
    val colorLayerPath: String,
    val strokeLayerPath: String,
    val width: Int,
    val height: Int,
    val status: String,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
)
