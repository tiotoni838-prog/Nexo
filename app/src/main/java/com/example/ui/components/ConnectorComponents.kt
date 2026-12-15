package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Workspaces
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.connectors.ConnectorRegistry
import com.example.connectors.ConnectorSpec
import com.example.ui.theme.AetherAccent
import com.example.ui.theme.AetherBg
import com.example.ui.theme.AetherBorder
import com.example.ui.theme.AetherCard
import com.example.ui.theme.AetherCardElevated
import com.example.ui.theme.AetherEmerald
import com.example.ui.theme.AetherIndigo
import com.example.ui.theme.AetherInk
import com.example.ui.theme.AetherInkMuted
import com.example.ui.theme.AetherInkSecondary
import com.example.ui.theme.AetherSurface

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InlineConnectorCard(
    connector: ConnectorSpec,
    isConnected: Boolean,
    onOpenInChrome: (ConnectorSpec) -> Unit,
    onOpenInAppBrowser: (ConnectorSpec) -> Unit,
    onToggleConnected: (String) -> Unit,
    onOpenVideoStudio: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = AetherCard,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            1.dp,
            if (isConnected) AetherEmerald.copy(alpha = 0.45f) else AetherBorder,
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("connector_card_${connector.id}"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(AetherAccent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = categoryIcon(connector.category),
                        contentDescription = null,
                        tint = AetherAccent,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = connector.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = AetherInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = connector.category,
                        style = MaterialTheme.typography.labelSmall,
                        color = AetherInkMuted,
                    )
                }
                Surface(
                    onClick = { onToggleConnected(connector.id) },
                    color = if (isConnected) AetherEmerald.copy(alpha = 0.14f) else AetherSurface,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(
                        1.dp,
                        if (isConnected) AetherEmerald.copy(alpha = 0.5f) else AetherBorder,
                    ),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (isConnected) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = AetherEmerald,
                                modifier = Modifier.size(13.dp),
                            )
                        }
                        Text(
                            text = if (isConnected) "Conectado" else "Conectar",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isConnected) AetherEmerald else AetherInkSecondary,
                        )
                    }
                }
            }

            Text(
                text = connector.tagline,
                style = MaterialTheme.typography.bodyMedium,
                color = AetherInkSecondary,
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = { onOpenInChrome(connector) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AetherAccent,
                        contentColor = AetherBg,
                    ),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("connector_chrome_${connector.id}"),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Abrir en Chrome", style = MaterialTheme.typography.labelLarge)
                }

                OutlinedButton(
                    onClick = { onOpenInAppBrowser(connector) },
                    border = BorderStroke(1.dp, AetherBorder),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Icon(Icons.Rounded.DesktopWindows, contentDescription = null, tint = AetherIndigo, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Navegador App", style = MaterialTheme.typography.labelLarge, color = AetherInk)
                }

                if (connector.supportsVideoStudio && onOpenVideoStudio != null) {
                    OutlinedButton(
                        onClick = onOpenVideoStudio,
                        border = BorderStroke(1.dp, AetherIndigo.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Icon(Icons.Rounded.MovieCreation, contentDescription = null, tint = AetherIndigo, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Estudio MP4", style = MaterialTheme.typography.labelLarge, color = AetherIndigo)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConnectorsHubSheet(
    connectedIds: Set<String>,
    onDismiss: () -> Unit,
    onOpenInChrome: (ConnectorSpec) -> Unit,
    onOpenInAppBrowser: (ConnectorSpec) -> Unit,
    onToggleConnected: (String) -> Unit,
    onOpenVideoStudio: () -> Unit,
    onAskAiForConnector: (String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Todos") }

    val filtered = remember(searchQuery, selectedCategory) {
        ConnectorRegistry.searchCatalog(searchQuery, selectedCategory)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = AetherSurface,
        contentColor = AetherInk,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 420.dp, max = 680.dp)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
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
                    Icon(Icons.Rounded.Hub, contentDescription = null, tint = AetherAccent)
                    Column {
                        Text(
                            text = "Conectores Universales",
                            style = MaterialTheme.typography.titleLarge,
                            color = AetherInk,
                        )
                        Text(
                            text = "${ConnectorRegistry.allConnectors.size} plataformas + cualquiera por chat",
                            style = MaterialTheme.typography.labelSmall,
                            color = AetherInkMuted,
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Cerrar conectores", tint = AetherInkSecondary)
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Buscar YouTube, Hip-Hop, Spotify, PayPal...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = AetherInkMuted) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Limpiar", tint = AetherInkMuted)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = AetherCard,
                    unfocusedContainerColor = AetherCard,
                    focusedBorderColor = AetherAccent,
                    unfocusedBorderColor = AetherBorder,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("connectors_search_input"),
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ConnectorRegistry.categories.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat, style = MaterialTheme.typography.labelLarge) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AetherAccent.copy(alpha = 0.2f),
                            selectedLabelColor = AetherAccent,
                        ),
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(filtered, key = { it.id }) { spec ->
                    InlineConnectorCard(
                        connector = spec,
                        isConnected = spec.id in connectedIds,
                        onOpenInChrome = onOpenInChrome,
                        onOpenInAppBrowser = {
                            onOpenInAppBrowser(it)
                            onDismiss()
                        },
                        onToggleConnected = onToggleConnected,
                        onOpenVideoStudio = if (spec.supportsVideoStudio) {
                            {
                                onDismiss()
                                onOpenVideoStudio()
                            }
                        } else {
                            null
                        },
                    )
                }

                item {
                    Surface(
                        color = AetherCardElevated,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, AetherIndigo.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "¿Buscas otra plataforma del mundo?",
                                style = MaterialTheme.typography.titleMedium,
                                color = AetherInk,
                            )
                            Text(
                                text = "Pídeselo directo a Aether IA (por ejemplo: \"Conectar FL Studio\", \"Conectar Crunchyroll\" o \"Conectar Mercado Libre\") y generará el conector al instante.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = AetherInkSecondary,
                            )
                            if (searchQuery.isNotBlank()) {
                                Button(
                                    onClick = {
                                        val query = searchQuery
                                        onDismiss()
                                        onAskAiForConnector("Conectar $query y explicarme cómo usarlo")
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = AetherIndigo,
                                        contentColor = AetherBg,
                                    ),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Pedir conector \"$searchQuery\" a Aether IA")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun categoryIcon(category: String): ImageVector = when {
    category.contains("YouTube", ignoreCase = true) || category.contains("Video", ignoreCase = true) -> Icons.Rounded.PlayCircle
    category.contains("Música", ignoreCase = true) || category.contains("Hip-Hop", ignoreCase = true) -> Icons.Rounded.GraphicEq
    category.contains("Pagos", ignoreCase = true) || category.contains("Negocios", ignoreCase = true) -> Icons.Rounded.AccountBalanceWallet
    category.contains("Redes", ignoreCase = true) -> Icons.Rounded.Public
    category.contains("Google", ignoreCase = true) -> Icons.Rounded.Workspaces
    else -> Icons.Rounded.AutoAwesome
}
