package com.example.ui.components

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.View
import android.webkit.JavascriptInterface
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ai.MimicBlueprintFactory
import com.example.ui.theme.VoidBlack
import org.json.JSONObject

private class MimicZapBridge(
    private val onPick: (String) -> Unit
) {
    private val mainHandler = Handler(Looper.getMainLooper())

    @JavascriptInterface
    fun onElementTapped(rawSelector: String?) {
        val clean = sanitizeCssSelector(rawSelector.orEmpty())
        if (clean.isNotBlank()) {
            mainHandler.post { onPick(clean) }
        }
    }
}

@Composable
fun InSpaceWebContainer(
    appDisplayName: String,
    initialUrl: String,
    hideCssSelectors: String,
    accentColor: Color,
    isEditMode: Boolean,
    onUpdateWebSettings: (newUrl: String, newHideCss: String) -> Unit,
    onZapElement: (selector: String) -> Unit,
    onUndoZap: () -> Unit,
    onClearZaps: () -> Unit,
    fullscreenFeaturesOverlay: @Composable (onDismiss: () -> Unit) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var activeUrl by remember(initialUrl) {
        mutableStateOf(MimicBlueprintFactory.normalizeWebUrl(initialUrl))
    }
    var urlDraft by remember(initialUrl) { mutableStateOf(activeUrl) }
    var cssDraft by remember(hideCssSelectors) { mutableStateOf(hideCssSelectors) }
    var isFullscreen by remember { mutableStateOf(false) }
    var isZapMode by remember { mutableStateOf(false) }
    var showAddressBar by remember { mutableStateOf(false) }
    var showFeaturesPanel by remember { mutableStateOf(false) }

    val zappedList = remember(hideCssSelectors) {
        hideCssSelectors.split(",").map { it.trim() }.filter { it.isNotBlank() }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Quick Space Editing Bar right above the live app
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterChip(
                selected = isZapMode,
                onClick = { isZapMode = !isZapMode },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.AutoFixHigh,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                label = { Text(if (isZapMode) "Zap Mode: ON" else "Zap Icons / UI") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = accentColor,
                    selectedLabelColor = VoidBlack,
                    selectedLeadingIconColor = VoidBlack
                ),
                modifier = Modifier.testTag("web_zap_toggle")
            )

            if (zappedList.isNotEmpty()) {
                OutlinedButton(
                    onClick = onUndoZap,
                    modifier = Modifier.testTag("web_zap_undo")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Undo,
                        contentDescription = "Undo remove",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Undo")
                }
                OutlinedButton(
                    onClick = onClearZaps,
                    modifier = Modifier.testTag("web_zap_restore")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Restore,
                        contentDescription = "Restore removed UI",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Restore (${zappedList.size})")
                }
            }

            FilterChip(
                selected = showAddressBar || isEditMode,
                onClick = { showAddressBar = !showAddressBar },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Public,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                label = { Text("URL") }
            )

            FilledTonalButton(
                onClick = { isFullscreen = true },
                modifier = Modifier.testTag("web_fullscreen_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Fullscreen,
                    contentDescription = "Fullscreen inside Space",
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("Fullscreen")
            }
        }

        AnimatedVisibility(visible = isZapMode) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = accentColor.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Tap any button, icon, header, or shelf on $appDisplayName below to remove it.",
                        style = MaterialTheme.typography.labelMedium,
                        color = accentColor,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { isZapMode = false }) {
                        Text("Done", color = accentColor, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        AnimatedVisibility(visible = showAddressBar || isEditMode) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = urlDraft,
                        onValueChange = { urlDraft = it },
                        placeholder = { Text("https://...") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                    FilledTonalButton(
                        onClick = {
                            val normalized = MimicBlueprintFactory.normalizeWebUrl(urlDraft)
                            urlDraft = normalized
                            activeUrl = normalized
                            onUpdateWebSettings(normalized, cssDraft)
                        }
                    ) {
                        Text("Go")
                    }
                }

                if (isEditMode) {
                    OutlinedTextField(
                        value = cssDraft,
                        onValueChange = {
                            cssDraft = it
                            onUpdateWebSettings(activeUrl, it)
                        },
                        label = { Text("Hidden Selectors (or use Zap UI above)") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        if (!isFullscreen) {
            EmbeddedWebFrame(
                url = activeUrl,
                hideCssSelectors = hideCssSelectors,
                isZapMode = isZapMode,
                accentColor = accentColor,
                onZapElement = onZapElement,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(480.dp)
                    .clip(RoundedCornerShape(16.dp))
            )
        }
    }

    if (isFullscreen) {
        Dialog(
            onDismissRequest = { isFullscreen = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = VoidBlack
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                ) {
                    // Fullscreen Space Control Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "$appDisplayName · Space",
                            style = MaterialTheme.typography.titleSmall,
                            color = accentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )

                        FilterChip(
                            selected = isZapMode,
                            onClick = { isZapMode = !isZapMode },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.AutoFixHigh,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text(if (isZapMode) "Zap ON" else "Zap UI") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = accentColor,
                                selectedLabelColor = VoidBlack,
                                selectedLeadingIconColor = VoidBlack
                            )
                        )

                        if (zappedList.isNotEmpty()) {
                            IconButton(onClick = onUndoZap) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Undo,
                                    contentDescription = "Undo zap",
                                    tint = accentColor
                                )
                            }
                        }

                        FilledTonalButton(
                            onClick = { showFeaturesPanel = !showFeaturesPanel },
                            modifier = Modifier.testTag("fullscreen_features_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Space Tools")
                        }

                        IconButton(
                            onClick = { isFullscreen = false },
                            modifier = Modifier.testTag("exit_fullscreen_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FullscreenExit,
                                contentDescription = "Exit fullscreen",
                                tint = Color.White
                            )
                        }
                    }

                    AnimatedVisibility(visible = isZapMode) {
                        Surface(
                            color = accentColor.copy(alpha = 0.18f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Zap Mode: tap any unwanted button, header, or ad on $appDisplayName to hide it.",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = accentColor,
                                    modifier = Modifier.weight(1f)
                                )
                                if (zappedList.isNotEmpty()) {
                                    TextButton(onClick = onClearZaps) {
                                        Text("Restore (${zappedList.size})", color = accentColor)
                                    }
                                }
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        EmbeddedWebFrame(
                            url = activeUrl,
                            hideCssSelectors = hideCssSelectors,
                            isZapMode = isZapMode,
                            accentColor = accentColor,
                            onZapElement = onZapElement,
                            modifier = Modifier.fillMaxSize()
                        )

                        androidx.compose.animation.AnimatedVisibility(
                            visible = showFeaturesPanel,
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(12.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = Color(0xF20D1124),
                                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.55f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 420.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .padding(14.dp)
                                        .verticalScroll(rememberScrollState()),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Custom Features Inside $appDisplayName",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = accentColor
                                        )
                                        IconButton(onClick = { showFeaturesPanel = false }) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = "Close Space tools",
                                                tint = Color.White
                                            )
                                        }
                                    }
                                    fullscreenFeaturesOverlay { showFeaturesPanel = false }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun EmbeddedWebFrame(
    url: String,
    hideCssSelectors: String,
    isZapMode: Boolean,
    accentColor: Color,
    onZapElement: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var canGoBack by remember { mutableStateOf(false) }
    var currentPageUrl by remember(url) { mutableStateOf(url) }
    var lastRequestedUrl by remember { mutableStateOf<String?>(null) }
    var useSoftwareLayer by remember { mutableStateOf(isRunningOnEmulator()) }
    var renderEpoch by remember { mutableStateOf(0) }
    val latestOnZap by rememberUpdatedState(onZapElement)

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)),
        color = Color(0xFF0A0D1A)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { webViewRef?.goBack() },
                    enabled = canGoBack
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Web back",
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(onClick = { webViewRef?.reload() }) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Reload page",
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = currentPageUrl,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }

            if (isLoading) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth().height(2.dp),
                    color = accentColor
                )
            }

            Box(modifier = Modifier.fillMaxSize()) {
                androidx.compose.runtime.key(renderEpoch) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            WebView(ctx).apply {
                                if (useSoftwareLayer) {
                                    setLayerType(View.LAYER_TYPE_SOFTWARE, null)
                                }
                                settings.javaScriptEnabled = true
                                settings.domStorageEnabled = true
                                settings.mediaPlaybackRequiresUserGesture = false
                                settings.allowFileAccess = false
                                settings.allowContentAccess = false
                                addJavascriptInterface(
                                    MimicZapBridge { selector -> latestOnZap(selector) },
                                    "MimicZapBridge"
                                )
                                webViewClient = object : WebViewClient() {
                                    override fun shouldOverrideUrlLoading(
                                        view: WebView?,
                                        request: WebResourceRequest?
                                    ): Boolean {
                                        val scheme = request?.url?.scheme?.lowercase()
                                        // Keep http/https navigation inside MimicSpace; block intent:// or vnd.youtube:// escapes
                                        return scheme != "http" && scheme != "https"
                                    }

                                    override fun onPageStarted(
                                        view: WebView?,
                                        pageUrl: String?,
                                        favicon: Bitmap?
                                    ) {
                                        isLoading = true
                                        if (!pageUrl.isNullOrBlank()) {
                                            currentPageUrl = pageUrl
                                        }
                                        canGoBack = view?.canGoBack() == true
                                    }

                                    override fun onPageFinished(view: WebView?, pageUrl: String?) {
                                        isLoading = false
                                        if (!pageUrl.isNullOrBlank()) {
                                            currentPageUrl = pageUrl
                                        }
                                        canGoBack = view?.canGoBack() == true
                                        applyHideCss(view, hideCssSelectors)
                                        setZapModeJs(view, isZapMode)
                                    }

                                    override fun onRenderProcessGone(
                                        view: WebView?,
                                        detail: RenderProcessGoneDetail?
                                    ): Boolean {
                                        // Recover gracefully in software mode instead of letting a renderer/GPU fault kill the app
                                        useSoftwareLayer = true
                                        lastRequestedUrl = null
                                        webViewRef = null
                                        renderEpoch += 1
                                        return true
                                    }
                                }
                                lastRequestedUrl = url
                                loadUrl(url)
                                webViewRef = this
                            }
                        },
                        update = { view ->
                            if (useSoftwareLayer && view.layerType != View.LAYER_TYPE_SOFTWARE) {
                                view.setLayerType(View.LAYER_TYPE_SOFTWARE, null)
                            }
                            if (lastRequestedUrl != url && url.startsWith("http")) {
                                lastRequestedUrl = url
                                view.loadUrl(url)
                            }
                            applyHideCss(view, hideCssSelectors)
                            setZapModeJs(view, isZapMode)
                        },
                        onRelease = { view ->
                            view.stopLoading()
                            view.removeJavascriptInterface("MimicZapBridge")
                            view.destroy()
                            if (webViewRef === view) {
                                webViewRef = null
                            }
                        }
                    )
                }
            }
        }
    }
}

private fun isRunningOnEmulator(): Boolean {
    return Build.FINGERPRINT.startsWith("generic") ||
        Build.FINGERPRINT.startsWith("unknown") ||
        Build.FINGERPRINT.contains("emulator", ignoreCase = true) ||
        Build.MODEL.contains("google_sdk", ignoreCase = true) ||
        Build.MODEL.contains("Emulator", ignoreCase = true) ||
        Build.MODEL.contains("Android SDK built for", ignoreCase = true) ||
        Build.MANUFACTURER.contains("Genymotion", ignoreCase = true) ||
        Build.HARDWARE.contains("goldfish", ignoreCase = true) ||
        Build.HARDWARE.contains("ranchu", ignoreCase = true) ||
        Build.HARDWARE.contains("cutf", ignoreCase = true) ||
        Build.PRODUCT.contains("sdk", ignoreCase = true) ||
        Build.PRODUCT.contains("emulator", ignoreCase = true) ||
        Build.PRODUCT.contains("cuttlefish", ignoreCase = true) ||
        (Build.BRAND.startsWith("generic") && Build.DEVICE.startsWith("generic"))
}

internal fun sanitizeCssSelector(raw: String): String {
    val trimmed = raw
        .substringBefore('{')
        .substringBefore(';')
        .trim()
        .take(140)
    if (trimmed.isBlank()) return ""
    val filtered = buildString {
        for (ch in trimmed) {
            if (ch.isLetterOrDigit() || ch in setOf('_', '-', '.', '#', ':', '(', ')', '[', ']', '=', '"', ' ', '>', '+', '~', '*')) {
                append(ch)
            }
        }
    }.trim()
    if (filtered.equals("html", ignoreCase = true) || filtered.equals("body", ignoreCase = true)) {
        return ""
    }
    return filtered
}

private fun applyHideCss(view: WebView?, rawSelectors: String) {
    if (view == null) return
    val cleanSelectors = rawSelectors
        .split(",")
        .map { sanitizeCssSelector(it) }
        .filter { it.isNotBlank() }
        .joinToString(", ")

    val cssBody = if (cleanSelectors.isBlank()) {
        ""
    } else {
        "$cleanSelectors { display: none !important; visibility: hidden !important; pointer-events: none !important; }"
    }
    val quotedCss = JSONObject.quote(cssBody)
    val js = """
        (function() {
            var style = document.getElementById('mimicspace-hide-style');
            if (!style) {
                style = document.createElement('style');
                style.id = 'mimicspace-hide-style';
                (document.head || document.documentElement).appendChild(style);
            }
            style.textContent = $quotedCss;
        })();
    """.trimIndent()
    view.evaluateJavascript(js, null)
}

private fun setZapModeJs(view: WebView?, enabled: Boolean) {
    if (view == null) return
    val flag = if (enabled) "true" else "false"
    val js = """
        (function() {
            window.__mimicZapActive = $flag;
            if (!window.__mimicZapInstalled) {
                window.__mimicZapInstalled = true;
                var safeAttr = function(v) {
                    return String(v || '').replace(/[^a-zA-Z0-9 _-]/g, '').trim();
                };
                var buildSeg = function(el) {
                    if (!el || !el.tagName) return '';
                    var tag = el.tagName.toLowerCase();
                    if (el.id && /^[a-zA-Z][a-zA-Z0-9_-]*$/.test(el.id)) {
                        return '#' + el.id;
                    }
                    var aria = el.getAttribute ? safeAttr(el.getAttribute('aria-label')) : '';
                    if (aria.length >= 2 && aria.length <= 40) {
                        return tag + '[aria-label="' + aria + '"]';
                    }
                    var idx = 1;
                    var sib = el.previousElementSibling;
                    while (sib) {
                        if (sib.tagName === el.tagName) idx++;
                        sib = sib.previousElementSibling;
                    }
                    return tag + ':nth-of-type(' + idx + ')';
                };
                window.__mimicZapHandler = function(e) {
                    if (!window.__mimicZapActive) return;
                    var el = e.target;
                    while (el && el.nodeType !== 1) el = el.parentElement;
                    if (!el || el.tagName === 'HTML' || el.tagName === 'BODY') return;
                    e.preventDefault();
                    e.stopPropagation();
                    if (e.stopImmediatePropagation) e.stopImmediatePropagation();
                    var seg = buildSeg(el);
                    if (!seg) return;
                    var sel = seg;
                    if (seg.charAt(0) !== '#' && seg.indexOf('[aria-label=') === -1 && el.parentElement && el.parentElement.tagName !== 'BODY' && el.parentElement.tagName !== 'HTML') {
                        var pSeg = buildSeg(el.parentElement);
                        if (pSeg) sel = pSeg + ' > ' + seg;
                    }
                    if (window.MimicZapBridge && window.MimicZapBridge.onElementTapped) {
                        window.MimicZapBridge.onElementTapped(sel);
                    }
                };
                document.addEventListener('click', window.__mimicZapHandler, true);
            }
            var zapHint = document.getElementById('mimicspace-zap-hint');
            if ($flag) {
                if (!zapHint) {
                    zapHint = document.createElement('style');
                    zapHint.id = 'mimicspace-zap-hint';
                    (document.head || document.documentElement).appendChild(zapHint);
                }
                zapHint.textContent = '* { cursor: crosshair !important; }';
            } else if (zapHint) {
                zapHint.textContent = '';
            }
        })();
    """.trimIndent()
    view.evaluateJavascript(js, null)
}
