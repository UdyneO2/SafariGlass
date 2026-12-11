package com.udyneos.safari.ui.browser

import android.annotation.SuppressLint
import android.net.Uri
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.udyneos.safari.data.FavoriteItem
import com.udyneos.safari.data.HistoryEntry
import com.udyneos.safari.data.ReaderPaper
import com.udyneos.safari.engine.ChromeExtensionLoader
import com.udyneos.safari.engine.MultiPartDownloadEngine
import com.udyneos.safari.engine.UserScriptBank
import com.udyneos.safari.ui.BrowserTab
import com.udyneos.safari.ui.BrowserViewModel
import com.udyneos.safari.ui.ReaderArticle
import com.udyneos.safari.ui.settings.DownloadsSheet
import com.udyneos.safari.ui.settings.SettingsSheet
import com.udyneos.safari.ui.theme.GlassSurface

@Composable
fun BrowserScreen(vm: BrowserViewModel) {
    val tabs by vm.tabs.collectAsState()
    val activeTabId by vm.activeTabId.collectAsState()
    val activeTab = tabs.firstOrNull { it.id == activeTabId } ?: tabs.first()
    val prefs by vm.prefsState.collectAsState()
    val history by vm.historyState.collectAsState()
    val blockedCount by vm.blockedCount.collectAsState()
    val detectedMedia by vm.detectedMedia.collectAsState()
    val readerArticle by vm.readerArticle.collectAsState()
    val downloads by MultiPartDownloadEngine.tasks.collectAsState()

    var showTabOverview by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var showDownloads by remember { mutableStateOf(false) }
    var showShieldPopover by remember { mutableStateOf(false) }
    var isBarMinimized by remember { mutableStateOf(false) }
    var pageLoadProgress by remember { mutableIntStateOf(100) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    // Reset minimized state when switching tabs or returning to Start Page
    LaunchedEffect(activeTab.id, activeTab.isStartPage) {
        isBarMinimized = false
    }

    val activeHost = remember(activeTab.url) {
        runCatching { Uri.parse(activeTab.url).host }.getOrNull().orEmpty()
    }

    val floatingClearance by animateDpAsState(
        targetValue = if (isBarMinimized) 58.dp else 118.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "floatingClearance"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding()
    ) {
        // Full-bleed viewport so content flows naturally behind the floating iOS Safari glass bar
        Box(modifier = Modifier.fillMaxSize()) {
            if (showTabOverview) {
                TabOverviewGrid(
                    tabs = tabs,
                    activeTabId = activeTabId,
                    onSelectTab = {
                        vm.selectTab(it)
                        showTabOverview = false
                    },
                    onCloseTab = { vm.closeTab(it) },
                    onAddTab = { group ->
                        vm.addTab(group)
                        showTabOverview = false
                    },
                    onDone = { showTabOverview = false }
                )
            } else if (readerArticle != null) {
                ReaderModeView(
                    article = readerArticle!!,
                    fontSize = prefs.readerFontSize,
                    paper = prefs.readerPaper,
                    bottomPadding = floatingClearance,
                    onFontChange = { delta -> vm.updateSettings { it.copy(readerFontSize = it.readerFontSize + delta) } },
                    onPaperChange = { paper -> vm.updateSettings { it.copy(readerPaper = paper) } },
                    onClose = { vm.closeReaderMode() }
                )
            } else if (activeTab.isStartPage) {
                StartPageDashboard(
                    favorites = prefs.favorites,
                    blockedCount = blockedCount,
                    activeExtensionCount = if (prefs.chromeExtensionsEnabled) prefs.chromeExtensions.count { it.enabled } else 0,
                    recentHistory = history.take(4),
                    bottomPadding = floatingClearance,
                    onScrollDirectionChanged = { scrollingDown ->
                        isBarMinimized = scrollingDown
                    },
                    onOpenUrl = { vm.navigate(it) },
                    onAddFavorite = { title, url -> vm.addFavorite(title, url) },
                    onRemoveFavorite = { id -> vm.removeFavorite(id) },
                    onTestMultiPart = {
                        vm.enqueueDownload("https://speed.hetzner.de/10MB.bin", "sample_10mb.bin")
                        showDownloads = true
                    }
                )
            } else {
                SafariWebView(
                    tab = activeTab,
                    vm = vm,
                    onProgressChanged = { pageLoadProgress = it },
                    onScrollDirectionChanged = { scrollingDown ->
                        if (!showShieldPopover) {
                            isBarMinimized = scrollingDown
                        }
                    },
                    onWebViewReady = { webViewRef = it }
                )
            }
        }

        // Top subtle progress line while loading page
        if (!activeTab.isStartPage && !showTabOverview && pageLoadProgress in 1..99) {
            LinearProgressIndicator(
                progress = { pageLoadProgress / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .height(2.5.dp)
                    .align(Alignment.TopCenter),
                color = MaterialTheme.colorScheme.primary,
                trackColor = Color.Transparent
            )
        }

        // Floating Bottom Stack (Per-Site Shield, Auto-Capture Pill, and iOS Safari Floating Glass Bar)
        if (!showTabOverview) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                MaterialTheme.colorScheme.background.copy(alpha = if (isBarMinimized) 0.14f else 0.46f)
                            )
                        )
                    )
                    .navigationBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Per-Site Shield Popover
                AnimatedVisibility(
                    visible = showShieldPopover,
                    enter = slideInVertically { it / 2 } + fadeIn(),
                    exit = slideOutVertically { it / 2 } + fadeOut()
                ) {
                    val isWhitelisted = vm.interceptor.isSiteWhitelisted(activeHost, prefs)
                    GlassSurface(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = Color(0xFF34C759))
                                Spacer(Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(activeHost.ifEmpty { "Start Page" }, fontWeight = FontWeight.Bold)
                                    Text("${activeTab.blockedOnTab} trackers blocked • Cookie sync active", style = MaterialTheme.typography.labelSmall)
                                }
                                IconButton(onClick = { showShieldPopover = false }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Close")
                                }
                            }
                            if (activeHost.isNotEmpty()) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("Adblock for this site", modifier = Modifier.weight(1f))
                                    Switch(
                                        checked = prefs.adblockEnabled && !isWhitelisted,
                                        onCheckedChange = {
                                            vm.toggleDomainWhitelist(activeHost)
                                            webViewRef?.reload()
                                        }
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("Request Desktop Site (macOS Safari)", modifier = Modifier.weight(1f))
                                    Switch(
                                        checked = activeTab.isDesktopMode,
                                        onCheckedChange = {
                                            vm.toggleDesktopMode()
                                            webViewRef?.settings?.userAgentString =
                                                if (!activeTab.isDesktopMode) UserScriptBank.DESKTOP_USER_AGENT else null
                                            webViewRef?.reload()
                                        }
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Auto-Capture Media Sniffer", modifier = Modifier.weight(1f))
                                Switch(
                                    checked = prefs.autoCaptureMedia,
                                    onCheckedChange = { on -> vm.updateSettings { it.copy(autoCaptureMedia = on) } }
                                )
                            }
                            if (activeTab.url.isNotBlank()) {
                                OutlinedButton(
                                    onClick = {
                                        vm.shareFileOrUrl(activeTab.url, activeTab.title)
                                        showShieldPopover = false
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Share Page via Ngirim / Apps")
                                }
                            }
                        }
                    }
                }

                // Floating Auto-Capture Media Pill
                AnimatedVisibility(
                    visible = detectedMedia != null && !showShieldPopover,
                    enter = slideInVertically { it / 2 } + fadeIn(),
                    exit = slideOutVertically { it / 2 } + fadeOut()
                ) {
                    detectedMedia?.let { media ->
                        GlassSurface(shape = CircleShape) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Rounded.Movie, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Column(modifier = Modifier.weight(1f, fill = false)) {
                                    Text(media.title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelLarge)
                                    Text("Detected ${media.type} stream", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                                }
                                FilledTonalButton(
                                    onClick = {
                                        vm.enqueueDownload(media.url, media.title)
                                        vm.dismissMediaBanner()
                                        showDownloads = true
                                    },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                                ) {
                                    Text("Download")
                                }
                                IconButton(onClick = { vm.dismissMediaBanner() }, modifier = Modifier.size(28.dp)) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Dismiss", modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }

                // Floating iOS Safari Glass Bar (Shrinks smoothly while browsing down, expands on scroll up or tap)
                FloatingSafariGlassBar(
                    activeTab = activeTab,
                    tabCount = tabs.size,
                    activeDownloads = downloads.count { it.status.name == "DOWNLOADING" || it.status.name == "QUEUED" },
                    history = history,
                    isReaderActive = readerArticle != null,
                    isMinimized = isBarMinimized,
                    onExpand = { isBarMinimized = false },
                    onNavigate = {
                        isBarMinimized = false
                        vm.navigate(it)
                    },
                    onBack = {
                        if (readerArticle != null) {
                            vm.closeReaderMode()
                        } else if (webViewRef?.canGoBack() == true) {
                            webViewRef?.goBack()
                        } else {
                            vm.goHome()
                        }
                    },
                    onForward = { if (webViewRef?.canGoForward() == true) webViewRef?.goForward() },
                    onToggleReader = {
                        if (readerArticle != null) {
                            vm.closeReaderMode()
                        } else {
                            webViewRef?.evaluateJavascript(UserScriptBank.READER_EXTRACTOR_JS) { res ->
                                if (res != null) vm.parseReaderResult(res)
                            }
                        }
                    },
                    onReload = { webViewRef?.reload() },
                    onSwitchTab = { delta ->
                        val idx = tabs.indexOfFirst { it.id == activeTabId }
                        if (idx != -1 && tabs.size > 1) {
                            val nextIdx = (idx + delta + tabs.size) % tabs.size
                            vm.selectTab(tabs[nextIdx].id)
                        }
                    },
                    onOpenShield = {
                        isBarMinimized = false
                        showShieldPopover = !showShieldPopover
                    },
                    onOpenTabs = { showTabOverview = true },
                    onOpenDownloads = { showDownloads = true },
                    onOpenSettings = { showSettings = true }
                )
            }
        }
    }

    if (showSettings) {
        SettingsSheet(vm = vm, onDismiss = { showSettings = false })
    }
    if (showDownloads) {
        DownloadsSheet(vm = vm, onDismiss = { showDownloads = false })
    }
}

@Composable
private fun FloatingSafariGlassBar(
    activeTab: BrowserTab,
    tabCount: Int,
    activeDownloads: Int,
    history: List<HistoryEntry>,
    isReaderActive: Boolean,
    isMinimized: Boolean,
    onExpand: () -> Unit,
    onNavigate: (String) -> Unit,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onToggleReader: () -> Unit,
    onReload: () -> Unit,
    onSwitchTab: (Int) -> Unit,
    onOpenShield: () -> Unit,
    onOpenTabs: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenSettings: () -> Unit
) {
    var text by remember(activeTab.url) { mutableStateOf(activeTab.url) }
    var isFocused by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current

    val effectiveMinimized = isMinimized && !isFocused

    val suggestions = remember(text, isFocused, history) {
        if (!isFocused || text.isBlank()) emptyList()
        else history.filter {
            it.title.contains(text, ignoreCase = true) || it.url.contains(text, ignoreCase = true)
        }.take(4)
    }

    // Smooth iOS spring animations for width fraction, corner radius, elevation, and scale
    val barWidthFraction by animateFloatAsState(
        targetValue = if (effectiveMinimized) 0.56f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "safariPillWidth"
    )
    val pillCornerRadius by animateDpAsState(
        targetValue = if (effectiveMinimized) 26.dp else 22.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
        label = "safariPillCorner"
    )
    val pillScale by animateFloatAsState(
        targetValue = if (effectiveMinimized) 0.94f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMedium),
        label = "safariPillScale"
    )

    val displayDomain = remember(activeTab.url, activeTab.isStartPage) {
        if (activeTab.isStartPage || activeTab.url.isBlank()) "Start Page"
        else runCatching { Uri.parse(activeTab.url).host?.removePrefix("www.") }.getOrNull() ?: activeTab.url
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Omnibox history autocomplete card when typing
        AnimatedVisibility(
            visible = suggestions.isNotEmpty(),
            enter = expandVertically(expandFrom = Alignment.Bottom) + fadeIn(),
            exit = shrinkVertically(shrinkTowards = Alignment.Bottom) + fadeOut()
        ) {
            GlassSurface(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    suggestions.forEach { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    text = item.url
                                    onNavigate(item.url)
                                    focusManager.clearFocus()
                                }
                                .padding(vertical = 4.dp, horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelMedium)
                                Text(item.url, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                            }
                        }
                    }
                }
            }
        }

        // Main Floating Address Capsule (Morphs between compact domain pill & full search capsule)
        var swipeAccum by remember { mutableFloatStateOf(0f) }
        GlassSurface(
            shape = RoundedCornerShape(pillCornerRadius),
            tonalElevation = if (effectiveMinimized) 10.dp else 8.dp,
            blurRadius = if (effectiveMinimized) 44f else 38f,
            glassAlpha = if (effectiveMinimized) 0.56f else 0.62f,
            modifier = Modifier
                .fillMaxWidth(barWidthFraction)
                .graphicsLayer {
                    scaleX = pillScale
                    scaleY = pillScale
                }
                .pointerInput(tabCount) {
                    detectHorizontalDragGestures(
                        onDragStart = { swipeAccum = 0f },
                        onHorizontalDrag = { change, dragAmount ->
                            if (!isFocused && tabCount > 1) {
                                change.consume()
                                swipeAccum += dragAmount
                            }
                        },
                        onDragEnd = {
                            if (!isFocused && tabCount > 1) {
                                if (swipeAccum < -75f) onSwitchTab(1)
                                else if (swipeAccum > 75f) onSwitchTab(-1)
                            }
                            swipeAccum = 0f
                        }
                    )
                }
        ) {
            AnimatedContent(
                targetState = effectiveMinimized,
                transitionSpec = {
                    fadeIn(animationSpec = spring(stiffness = Spring.StiffnessMedium)) togetherWith
                        fadeOut(animationSpec = spring(stiffness = Spring.StiffnessHigh))
                },
                label = "addressBarMorph"
            ) { minimized ->
                if (minimized) {
                    // Compact iOS Safari Reading Pill
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 44.dp)
                            .clickable { onExpand() }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            Icons.Rounded.Lock,
                            contentDescription = "Secure",
                            modifier = Modifier.size(13.dp),
                            tint = Color(0xFF34C759)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = displayDomain,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    // Expanded Full Safari Capsule
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onOpenShield, modifier = Modifier.size(32.dp)) {
                            Icon(
                                Icons.Rounded.Shield,
                                contentDescription = "Per-Site Shield",
                                modifier = Modifier.size(18.dp),
                                tint = Color(0xFF34C759)
                            )
                        }
                        TextField(
                            value = text,
                            onValueChange = { text = it },
                            placeholder = {
                                Text(
                                    "Search or enter website",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            },
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                            keyboardActions = KeyboardActions(onGo = {
                                onNavigate(text)
                                focusManager.clearFocus()
                            }),
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                                cursorColor = MaterialTheme.colorScheme.primary,
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .onFocusChanged { isFocused = it.isFocused }
                        )
                        if (!activeTab.isStartPage) {
                            IconButton(onClick = onToggleReader, modifier = Modifier.size(32.dp)) {
                                Icon(
                                    Icons.Rounded.Article,
                                    contentDescription = "Reader Mode",
                                    modifier = Modifier.size(18.dp),
                                    tint = if (isReaderActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                            IconButton(onClick = onReload, modifier = Modifier.size(32.dp)) {
                                Icon(
                                    Icons.Rounded.Refresh,
                                    contentDescription = "Reload Page",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        if (text.isNotEmpty() && isFocused) {
                            IconButton(onClick = { text = "" }, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Rounded.Cancel, contentDescription = "Clear", modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }

        // Floating Action Toolbar (Collapses vertically with animation when browsing down or typing)
        AnimatedVisibility(
            visible = !effectiveMinimized && !isFocused,
            enter = expandVertically(
                animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow),
                expandFrom = Alignment.Top
            ) + fadeIn(),
            exit = shrinkVertically(
                animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
                shrinkTowards = Alignment.Top
            ) + fadeOut()
        ) {
            GlassSurface(
                shape = CircleShape,
                tonalElevation = 6.dp,
                blurRadius = 38f,
                glassAlpha = 0.58f,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.size(40.dp)) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                    IconButton(onClick = onForward, modifier = Modifier.size(40.dp)) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Forward")
                    }
                    IconButton(onClick = onOpenDownloads, modifier = Modifier.size(40.dp)) {
                        BadgedBox(badge = {
                            if (activeDownloads > 0) Badge { Text("$activeDownloads") }
                        }) {
                            Icon(Icons.Rounded.Download, contentDescription = "Downloads")
                        }
                    }
                    IconButton(onClick = onOpenTabs, modifier = Modifier.size(40.dp)) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.onSurface),
                            modifier = Modifier.size(22.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("$tabCount", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    IconButton(onClick = onOpenSettings, modifier = Modifier.size(40.dp)) {
                        Icon(Icons.Rounded.Tune, contentDescription = "Settings")
                    }
                }
            }
        }
    }
}

@Composable
private fun ReaderModeView(
    article: ReaderArticle,
    fontSize: Int,
    paper: ReaderPaper,
    bottomPadding: androidx.compose.ui.unit.Dp,
    onFontChange: (Int) -> Unit,
    onPaperChange: (ReaderPaper) -> Unit,
    onClose: () -> Unit
) {
    val (bg, fg) = when (paper) {
        ReaderPaper.WHITE -> Color(0xFFFFFFFF) to Color(0xFF1C1C1E)
        ReaderPaper.SEPIA -> Color(0xFFF6EFE2) to Color(0xFF332B21)
        ReaderPaper.DARK -> Color(0xFF121215) to Color(0xFFE5E5EA)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bg)
            .statusBarsPadding()
            .padding(horizontal = 22.dp, vertical = 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(onClick = { onFontChange(-2) }, contentPadding = PaddingValues(horizontal = 10.dp)) {
                    Text("A-", color = fg)
                }
                OutlinedButton(onClick = { onFontChange(2) }, contentPadding = PaddingValues(horizontal = 10.dp)) {
                    Text("A+", color = fg)
                }
                ReaderPaper.entries.forEach { p ->
                    FilterChip(
                        selected = paper == p,
                        onClick = { onPaperChange(p) },
                        label = { Text(p.label, fontSize = 11.sp) }
                    )
                }
            }
            IconButton(onClick = onClose) {
                Icon(Icons.Rounded.Close, contentDescription = "Close Reader", tint = fg)
            }
        }
        Spacer(Modifier.height(12.dp))
        Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
            Text(
                article.title,
                fontSize = (fontSize + 6).sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Serif,
                color = fg,
                lineHeight = (fontSize + 12).sp
            )
            Spacer(Modifier.height(16.dp))
            Text(
                article.content,
                fontSize = fontSize.sp,
                fontFamily = FontFamily.Serif,
                color = fg.copy(alpha = 0.92f),
                lineHeight = (fontSize + 10).sp
            )
            Spacer(Modifier.height(bottomPadding + 24.dp))
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun StartPageDashboard(
    favorites: List<FavoriteItem>,
    blockedCount: Int,
    activeExtensionCount: Int,
    recentHistory: List<HistoryEntry>,
    bottomPadding: androidx.compose.ui.unit.Dp,
    onScrollDirectionChanged: (Boolean) -> Unit,
    onOpenUrl: (String) -> Unit,
    onAddFavorite: (String, String) -> Unit,
    onRemoveFavorite: (String) -> Unit,
    onTestMultiPart: () -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var favTitle by remember { mutableStateOf("") }
    var favUrl by remember { mutableStateOf("") }
    var editFavorites by remember { mutableStateOf(false) }

    val scrollState = rememberScrollState()
    var lastScroll by remember { mutableIntStateOf(0) }
    LaunchedEffect(scrollState.value) {
        val delta = scrollState.value - lastScroll
        if (delta > 18 && scrollState.value > 36) {
            onScrollDirectionChanged(true)
        } else if (delta < -14 || scrollState.value <= 12) {
            onScrollDirectionChanged(false)
        }
        lastScroll = scrollState.value
    }

    val rows = ((favorites.size + 1) + 3) / 4
    val gridHeight = (rows * 94).coerceIn(95, 290).dp

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                        MaterialTheme.colorScheme.background
                    )
                )
            )
            .statusBarsPadding()
            .verticalScroll(scrollState)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Favorites", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            TextButton(onClick = { editFavorites = !editFavorites }) {
                Text(if (editFavorites) "Done" else "Edit")
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            modifier = Modifier.height(gridHeight),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(favorites, key = { it.id }) { item ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.combinedClickable(
                        onClick = {
                            if (editFavorites) onRemoveFavorite(item.id) else onOpenUrl(item.url)
                        },
                        onLongClick = { editFavorites = !editFavorites }
                    )
                ) {
                    Box {
                        GlassSurface(
                            modifier = Modifier.size(60.dp),
                            shape = RoundedCornerShape(18.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    item.title.take(2).uppercase(),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        if (editFavorites) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier
                                    .size(20.dp)
                                    .align(Alignment.TopEnd)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Rounded.Close,
                                        contentDescription = "Remove Favorite",
                                        tint = Color.White,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(item.title, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            item(key = "add_favorite_tile") {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.clickable { showAddDialog = true }
                ) {
                    GlassSurface(
                        modifier = Modifier.size(60.dp),
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Add, contentDescription = "Add Favorite", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text("Add", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                }
            }
        }

        GlassSurface(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.padding(18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Icon(Icons.Rounded.Shield, contentDescription = null, tint = Color(0xFF34C759), modifier = Modifier.size(32.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Privacy & MV3 Runtime", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text("$blockedCount trackers blocked • $activeExtensionCount Chrome extensions active", style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        GlassSurface(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.padding(18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Multi-Part Engine Ready", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text("Disk persistence + SAF folder + HLS merger", style = MaterialTheme.typography.bodySmall)
                }
                Button(onClick = onTestMultiPart, shape = RoundedCornerShape(14.dp)) {
                    Text("Test 10MB")
                }
            }
        }

        if (recentHistory.isNotEmpty()) {
            Text("Recently Visited", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            GlassSurface(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    recentHistory.forEach { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenUrl(item.url) }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelLarge)
                                Text(item.url, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(bottomPadding + 16.dp))
    }

    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Add Custom Favorite") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = favTitle,
                        onValueChange = { favTitle = it },
                        label = { Text("Title (e.g. GitHub)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = favUrl,
                        onValueChange = { favUrl = it },
                        label = { Text("URL (e.g. https://github.com)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (favUrl.isNotBlank()) {
                        onAddFavorite(favTitle, favUrl)
                        favTitle = ""
                        favUrl = ""
                        showAddDialog = false
                    }
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun SafariWebView(
    tab: BrowserTab,
    vm: BrowserViewModel,
    onProgressChanged: (Int) -> Unit,
    onScrollDirectionChanged: (Boolean) -> Unit,
    onWebViewReady: (WebView) -> Unit
) {
    val prefs by vm.prefsState.collectAsState()
    val latestPrefs by rememberUpdatedState(prefs)
    val latestTab by rememberUpdatedState(tab)

    AndroidView(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        factory = { ctx ->
            WebView(ctx).apply {
                setBackgroundColor(android.graphics.Color.TRANSPARENT)
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                CookieManager.getInstance().setAcceptThirdPartyCookies(this, !prefs.blockThirdPartyCookies)
                if (tab.isDesktopMode) {
                    settings.userAgentString = UserScriptBank.DESKTOP_USER_AGENT
                }
                setOnScrollChangeListener { _, _, scrollY, _, oldScrollY ->
                    val dy = scrollY - oldScrollY
                    if (dy > 20 && scrollY > 48) {
                        onScrollDirectionChanged(true)
                    } else if (dy < -16 || scrollY <= 16) {
                        onScrollDirectionChanged(false)
                    }
                }
                webChromeClient = object : WebChromeClient() {
                    override fun onProgressChanged(view: WebView?, newProgress: Int) {
                        onProgressChanged(newProgress)
                    }

                    override fun onReceivedTitle(view: WebView?, title: String?) {
                        vm.onPageLoaded(latestTab.id, title, view?.url)
                    }
                }
                webViewClient = object : WebViewClient() {
                    override fun shouldInterceptRequest(
                        view: WebView?,
                        request: WebResourceRequest?
                    ): WebResourceResponse? {
                        val req = request ?: return null
                        val pageHost = runCatching { Uri.parse(view?.url ?: latestTab.url).host }.getOrNull()
                        return vm.interceptor.intercept(req, pageHost)
                    }

                    override fun onPageFinished(view: WebView?, url: String?) {
                        super.onPageFinished(view, url)
                        val currentPrefs = latestPrefs
                        vm.onPageLoaded(latestTab.id, view?.title, url)
                        onScrollDirectionChanged(false)
                        val host = runCatching { Uri.parse(url ?: "").host }.getOrNull().orEmpty()

                        if (currentPrefs.antiAdblockBypass) {
                            view?.evaluateJavascript(UserScriptBank.ANTI_ADBLOCK_BYPASS_JS, null)
                        }
                        if (currentPrefs.forceDarkWeb) {
                            view?.evaluateJavascript(UserScriptBank.FORCE_DARK_JS, null)
                        }
                        view?.evaluateJavascript(
                            "(function(){if(!document.getElementById('__safari_bottom_inset')){var s=document.createElement('style');s.id='__safari_bottom_inset';s.innerHTML='body{padding-bottom:76px !important;}';document.head.appendChild(s);}})();",
                            null
                        )

                        // Inject Chrome Extensions (MV3) content scripts + chrome.* bridge
                        if (currentPrefs.chromeExtensionsEnabled) {
                            val extPayload = ChromeExtensionLoader.buildChromePolyfillJs(currentPrefs.chromeExtensions, host)
                            if (extPayload.isNotBlank()) {
                                view?.evaluateJavascript(extPayload, null)
                            }
                        }

                        // Inject Developer Mode Custom UserScripts (.js)
                        if (currentPrefs.devModeUnlocked) {
                            currentPrefs.userScripts.filter { it.enabled }.forEach { script ->
                                if (script.matchPattern == "*" || host.contains(script.matchPattern, ignoreCase = true)) {
                                    val safeWrapped = "try { ${script.code} } catch(e) { console.warn('UserScript Error:', e); }"
                                    view?.evaluateJavascript(safeWrapped, null)
                                }
                            }
                        }
                    }
                }
                loadUrl(tab.url)
                onWebViewReady(this)
            }
        },
        update = { webView ->
            CookieManager.getInstance().setAcceptThirdPartyCookies(webView, !prefs.blockThirdPartyCookies)
            val desiredUa = if (tab.isDesktopMode) UserScriptBank.DESKTOP_USER_AGENT else null
            if (desiredUa != null && webView.settings.userAgentString != desiredUa) {
                webView.settings.userAgentString = desiredUa
            }
            if (webView.url != tab.url && tab.url.isNotBlank()) {
                webView.loadUrl(tab.url)
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TabOverviewGrid(
    tabs: List<BrowserTab>,
    activeTabId: String,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onAddTab: (String) -> Unit,
    onDone: () -> Unit
) {
    val groups = listOf("All", "Personal", "Work", "Media")
    var selectedGroup by remember { mutableStateOf("All") }
    val visibleTabs = remember(tabs, selectedGroup) {
        if (selectedGroup == "All") tabs else tabs.filter { it.group == selectedGroup }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("${visibleTabs.size} Tabs", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalIconButton(onClick = {
                    onAddTab(if (selectedGroup == "All") "Personal" else selectedGroup)
                }) { Icon(Icons.Rounded.Add, contentDescription = "New Tab") }
                Button(onClick = onDone) { Text("Done") }
            }
        }
        Spacer(Modifier.height(10.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(groups) { grp ->
                FilterChip(
                    selected = selectedGroup == grp,
                    onClick = { selectedGroup = grp },
                    label = { Text(grp) }
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(visibleTabs, key = { it.id }) { tab ->
                val isSelected = tab.id == activeTabId
                val dismissState = rememberSwipeToDismissBoxState(
                    confirmValueChange = { value ->
                        if (value != SwipeToDismissBoxValue.Settled) {
                            onCloseTab(tab.id)
                            true
                        } else false
                    }
                )
                SwipeToDismissBox(
                    state = dismissState,
                    backgroundContent = {}
                ) {
                    GlassSurface(
                        modifier = Modifier
                            .height(170.dp)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .clickable { onSelectTab(tab.id) }
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    tab.title,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = { onCloseTab(tab.id) }, modifier = Modifier.size(24.dp)) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Close", modifier = Modifier.size(16.dp))
                                }
                            }
                            Text(tab.group, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.height(6.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    tab.url.ifEmpty { "Start Page" },
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 2,
                                    modifier = Modifier.padding(8.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
