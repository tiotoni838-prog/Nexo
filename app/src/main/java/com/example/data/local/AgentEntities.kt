package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "agent_runs")
data class AgentRunEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val goal: String,
    val status: String, // RUNNING, COMPLETED, FAILED, CANCELLED
    val summary: String = "",
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "agent_steps")
data class AgentStepEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val runId: Long,
    val stepIndex: Int,
    val title: String,
    val toolType: String, // WEB_SEARCH, WEB_READ, ANALYSIS, BUILD_ARTIFACT, CREATE_VIDEO_PROJECT
    val instruction: String,
    val status: String, // PENDING, RUNNING, COMPLETED, FAILED
    val outputText: String = "",
    val sourcesJson: String = "[]",
    val relatedProjectId: Long? = null,
)

@Entity(tableName = "artifacts")
data class ArtifactEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val runId: Long? = null,
    val title: String,
    val fileName: String,
    val mimeType: String, // text/html, text/markdown, text/plain
    val filePath: String,
    val previewSnippet: String,
    val createdAt: Long = System.currentTimeMillis(),
)
