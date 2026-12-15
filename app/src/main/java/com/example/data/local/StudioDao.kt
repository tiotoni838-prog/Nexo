package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface StudioDao {
    @Query("SELECT * FROM projects ORDER BY updatedAt DESC")
    fun observeAllProjects(): Flow<List<ProjectEntity>>

    @Query("SELECT * FROM projects WHERE id = :projectId")
    fun observeProjectById(projectId: Long): Flow<ProjectEntity?>

    @Query("SELECT * FROM projects WHERE id = :projectId")
    suspend fun getProjectById(projectId: Long): ProjectEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProject(project: ProjectEntity): Long

    @Update
    suspend fun updateProject(project: ProjectEntity)

    @Query("DELETE FROM projects WHERE id = :projectId")
    suspend fun deleteProjectById(projectId: Long)

    @Query("SELECT * FROM chat_messages ORDER BY timestamp ASC")
    fun observeAllMessages(): Flow<List<ChatMessageEntity>>

    @Query("SELECT * FROM chat_messages ORDER BY timestamp ASC")
    suspend fun getAllMessagesSnapshot(): List<ChatMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: ChatMessageEntity): Long

    @Query("DELETE FROM chat_messages")
    suspend fun clearAllMessages()

    // Autonomous Agent Runs, Steps & Artifacts
    @Query("SELECT * FROM agent_runs ORDER BY createdAt DESC")
    fun observeAllAgentRuns(): Flow<List<AgentRunEntity>>

    @Query("SELECT * FROM agent_runs WHERE id = :runId")
    suspend fun getAgentRunById(runId: Long): AgentRunEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAgentRun(run: AgentRunEntity): Long

    @Update
    suspend fun updateAgentRun(run: AgentRunEntity)

    @Query("DELETE FROM agent_runs WHERE id = :runId")
    suspend fun deleteAgentRun(runId: Long)

    @Query("SELECT * FROM agent_steps WHERE runId = :runId ORDER BY stepIndex ASC")
    fun observeStepsForRun(runId: Long): Flow<List<AgentStepEntity>>

    @Query("SELECT * FROM agent_steps WHERE runId = :runId ORDER BY stepIndex ASC")
    suspend fun getStepsForRunSnapshot(runId: Long): List<AgentStepEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAgentStep(step: AgentStepEntity): Long

    @Update
    suspend fun updateAgentStep(step: AgentStepEntity)

    @Query("DELETE FROM agent_steps WHERE runId = :runId")
    suspend fun deleteStepsForRun(runId: Long)

    @Query("SELECT * FROM artifacts ORDER BY createdAt DESC")
    fun observeAllArtifacts(): Flow<List<ArtifactEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertArtifact(artifact: ArtifactEntity): Long

    @Query("DELETE FROM artifacts WHERE id = :artifactId")
    suspend fun deleteArtifact(artifactId: Long)
}
