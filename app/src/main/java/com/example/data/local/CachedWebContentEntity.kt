package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "cached_web_content")
data class CachedWebContentEntity(
    @PrimaryKey
    val url: String,
    val title: String,
    val content: String,
    val contentType: String, // "RECIPE_TXT", "RECIPES_JSON", "HTML_PAGE", "STOCK_TXT"
    val timestamp: Long = System.currentTimeMillis()
)
