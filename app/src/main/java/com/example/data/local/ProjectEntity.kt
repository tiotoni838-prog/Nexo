package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val topicPrompt: String = "",
    val sourceVideoUri: String? = null,
    val videoDurationMs: Long = 0L,
    val trimStartMs: Long = 0L,
    val trimEndMs: Long = 0L,
    val aspectRatio: String = "16:9",
    val removeAudio: Boolean = false,
    val playbackSpeed: Float = 1.0f,
    val youtubeTitle: String = "",
    val youtubeDescription: String = "",
    val youtubeTags: String = "",
    val narrationScript: String = "",
    val thumbnailConcept: String = "",
    val thumbnailPath: String? = null,
    val aiEditSummary: String = "",
    val monetizationPrepared: Boolean = false,
    val exportedFilePath: String? = null,
    val updatedAt: Long = System.currentTimeMillis(),
)
