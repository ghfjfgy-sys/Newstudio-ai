package com.example.ui

import android.app.Application
import android.util.Log
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.MimicAiEngine
import com.example.ai.MimicBlueprintFactory
import com.example.data.DeviceAppScanner
import com.example.data.local.MimicDatabase
import com.example.data.local.MimicRepository
import com.example.model.ChecklistItem
import com.example.model.InstalledAppInfo
import com.example.model.MimicAppConfig
import com.example.model.MimicIconAction
import com.example.model.MimicModule
import com.example.model.MimicTab
import com.example.model.ModuleType
import com.example.model.OuterIconStyle
import com.example.model.SpaceAtmosphere
import com.example.model.ToggleOption
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

private const val TAG = "MimicViewModel"

sealed interface AiOperationState {
    data object Idle : AiOperationState
    data class Loading(val label: String) : AiOperationState
    data class Success(val message: String) : AiOperationState
    data class Error(val message: String) : AiOperationState
}

class MimicViewModel(application: Application) : AndroidViewModel(application) {

    private val scanner = DeviceAppScanner(application)
    private val repository = MimicRepository(
        MimicDatabase.getInstance(application).mimicAppDao()
    )
    private val aiEngine = MimicAiEngine()
    private val configMutex = Mutex()
    private val latestConfigCache = ConcurrentHashMap<String, MimicAppConfig>()

    val mimicApps: StateFlow<List<MimicAppConfig>> = repository.allMimicApps
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppInfo>> = _installedApps.asStateFlow()

    private val _isScanningApps = MutableStateFlow(false)
    val isScanningApps: StateFlow<Boolean> = _isScanningApps.asStateFlow()

    private val _appIcons = MutableStateFlow<Map<String, ImageBitmap>>(emptyMap())
    val appIcons: StateFlow<Map<String, ImageBitmap>> = _appIcons.asStateFlow()

    private val _aiState = MutableStateFlow<AiOperationState>(AiOperationState.Idle)
    val aiState: StateFlow<AiOperationState> = _aiState.asStateFlow()

    private val _copilotStreaming = MutableStateFlow<Map<String, String>>(emptyMap())
    val copilotStreaming: StateFlow<Map<String, String>> = _copilotStreaming.asStateFlow()

    private val _copilotLoadingIds = MutableStateFlow<Set<String>>(emptySet())
    val copilotLoadingIds: StateFlow<Set<String>> = _copilotLoadingIds.asStateFlow()

    init {
        refreshInstalledApps()
    }

    fun observeMimicApp(id: String): Flow<MimicAppConfig?> = repository.observeById(id)

    fun refreshInstalledApps() {
        viewModelScope.launch {
            _isScanningApps.value = true
            try {
                val apps = scanner.scanLaunchableApps()
                _installedApps.value = apps
                // Preload icons progressively
                apps.forEach { app ->
                    launch {
                        val bmp = scanner.loadAppIcon(app.packageName)
                        if (bmp != null) {
                            _appIcons.value = _appIcons.value + (app.packageName to bmp)
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed scanning device apps", e)
            } finally {
                _isScanningApps.value = false
            }
        }
    }

    fun ensureAppIconLoaded(packageName: String) {
        if (_appIcons.value.containsKey(packageName)) return
        viewModelScope.launch {
            val bmp = scanner.loadAppIcon(packageName)
            if (bmp != null) {
                _appIcons.value = _appIcons.value + (packageName to bmp)
            }
        }
    }

    fun launchOriginalApp(packageName: String): Boolean {
        val activityName = _installedApps.value
            .firstOrNull { it.packageName == packageName }
            ?.launchActivityName
        return scanner.launchOriginalApp(packageName, activityName)
    }

    fun clearAiState() {
        _aiState.value = AiOperationState.Idle
    }

    fun createSmartMimicApp(
        app: InstalledAppInfo,
        customName: String,
        onCreated: (String) -> Unit
    ) {
        viewModelScope.launch {
            _aiState.value = AiOperationState.Loading("Analyzing ${app.label} and building Space blueprint...")
            try {
                val blueprint = aiEngine.generateMimicBlueprint(app, customName)
                repository.save(blueprint)
                _aiState.value = AiOperationState.Success("Cloned ${app.label} into your Space!")
                onCreated(blueprint.id)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Smart mimic timed out", e)
                _aiState.value = AiOperationState.Error(
                    "AI blueprint timed out. You can retry or create a Blank Custom Space."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Smart mimic failed", e)
                _aiState.value = AiOperationState.Error(
                    e.localizedMessage ?: "Failed to generate AI blueprint."
                )
            }
        }
    }

    fun createBlankMimicApp(
        app: InstalledAppInfo,
        customName: String,
        accentColorKey: String,
        onCreated: (String) -> Unit
    ) {
        viewModelScope.launch {
            val config = MimicBlueprintFactory.createBlankSpace(app, customName, accentColorKey)
            repository.save(config)
            onCreated(config.id)
        }
    }

    fun batchCloneApps(
        apps: List<InstalledAppInfo>,
        onCompleted: (addedCount: Int) -> Unit
    ) {
        viewModelScope.launch {
            val existingPackages = mimicApps.value.map { it.targetPackageName }.toSet()
            val toAdd = apps.filterNot { it.packageName in existingPackages }
            toAdd.forEach { app ->
                val accent = if (app.isGame) "amber" else "cyan"
                val config = MimicBlueprintFactory.createBlankSpace(app, app.label, accent)
                repository.save(config)
            }
            onCompleted(toAdd.size)
        }
    }

    private fun mutateConfig(
        seed: MimicAppConfig,
        transform: (MimicAppConfig) -> MimicAppConfig
    ) {
        viewModelScope.launch {
            configMutex.withLock {
                val current = latestConfigCache[seed.id]
                    ?: repository.getById(seed.id)
                    ?: seed
                val updated = transform(current).copy(updatedAt = System.currentTimeMillis())
                latestConfigCache[updated.id] = updated
                repository.save(updated)
            }
        }
    }

    fun deleteMimicApp(id: String) {
        viewModelScope.launch {
            configMutex.withLock {
                latestConfigCache.remove(id)
                repository.delete(id)
            }
        }
    }

    fun updateAppConfig(config: MimicAppConfig) {
        mutateConfig(config) { config }
    }

    fun mutateShell(
        seed: MimicAppConfig,
        transform: (MimicAppConfig) -> MimicAppConfig
    ) {
        mutateConfig(seed, transform)
    }

    fun updateOutsideShell(
        config: MimicAppConfig,
        customName: String = config.customName,
        tagline: String = config.tagline,
        outerIconStyle: OuterIconStyle = config.outerIconStyle,
        customIconUri: String? = config.customIconUri,
        outerBadgeText: String = config.outerBadgeText,
        showOuterBadge: Boolean = config.showOuterBadge,
        showPackageSubtitle: Boolean = config.showPackageSubtitle,
        showLaunchOriginalButton: Boolean = config.showLaunchOriginalButton,
        accentColorKey: String = config.accentColorKey,
        spaceAtmosphere: SpaceAtmosphere = config.spaceAtmosphere,
        showTopBar: Boolean = config.showTopBar,
        showBottomNav: Boolean = config.showBottomNav
    ) {
        updateAppConfig(
            config.copy(
                customName = customName.ifBlank { config.originalAppName },
                tagline = tagline,
                outerIconStyle = outerIconStyle,
                customIconUri = customIconUri,
                outerBadgeText = outerBadgeText,
                showOuterBadge = showOuterBadge,
                showPackageSubtitle = showPackageSubtitle,
                showLaunchOriginalButton = showLaunchOriginalButton,
                accentColorKey = accentColorKey,
                spaceAtmosphere = spaceAtmosphere,
                showTopBar = showTopBar,
                showBottomNav = showBottomNav
            )
        )
    }

    fun toggleTopActionVisibility(config: MimicAppConfig, actionId: String) {
        mutateConfig(config) { latest ->
            val updated = latest.topBarActions.map {
                if (it.id == actionId) it.copy(isVisible = !it.isVisible) else it
            }
            latest.copy(topBarActions = updated)
        }
    }

    fun removeTopAction(config: MimicAppConfig, actionId: String) {
        mutateConfig(config) { latest ->
            latest.copy(topBarActions = latest.topBarActions.filterNot { it.id == actionId })
        }
    }

    fun addTopAction(config: MimicAppConfig, label: String, iconKey: String) {
        val newAction = MimicIconAction(
            id = "act_${UUID.randomUUID().toString().take(8)}",
            label = label.ifBlank { "Action" },
            iconKey = iconKey,
            isVisible = true
        )
        mutateConfig(config) { latest ->
            latest.copy(topBarActions = latest.topBarActions + newAction)
        }
    }

    fun toggleTabVisibility(config: MimicAppConfig, tabId: String) {
        mutateConfig(config) { latest ->
            val visibleCount = latest.tabs.count { it.isVisible }
            val target = latest.tabs.firstOrNull { it.id == tabId } ?: return@mutateConfig latest
            if (target.isVisible && visibleCount <= 1) return@mutateConfig latest
            val updated = latest.tabs.map {
                if (it.id == tabId) it.copy(isVisible = !it.isVisible) else it
            }
            latest.copy(tabs = updated)
        }
    }

    fun renameTab(config: MimicAppConfig, tabId: String, newLabel: String) {
        if (newLabel.isBlank()) return
        mutateConfig(config) { latest ->
            val updated = latest.tabs.map {
                if (it.id == tabId) it.copy(label = newLabel.trim()) else it
            }
            latest.copy(tabs = updated)
        }
    }

    fun addTab(config: MimicAppConfig, label: String, iconKey: String) {
        val newTab = MimicTab(
            id = "tab_${UUID.randomUUID().toString().take(8)}",
            label = label.ifBlank { "New Tab" },
            iconKey = iconKey,
            isVisible = true
        )
        mutateConfig(config) { latest ->
            latest.copy(tabs = latest.tabs + newTab, showBottomNav = true)
        }
    }

    fun addModule(
        config: MimicAppConfig,
        tabId: String,
        type: ModuleType,
        title: String,
        subtitle: String,
        extraInput: String = ""
    ) {
        val mod = MimicBlueprintFactory.createNewModule(tabId, type, title, subtitle, extraInput)
        mutateConfig(config) { latest ->
            latest.copy(modules = latest.modules + mod)
        }
    }

    fun updateWebModule(config: MimicAppConfig, moduleId: String, newUrl: String, newHideCss: String) {
        mutateModule(config, moduleId) { mod ->
            mod.copy(webUrl = newUrl, hideCssSelectors = newHideCss)
        }
    }

    fun zapElementInWebModule(config: MimicAppConfig, moduleId: String, cssSelector: String) {
        val clean = cssSelector.trim()
        if (clean.isBlank()) return
        mutateModule(config, moduleId) { mod ->
            val existing = mod.hideCssSelectors
                .split(",")
                .map { it.trim() }
                .filter { it.isNotBlank() }
            if (clean in existing) mod
            else mod.copy(hideCssSelectors = (existing + clean).joinToString(", "))
        }
    }

    fun undoLastZapInWebModule(config: MimicAppConfig, moduleId: String) {
        mutateModule(config, moduleId) { mod ->
            val existing = mod.hideCssSelectors
                .split(",")
                .map { it.trim() }
                .filter { it.isNotBlank() }
            if (existing.isEmpty()) mod
            else mod.copy(hideCssSelectors = existing.dropLast(1).joinToString(", "))
        }
    }

    fun clearZapsInWebModule(config: MimicAppConfig, moduleId: String) {
        mutateModule(config, moduleId) { mod ->
            mod.copy(hideCssSelectors = "")
        }
    }

    fun openAppInsideSpaceWeb(config: MimicAppConfig, tabId: String) {
        val resolved = com.example.data.KnownWebAppUrls.resolve(
            config.targetPackageName,
            config.originalAppName
        ) ?: "https://www.google.com/search?q=${android.net.Uri.encode(config.originalAppName)}"

        mutateConfig(config) { latest ->
            val hasVisibleWeb = latest.modules.any { it.type == ModuleType.WEB_FRAME && it.isVisible }
            val cleanedModules = latest.modules.map { m ->
                when {
                    m.type == ModuleType.ACTION_BUTTON && m.actionKind == "LAUNCH_ORIGINAL" ->
                        m.copy(
                            actionKind = "IN_SPACE_TRIGGER",
                            actionData = "${latest.originalAppName} is open inside Space"
                        )
                    m.type == ModuleType.WEB_FRAME && !hasVisibleWeb ->
                        m.copy(isVisible = true, tabId = tabId)
                    else -> m
                }
            }

            val finalModules = if (cleanedModules.any { it.type == ModuleType.WEB_FRAME && it.isVisible }) {
                cleanedModules
            } else {
                val webMod = MimicBlueprintFactory.createNewModule(
                    tabId = tabId,
                    type = ModuleType.WEB_FRAME,
                    title = "${latest.originalAppName} Live in Space",
                    subtitle = "Running embedded inside MimicSpace",
                    extraInput = resolved
                )
                listOf(webMod) + cleanedModules
            }

            latest.copy(
                showLaunchOriginalButton = false,
                modules = finalModules
            )
        }
    }

    fun removeModule(config: MimicAppConfig, moduleId: String) {
        mutateConfig(config) { latest ->
            latest.copy(modules = latest.modules.filterNot { it.id == moduleId })
        }
    }

    fun toggleModuleVisibility(config: MimicAppConfig, moduleId: String) {
        mutateModule(config, moduleId) { mod ->
            mod.copy(isVisible = !mod.isVisible)
        }
    }

    fun moveModuleUp(config: MimicAppConfig, moduleId: String) {
        mutateConfig(config) { latest ->
            val list = latest.modules.toMutableList()
            val idx = list.indexOfFirst { it.id == moduleId }
            if (idx > 0) {
                val item = list.removeAt(idx)
                list.add(idx - 1, item)
                latest.copy(modules = list)
            } else {
                latest
            }
        }
    }

    fun updateModule(config: MimicAppConfig, updatedModule: MimicModule) {
        mutateModule(config, updatedModule.id) { updatedModule }
    }

    private fun mutateModule(
        seed: MimicAppConfig,
        moduleId: String,
        transform: (MimicModule) -> MimicModule
    ) {
        mutateConfig(seed) { latest ->
            latest.copy(
                modules = latest.modules.map { if (it.id == moduleId) transform(it) else it }
            )
        }
    }

    fun updateCounter(config: MimicAppConfig, moduleId: String, delta: Int) {
        mutateModule(config, moduleId) { mod ->
            mod.copy(counterValue = mod.counterValue + delta)
        }
    }

    fun resetCounter(config: MimicAppConfig, moduleId: String) {
        mutateModule(config, moduleId) { mod ->
            mod.copy(counterValue = 0)
        }
    }

    fun updateNote(config: MimicAppConfig, moduleId: String, text: String) {
        mutateModule(config, moduleId) { mod ->
            mod.copy(noteContent = text)
        }
    }

    fun toggleChecklistItem(config: MimicAppConfig, moduleId: String, itemId: String) {
        mutateModule(config, moduleId) { mod ->
            val updatedItems = mod.checklistItems.map {
                if (it.id == itemId) it.copy(isChecked = !it.isChecked) else it
            }
            mod.copy(checklistItems = updatedItems)
        }
    }

    fun addChecklistItem(config: MimicAppConfig, moduleId: String, text: String) {
        if (text.isBlank()) return
        val newItem = ChecklistItem("chk_${UUID.randomUUID().toString().take(8)}", text.trim(), false)
        mutateModule(config, moduleId) { mod ->
            mod.copy(checklistItems = mod.checklistItems + newItem)
        }
    }

    fun removeChecklistItem(config: MimicAppConfig, moduleId: String, itemId: String) {
        mutateModule(config, moduleId) { mod ->
            mod.copy(checklistItems = mod.checklistItems.filterNot { it.id == itemId })
        }
    }

    fun flipToggleOption(config: MimicAppConfig, moduleId: String, optionId: String) {
        mutateModule(config, moduleId) { mod ->
            val updatedToggles = mod.toggleOptions.map {
                if (it.id == optionId) it.copy(isEnabled = !it.isEnabled) else it
            }
            mod.copy(toggleOptions = updatedToggles)
        }
    }

    fun addToggleOption(config: MimicAppConfig, moduleId: String, label: String) {
        if (label.isBlank()) return
        val newOpt = ToggleOption("tog_${UUID.randomUUID().toString().take(8)}", label.trim(), true)
        mutateModule(config, moduleId) { mod ->
            mod.copy(toggleOptions = mod.toggleOptions + newOpt)
        }
    }

    fun evaluateCalculator(config: MimicAppConfig, moduleId: String, expression: String) {
        val result = SimpleMathEvaluator.evaluate(expression)
        mutateModule(config, moduleId) { mod ->
            mod.copy(calcExpression = expression, calcResult = result)
        }
    }

    fun remixAppWithAi(config: MimicAppConfig, instruction: String) {
        if (instruction.isBlank()) return
        viewModelScope.launch {
            _aiState.value = AiOperationState.Loading("Reshaping ${config.customName} in Space...")
            try {
                val (updated, summary) = aiEngine.remixMimicApp(config, instruction)
                configMutex.withLock {
                    latestConfigCache[updated.id] = updated
                    repository.save(updated)
                }
                _aiState.value = AiOperationState.Success(summary)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI remix timed out", e)
                _aiState.value = AiOperationState.Error("AI modification timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI remix failed", e)
                _aiState.value = AiOperationState.Error(
                    e.localizedMessage ?: "Failed to modify app with AI."
                )
            }
        }
    }

    fun askModuleCopilot(config: MimicAppConfig, moduleId: String, prompt: String) {
        if (prompt.isBlank()) return
        val mod = config.modules.firstOrNull { it.id == moduleId } ?: return
        viewModelScope.launch {
            _copilotLoadingIds.value = _copilotLoadingIds.value + moduleId
            _copilotStreaming.value = _copilotStreaming.value + (moduleId to "")
            try {
                val reply = aiEngine.streamCopilotReply(
                    appContextName = config.customName,
                    persona = mod.aiPersona,
                    userPrompt = prompt
                ) { streamed ->
                    _copilotStreaming.value = _copilotStreaming.value + (moduleId to streamed)
                }
                mutateModule(config, moduleId) { m -> m.copy(aiLastReply = reply) }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Copilot timed out", e)
                _copilotStreaming.value = _copilotStreaming.value + (moduleId to "Error: Request timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Copilot failed", e)
                _copilotStreaming.value = _copilotStreaming.value + (moduleId to "Error: ${e.localizedMessage ?: "Copilot failed."}")
            } finally {
                _copilotLoadingIds.value = _copilotLoadingIds.value - moduleId
            }
        }
    }
}

private object SimpleMathEvaluator {
    fun evaluate(expr: String): String {
        val cleaned = expr.replace(" ", "").replace("×", "*").replace("÷", "/")
        if (cleaned.isBlank()) return "0"
        return runCatching {
            val value = parseExpression(cleaned)
            if (value % 1.0 == 0.0) value.toLong().toString()
            else String.format("%.4f", value).trimEnd('0').trimEnd('.')
        }.getOrElse { "Invalid" }
    }

    private fun parseExpression(s: String): Double {
        var pos = -1
        var ch = 0

        fun nextChar() {
            ch = if (++pos < s.length) s[pos].code else -1
        }

        fun eat(charToEat: Int): Boolean {
            while (ch == ' '.code) nextChar()
            if (ch == charToEat) {
                nextChar()
                return true
            }
            return false
        }

        fun parseFactor(): Double {
            if (eat('+'.code)) return parseFactor()
            if (eat('-'.code)) return -parseFactor()
            val startPos = pos
            while ((ch in '0'.code..'9'.code) || ch == '.'.code) nextChar()
            if (pos == startPos) throw IllegalArgumentException("Unexpected char")
            return s.substring(startPos, pos).toDouble()
        }

        fun parseTerm(): Double {
            var x = parseFactor()
            while (true) {
                when {
                    eat('*'.code) -> x *= parseFactor()
                    eat('/'.code) -> x /= parseFactor()
                    else -> return x
                }
            }
        }

        fun parseExpr(): Double {
            var x = parseTerm()
            while (true) {
                when {
                    eat('+'.code) -> x += parseTerm()
                    eat('-'.code) -> x -= parseTerm()
                    else -> return x
                }
            }
        }

        nextChar()
        val res = parseExpr()
        if (pos < s.length) throw IllegalArgumentException("Unexpected trailing char")
        return res
    }
}
