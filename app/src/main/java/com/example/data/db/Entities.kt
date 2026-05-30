package com.example.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "cards")
data class CardEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val front: String,
    val back: String,
    val codeSnippet: String?,
    val language: String?,
    val deckName: String = "Default",
    // SM-2 values
    val repetitions: Int = 0,
    val interval: Int = 0, // in days
    val easeFactor: Float = 2.5f,
    val nextReviewDate: Long = 0, // epoch millis
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "courses")
data class CourseEntity(
    @PrimaryKey val id: String,
    val title: String,
    val isLocal: Boolean,
    val sourcePath: String, // Local folder name or Google Drive Tree URI
    val chapterCount: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)
