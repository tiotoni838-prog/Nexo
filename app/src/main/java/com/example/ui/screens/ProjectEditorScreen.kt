package com.example.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AttachMoney
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MovieFilter
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VideoFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults.SecondaryIndicator
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.example.R
import com.example.browser.ChromeLauncher
import com.example.data.local.ProjectEntity
import com.example.media.ExportState
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SpaceSlate
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioCard
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.AiPackageUiState
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectEditorScreen(
    project: ProjectEntity?,
    frameStrip: List<Bitmap>,
    thumbnailBitmap: Bitmap?,
    aiState: AiPackageUiState,
    isImportingVideo: Boolean,
    gallerySaveMessage: String?,
    exportState: ExportState,
    isTtsReady: Boolean,
    isTtsSpeaking: Boolean,
    onBack: () -> Unit,
    onUpdateTitleTopic: (String, String) -> Unit,
    onVideoPicked: (String) -> Unit,
    onTrimChanged: (Long, Long) -> Unit,
    onAspectRatioChanged: (String) -> Unit,
    onRemoveAudioChanged: (Boolean) -> Unit,
    onMonetizationPreparedChanged: (Boolean) -> Unit,
    onMetadataChanged: (String, String, String, String) -> Unit,
    onAutoEditAndFill: (autoExport: Boolean) -> Unit,
    onRegenerateThumbnail: () -> Unit,
    onSaveThumbnailToGallery: () -> Unit,
    onClearGalleryMessage: () -> Unit,
    onGenerateAiPackage: () -> Unit,
    onToggleTts: (String) -> Unit,
    onExportVideo: () -> Unit,
    onCancelExport: () -> Unit,
    onBuildYouTubePublishIntent: (String, String, String) -> Intent,
    onBuildThumbnailShareIntent: (String, String) -> Intent,
    onOpenInMiniBrowser: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var selectedTab by remember { mutableIntStateOf(0) }

    val pickVideoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            onVideoPicked(uri.toString())
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        TopAppBar(
            title = {
                Text(
                    text = project?.title ?: "Estudio de Edición",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.titleLarge,
                )
            },
            navigationIcon = {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("editor_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Volver",
                    )
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = SpaceSlate,
                titleContentColor = MaterialTheme.colorScheme.onBackground,
                navigationIconContentColor = ElectricCyan,
            ),
        )

        if (project == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = ElectricCyan)
            }
            return@Column
        }

        val tabs = listOf("Video y Corte", "Miniatura y SEO", "Publicar YouTube")
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = SpaceSlate,
            contentColor = ElectricCyan,
            indicator = { tabPositions ->
                SecondaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                    color = ElectricCyan,
                )
            },
        ) {
            tabs.forEachIndexed { index, label ->
                Tab(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    text = {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selectedTab == index) ElectricCyan else TextSecondary,
                            maxLines = 1,
                        )
                    },
                    modifier = Modifier.testTag("editor_tab_$index"),
                )
            }
        }

        // Key purely by project.id so active typing never jumps, then sync explicitly when AI completes
        var titleText by remember(project.id) { mutableStateOf(project.title) }
        var topicText by remember(project.id) { mutableStateOf(project.topicPrompt) }
        var ytTitle by remember(project.id) { mutableStateOf(project.youtubeTitle) }
        var ytDescription by remember(project.id) { mutableStateOf(project.youtubeDescription) }
        var ytTags by remember(project.id) { mutableStateOf(project.youtubeTags) }
        var scriptText by remember(project.id) { mutableStateOf(project.narrationScript) }

        LaunchedEffect(
            aiState,
            project.title,
            project.topicPrompt,
            project.youtubeTitle,
            project.youtubeDescription,
            project.youtubeTags,
            project.narrationScript,
        ) {
            if (aiState is AiPackageUiState.Success) {
                titleText = project.title
                topicText = project.topicPrompt
                ytTitle = project.youtubeTitle
                ytDescription = project.youtubeDescription
                ytTags = project.youtubeTags
                scriptText = project.narrationScript
            } else {
                if (ytTitle.isBlank() && project.youtubeTitle.isNotBlank()) ytTitle = project.youtubeTitle
                if (ytDescription.isBlank() && project.youtubeDescription.isNotBlank()) ytDescription = project.youtubeDescription
                if (ytTags.isBlank() && project.youtubeTags.isNotBlank()) ytTags = project.youtubeTags
                if (scriptText.isBlank() && project.narrationScript.isNotBlank()) scriptText = project.narrationScript
            }
        }

        LaunchedEffect(gallerySaveMessage) {
            if (gallerySaveMessage != null) {
                Toast.makeText(context, gallerySaveMessage, Toast.LENGTH_LONG).show()
                onClearGalleryMessage()
            }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            when (selectedTab) {
                0 -> {
                    item {
                        EditorCard(title = "Monitor de Video", icon = Icons.Rounded.ContentCut) {
                            if (isImportingVideo) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.padding(vertical = 8.dp),
                                ) {
                                    CircularProgressIndicator(color = ElectricCyan, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                    Text("Copiando video al estudio...", color = ElectricCyan)
                                }
                            }

                            if (project.sourceVideoUri != null) {
                                VideoPreviewPlayer(videoUri = project.sourceVideoUri)
                                Spacer(modifier = Modifier.height(12.dp))

                                if (frameStrip.isNotEmpty()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(ObsidianBg),
                                    ) {
                                        frameStrip.forEach { bmp ->
                                            Image(
                                                bitmap = bmp.asImageBitmap(),
                                                contentDescription = "Fotograma de línea de tiempo",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxHeight(),
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                }

                                if (project.videoDurationMs > 0L) {
                                    val maxSec = (project.videoDurationMs / 1000f).coerceAtLeast(1f)
                                    val startSec = (project.trimStartMs / 1000f).coerceIn(0f, maxSec)
                                    val endSec = (if (project.trimEndMs > 0L) project.trimEndMs / 1000f else maxSec).coerceIn(startSec, maxSec)

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = "Línea de tiempo",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onBackground,
                                        )
                                        Surface(
                                            color = ObsidianBg,
                                            shape = RoundedCornerShape(8.dp),
                                            border = BorderStroke(1.dp, StudioBorder),
                                        ) {
                                            Text(
                                                text = "${formatMs(project.trimStartMs)} → ${formatMs(project.trimEndMs)}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = ElectricCyan,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            )
                                        }
                                    }
                                    RangeSlider(
                                        value = startSec..endSec,
                                        onValueChange = { range ->
                                            onTrimChanged(
                                                (range.start * 1000f).toLong(),
                                                (range.endInclusive * 1000f).toLong(),
                                            )
                                        },
                                        valueRange = 0f..maxSec,
                                        colors = SliderDefaults.colors(
                                            thumbColor = ElectricCyan,
                                            activeTrackColor = ElectricCyan,
                                            inactiveTrackColor = StudioBorder,
                                        ),
                                    )
                                }
                            } else {
                                Surface(
                                    color = SpaceSlate,
                                    shape = RoundedCornerShape(16.dp),
                                    border = BorderStroke(1.dp, StudioBorder),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.VideoFile,
                                            contentDescription = null,
                                            tint = ElectricCyan,
                                            modifier = Modifier.size(40.dp),
                                        )
                                        Text(
                                            text = "Carga un video propio",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onBackground,
                                        )
                                        Text(
                                            text = "La IA analizará las escenas, recortará el mejor tramo, elegirá 16:9 o 9:16, creará la miniatura y llenará todo para YouTube.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextSecondary,
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedButton(
                                onClick = {
                                    pickVideoLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                    )
                                },
                                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.7f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("pick_video_button"),
                            ) {
                                Icon(Icons.Rounded.MovieFilter, contentDescription = null, tint = ElectricCyan)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (project.sourceVideoUri == null) {
                                        stringResource(R.string.editor_pick_video)
                                    } else {
                                        stringResource(R.string.editor_change_video)
                                    },
                                    color = ElectricCyan,
                                )
                            }
                        }
                    }

                    item {
                        EditorCard(title = "Piloto Automático IA", icon = Icons.Rounded.AutoAwesome) {
                            Text(
                                text = "Deja que Gemini Vision analice tu video y aplique automáticamente recorte, formato, audio, título, descripción, etiquetas, guion y miniatura 1280×720.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = { onAutoEditAndFill(true) },
                                enabled = aiState !is AiPackageUiState.Loading && !isImportingVideo,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ElectricCyan,
                                    contentColor = ObsidianBg,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("auto_edit_export_button"),
                            ) {
                                if (aiState is AiPackageUiState.Loading) {
                                    CircularProgressIndicator(
                                        color = ObsidianBg,
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(aiState.statusMessage)
                                } else {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        if (project.sourceVideoUri != null) {
                                            "IA Edita Todo + Exporta MP4"
                                        } else {
                                            "IA Llena Todo (SEO, Guion y Miniatura)"
                                        }
                                    )
                                }
                            }

                            if (project.sourceVideoUri != null) {
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedButton(
                                    onClick = { onAutoEditAndFill(false) },
                                    enabled = aiState !is AiPackageUiState.Loading && !isImportingVideo,
                                    border = BorderStroke(1.dp, NeonViolet.copy(alpha = 0.7f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("auto_edit_only_button"),
                                ) {
                                    Text("Solo Auto-Configurar (revisar antes de exportar)", color = NeonViolet)
                                }
                            }

                            AiStateFeedbackBanner(aiState = aiState, rationale = project.aiEditSummary)
                        }
                    }

                    item {
                        EditorCard(title = "Formato y Audio") {
                            Text(
                                text = stringResource(R.string.editor_aspect_ratio),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                listOf("16:9", "9:16", "ORIGINAL").forEach { ratio ->
                                    FilterChip(
                                        selected = project.aspectRatio == ratio,
                                        onClick = { onAspectRatioChanged(ratio) },
                                        label = { Text(ratio) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = ElectricCyan.copy(alpha = 0.2f),
                                            selectedLabelColor = ElectricCyan,
                                        ),
                                        modifier = Modifier.testTag("ratio_chip_$ratio"),
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Silenciar audio original",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onBackground,
                                    )
                                    Text(
                                        text = "Prepara el video para tu propia voz en off",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextSecondary,
                                    )
                                }
                                Switch(
                                    checked = project.removeAudio,
                                    onCheckedChange = onRemoveAudioChanged,
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = ObsidianBg,
                                        checkedTrackColor = ElectricCyan,
                                    ),
                                    modifier = Modifier.testTag("mute_audio_switch"),
                                )
                            }
                        }
                    }
                }

                1 -> {
                    item {
                        EditorCard(title = "Miniatura YouTube (1280×720)", icon = Icons.Rounded.Image) {
                            if (thumbnailBitmap != null) {
                                Image(
                                    bitmap = thumbnailBitmap.asImageBitmap(),
                                    contentDescription = "Miniatura generada para YouTube",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(16f / 9f)
                                        .clip(RoundedCornerShape(14.dp)),
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Button(
                                        onClick = onSaveThumbnailToGallery,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = EmeraldReady,
                                            contentColor = ObsidianBg,
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("save_thumbnail_gallery_button"),
                                    ) {
                                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Guardar en Galería")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            val thumbPath = project.thumbnailPath ?: return@OutlinedButton
                                            val shareIntent = onBuildThumbnailShareIntent(
                                                thumbPath,
                                                ytTitle.ifBlank { project.title },
                                            )
                                            context.startActivity(Intent.createChooser(shareIntent, "Compartir miniatura"))
                                        },
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Compartir PNG")
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                            } else {
                                Text(
                                    text = "Aún no hay miniatura generada. Pulsa el botón de abajo o ejecuta Piloto Automático IA.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary,
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                            }

                            OutlinedButton(
                                onClick = onRegenerateThumbnail,
                                enabled = aiState !is AiPackageUiState.Loading,
                                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.7f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("regenerate_thumbnail_button"),
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, tint = ElectricCyan)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Generar / Regenerar Miniatura IA", color = ElectricCyan)
                            }
                        }
                    }

                    item {
                        EditorCard(title = "Análisis Visual y Guion IA", icon = Icons.Rounded.AutoAwesome) {
                            OutlinedTextField(
                                value = titleText,
                                onValueChange = {
                                    titleText = it
                                    onUpdateTitleTopic(it, topicText)
                                },
                                label = { Text("Título del proyecto") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedTextField(
                                value = topicText,
                                onValueChange = {
                                    topicText = it
                                    onUpdateTitleTopic(titleText, it)
                                },
                                label = { Text("Enfoque o idea creativa") },
                                placeholder = { Text("Ej: Explica lo que pasa en el video con ritmo ágil") },
                                minLines = 2,
                                maxLines = 4,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("project_topic_input"),
                            )

                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = onGenerateAiPackage,
                                enabled = aiState !is AiPackageUiState.Loading,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = NeonViolet,
                                    contentColor = MaterialTheme.colorScheme.onSecondary,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("generate_seo_button"),
                            ) {
                                if (aiState is AiPackageUiState.Loading) {
                                    CircularProgressIndicator(
                                        color = MaterialTheme.colorScheme.onSecondary,
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(aiState.statusMessage)
                                } else {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        if (project.sourceVideoUri != null) {
                                            "Analizar video y generar SEO + Guion"
                                        } else {
                                            stringResource(R.string.editor_generate_seo)
                                        }
                                    )
                                }
                            }

                            AiStateFeedbackBanner(aiState = aiState, rationale = "")
                        }
                    }

                    if (ytTitle.isNotBlank() || scriptText.isNotBlank() || ytDescription.isNotBlank()) {
                        item {
                            EditorCard(title = "Paquete Listo para YouTube") {
                                CopyableMetadataField(
                                    label = "Título YouTube (${ytTitle.length}/100)",
                                    value = ytTitle,
                                    onValueChange = {
                                        ytTitle = it
                                        onMetadataChanged(it, ytDescription, ytTags, scriptText)
                                    },
                                    onCopy = {
                                        clipboard.setText(AnnotatedString(ytTitle))
                                        Toast.makeText(context, "Título copiado", Toast.LENGTH_SHORT).show()
                                    },
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                CopyableMetadataField(
                                    label = "Guion de locución",
                                    value = scriptText,
                                    minLines = 4,
                                    onValueChange = {
                                        scriptText = it
                                        onMetadataChanged(ytTitle, ytDescription, ytTags, it)
                                    },
                                    onCopy = {
                                        clipboard.setText(AnnotatedString(scriptText))
                                        Toast.makeText(context, "Guion copiado", Toast.LENGTH_SHORT).show()
                                    },
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedButton(
                                    onClick = { onToggleTts(scriptText) },
                                    enabled = isTtsReady && scriptText.isNotBlank(),
                                    border = BorderStroke(1.dp, NeonViolet.copy(alpha = 0.7f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("tts_preview_button"),
                                ) {
                                    Icon(
                                        imageVector = if (isTtsSpeaking) Icons.Rounded.Stop else Icons.Rounded.GraphicEq,
                                        contentDescription = null,
                                        tint = NeonViolet,
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (isTtsSpeaking) {
                                            stringResource(R.string.editor_stop_tts)
                                        } else {
                                            stringResource(R.string.editor_speak_script)
                                        },
                                        color = NeonViolet,
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                CopyableMetadataField(
                                    label = "Descripción y capítulos",
                                    value = ytDescription,
                                    minLines = 3,
                                    onValueChange = {
                                        ytDescription = it
                                        onMetadataChanged(ytTitle, it, ytTags, scriptText)
                                    },
                                    onCopy = {
                                        clipboard.setText(AnnotatedString(ytDescription))
                                        Toast.makeText(context, "Descripción copiada", Toast.LENGTH_SHORT).show()
                                    },
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                CopyableMetadataField(
                                    label = "Etiquetas y Hashtags",
                                    value = ytTags,
                                    onValueChange = {
                                        ytTags = it
                                        onMetadataChanged(ytTitle, ytDescription, it, scriptText)
                                    },
                                    onCopy = {
                                        clipboard.setText(AnnotatedString(ytTags))
                                        Toast.makeText(context, "Etiquetas copiadas", Toast.LENGTH_SHORT).show()
                                    },
                                )
                                if (project.thumbnailConcept.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Surface(
                                        color = SpaceSlate,
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, StudioBorder),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Text(
                                                text = "Concepto visual de miniatura",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = ElectricCyan,
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = project.thumbnailConcept,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = TextSecondary,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                else -> {
                    item {
                        EditorCard(title = "Renderizado y Publicación", icon = Icons.Rounded.FileUpload) {
                            Surface(
                                color = SpaceSlate,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, StudioBorder),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = "Resumen de exportación",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = ElectricCyan,
                                    )
                                    Text(
                                        text = "Formato: ${project.aspectRatio} • Audio original: ${if (project.removeAudio) "Silenciado" else "Activo"}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextSecondary,
                                    )
                                    if (project.videoDurationMs > 0L) {
                                        Text(
                                            text = "Tramo: ${formatMs(project.trimStartMs)} → ${formatMs(project.trimEndMs)}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = TextMuted,
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            when (exportState) {
                                is ExportState.Exporting -> {
                                    Text(
                                        text = "Exportando MP4 con Media3... ${exportState.progressPercent}%",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = ElectricCyan,
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    LinearProgressIndicator(
                                        progress = { exportState.progressPercent / 100f },
                                        color = ElectricCyan,
                                        trackColor = StudioBorder,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(8.dp)
                                            .clip(RoundedCornerShape(4.dp)),
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    OutlinedButton(
                                        onClick = onCancelExport,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("cancel_export_button"),
                                    ) {
                                        Text(stringResource(R.string.editor_cancel_export))
                                    }
                                }

                                is ExportState.Failed -> {
                                    Surface(
                                        color = CrimsonError.copy(alpha = 0.14f),
                                        border = BorderStroke(1.dp, CrimsonError.copy(alpha = 0.5f)),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Text(
                                            text = exportState.message,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = CrimsonError,
                                            modifier = Modifier.padding(12.dp),
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    ExportPrimaryButton(
                                        enabled = project.sourceVideoUri != null,
                                        onClick = onExportVideo,
                                    )
                                }

                                else -> {
                                    ExportPrimaryButton(
                                        enabled = project.sourceVideoUri != null,
                                        onClick = onExportVideo,
                                    )
                                }
                            }

                            val readyPath = (exportState as? ExportState.Completed)
                                ?.takeIf { it.projectId == project.id }
                                ?.filePath
                                ?: project.exportedFilePath

                            if (readyPath != null) {
                                Spacer(modifier = Modifier.height(14.dp))
                                Surface(
                                    color = EmeraldReady.copy(alpha = 0.12f),
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, EmeraldReady.copy(alpha = 0.45f)),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.CheckCircle,
                                                contentDescription = null,
                                                tint = EmeraldReady,
                                            )
                                            Text(
                                                text = "MP4 listo para publicar",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = EmeraldReady,
                                            )
                                        }
                                        Button(
                                            onClick = {
                                                val fullDesc = buildString {
                                                    if (ytDescription.isNotBlank()) append(ytDescription)
                                                    if (ytTags.isNotBlank()) append("\n\n").append(ytTags)
                                                }
                                                clipboard.setText(
                                                    AnnotatedString("${ytTitle.ifBlank { project.title }}\n\n$fullDesc")
                                                )
                                                Toast.makeText(
                                                    context,
                                                    "Título y descripción copiados al portapapeles",
                                                    Toast.LENGTH_SHORT,
                                                ).show()
                                                val publishIntent = onBuildYouTubePublishIntent(
                                                    readyPath,
                                                    ytTitle.ifBlank { project.title },
                                                    fullDesc,
                                                )
                                                context.startActivity(publishIntent)
                                            },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = EmeraldReady,
                                                contentColor = ObsidianBg,
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("share_youtube_button"),
                                        ) {
                                            Icon(Icons.Rounded.Share, contentDescription = null)
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(stringResource(R.string.editor_share_youtube))
                                        }

                                        if (project.thumbnailPath != null) {
                                            OutlinedButton(
                                                onClick = onSaveThumbnailToGallery,
                                                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.6f)),
                                                modifier = Modifier.fillMaxWidth(),
                                            ) {
                                                Icon(Icons.Rounded.Download, contentDescription = null, tint = ElectricCyan)
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Guardar miniatura 1280×720 en Galería", color = ElectricCyan)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        EditorCard(title = "Monetización y YouTube Studio", icon = Icons.Rounded.AttachMoney) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Video listo para monetizar ($)",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onBackground,
                                    )
                                    Text(
                                        text = "Confirma contenido original para activar ingresos en YouTube Studio",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextSecondary,
                                    )
                                }
                                Switch(
                                    checked = project.monetizationPrepared,
                                    onCheckedChange = onMonetizationPreparedChanged,
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = ObsidianBg,
                                        checkedTrackColor = EmeraldReady,
                                    ),
                                    modifier = Modifier.testTag("monetization_ready_switch"),
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = stringResource(R.string.policy_notice),
                                style = MaterialTheme.typography.bodyMedium,
                                color = AmberWarn.copy(alpha = 0.95f),
                            )
                            Spacer(modifier = Modifier.height(12.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Button(
                                    onClick = { onOpenInMiniBrowser("https://studio.youtube.com") },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = NeonViolet,
                                        contentColor = MaterialTheme.colorScheme.onSecondary,
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("open_studio_minibrowser_button"),
                                ) {
                                    Icon(Icons.Rounded.Public, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Chrome / PC")
                                }
                                OutlinedButton(
                                    onClick = {
                                        ChromeLauncher.openInGoogleChrome(context, "https://studio.youtube.com")
                                    },
                                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.7f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("open_youtube_studio_button"),
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Google Chrome", color = ElectricCyan)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AiStateFeedbackBanner(aiState: AiPackageUiState, rationale: String) {
    when (aiState) {
        is AiPackageUiState.Error -> {
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                color = CrimsonError.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, CrimsonError.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = aiState.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = CrimsonError,
                    modifier = Modifier.padding(12.dp),
                )
            }
        }

        is AiPackageUiState.Success -> {
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                color = EmeraldReady.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, EmeraldReady.copy(alpha = 0.45f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = aiState.message,
                        style = MaterialTheme.typography.labelLarge,
                        color = EmeraldReady,
                    )
                    if (rationale.isNotBlank()) {
                        Text(
                            text = rationale,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                        )
                    }
                }
            }
        }

        else -> {
            if (rationale.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    color = SpaceSlate,
                    border = BorderStroke(1.dp, StudioBorder),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Última edición IA: $rationale",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ExportPrimaryButton(enabled: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = enabled,
        colors = ButtonDefaults.buttonColors(
            containerColor = ElectricCyan,
            contentColor = ObsidianBg,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("export_video_button"),
    ) {
        Icon(Icons.Rounded.FileUpload, contentDescription = null)
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            if (enabled) stringResource(R.string.editor_export_mp4) else "Primero selecciona un video en la pestaña 1"
        )
    }
}

@Composable
private fun EditorCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    content: @Composable () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, StudioBorder),
        colors = CardDefaults.cardColors(containerColor = StudioCard),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (icon != null) {
                    Icon(icon, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(20.dp))
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun CopyableMetadataField(
    label: String,
    value: String,
    minLines: Int = 1,
    onValueChange: (String) -> Unit,
    onCopy: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(label) },
            minLines = minLines,
            maxLines = minLines + 4,
            modifier = Modifier.weight(1f),
        )
        IconButton(
            onClick = onCopy,
            modifier = Modifier
                .padding(top = 8.dp)
                .size(48.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.ContentCopy,
                contentDescription = "Copiar $label",
                tint = ElectricCyan,
            )
        }
    }
}

@Composable
private fun VideoPreviewPlayer(videoUri: String) {
    val context = LocalContext.current
    val exoPlayer = remember(context) {
        ExoPlayer.Builder(context).build()
    }

    LaunchedEffect(videoUri) {
        exoPlayer.setMediaItem(MediaItem.fromUri(Uri.parse(videoUri)))
        exoPlayer.prepare()
    }

    DisposableEffect(Unit) {
        onDispose {
            exoPlayer.release()
        }
    }

    AndroidView(
        factory = { ctx ->
            PlayerView(ctx).apply {
                player = exoPlayer
                useController = true
            }
        },
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9f)
            .clip(RoundedCornerShape(14.dp))
            .background(ObsidianBg),
    )
}

private fun formatMs(ms: Long): String {
    val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds)
}
