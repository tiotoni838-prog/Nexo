package com.example.ui.screens

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.URLUtil
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Smartphone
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.browser.ChromeLauncher
import com.example.ui.components.FormattedAiText
import com.example.ui.theme.AetherAccent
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
import com.example.ui.viewmodel.BrowserAnalysisState
import com.example.ui.viewmodel.BrowserTabState
import org.json.JSONTokener

const val AETHER_CHROME_HOME = "aether://home"
private const val DESKTOP_CHROME_UA =
    "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/134.0.0.0 Safari/537.36"

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ChromeBrowserScreen(
    tabs: List<BrowserTabState>,
    activeTabId: Long,
    desktopMode: Boolean,
    analysisState: BrowserAnalysisState,
    onNavigate: (String) -> Unit,
    onGoHome: () -> Unit,
    onAddTab: () -> Unit,
    onSelectTab: (Long) -> Unit,
    onCloseTab: (Long) -> Unit,
    onSyncTabMetadata: (tabId: Long, url: String, title: String?) -> Unit,
    onToggleDesktopMode: () -> Unit,
    onAnalyzePage: (url: String, title: String, visibleText: String) -> Unit,
    onDismissAnalysis: () -> Unit,
    onCreateStudioProject: (title: String, url: String, markdown: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val focusManager = LocalFocusManager.current
    val activeTab = tabs.firstOrNull { it.id == activeTabId } ?: tabs.first()
    val isHomePage = activeTab.url == AETHER_CHROME_HOME

    var omniboxText by remember(activeTab.id, activeTab.url) {
        mutableStateOf(if (isHomePage) "" else activeTab.url)
    }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var lastHandledRequestVersion by remember { mutableLongStateOf(-1L) }
    var lastHandledTabId by remember { mutableLongStateOf(-1L) }
    var lastDesktopMode by remember { mutableStateOf(desktopMode) }
    var pageProgress by remember { mutableIntStateOf(100) }
    var menuExpanded by remember { mutableStateOf(false) }
    var showTabsSheet by remember { mutableStateOf(false) }
    var customFullscreenView by remember { mutableStateOf<View?>(null) }
    var customViewCallback by remember { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }
    var pendingFileCallback by remember { mutableStateOf<ValueCallback<Array<Uri>>?>(null) }

    val fileChooserLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        pendingFileCallback?.onReceiveValue(uris.toTypedArray())
        pendingFileCallback = null
    }

    DisposableEffect(Unit) {
        onDispose {
            pendingFileCallback?.onReceiveValue(null)
            pendingFileCallback = null
            customViewCallback?.onCustomViewHidden()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(AetherBg),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Single clean Chrome omnibox header (no nested tab bars)
            Surface(
                color = AetherSurface,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        IconButton(
                            onClick = {
                                if (webViewRef?.canGoBack() == true) {
                                    webViewRef?.goBack()
                                } else if (!isHomePage) {
                                    onGoHome()
                                }
                            },
                            modifier = Modifier.size(38.dp),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Atrás",
                                tint = AetherInkSecondary,
                                modifier = Modifier.size(19.dp),
                            )
                        }

                        IconButton(
                            onClick = { onGoHome() },
                            modifier = Modifier.size(36.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Home,
                                contentDescription = "Inicio de Chrome",
                                tint = if (isHomePage) AetherAccent else AetherInkSecondary,
                                modifier = Modifier.size(19.dp),
                            )
                        }

                        Surface(
                            color = AetherCard,
                            shape = RoundedCornerShape(24.dp),
                            border = BorderStroke(1.dp, AetherBorder),
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = if (omniboxText.startsWith("https://")) Icons.Rounded.Lock else Icons.Rounded.Search,
                                    contentDescription = null,
                                    tint = if (omniboxText.startsWith("https://")) AetherEmerald else AetherInkMuted,
                                    modifier = Modifier.size(15.dp),
                                )
                                Box(
                                    modifier = Modifier.weight(1f),
                                    contentAlignment = Alignment.CenterStart,
                                ) {
                                    if (omniboxText.isEmpty()) {
                                        Text(
                                            text = "Buscar en Google o escribir URL...",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = AetherInkMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    BasicTextField(
                                        value = omniboxText,
                                        onValueChange = { omniboxText = it },
                                        singleLine = true,
                                        textStyle = TextStyle(
                                            fontFamily = InterFontFamily,
                                            color = AetherInk,
                                            fontSize = 14.sp,
                                        ),
                                        cursorBrush = SolidColor(AetherAccent),
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                                        keyboardActions = KeyboardActions(
                                            onGo = {
                                                focusManager.clearFocus()
                                                onNavigate(omniboxText)
                                            }
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("chrome_omnibox_input"),
                                    )
                                }
                                if (!isHomePage) {
                                    IconButton(
                                        onClick = { webViewRef?.reload() },
                                        modifier = Modifier.size(28.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Refresh,
                                            contentDescription = "Recargar",
                                            tint = AetherInkSecondary,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                            }
                        }

                        // Compact Chrome tab switcher badge [N]
                        IconButton(
                            onClick = { showTabsSheet = true },
                            modifier = Modifier
                                .size(38.dp)
                                .testTag("chrome_tabs_badge_button"),
                        ) {
                            Surface(
                                color = AetherSurface,
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(1.5.dp, AetherInkSecondary),
                                modifier = Modifier.size(20.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = tabs.size.toString(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AetherInk,
                                    )
                                }
                            }
                        }

                        Box {
                            IconButton(
                                onClick = { menuExpanded = true },
                                modifier = Modifier
                                    .size(38.dp)
                                    .testTag("chrome_menu_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MoreVert,
                                    contentDescription = "Opciones de Chrome",
                                    tint = AetherInkSecondary,
                                )
                            }
                            DropdownMenu(
                                expanded = menuExpanded,
                                onDismissRequest = { menuExpanded = false },
                                containerColor = AetherCardElevated,
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Abrir en Google Chrome real") },
                                    leadingIcon = { Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, tint = AetherAccent) },
                                    onClick = {
                                        menuExpanded = false
                                        val target = if (isHomePage) "https://www.google.com" else (webViewRef?.url ?: activeTab.url)
                                        ChromeLauncher.openInGoogleChrome(context, target)
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text(if (desktopMode) "Cambiar a Vista Móvil" else "Activar Modo PC / Escritorio") },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = if (desktopMode) Icons.Rounded.Smartphone else Icons.Rounded.DesktopWindows,
                                            contentDescription = null,
                                            tint = AetherIndigo,
                                        )
                                    },
                                    onClick = {
                                        menuExpanded = false
                                        onToggleDesktopMode()
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Adelante") },
                                    leadingIcon = { Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = AetherInkSecondary) },
                                    onClick = {
                                        menuExpanded = false
                                        webViewRef?.goForward()
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Nueva pestaña") },
                                    leadingIcon = { Icon(Icons.Rounded.Add, contentDescription = null, tint = AetherEmerald) },
                                    onClick = {
                                        menuExpanded = false
                                        onAddTab()
                                    },
                                )
                                if (!isHomePage) {
                                    DropdownMenuItem(
                                        text = { Text("Copiar enlace actual") },
                                        leadingIcon = { Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = AetherInkSecondary) },
                                        onClick = {
                                            menuExpanded = false
                                            val link = webViewRef?.url ?: activeTab.url
                                            clipboard.setText(AnnotatedString(link))
                                            Toast.makeText(context, "Enlace copiado", Toast.LENGTH_SHORT).show()
                                        },
                                    )
                                }
                            }
                        }
                    }

                    if (!isHomePage && pageProgress in 1..99) {
                        LinearProgressIndicator(
                            progress = { pageProgress / 100f },
                            color = AetherAccent,
                            trackColor = AetherBorder,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.dp),
                        )
                    } else {
                        HorizontalDivider(color = AetherBorder.copy(alpha = 0.6f), thickness = 0.75.dp)
                    }
                }
            }

            if (analysisState is BrowserAnalysisState.Result) {
                Surface(
                    color = AetherCard,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, AetherAccent.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Resumen Aether IA", style = MaterialTheme.typography.titleMedium, color = AetherAccent)
                            OutlinedButton(onClick = onDismissAnalysis, border = BorderStroke(1.dp, AetherBorder)) {
                                Text("Cerrar", color = AetherInkSecondary)
                            }
                        }
                        FormattedAiText(markdown = analysisState.markdown)
                        Button(
                            onClick = { onCreateStudioProject(analysisState.title, analysisState.url, analysisState.markdown) },
                            colors = ButtonDefaults.buttonColors(containerColor = AetherAccent, contentColor = AetherBg),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Rounded.MovieCreation, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Convertir en Proyecto del Estudio")
                        }
                    }
                }
            } else if (analysisState is BrowserAnalysisState.Error) {
                Surface(
                    color = AetherCrimson.copy(alpha = 0.14f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                ) {
                    Text(analysisState.message, color = AetherCrimson, modifier = Modifier.padding(12.dp))
                }
            }

            // Body: Clean New Tab Start Page OR Full-Height Chromium WebView
            if (isHomePage) {
                ChromeCleanStartPage(
                    onSearchOrNavigate = { q ->
                        omniboxText = q
                        onNavigate(q)
                    },
                    onOpenRealChrome = { ChromeLauncher.openInGoogleChrome(context, "https://www.google.com") },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                )
            } else {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                ) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            WebView(ctx).apply {
                                layoutParams = ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                )
                                CookieManager.getInstance().setAcceptCookie(true)
                                CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                                configureCleanChromeSettings(this, desktopMode)

                                setDownloadListener { downloadUrl, userAgent, contentDisposition, mimetype, _ ->
                                    enqueueChromeDownload(ctx, downloadUrl, userAgent, contentDisposition, mimetype)
                                }

                                webChromeClient = object : WebChromeClient() {
                                    override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                        pageProgress = newProgress
                                    }

                                    override fun onReceivedTitle(view: WebView?, title: String?) {
                                        onSyncTabMetadata(activeTab.id, view?.url.orEmpty(), title)
                                    }

                                    override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                                        customFullscreenView = view
                                        customViewCallback = callback
                                    }

                                    override fun onHideCustomView() {
                                        customFullscreenView = null
                                        customViewCallback = null
                                    }

                                    override fun onShowFileChooser(
                                        webView: WebView?,
                                        filePathCallback: ValueCallback<Array<Uri>>?,
                                        fileChooserParams: FileChooserParams?,
                                    ): Boolean {
                                        pendingFileCallback?.onReceiveValue(null)
                                        pendingFileCallback = filePathCallback
                                        val mimeTypes = fileChooserParams?.acceptTypes
                                            ?.filter { it.isNotBlank() }
                                            ?.toTypedArray()
                                            ?: arrayOf("*/*")
                                        fileChooserLauncher.launch(if (mimeTypes.isEmpty()) arrayOf("*/*") else mimeTypes)
                                        return true
                                    }
                                }

                                webViewClient = object : WebViewClient() {
                                    override fun shouldOverrideUrlLoading(
                                        view: WebView?,
                                        request: WebResourceRequest?,
                                    ): Boolean {
                                        val target = request?.url?.toString() ?: return true
                                        return !(target.startsWith("https://") || target.startsWith("http://"))
                                    }

                                    override fun onPageFinished(view: WebView?, url: String?) {
                                        if (!url.isNullOrBlank()) {
                                            omniboxText = url
                                            onSyncTabMetadata(activeTab.id, url, view?.title)
                                        }
                                    }
                                }

                                webViewRef = this
                                lastHandledTabId = activeTab.id
                                lastHandledRequestVersion = activeTab.requestVersion
                                lastDesktopMode = desktopMode
                                loadUrl(activeTab.url)
                            }
                        },
                        update = { webView ->
                            webViewRef = webView
                            if (lastDesktopMode != desktopMode) {
                                lastDesktopMode = desktopMode
                                configureCleanChromeSettings(webView, desktopMode)
                                webView.reload()
                            }
                            if (activeTab.id != lastHandledTabId || activeTab.requestVersion != lastHandledRequestVersion) {
                                lastHandledTabId = activeTab.id
                                lastHandledRequestVersion = activeTab.requestVersion
                                omniboxText = activeTab.url
                                webView.loadUrl(activeTab.url)
                            }
                        },
                    )

                    // Subtle discreet AI page reader pill
                    Surface(
                        onClick = {
                            val wv = webViewRef ?: return@Surface
                            val pageUrl = wv.url ?: activeTab.url
                            val pageTitle = wv.title ?: pageUrl
                            wv.evaluateJavascript("(document.body ? document.body.innerText : '').slice(0, 12000)") { raw ->
                                val decoded = runCatching {
                                    if (raw == null || raw == "null") "" else (JSONTokener(raw).nextValue() as? String).orEmpty()
                                }.getOrDefault("")
                                onAnalyzePage(pageUrl, pageTitle, decoded)
                            }
                        },
                        color = AetherSurface.copy(alpha = 0.92f),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, AetherBorder),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(14.dp)
                            .testTag("analyze_browser_page_button"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            if (analysisState is BrowserAnalysisState.Loading) {
                                CircularProgressIndicator(color = AetherAccent, modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                                Text("Leyendo...", style = MaterialTheme.typography.labelLarge, color = AetherInk)
                            } else {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = AetherAccent, modifier = Modifier.size(15.dp))
                                Text("Leer con Aether", style = MaterialTheme.typography.labelLarge, color = AetherInk)
                            }
                        }
                    }
                }
            }
        }

        customFullscreenView?.let { fsView ->
            AndroidView(
                factory = { ctx ->
                    FrameLayout(ctx).apply {
                        addView(
                            fsView,
                            ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT,
                            )
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxSize()
                    .background(AetherBg),
            )
        }
    }

    if (showTabsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showTabsSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = AetherSurface,
            contentColor = AetherInk,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 240.dp, max = 480.dp)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Pestañas abiertas (${tabs.size})", style = MaterialTheme.typography.titleLarge, color = AetherInk)
                    Button(
                        onClick = {
                            onAddTab()
                            showTabsSheet = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AetherAccent, contentColor = AetherBg),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Nueva pestaña")
                    }
                }
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(tabs, key = { it.id }) { tab ->
                        val selected = tab.id == activeTab.id
                        Surface(
                            onClick = {
                                onSelectTab(tab.id)
                                showTabsSheet = false
                            },
                            color = if (selected) AetherCardElevated else AetherCard,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, if (selected) AetherAccent.copy(alpha = 0.6f) else AetherBorder),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(Icons.Rounded.Public, contentDescription = null, tint = if (selected) AetherAccent else AetherInkMuted)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(tab.title, style = MaterialTheme.typography.titleMedium, color = AetherInk, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(if (tab.url == AETHER_CHROME_HOME) "Página de inicio" else tab.url, style = MaterialTheme.typography.labelSmall, color = AetherInkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                IconButton(onClick = { onCloseTab(tab.id) }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Cerrar pestaña", tint = AetherInkMuted)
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
private fun ChromeCleanStartPage(
    onSearchOrNavigate: (String) -> Unit,
    onOpenRealChrome: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var searchInput by remember { mutableStateOf("") }
    val focusManager = LocalFocusManager.current

    val shortcuts = remember {
        listOf(
            "Google" to "https://www.google.com",
            "YouTube Studio" to "https://studio.youtube.com",
            "YouTube" to "https://m.youtube.com",
            "BeatStars" to "https://www.beatstars.com",
            "Google Drive" to "https://drive.google.com",
            "PayPal" to "https://www.paypal.com",
            "Canva" to "https://www.canva.com",
            "GitHub" to "https://github.com",
        )
    }

    Box(
        modifier = modifier.padding(20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 620.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Text(
                text = "Google Chrome",
                style = MaterialTheme.typography.displaySmall,
                color = AetherInk,
            )

            Surface(
                color = AetherCard,
                shape = RoundedCornerShape(28.dp),
                border = BorderStroke(1.dp, AetherBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = AetherInkMuted)
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (searchInput.isEmpty()) {
                            Text("Buscar en Google o escribir dirección web", style = MaterialTheme.typography.bodyLarge, color = AetherInkMuted)
                        }
                        BasicTextField(
                            value = searchInput,
                            onValueChange = { searchInput = it },
                            singleLine = true,
                            textStyle = TextStyle(fontFamily = InterFontFamily, color = AetherInk, fontSize = 15.sp),
                            cursorBrush = SolidColor(AetherAccent),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(
                                onSearch = {
                                    focusManager.clearFocus()
                                    onSearchOrNavigate(searchInput.ifBlank { "https://www.google.com" })
                                }
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    if (searchInput.isNotBlank()) {
                        Surface(
                            onClick = { onSearchOrNavigate(searchInput) },
                            color = AetherAccent,
                            shape = RoundedCornerShape(50),
                        ) {
                            Text(
                                text = "Ir",
                                style = MaterialTheme.typography.labelLarge,
                                color = AetherBg,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                shortcuts.forEach { (label, url) ->
                    Surface(
                        onClick = { onSearchOrNavigate(url) },
                        color = AetherCard,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, AetherBorder),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Rounded.Public, contentDescription = null, tint = AetherAccent, modifier = Modifier.size(16.dp))
                            Text(label, style = MaterialTheme.typography.labelLarge, color = AetherInk)
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = onOpenRealChrome,
                border = BorderStroke(1.dp, AetherAccent.copy(alpha = 0.6f)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.testTag("start_open_real_chrome_button"),
            ) {
                Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, tint = AetherAccent, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Abrir directamente en Google Chrome", color = AetherAccent)
            }
        }
    }
}

private fun configureCleanChromeSettings(webView: WebView, desktopMode: Boolean) {
    webView.settings.apply {
        javaScriptEnabled = true
        domStorageEnabled = true
        databaseEnabled = true
        allowFileAccess = false
        allowContentAccess = true
        builtInZoomControls = true
        displayZoomControls = false
        useWideViewPort = desktopMode
        loadWithOverviewMode = desktopMode
        mediaPlaybackRequiresUserGesture = false
        mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
        userAgentString = if (desktopMode) {
            DESKTOP_CHROME_UA
        } else {
            WebSettings.getDefaultUserAgent(webView.context).replace("; wv", "")
        }
    }
}

private fun enqueueChromeDownload(
    context: Context,
    url: String,
    userAgent: String,
    contentDisposition: String,
    mimetype: String,
) {
    if (!url.startsWith("http://") && !url.startsWith("https://")) {
        ChromeLauncher.openInGoogleChrome(context, url)
        return
    }
    try {
        val fileName = URLUtil.guessFileName(url, contentDisposition, mimetype)
        val request = DownloadManager.Request(Uri.parse(url)).apply {
            setMimeType(mimetype)
            addRequestHeader("User-Agent", userAgent)
            setTitle(fileName)
            setDescription("Descargando desde Aether Studio")
            setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            setDestinationInExternalFilesDir(context, Environment.DIRECTORY_DOWNLOADS, fileName)
        }
        val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        dm.enqueue(request)
        Toast.makeText(context, "Descargando $fileName...", Toast.LENGTH_SHORT).show()
    } catch (_: Exception) {
        ChromeLauncher.openInGoogleChrome(context, url)
    }
}
