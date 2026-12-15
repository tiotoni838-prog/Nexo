package com.example.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.data.local.AppDatabase
import com.example.data.local.SettingsPreferences
import com.example.data.remote.AutonomousAgentEngine
import com.example.data.remote.GeminiApiClient
import com.example.data.remote.WebFetchTool
import com.example.data.repository.StudioRepository
import com.example.media.ThumbnailGenerator
import com.example.media.VideoExportManager
import com.example.media.VoiceNarrationManager
import com.example.updates.AppUpdateCoordinator

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    private val database = AppDatabase.getInstance(appContext)
    private val dao = database.studioDao()
    private val preferences = SettingsPreferences(appContext)
    private val geminiApiClient = GeminiApiClient()
    private val webFetchTool = WebFetchTool()
    val thumbnailGenerator = ThumbnailGenerator(appContext)
    val appUpdateCoordinator = AppUpdateCoordinator(appContext)

    val repository = StudioRepository(
        dao = dao,
        preferences = preferences,
        geminiApiClient = geminiApiClient,
        thumbnailGenerator = thumbnailGenerator,
    )

    val videoExportManager = VideoExportManager(appContext)
    val voiceNarrationManager = VoiceNarrationManager(appContext)

    val agentEngine = AutonomousAgentEngine(
        context = appContext,
        dao = dao,
        preferences = preferences,
        geminiApiClient = geminiApiClient,
        webFetchTool = webFetchTool,
        thumbnailGenerator = thumbnailGenerator,
        videoExportManager = videoExportManager,
    )

    fun studioViewModelFactory(): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return when {
                modelClass.isAssignableFrom(StudioViewModel::class.java) ->
                    StudioViewModel(repository, videoExportManager, voiceNarrationManager, thumbnailGenerator) as T
                modelClass.isAssignableFrom(CopilotViewModel::class.java) ->
                    CopilotViewModel(repository, videoExportManager) as T
                modelClass.isAssignableFrom(SettingsViewModel::class.java) ->
                    SettingsViewModel(repository, voiceNarrationManager, appUpdateCoordinator) as T
                modelClass.isAssignableFrom(AgentViewModel::class.java) ->
                    AgentViewModel(dao, agentEngine, geminiApiClient) as T
                else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
            }
        }
    }
}
