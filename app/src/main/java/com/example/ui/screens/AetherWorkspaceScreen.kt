package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VideoFile
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.browser.ChromeLauncher
import com.example.connectors.ConnectorRegistry
import com.example.connectors.ConnectorSpec
import com.example.data.local.AgentRunEntity
import com.example.data.local.AgentStepEntity
import com.example.data.local.ArtifactEntity
import com.example.data.local.ChatMessageEntity
import com.example.data.remote.GroundedSource
import com.example.ui.components.ConnectorsHubSheet
import com.example.ui.components.FormattedAiText
import com.example.ui.components.InlineConnectorCard
import com.example.ui.theme.AetherAccent
import com.example.ui.theme.AetherAmber
import com.example.ui.theme.AetherBg
import com.example.ui.theme.AetherBorder
import com.example.ui.theme.AetherCard
import com.example.ui.theme.AetherCardElevated
import com.example.ui.theme.AetherCrimson
import com.example.ui.theme.AetherEmerald
import com.example.ui.theme.AetherIndigo
import com.example.ui.theme.AetherInk
import com.example.ui.theme.AetherInkMuted
import com.example.ui.theme.AetherInkSecondary
import com.example.ui.theme.AetherSurface
import com.example.ui.theme.InterFontFamily
import com.example.ui.viewmodel.CopilotUiState
import org.json.JSONArray

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AetherWorkspaceScreen(
    messages: List<ChatMessageEntity>,
    copilotUiState: CopilotUiState,
    personaMode: String,
    attachedChatImageUri: String?,
    aiDepthMode: String,
    connectedConnectorIds: Set<String>,
    runs: List<AgentRunEntity>,
    selectedRunId: Long?,
    activeSteps: List<AgentStepEntity>,
    artifacts: List<ArtifactEntity>,
    isAgentRunning: Boolean,
    attachedMediaUri: String?,
    attachedMediaIsVideo: Boolean,
    isAiKeyConfigured: Boolean,
    onSelectPersona: (String) -> Unit,
    onToggleAiDepthMode: (String) -> Unit,
    onAttachChatImage: (String?) -> Unit,
    onSendChatMessage: (String) -> Unit,
    onClearChatHistory: () -> Unit,
    onDismissChatError: () -> Unit,
    onToggleConnectorActive: (String) -> Unit,
    onMarkConnectorActive: (String) -> Unit,
    onSelectRun: (Long) -> Unit,
    onNewMission: () -> Unit,
    onAttachAgentMedia: (uri: String?, isVideo: Boolean) -> Unit,
    onStartAgentGoal: (goal: String, continueActiveRun: Boolean) -> Unit,
    onStopAgentExecution: () -> Unit,
    onDeleteRun: (Long) -> Unit,
    onDeleteArtifact: (Long) -> Unit,
    onReadArtifactText: (String) -> String,
    onBuildArtifactShareIntent: (ArtifactEntity) -> Intent,
    onOpenInAppBrowser: (String) -> Unit,
    onOpenVideoStudio: () -> Unit,
    onOpenStudioProject: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    // 0 = Chat IA (Claude/ChatGPT + Conectores), 1 = Agente Manus (Multi-step + Video + Artifacts)
    var workspaceMode by remember { mutableIntStateOf(0) }
    var composerText by remember { mutableStateOf("") }
    var showConnectorsSheet by remember { mutableStateOf(false) }
    var showArtifactsSheet by remember { mutableStateOf(false) }
    var showHistorySheet by remember { mutableStateOf(false) }
    var showAttachMenu by remember { mutableStateOf(false) }
    var inspectedArtifact by remember { mutableStateOf<ArtifactEntity?>(null) }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            if (workspaceMode == 0) {
                onAttachChatImage(uri.toString())
            } else {
                onAttachAgentMedia(uri.toString(), false)
            }
        }
    }

    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            workspaceMode = 1
            onAttachAgentMedia(uri.toString(), true)
        }
    }

    val openConnectorInChrome: (ConnectorSpec) -> Unit = { spec ->
        onMarkConnectorActive(spec.id)
        ChromeLauncher.openInGoogleChrome(context, spec.url)
    }

    val openConnectorInAppBrowser: (ConnectorSpec) -> Unit = { spec ->
        onMarkConnectorActive(spec.id)
        onOpenInAppBrowser(spec.url)
    }

    val isBusy = if (workspaceMode == 0) {
        copilotUiState is CopilotUiState.Loading || copilotUiState is CopilotUiState.Streaming
    } else {
        isAgentRunning
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AetherBg)
            .imePadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Minimalist Claude/ChatGPT Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 860.dp)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.aether_icon_fg_1797326198982),
                    contentDescription = "Logo Aether Studio",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape),
                )
                Text(
                    text = "Aether IA",
                    style = MaterialTheme.typography.titleLarge,
                    color = AetherInk,
                )
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(if (isBusy) AetherAccent else AetherEmerald)
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Surface(
                    onClick = { showConnectorsSheet = true },
                    color = AetherCard,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, AetherBorder),
                    modifier = Modifier.testTag("open_connectors_hub_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Hub,
                            contentDescription = "Conectores",
                            tint = AetherAccent,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = "Conectores",
                            style = MaterialTheme.typography.labelLarge,
                            color = AetherInk,
                        )
                    }
                }

                if (artifacts.isNotEmpty()) {
                    IconButton(
                        onClick = { showArtifactsSheet = true },
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("open_artifacts_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FolderOpen,
                            contentDescription = "Archivos generados",
                            tint = AetherIndigo,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                IconButton(
                    onClick = { showHistorySheet = true },
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("open_history_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.History,
                        contentDescription = "Historial y misiones",
                        tint = AetherInkSecondary,
                        modifier = Modifier.size(20.dp),
                    )
                }

                IconButton(
                    onClick = {
                        if (workspaceMode == 0) {
                            onClearChatHistory()
                        } else {
                            onNewMission()
                        }
                    },
                    enabled = !isBusy,
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("new_chat_or_mission_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EditNote,
                        contentDescription = "Nuevo",
                        tint = AetherInk,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }

        // Sleek mode & power switcher bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 860.dp)
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                color = AetherSurface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, AetherBorder),
            ) {
                Row(modifier = Modifier.padding(3.dp)) {
                    ModePill(
                        label = "Chat IA",
                        selected = workspaceMode == 0,
                        onClick = { workspaceMode = 0 },
                        modifier = Modifier.testTag("mode_chat_pill"),
                    )
                    ModePill(
                        label = "Agente Manus",
                        selected = workspaceMode == 1,
                        onClick = { workspaceMode = 1 },
                        modifier = Modifier.testTag("mode_manus_pill"),
                    )
                }
            }

            val nextDepth = if (aiDepthMode == "PROFUNDO") "RAPIDO" else "PROFUNDO"
            Surface(
                onClick = { onToggleAiDepthMode(nextDepth) },
                color = AetherSurface,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, AetherBorder),
                modifier = Modifier.testTag("depth_toggle_pill"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = if (aiDepthMode == "PROFUNDO") Icons.Rounded.AutoAwesome else Icons.Rounded.Bolt,
                        contentDescription = null,
                        tint = if (aiDepthMode == "PROFUNDO") AetherAccent else AetherIndigo,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = if (aiDepthMode == "PROFUNDO") "Profundo" else "Rápido",
                        style = MaterialTheme.typography.labelSmall,
                        color = AetherInkSecondary,
                    )
                }
            }
        }

        HorizontalDivider(color = AetherBorder.copy(alpha = 0.6f), thickness = 0.75.dp)

        // Main Workspace Canvas
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = 860.dp),
        ) {
            if (workspaceMode == 0) {
                UnifiedChatPane(
                    messages = messages,
                    uiState = copilotUiState,
                    personaMode = personaMode,
                    isAiKeyConfigured = isAiKeyConfigured,
                    connectedIds = connectedConnectorIds,
                    onSelectPersona = onSelectPersona,
                    onQuickPrompt = { prompt -> onSendChatMessage(prompt) },
                    onSwitchToManusWithPrompt = { prompt ->
                        workspaceMode = 1
                        onStartAgentGoal(prompt, false)
                    },
                    onDismissError = onDismissChatError,
                    onOpenInChrome = openConnectorInChrome,
                    onOpenInAppBrowser = openConnectorInAppBrowser,
                    onToggleConnected = onToggleConnectorActive,
                    onOpenVideoStudio = onOpenVideoStudio,
                )
            } else {
                ManusAutonomousPane(
                    runs = runs,
                    selectedRunId = selectedRunId,
                    activeSteps = activeSteps,
                    artifacts = artifacts,
                    isRunning = isAgentRunning,
                    isAiKeyConfigured = isAiKeyConfigured,
                    onSelectRun = onSelectRun,
                    onQuickMission = { mission -> onStartAgentGoal(mission, false) },
                    onDeleteRun = onDeleteRun,
                    onOpenSourceUrl = onOpenInAppBrowser,
                    onOpenInChrome = { url -> ChromeLauncher.openInGoogleChrome(context, url) },
                    onOpenArtifact = { inspectedArtifact = it },
                    onOpenLibrary = { showArtifactsSheet = true },
                    onOpenStudioProject = onOpenStudioProject,
                )
            }
        }

        // Attached media banner (image or video)
        val hasAttachment = if (workspaceMode == 0) attachedChatImageUri != null else attachedMediaUri != null
        if (hasAttachment) {
            Surface(
                color = AetherCard,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, AetherAccent.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 860.dp)
                    .padding(horizontal = 16.dp, vertical = 4.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = if (workspaceMode == 1 && attachedMediaIsVideo) Icons.Rounded.VideoFile else Icons.Rounded.Image,
                            contentDescription = null,
                            tint = AetherAccent,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = if (workspaceMode == 1 && attachedMediaIsVideo) {
                                "Video listo para auto-editar y exportar MP4"
                            } else {
                                "Imagen adjunta lista para análisis"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = AetherInk,
                        )
                    }
                    IconButton(
                        onClick = {
                            if (workspaceMode == 0) onAttachChatImage(null) else onAttachAgentMedia(null, false)
                        },
                        modifier = Modifier.size(28.dp),
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Quitar adjunto", tint = AetherInkSecondary, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        // Minimalist ChatGPT/Claude Floating Capsule Composer
        Surface(
            color = AetherCard,
            shape = RoundedCornerShape(26.dp),
            border = BorderStroke(1.dp, AetherBorder),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 860.dp)
                .padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box {
                    IconButton(
                        onClick = { showAttachMenu = true },
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("composer_attach_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Adjuntar o conectores",
                            tint = AetherInkSecondary,
                        )
                    }
                    DropdownMenu(
                        expanded = showAttachMenu,
                        onDismissRequest = { showAttachMenu = false },
                        containerColor = AetherCardElevated,
                    ) {
                        DropdownMenuItem(
                            text = { Text("Adjuntar imagen o miniatura") },
                            leadingIcon = { Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, tint = AetherAccent) },
                            onClick = {
                                showAttachMenu = false
                                imagePickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Adjuntar video para auto-editar") },
                            leadingIcon = { Icon(Icons.Rounded.VideoFile, contentDescription = null, tint = AetherIndigo) },
                            onClick = {
                                showAttachMenu = false
                                videoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                )
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Abrir directorio de conectores") },
                            leadingIcon = { Icon(Icons.Rounded.Hub, contentDescription = null, tint = AetherEmerald) },
                            onClick = {
                                showAttachMenu = false
                                showConnectorsSheet = true
                            },
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (composerText.isEmpty()) {
                        Text(
                            text = if (workspaceMode == 0) {
                                "Pregunta, pide \"conectar YouTube\" o adjunta..."
                            } else if (selectedRunId != null) {
                                "Continúa la misión o pide mejoras..."
                            } else {
                                "Ordena una misión o adjunta un video..."
                            },
                            style = MaterialTheme.typography.bodyLarge,
                            color = AetherInkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    BasicTextField(
                        value = composerText,
                        onValueChange = { composerText = it },
                        textStyle = TextStyle(
                            fontFamily = InterFontFamily,
                            fontSize = 15.sp,
                            color = AetherInk,
                        ),
                        maxLines = 4,
                        cursorBrush = SolidColor(AetherAccent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("aether_composer_input"),
                    )
                }

                val canSend = (composerText.isNotBlank() || hasAttachment) && !isBusy
                Surface(
                    onClick = {
                        if (workspaceMode == 1 && isAgentRunning) {
                            onStopAgentExecution()
                        } else if (canSend) {
                            val textToSend = composerText
                            composerText = ""
                            if (workspaceMode == 0) {
                                onSendChatMessage(textToSend)
                            } else {
                                onStartAgentGoal(textToSend, selectedRunId != null && !attachedMediaIsVideo)
                            }
                        }
                    },
                    enabled = canSend || (workspaceMode == 1 && isAgentRunning),
                    shape = CircleShape,
                    color = when {
                        workspaceMode == 1 && isAgentRunning -> AetherCrimson
                        canSend -> AetherInk
                        else -> AetherCardElevated
                    },
                    modifier = Modifier
                        .size(38.dp)
                        .testTag("aether_send_button"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (workspaceMode == 1 && isAgentRunning) {
                                Icons.Rounded.Stop
                            } else {
                                Icons.Rounded.ArrowUpward
                            },
                            contentDescription = "Enviar",
                            tint = if (workspaceMode == 1 && isAgentRunning) AetherBg else if (canSend) AetherBg else AetherInkMuted,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
            }
        }
    }

    if (showConnectorsSheet) {
        ConnectorsHubSheet(
            connectedIds = connectedConnectorIds,
            onDismiss = { showConnectorsSheet = false },
            onOpenInChrome = openConnectorInChrome,
            onOpenInAppBrowser = openConnectorInAppBrowser,
            onToggleConnected = onToggleConnectorActive,
            onOpenVideoStudio = onOpenVideoStudio,
            onAskAiForConnector = { prompt ->
                workspaceMode = 0
                onSendChatMessage(prompt)
            },
        )
    }

    if (showArtifactsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showArtifactsSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = AetherSurface,
            contentColor = AetherInk,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 260.dp, max = 540.dp)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Archivos entregables (${artifacts.size})",
                    style = MaterialTheme.typography.titleLarge,
                    color = AetherInk,
                )
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(artifacts, key = { it.id }) { artifact ->
                        val isHtml = artifact.mimeType == "text/html" || artifact.fileName.endsWith(".html", ignoreCase = true)
                        Surface(
                            onClick = {
                                showArtifactsSheet = false
                                inspectedArtifact = artifact
                            },
                            color = AetherCard,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, AetherBorder),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = if (isHtml) Icons.Rounded.Code else Icons.Rounded.Description,
                                    contentDescription = null,
                                    tint = AetherAccent,
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(artifact.title, style = MaterialTheme.typography.titleMedium, color = AetherInk, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(artifact.fileName, style = MaterialTheme.typography.labelSmall, color = AetherInkMuted)
                                }
                                IconButton(
                                    onClick = {
                                        val intent = onBuildArtifactShareIntent(artifact)
                                        context.startActivity(Intent.createChooser(intent, "Compartir archivo"))
                                    }
                                ) {
                                    Icon(Icons.Rounded.Share, contentDescription = "Compartir", tint = AetherInkSecondary)
                                }
                                IconButton(onClick = { onDeleteArtifact(artifact.id) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Eliminar", tint = AetherInkMuted)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showHistorySheet) {
        ModalBottomSheet(
            onDismissRequest = { showHistorySheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = AetherSurface,
            contentColor = AetherInk,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 240.dp, max = 520.dp)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Historial de Misiones y Chat",
                        style = MaterialTheme.typography.titleLarge,
                        color = AetherInk,
                    )
                    if (messages.isNotEmpty()) {
                        OutlinedButton(
                            onClick = {
                                onClearChatHistory()
                                showHistorySheet = false
                            },
                            border = BorderStroke(1.dp, AetherBorder),
                        ) {
                            Icon(Icons.Rounded.DeleteSweep, contentDescription = null, tint = AetherInkSecondary, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Limpiar chat", color = AetherInkSecondary)
                        }
                    }
                }

                if (runs.isEmpty()) {
                    Text(
                        text = "Aún no tienes misiones autónomas guardadas en Manus.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = AetherInkMuted,
                        modifier = Modifier.padding(bottom = 24.dp),
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(runs, key = { it.id }) { run ->
                            Surface(
                                onClick = {
                                    workspaceMode = 1
                                    onSelectRun(run.id)
                                    showHistorySheet = false
                                },
                                color = if (selectedRunId == run.id) AetherCardElevated else AetherCard,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, if (selectedRunId == run.id) AetherAccent.copy(alpha = 0.5f) else AetherBorder),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(run.goal, style = MaterialTheme.typography.titleMedium, color = AetherInk, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(run.status, style = MaterialTheme.typography.labelSmall, color = AetherInkMuted)
                                    }
                                    IconButton(onClick = { onDeleteRun(run.id) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Eliminar misión", tint = AetherInkMuted)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    inspectedArtifact?.let { artifact ->
        ArtifactViewerDialog(
            artifact = artifact,
            content = onReadArtifactText(artifact.filePath),
            onDismiss = { inspectedArtifact = null },
            onShare = { item ->
                val intent = onBuildArtifactShareIntent(item)
                context.startActivity(Intent.createChooser(intent, "Compartir archivo"))
            },
        )
    }
}

@Composable
private fun ModePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        color = if (selected) AetherCardElevated else AetherSurface,
        shape = RoundedCornerShape(9.dp),
        modifier = modifier,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) AetherInk else AetherInkMuted,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
    }
}

@Composable
private fun UnifiedChatPane(
    messages: List<ChatMessageEntity>,
    uiState: CopilotUiState,
    personaMode: String,
    isAiKeyConfigured: Boolean,
    connectedIds: Set<String>,
    onSelectPersona: (String) -> Unit,
    onQuickPrompt: (String) -> Unit,
    onSwitchToManusWithPrompt: (String) -> Unit,
    onDismissError: () -> Unit,
    onOpenInChrome: (ConnectorSpec) -> Unit,
    onOpenInAppBrowser: (ConnectorSpec) -> Unit,
    onToggleConnected: (String) -> Unit,
    onOpenVideoStudio: () -> Unit,
) {
    val listState = rememberLazyListState()
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    LaunchedEffect(messages.size, (uiState as? CopilotUiState.Streaming)?.partialText?.length) {
        if (messages.isNotEmpty() || uiState is CopilotUiState.Streaming) {
            val target = (messages.size - 1).coerceAtLeast(0)
            listState.animateScrollToItem(target)
        }
    }

    val personas = remember {
        listOf("Asistente General", "Estratega YouTube", "Hip-Hop & Música", "Código y Web")
    }

    Column(modifier = Modifier.fillMaxSize()) {
        if (!isAiKeyConfigured) {
            ApiKeyMissingBanner(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp))
        }

        if (uiState is CopilotUiState.Error) {
            Surface(
                onClick = onDismissError,
                color = AetherCrimson.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, AetherCrimson.copy(alpha = 0.45f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
            ) {
                Text(
                    text = uiState.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = AetherCrimson,
                    modifier = Modifier.padding(12.dp),
                )
            }
        }

        if (messages.isEmpty() && uiState !is CopilotUiState.Streaming) {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                item {
                    Spacer(modifier = Modifier.height(12.dp))
                    Image(
                        painter = painterResource(id = R.drawable.aether_icon_fg_1797326198982),
                        contentDescription = "Emblema Aether Studio",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape),
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "¿En qué trabajamos hoy?",
                        style = MaterialTheme.typography.headlineMedium,
                        color = AetherInk,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Conversa al nivel de Claude y ChatGPT, edita videos para YouTube o pide cualquier conector.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = AetherInkSecondary,
                        textAlign = TextAlign.Center,
                    )
                }

                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        personas.forEach { mode ->
                            val selected = personaMode == mode
                            Surface(
                                onClick = { onSelectPersona(mode) },
                                color = if (selected) AetherAccent.copy(alpha = 0.18f) else AetherSurface,
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) AetherAccent.copy(alpha = 0.6f) else AetherBorder,
                                ),
                            ) {
                                Text(
                                    text = mode,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) AetherAccent else AetherInkSecondary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                )
                            }
                        }
                    }
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        QuickSuggestionRow(
                            title = "Conectar YouTube Studio",
                            subtitle = "Abre tu canal para subir videos, títulos, miniaturas y monetización",
                            onClick = { onQuickPrompt("Conectar YouTube Studio para gestionar mi canal, subir videos y revisar monetización") },
                        )
                        QuickSuggestionRow(
                            title = "Conectores de Hip-Hop y Beats",
                            subtitle = "BeatStars, SoundCloud, BandLab, Genius y Spotify for Artists",
                            onClick = { onQuickPrompt("Conectar plataformas de Hip-Hop, beats, letras y distribución musical") },
                        )
                        QuickSuggestionRow(
                            title = "Guion y títulos virales de alto CTR",
                            subtitle = "Estructura gancho de 3 segundos, capítulos y narración",
                            onClick = { onQuickPrompt("Crea 5 títulos de alto CTR y un guion completo de 60 segundos con gancho fuerte") },
                        )
                        QuickSuggestionRow(
                            title = "Misión autónoma estilo Manus",
                            subtitle = "Investiga en vivo en Google y construye una web HTML o informe",
                            onClick = { onSwitchToManusWithPrompt("Investiga tendencias actuales de creadores 2026 y genera una guía HTML interactiva") },
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                items(messages.size, key = { idx -> messages[idx].id }) { idx ->
                    val msg = messages[idx]
                    val prevUserPrompt = if (idx > 0 && messages[idx - 1].role == "user") {
                        messages[idx - 1].content
                    } else {
                        ""
                    }
                    MinimalistChatEntry(
                        role = msg.role,
                        rawContent = msg.content,
                        userPromptContext = prevUserPrompt,
                        connectedIds = connectedIds,
                        onCopy = { clean ->
                            clipboard.setText(AnnotatedString(clean))
                            Toast.makeText(context, "Copiado", Toast.LENGTH_SHORT).show()
                        },
                        onOpenInChrome = onOpenInChrome,
                        onOpenInAppBrowser = onOpenInAppBrowser,
                        onToggleConnected = onToggleConnected,
                        onOpenVideoStudio = onOpenVideoStudio,
                    )
                }

                if (uiState is CopilotUiState.Streaming) {
                    item(key = "streaming_entry") {
                        val lastUser = messages.lastOrNull { it.role == "user" }?.content.orEmpty()
                        MinimalistChatEntry(
                            role = "assistant",
                            rawContent = uiState.partialText,
                            userPromptContext = lastUser,
                            connectedIds = connectedIds,
                            onCopy = { clean ->
                                clipboard.setText(AnnotatedString(clean))
                                Toast.makeText(context, "Copiado", Toast.LENGTH_SHORT).show()
                            },
                            onOpenInChrome = onOpenInChrome,
                            onOpenInAppBrowser = onOpenInAppBrowser,
                            onToggleConnected = onToggleConnected,
                            onOpenVideoStudio = onOpenVideoStudio,
                        )
                    }
                } else if (uiState is CopilotUiState.Loading) {
                    item(key = "loading_entry") {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(vertical = 4.dp),
                        ) {
                            CircularProgressIndicator(
                                color = AetherAccent,
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                            )
                            Text(
                                text = "Aether IA está pensando...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = AetherInkSecondary,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MinimalistChatEntry(
    role: String,
    rawContent: String,
    userPromptContext: String,
    connectedIds: Set<String>,
    onCopy: (String) -> Unit,
    onOpenInChrome: (ConnectorSpec) -> Unit,
    onOpenInAppBrowser: (ConnectorSpec) -> Unit,
    onToggleConnected: (String) -> Unit,
    onOpenVideoStudio: () -> Unit,
) {
    if (role == "user") {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
        ) {
            Surface(
                color = AetherCardElevated,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, AetherBorder),
                modifier = Modifier.widthIn(max = 540.dp),
            ) {
                Text(
                    text = rawContent,
                    style = MaterialTheme.typography.bodyLarge,
                    color = AetherInk,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                )
            }
        }
        return
    }

    val parsed = remember(rawContent, userPromptContext) {
        ConnectorRegistry.parseConnectorsAndCleanText(rawContent, userPromptContext)
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.aether_icon_fg_1797326198982),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape),
                )
                Text(
                    text = "Aether IA",
                    style = MaterialTheme.typography.labelLarge,
                    color = AetherInkSecondary,
                )
            }
            IconButton(
                onClick = { onCopy(parsed.cleanMarkdown) },
                modifier = Modifier.size(32.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.ContentCopy,
                    contentDescription = "Copiar respuesta",
                    tint = AetherInkMuted,
                    modifier = Modifier.size(15.dp),
                )
            }
        }

        if (parsed.cleanMarkdown.isNotBlank()) {
            FormattedAiText(markdown = parsed.cleanMarkdown)
        }

        parsed.connectors.forEach { spec ->
            InlineConnectorCard(
                connector = spec,
                isConnected = spec.id in connectedIds,
                onOpenInChrome = onOpenInChrome,
                onOpenInAppBrowser = onOpenInAppBrowser,
                onToggleConnected = onToggleConnected,
                onOpenVideoStudio = if (spec.supportsVideoStudio) onOpenVideoStudio else null,
            )
        }
    }
}

@Composable
private fun QuickSuggestionRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        color = AetherCard,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, AetherBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = AetherInk,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = AetherInkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ManusAutonomousPane(
    runs: List<AgentRunEntity>,
    selectedRunId: Long?,
    activeSteps: List<AgentStepEntity>,
    artifacts: List<ArtifactEntity>,
    isRunning: Boolean,
    isAiKeyConfigured: Boolean,
    onSelectRun: (Long) -> Unit,
    onQuickMission: (String) -> Unit,
    onDeleteRun: (Long) -> Unit,
    onOpenSourceUrl: (String) -> Unit,
    onOpenInChrome: (String) -> Unit,
    onOpenArtifact: (ArtifactEntity) -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenStudioProject: (Long) -> Unit,
) {
    val activeRun = if (selectedRunId != null) runs.firstOrNull { it.id == selectedRunId } else null
    val activeArtifacts = remember(artifacts, activeRun?.id) {
        if (activeRun == null) emptyList() else artifacts.filter { it.runId == activeRun.id }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (!isAiKeyConfigured) {
            item { ApiKeyMissingBanner() }
        }

        if (runs.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    runs.forEach { run ->
                        val isSelected = activeRun?.id == run.id
                        Surface(
                            onClick = { onSelectRun(run.id) },
                            color = if (isSelected) AetherAccent.copy(alpha = 0.16f) else AetherSurface,
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, if (isSelected) AetherAccent.copy(alpha = 0.55f) else AetherBorder),
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 12.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = run.goal.take(22) + if (run.goal.length > 22) "..." else "",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (isSelected) AetherAccent else AetherInkSecondary,
                                    maxLines = 1,
                                )
                                if (!isRunning || !isSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Eliminar misión",
                                        tint = AetherInkMuted,
                                        modifier = Modifier
                                            .size(14.dp)
                                            .clickable { onDeleteRun(run.id) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (activeRun == null) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(AetherIndigo.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Computer, contentDescription = null, tint = AetherIndigo, modifier = Modifier.size(28.dp))
                    }
                    Text(
                        text = "Agente Autónomo Manus",
                        style = MaterialTheme.typography.headlineMedium,
                        color = AetherInk,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = "Planifica paso a paso, investiga en Google en vivo, crea apps web HTML, o adjunta un video abajo (+) para editarlo y prepararlo para YouTube.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = AetherInkSecondary,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickSuggestionRow(
                        title = "Investigación + Proyecto de Video",
                        subtitle = "Analiza tendencias y crea un proyecto con guion y miniatura",
                        onClick = { onQuickMission("Investiga tendencias de tecnología y crea un proyecto de video listo en el Estudio con miniatura y SEO") },
                    )
                    QuickSuggestionRow(
                        title = "Construir página web HTML interactiva",
                        subtitle = "Genera una app web completa descargable en tu biblioteca",
                        onClick = { onQuickMission("Construye una aplicación web HTML interactiva moderna para organizar lanzamientos musicales y videos") },
                    )
                    QuickSuggestionRow(
                        title = "Informe de mercado y monetización",
                        subtitle = "Búsqueda web con fuentes reales y documento Markdown",
                        onClick = { onQuickMission("Investiga los nichos más rentables de YouTube y música urbana en 2026 y crea un informe Markdown") },
                    )
                }
            }
        } else {
            item {
                val completedCount = activeSteps.count { it.status == "COMPLETED" }
                val totalCount = activeSteps.size.coerceAtLeast(1)
                val runningStep = activeSteps.firstOrNull { it.status == "RUNNING" }

                Surface(
                    color = AetherCard,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, AetherBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "EJECUCIÓN AUTÓNOMA • ${activeRun.status} ($completedCount/$totalCount)",
                                style = MaterialTheme.typography.labelSmall,
                                color = when (activeRun.status) {
                                    "COMPLETED" -> AetherEmerald
                                    "FAILED", "CANCELLED" -> AetherCrimson
                                    else -> AetherAccent
                                },
                            )
                            if (activeArtifacts.isNotEmpty()) {
                                Text(
                                    text = "Archivos (${activeArtifacts.size}) →",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = AetherIndigo,
                                    modifier = Modifier.clickable(onClick = onOpenLibrary),
                                )
                            }
                        }

                        if (activeSteps.isNotEmpty()) {
                            LinearProgressIndicator(
                                progress = { completedCount.toFloat() / totalCount.toFloat() },
                                color = if (activeRun.status == "COMPLETED") AetherEmerald else AetherAccent,
                                trackColor = AetherBorder,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                            )
                        }

                        Text(activeRun.goal, style = MaterialTheme.typography.titleMedium, color = AetherInk)
                        Text(
                            text = runningStep?.let { "Ejecutando: ${it.title}" } ?: activeRun.summary,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (runningStep != null) AetherAccent else AetherInkSecondary,
                        )
                    }
                }
            }

            items(activeSteps, key = { it.id }) { step ->
                ManusStepItem(
                    step = step,
                    onOpenSourceUrl = onOpenSourceUrl,
                    onOpenInChrome = onOpenInChrome,
                    onOpenStudioProject = onOpenStudioProject,
                )
            }

            if (activeArtifacts.isNotEmpty()) {
                item {
                    Surface(
                        color = AetherCard,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, AetherIndigo.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "Entregables generados",
                                style = MaterialTheme.typography.titleMedium,
                                color = AetherIndigo,
                            )
                            activeArtifacts.forEach { artifact ->
                                Surface(
                                    onClick = { onOpenArtifact(artifact) },
                                    color = AetherSurface,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, AetherBorder),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Icon(
                                            imageVector = if (artifact.fileName.endsWith(".html")) Icons.Rounded.Code else Icons.Rounded.Description,
                                            contentDescription = null,
                                            tint = AetherAccent,
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(artifact.title, style = MaterialTheme.typography.labelLarge, color = AetherInk, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(artifact.fileName, style = MaterialTheme.typography.labelSmall, color = AetherInkMuted)
                                        }
                                        Icon(Icons.Rounded.Visibility, contentDescription = "Ver", tint = AetherAccent)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ManusStepItem(
    step: AgentStepEntity,
    onOpenSourceUrl: (String) -> Unit,
    onOpenInChrome: (String) -> Unit,
    onOpenStudioProject: (Long) -> Unit,
) {
    var expanded by remember(step.id, step.status) {
        mutableStateOf(step.status == "RUNNING" || step.status == "COMPLETED")
    }
    val sources = remember(step.sourcesJson) { decodeGroundedSources(step.sourcesJson) }

    Surface(
        onClick = { expanded = !expanded },
        color = AetherCardElevated,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            1.dp,
            when (step.status) {
                "RUNNING" -> AetherAccent.copy(alpha = 0.7f)
                "COMPLETED" -> AetherBorder
                "FAILED" -> AetherCrimson.copy(alpha = 0.55f)
                else -> AetherBorder
            }
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                when (step.status) {
                    "RUNNING" -> CircularProgressIndicator(color = AetherAccent, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    "COMPLETED" -> Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = AetherEmerald, modifier = Modifier.size(18.dp))
                    "FAILED" -> Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = AetherCrimson, modifier = Modifier.size(18.dp))
                    else -> Box(modifier = Modifier.size(16.dp).clip(CircleShape).background(AetherBorder))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("${step.stepIndex + 1}. ${step.title}", style = MaterialTheme.typography.titleMedium, color = AetherInk)
                    Text(toolDisplayName(step.toolType), style = MaterialTheme.typography.labelSmall, color = AetherInkMuted)
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (step.outputText.isNotBlank()) {
                        FormattedAiText(markdown = step.outputText)
                    } else {
                        Text(step.instruction, style = MaterialTheme.typography.bodyMedium, color = AetherInkSecondary)
                    }

                    step.relatedProjectId?.let { projectId ->
                        Button(
                            onClick = { onOpenStudioProject(projectId) },
                            colors = ButtonDefaults.buttonColors(containerColor = AetherAccent, contentColor = AetherBg),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Rounded.MovieCreation, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Abrir proyecto en Estudio / YouTube")
                        }
                    }

                    if (sources.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            sources.take(5).forEach { src ->
                                AssistChip(
                                    onClick = { onOpenSourceUrl(src.url) },
                                    leadingIcon = { Icon(Icons.Rounded.Public, contentDescription = null, modifier = Modifier.size(14.dp)) },
                                    trailingIcon = {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                            contentDescription = "Abrir en Chrome",
                                            modifier = Modifier
                                                .size(14.dp)
                                                .clickable { onOpenInChrome(src.url) },
                                        )
                                    },
                                    label = { Text(src.title.take(24), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    colors = AssistChipDefaults.assistChipColors(
                                        containerColor = AetherSurface,
                                        labelColor = AetherInkSecondary,
                                    ),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ApiKeyMissingBanner(modifier: Modifier = Modifier) {
    Surface(
        color = AetherAmber.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, AetherAmber.copy(alpha = 0.4f)),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = AetherAmber)
            Text(
                text = "Configura GEMINI_API_KEY en el panel Secrets de AI Studio para activar Aether IA.",
                style = MaterialTheme.typography.bodyMedium,
                color = AetherAmber,
            )
        }
    }
}

private fun toolDisplayName(toolType: String): String = when (toolType) {
    "WEB_SEARCH" -> "Google Search Grounding"
    "WEB_READ" -> "Lectura Web"
    "BUILD_ARTIFACT" -> "Generador de Entregables"
    "CREATE_VIDEO_PROJECT" -> "Estudio de Video Media3"
    else -> "Razonamiento Profundo"
}

private fun decodeGroundedSources(json: String): List<GroundedSource> {
    return runCatching {
        val arr = JSONArray(json)
        (0 until arr.length()).mapNotNull { idx ->
            val obj = arr.optJSONObject(idx) ?: return@mapNotNull null
            val url = obj.optString("url")
            val title = obj.optString("title", url)
            if (url.isNotBlank()) GroundedSource(title = title, url = url) else null
        }
    }.getOrDefault(emptyList())
}
