package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.StudioPreferences
import com.example.ui.theme.AetherAccent
import com.example.ui.theme.AetherAmber
import com.example.ui.theme.AetherBg
import com.example.ui.theme.AetherBorder
import com.example.ui.theme.AetherCard
import com.example.ui.theme.AetherCrimson
import com.example.ui.theme.AetherEmerald
import com.example.ui.theme.AetherIndigo
import com.example.ui.theme.AetherInk
import com.example.ui.theme.AetherInkMuted
import com.example.ui.theme.AetherInkSecondary
import com.example.ui.theme.AetherSurface
import com.example.updates.AppUpdateUiState
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    preferences: StudioPreferences,
    currentVersionInfo: Pair<String, Long>,
    updateState: AppUpdateUiState,
    isAiKeyConfigured: Boolean,
    isTtsReady: Boolean,
    isTtsSpeaking: Boolean,
    onSelectAspectRatio: (String) -> Unit,
    onChangeTtsRate: (Float) -> Unit,
    onSelectCreatorStyle: (String) -> Unit,
    onSelectAiDepthMode: (String) -> Unit,
    onSelectUpdateChannel: (String) -> Unit,
    onSaveRemoteManifestUrl: (String) -> Unit,
    onCheckUpdatesNow: () -> Unit,
    onPreviewUpdateDialog: () -> Unit,
    onTestTtsVoice: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var manifestUrlInput by remember(preferences.remoteManifestUrl) {
        mutableStateOf(preferences.remoteManifestUrl)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AetherBg),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        TopAppBar(
            title = {
                Text(
                    text = stringResource(R.string.settings_title),
                    style = MaterialTheme.typography.titleLarge,
                )
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = AetherSurface,
                titleContentColor = AetherInk,
            ),
        )

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(
                            1.dp,
                            if (isAiKeyConfigured) AetherEmerald.copy(alpha = 0.45f) else AetherAmber.copy(alpha = 0.45f)
                        ),
                        colors = CardDefaults.cardColors(containerColor = AetherCard),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = if (isAiKeyConfigured) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = if (isAiKeyConfigured) AetherEmerald else AetherAmber,
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = if (isAiKeyConfigured) {
                                        "Motor Aether IA Activo"
                                    } else {
                                        "Clave GEMINI_API_KEY pendiente en Secrets"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (isAiKeyConfigured) AetherEmerald else AetherAmber,
                                )
                                Text(
                                    text = if (isAiKeyConfigured) {
                                        "Potenciado por gemini-4-hydrogen (análisis profundo y visión) con respaldo en gemini-3.5-flash-lite."
                                    } else {
                                        "Agrega GEMINI_API_KEY en el panel Secrets de AI Studio antes de compilar tu APK."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = AetherInkSecondary,
                                )
                            }
                        }
                    }
                }

                // Dual Update System Card (Google Play In-App Updates + Remote JSON / GitHub Releases)
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, AetherBorder),
                        colors = CardDefaults.cardColors(containerColor = AetherCard),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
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
                                    Icon(Icons.Rounded.SystemUpdate, contentDescription = null, tint = AetherAccent)
                                    Text(
                                        text = "Actualizaciones para Usuarios",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = AetherInk,
                                    )
                                }
                                Surface(
                                    color = AetherSurface,
                                    shape = RoundedCornerShape(50),
                                    border = BorderStroke(1.dp, AetherBorder),
                                ) {
                                    Text(
                                        text = "v${currentVersionInfo.first} (${currentVersionInfo.second})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AetherInkSecondary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    )
                                }
                            }

                            Text(
                                text = "Muestra automáticamente un cuadro de actualización con novedades a todos los dispositivos cuando publiques una versión superior en Google Play o en tu manifiesto JSON / GitHub Releases.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = AetherInkSecondary,
                            )

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                listOf(
                                    "BOTH" to "Ambos canales",
                                    "REMOTE_JSON" to "JSON / GitHub APK",
                                    "PLAY_STORE" to "Google Play",
                                ).forEach { (key, label) ->
                                    FilterChip(
                                        selected = preferences.updateChannel == key,
                                        onClick = { onSelectUpdateChannel(key) },
                                        label = { Text(label) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = AetherAccent.copy(alpha = 0.2f),
                                            selectedLabelColor = AetherAccent,
                                        ),
                                        modifier = Modifier.testTag("settings_update_channel_$key"),
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = manifestUrlInput,
                                onValueChange = { manifestUrlInput = it },
                                label = { Text("URL de manifiesto JSON o GitHub Release") },
                                placeholder = { Text("https://api.github.com/repos/usuario/app/releases/latest") },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = AetherAccent,
                                    unfocusedBorderColor = AetherBorder,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("settings_manifest_url_input"),
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedButton(
                                    onClick = { onSaveRemoteManifestUrl(manifestUrlInput) },
                                    border = BorderStroke(1.dp, AetherBorder),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text("Guardar URL", color = AetherInk)
                                }
                                Button(
                                    onClick = {
                                        onSaveRemoteManifestUrl(manifestUrlInput)
                                        onCheckUpdatesNow()
                                    },
                                    enabled = updateState !is AppUpdateUiState.Checking,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = AetherAccent,
                                        contentColor = AetherBg,
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("settings_check_updates_button"),
                                ) {
                                    if (updateState is AppUpdateUiState.Checking) {
                                        CircularProgressIndicator(
                                            color = AetherBg,
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp,
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                    }
                                    Text("Buscar ahora")
                                }
                            }

                            OutlinedButton(
                                onClick = onPreviewUpdateDialog,
                                border = BorderStroke(1.dp, AetherIndigo.copy(alpha = 0.55f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("settings_preview_update_dialog_button"),
                            ) {
                                Icon(Icons.Rounded.Visibility, contentDescription = null, tint = AetherIndigo, modifier = Modifier.size(17.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Probar cómo verán el cuadro tus usuarios", color = AetherIndigo)
                            }

                            when (updateState) {
                                is AppUpdateUiState.UpToDate -> {
                                    Text(
                                        text = "✓ ${updateState.detail} (v${updateState.currentVersionName})",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = AetherEmerald,
                                    )
                                }
                                is AppUpdateUiState.Error -> {
                                    Text(
                                        text = updateState.message,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = AetherCrimson,
                                    )
                                }
                                else -> Unit
                            }

                            Surface(
                                color = AetherSurface,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, AetherBorder),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = "Formato version.json compatible: {\"latestVersionCode\": 2, \"latestVersionName\": \"2.0\", \"title\": \"Nueva versión\", \"changelog\": \"Novedades...\", \"apkDirectUrl\": \"https://...\"} o enlace directo de GitHub Releases.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AetherInkMuted,
                                    modifier = Modifier.padding(10.dp),
                                )
                            }
                        }
                    }
                }

                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, AetherBorder),
                        colors = CardDefaults.cardColors(containerColor = AetherCard),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = AetherAccent)
                                Text(
                                    text = "Inteligencia Artificial y Estudio",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = AetherInk,
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(
                                    "PROFUNDO" to "Profundo (4 Hydrogen)",
                                    "RAPIDO" to "Rápido (Flash-Lite)",
                                ).forEach { (key, label) ->
                                    FilterChip(
                                        selected = preferences.aiDepthMode == key,
                                        onClick = { onSelectAiDepthMode(key) },
                                        label = { Text(label) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = AetherAccent.copy(alpha = 0.2f),
                                            selectedLabelColor = AetherAccent,
                                        ),
                                        modifier = Modifier.testTag("settings_ai_mode_$key"),
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Formato predeterminado de exportación",
                                style = MaterialTheme.typography.titleMedium,
                                color = AetherInk,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("16:9", "9:16", "ORIGINAL").forEach { ratio ->
                                    FilterChip(
                                        selected = preferences.defaultAspectRatio == ratio,
                                        onClick = { onSelectAspectRatio(ratio) },
                                        label = { Text(ratio) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = AetherAccent.copy(alpha = 0.2f),
                                            selectedLabelColor = AetherAccent,
                                        ),
                                        modifier = Modifier.testTag("settings_ratio_$ratio"),
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "Velocidad de narración (TTS)",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = AetherInk,
                                )
                                Text(
                                    text = String.format(Locale.getDefault(), "%.2fx", preferences.ttsSpeechRate),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = AetherIndigo,
                                )
                            }
                            Slider(
                                value = preferences.ttsSpeechRate,
                                onValueChange = onChangeTtsRate,
                                valueRange = 0.7f..1.5f,
                                colors = SliderDefaults.colors(
                                    thumbColor = AetherIndigo,
                                    activeTrackColor = AetherIndigo,
                                    inactiveTrackColor = AetherBorder,
                                ),
                                modifier = Modifier.testTag("settings_tts_slider"),
                            )
                            OutlinedButton(
                                onClick = onTestTtsVoice,
                                enabled = isTtsReady,
                                border = BorderStroke(1.dp, AetherIndigo.copy(alpha = 0.55f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Icon(
                                    imageVector = if (isTtsSpeaking) Icons.Rounded.Stop else Icons.Rounded.GraphicEq,
                                    contentDescription = null,
                                    tint = AetherIndigo,
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isTtsSpeaking) "Detener prueba de voz" else "Probar voz de narración",
                                    color = AetherIndigo,
                                )
                            }

                            Text(
                                text = "Estilo de respuesta y guiones",
                                style = MaterialTheme.typography.titleMedium,
                                color = AetherInk,
                            )
                            val styles = listOf(
                                "Dinámico y directo",
                                "Documental narrativo",
                                "Análisis técnico",
                                "Entretenimiento ágil",
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                styles.forEach { style ->
                                    FilterChip(
                                        selected = preferences.creatorStyle == style,
                                        onClick = { onSelectCreatorStyle(style) },
                                        label = { Text(style) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = AetherIndigo.copy(alpha = 0.2f),
                                            selectedLabelColor = AetherIndigo,
                                        ),
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, AetherBorder),
                        colors = CardDefaults.cardColors(containerColor = AetherCard),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(Icons.Rounded.Storage, contentDescription = null, tint = AetherAccent)
                                Text(
                                    text = "Privacidad y Almacenamiento Local",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = AetherInk,
                                )
                            }
                            Text(
                                text = "Tus conversaciones, conectores activos, proyectos y misiones se almacenan localmente en tu dispositivo. Tus sesiones de YouTube, Google o pagos se abren directamente en tu navegador Google Chrome oficial sin exponer contraseñas.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = AetherInkSecondary,
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(Icons.Rounded.Security, contentDescription = null, tint = AetherAmber)
                                Text(
                                    text = "Uso responsable y derechos de autor",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = AetherInk,
                                )
                            }
                            Text(
                                text = stringResource(R.string.policy_notice),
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
