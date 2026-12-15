package com.example.ui.viewmodel

import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.browser.ChromeLauncher
import com.example.data.local.AgentRunEntity
import com.example.data.local.AgentStepEntity
import com.example.data.local.ArtifactEntity
import com.example.data.local.StudioDao
import com.example.data.remote.AutonomousAgentEngine
import com.example.data.remote.GeminiApiClient
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class BrowserTabState(
    val id: Long,
    val title: String,
    val url: String,
    val requestVersion: Long = 0L,
)

sealed interface BrowserAnalysisState {
    data object Idle : BrowserAnalysisState
    data object Loading : BrowserAnalysisState
    data class Result(val title: String, val url: String, val markdown: String) : BrowserAnalysisState
    data class Error(val message: String) : BrowserAnalysisState
}

@OptIn(ExperimentalCoroutinesApi::class)
class AgentViewModel(
    private val dao: StudioDao,
    private val agentEngine: AutonomousAgentEngine,
    private val geminiApiClient: GeminiApiClient,
) : ViewModel() {

    val runs: StateFlow<List<AgentRunEntity>> = dao.observeAllAgentRuns()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val artifacts: StateFlow<List<ArtifactEntity>> = dao.observeAllArtifacts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedRunId = MutableStateFlow<Long?>(null)
    val selectedRunId: StateFlow<Long?> = _selectedRunId.asStateFlow()

    val activeSteps: StateFlow<List<AgentStepEntity>> = _selectedRunId
        .filterNotNull()
        .flatMapLatest { id -> dao.observeStepsForRun(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _isRunning = MutableStateFlow(false)
    val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

    private val _selectedSubTab = MutableStateFlow(0)
    val selectedSubTab: StateFlow<Int> = _selectedSubTab.asStateFlow()

    private val _attachedMediaUri = MutableStateFlow<String?>(null)
    val attachedMediaUri: StateFlow<String?> = _attachedMediaUri.asStateFlow()

    private val _attachedMediaIsVideo = MutableStateFlow(false)
    val attachedMediaIsVideo: StateFlow<Boolean> = _attachedMediaIsVideo.asStateFlow()

    private var nextTabId = 2L
    private val _browserTabs = MutableStateFlow(
        listOf(BrowserTabState(id = 1L, title = "Inicio Chrome", url = com.example.ui.screens.AETHER_CHROME_HOME, requestVersion = 1L))
    )
    val browserTabs: StateFlow<List<BrowserTabState>> = _browserTabs.asStateFlow()

    private val _activeBrowserTabId = MutableStateFlow(1L)
    val activeBrowserTabId: StateFlow<Long> = _activeBrowserTabId.asStateFlow()

    private val _desktopMode = MutableStateFlow(false)
    val desktopMode: StateFlow<Boolean> = _desktopMode.asStateFlow()

    private val _browserAnalysisState = MutableStateFlow<BrowserAnalysisState>(BrowserAnalysisState.Idle)
    val browserAnalysisState: StateFlow<BrowserAnalysisState> = _browserAnalysisState.asStateFlow()

    val isAiKeyConfigured: Boolean
        get() = geminiApiClient.isApiKeyConfigured()

    private var activeJob: Job? = null

    fun selectSubTab(index: Int) {
        _selectedSubTab.value = index.coerceIn(0, 2)
    }

    fun selectRun(runId: Long) {
        _selectedRunId.value = runId
    }

    fun startNewMissionView() {
        if (!_isRunning.value) {
            _selectedRunId.value = null
        }
    }

    fun attachMedia(uriString: String?, isVideo: Boolean) {
        _attachedMediaUri.value = uriString
        _attachedMediaIsVideo.value = isVideo
    }

    fun startAutonomousGoal(goal: String, continueActiveRun: Boolean = false) {
        val trimmed = goal.trim()
        val mediaUri = _attachedMediaUri.value
        val isVideo = _attachedMediaIsVideo.value
        if ((trimmed.isEmpty() && mediaUri == null) || _isRunning.value) return

        val effectiveGoal = trimmed.ifEmpty {
            if (isVideo) "Analiza y edita este video completo, genera miniatura 1280x720 y prepáralo para YouTube."
            else "Analiza esta imagen en profundidad y propón mejoras estratégicas."
        }
        val continueId = if (continueActiveRun) _selectedRunId.value else null
        _attachedMediaUri.value = null
        _attachedMediaIsVideo.value = false

        activeJob?.cancel()
        activeJob = viewModelScope.launch {
            _isRunning.value = true
            try {
                agentEngine.executeGoal(
                    goal = effectiveGoal,
                    attachedMediaUri = mediaUri,
                    isVideoAttachment = isVideo,
                    continueRunId = continueId,
                ) { createdRunId ->
                    _selectedRunId.value = createdRunId
                }
            } catch (e: CancellationException) {
                throw e
            } finally {
                _isRunning.value = false
            }
        }
    }

    fun stopExecution() {
        activeJob?.cancel()
        activeJob = null
        _isRunning.value = false
    }

    fun deleteRun(runId: Long) {
        viewModelScope.launch {
            dao.deleteStepsForRun(runId)
            dao.deleteAgentRun(runId)
            if (_selectedRunId.value == runId) {
                _selectedRunId.value = null
            }
        }
    }

    fun deleteArtifact(artifactId: Long) {
        viewModelScope.launch {
            dao.deleteArtifact(artifactId)
        }
    }

    fun readArtifactText(filePath: String): String = agentEngine.readArtifactText(filePath)

    fun buildArtifactShareIntent(artifact: ArtifactEntity): Intent = agentEngine.buildArtifactShareIntent(artifact)

    fun navigateBrowser(rawUrlOrQuery: String) {
        val target = ChromeLauncher.normalizeUrlOrGoogleSearch(rawUrlOrQuery)
        val activeId = _activeBrowserTabId.value
        _browserTabs.value = _browserTabs.value.map { tab ->
            if (tab.id == activeId) {
                tab.copy(url = target, requestVersion = tab.requestVersion + 1L)
            } else {
                tab
            }
        }
    }

    fun goBrowserHome() {
        val activeId = _activeBrowserTabId.value
        _browserTabs.value = _browserTabs.value.map { tab ->
            if (tab.id == activeId) {
                tab.copy(
                    title = "Inicio Chrome",
                    url = com.example.ui.screens.AETHER_CHROME_HOME,
                    requestVersion = tab.requestVersion + 1L,
                )
            } else {
                tab
            }
        }
    }

    fun openUrlInMiniBrowser(rawUrl: String) {
        val target = ChromeLauncher.normalizeUrlOrGoogleSearch(rawUrl)
        val newId = nextTabId++
        val newTab = BrowserTabState(
            id = newId,
            title = target.removePrefix("https://").removePrefix("http://").take(22),
            url = target,
            requestVersion = System.currentTimeMillis(),
        )
        _browserTabs.value = _browserTabs.value + newTab
        _activeBrowserTabId.value = newId
        if (target.contains("studio.youtube.com") || target.contains("web.whatsapp.com")) {
            _desktopMode.value = true
        }
        _selectedSubTab.value = 2
    }

    fun addBrowserTab(url: String = com.example.ui.screens.AETHER_CHROME_HOME) {
        val target = if (url == com.example.ui.screens.AETHER_CHROME_HOME) url else ChromeLauncher.normalizeUrlOrGoogleSearch(url)
        val newId = nextTabId++
        val newTab = BrowserTabState(
            id = newId,
            title = if (target == com.example.ui.screens.AETHER_CHROME_HOME) "Inicio Chrome" else "Nueva pestaña",
            url = target,
            requestVersion = System.currentTimeMillis(),
        )
        _browserTabs.value = _browserTabs.value + newTab
        _activeBrowserTabId.value = newId
    }

    fun selectBrowserTab(tabId: Long) {
        if (_browserTabs.value.any { it.id == tabId }) {
            _activeBrowserTabId.value = tabId
        }
    }

    fun closeBrowserTab(tabId: Long) {
        val current = _browserTabs.value
        if (current.size <= 1) {
            val resetId = current.firstOrNull()?.id ?: 1L
            _browserTabs.value = listOf(
                BrowserTabState(id = resetId, title = "Inicio Chrome", url = com.example.ui.screens.AETHER_CHROME_HOME, requestVersion = System.currentTimeMillis())
            )
            _activeBrowserTabId.value = resetId
            return
        }
        val filtered = current.filterNot { it.id == tabId }
        _browserTabs.value = filtered
        if (_activeBrowserTabId.value == tabId) {
            _activeBrowserTabId.value = filtered.last().id
        }
    }

    fun syncTabMetadata(tabId: Long, loadedUrl: String, loadedTitle: String?) {
        _browserTabs.value = _browserTabs.value.map { tab ->
            if (tab.id == tabId) {
                tab.copy(
                    url = loadedUrl.ifBlank { tab.url },
                    title = loadedTitle?.takeIf { it.isNotBlank() } ?: tab.title,
                )
            } else {
                tab
            }
        }
    }

    fun toggleDesktopMode() {
        _desktopMode.value = !_desktopMode.value
    }

    fun analyzeBrowserPage(url: String, title: String, extractedText: String) {
        viewModelScope.launch {
            _browserAnalysisState.value = BrowserAnalysisState.Loading
            val res = agentEngine.analyzeWebPageFromBrowser(url, title, extractedText)
            res.fold(
                onSuccess = { _browserAnalysisState.value = BrowserAnalysisState.Result(title, url, it) },
                onFailure = { err ->
                    if (err is CancellationException) throw err
                    _browserAnalysisState.value = BrowserAnalysisState.Error(
                        err.localizedMessage ?: "No se pudo analizar la página."
                    )
                }
            )
        }
    }

    fun createProjectFromBrowserResult(
        title: String,
        url: String,
        markdown: String,
        onCreated: (Long) -> Unit,
    ) {
        viewModelScope.launch {
            val id = agentEngine.createStudioProjectFromAnalysis(title, url, markdown)
            _browserAnalysisState.value = BrowserAnalysisState.Idle
            onCreated(id)
        }
    }

    fun dismissBrowserAnalysis() {
        _browserAnalysisState.value = BrowserAnalysisState.Idle
    }
}
