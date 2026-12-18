package com.example.ai

import android.util.Log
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
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.util.UUID

private const val TAG = "MimicAiEngine"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class MimicAiEngine {

    private val blueprintSchema = Schema.obj(
        properties = mapOf(
            "tagline" to Schema.string(description = "Short cosmic tagline imitating the app purpose"),
            "accentColorKey" to Schema.enumeration(
                values = listOf("cyan", "violet", "amber", "emerald", "rose", "cobalt"),
                description = "Primary accent color key matching the app vibe"
            ),
            "topBarActions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "label" to Schema.string(description = "Short action name like Search, Cast, Alerts"),
                        "iconKey" to Schema.enumeration(
                            values = listOf("search", "notifications", "share", "tune", "star", "bolt", "person"),
                            description = "Icon key"
                        )
                    )
                ),
                description = "2 to 4 top bar icons typical of this app"
            ),
            "tabs" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "label" to Schema.string(description = "Short 1-word tab name"),
                        "iconKey" to Schema.enumeration(
                            values = listOf("home", "explore", "library", "chat", "tune", "bolt", "star"),
                            description = "Tab icon key"
                        )
                    )
                ),
                description = "2 to 4 navigation tabs imitating the app structure"
            ),
            "modules" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "tabIndex" to Schema.integer(description = "0-based index into tabs array"),
                        "type" to Schema.enumeration(
                            values = listOf(
                                "ACTION_BUTTON",
                                "COUNTER",
                                "TIMER",
                                "NOTE",
                                "CHECKLIST",
                                "TOGGLE_GROUP",
                                "CALCULATOR",
                                "AI_HELPER",
                                "WEB_FRAME",
                                "INFO_CARD"
                            ),
                            description = "Interactive module type"
                        ),
                        "title" to Schema.string(description = "Module card title"),
                        "subtitle" to Schema.string(description = "Short module subtitle"),
                        "iconKey" to Schema.enumeration(
                            values = listOf("spark", "bolt", "timer", "note", "check", "tune", "calc", "ai", "rocket"),
                            description = "Module icon key"
                        ),
                        "defaultItems" to Schema.array(
                            items = Schema.string(),
                            description = "Initial checklist items or toggle labels if CHECKLIST or TOGGLE_GROUP"
                        ),
                        "defaultNote" to Schema.string(description = "Initial text if NOTE, AI_HELPER persona, or https:// URL if WEB_FRAME")
                    ),
                    optionalProperties = listOf("defaultItems", "defaultNote")
                ),
                description = "4 to 7 rich interactive modules imitating the app's capabilities across tabs"
            )
        )
    )

    private val remixSchema = Schema.obj(
        properties = mapOf(
            "summary" to Schema.string(description = "One-sentence summary of what changed"),
            "removeTabLabels" to Schema.array(
                items = Schema.string(),
                description = "Labels of tabs to hide/remove if requested"
            ),
            "removeTopActionLabels" to Schema.array(
                items = Schema.string(),
                description = "Labels of top bar icons to hide/remove if requested"
            ),
            "removeModuleTitles" to Schema.array(
                items = Schema.string(),
                description = "Titles of modules to remove if requested"
            ),
            "newCustomName" to Schema.string(description = "Optional renamed app title", nullable = true),
            "newAccentColorKey" to Schema.enumeration(
                values = listOf("cyan", "violet", "amber", "emerald", "rose", "cobalt", "UNCHANGED"),
                description = "New accent color key or UNCHANGED"
            ),
            "addModules" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "tabIndex" to Schema.integer(description = "0-based index into visible tabs"),
                        "type" to Schema.enumeration(
                            values = listOf(
                                "ACTION_BUTTON",
                                "COUNTER",
                                "TIMER",
                                "NOTE",
                                "CHECKLIST",
                                "TOGGLE_GROUP",
                                "CALCULATOR",
                                "AI_HELPER",
                                "WEB_FRAME",
                                "INFO_CARD"
                            )
                        ),
                        "title" to Schema.string(),
                        "subtitle" to Schema.string(),
                        "iconKey" to Schema.enumeration(
                            values = listOf("spark", "bolt", "timer", "note", "check", "tune", "calc", "ai", "rocket")
                        ),
                        "defaultItems" to Schema.array(items = Schema.string()),
                        "defaultNote" to Schema.string()
                    ),
                    optionalProperties = listOf("defaultItems", "defaultNote")
                )
            )
        ),
        optionalProperties = listOf("newCustomName")
    )

    private fun blueprintConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = blueprintSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private fun remixConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = remixSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private fun textConfig(level: ThinkingLevel) = generationConfig {
        maxOutputTokens = 2048
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryBlueprintModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = blueprintConfig(ThinkingLevel.LOW),
            systemInstruction = content {
                text(
                    "You design interactive customizable app replicas inside MimicSpace, an Android app sandbox. " +
                        "Given an installed app name, package name, and category, produce a realistic, useful " +
                        "interactive blueprint imitating that app's core workflows using the provided module types."
                )
            }
        )
    }

    private val fallbackBlueprintModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = blueprintConfig(ThinkingLevel.MINIMAL),
            systemInstruction = content {
                text(
                    "You design interactive customizable app replicas inside MimicSpace, an Android app sandbox. " +
                        "Given an installed app name, package name, and category, produce a realistic, useful " +
                        "interactive blueprint imitating that app's core workflows using the provided module types."
                )
            }
        )
    }

    private val primaryRemixModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = remixConfig(ThinkingLevel.LOW),
            systemInstruction = content {
                text(
                    "You modify an existing MimicSpace app replica according to the user's natural-language instructions. " +
                        "You can add interactive modules, remove unwanted tabs/icons/modules, or restyle the app."
                )
            }
        )
    }

    private val fallbackRemixModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = remixConfig(ThinkingLevel.MINIMAL),
            systemInstruction = content {
                text(
                    "You modify an existing MimicSpace app replica according to the user's natural-language instructions. " +
                        "You can add interactive modules, remove unwanted tabs/icons/modules, or restyle the app."
                )
            }
        )
    }

    private val primaryChatModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = textConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackChatModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = textConfig(ThinkingLevel.MINIMAL)
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun generateMimicBlueprint(
        app: InstalledAppInfo,
        customName: String
    ): MimicAppConfig {
        val prompt = """
            Target phone ${if (app.isGame) "game" else "app"} to imitate in MimicSpace:
            - Name: ${app.label}
            - Package ID: ${app.packageName}
            - Category: ${app.categoryLabel}
            - Is Game: ${app.isGame}
            - System App: ${app.isSystemApp}
            - User's Custom Shell Name: $customName

            Design an interactive replica of this ${if (app.isGame) "game" else "app"} that runs INSIDE MimicSpace (never jumping out to external apps):
            - Create 2 to 4 navigation tabs that mirror its real sections${if (app.isGame) " (e.g., Play, Loadout, Stats, Coach)" else ""}.
            - Create 2 to 4 top-bar action icons typical of it (users can later hide/remove any unwanted ones).
            - Create 5 to 6 genuinely useful interactive modules across those tabs (e.g., WEB_FRAME, COUNTER, TIMER, CHECKLIST, NOTE, TOGGLE_GROUP, CALCULATOR, ACTION_BUTTON, AI_HELPER, INFO_CARD) tailored specifically to "${app.label}"${if (app.isGame) " such as score/streak trackers, cooldown/session timers, quest/loadout checklists, game mode toggles, and an AI strategy coach" else ""}.
            - If this app/game has an official https:// web app (like YouTube, Spotify, Discord, Reddit, Wikipedia, Maps, Chess, etc.), include a WEB_FRAME module on tabIndex 0 with that https:// URL in defaultNote so it runs live inside MimicSpace.
        """.trimIndent()

        val jsonString = runWithFallback(primaryBlueprintModel, fallbackBlueprintModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("AI returned an empty blueprint.")
        }

        val obj = JSONObject(jsonString)
        val now = System.currentTimeMillis()
        val tagline = obj.optString("tagline", "Custom space mirror of ${app.label}")
        val accent = obj.optString("accentColorKey", "cyan")

        val actionsJson = obj.optJSONArray("topBarActions")
        val topActions = mutableListOf<MimicIconAction>()
        if (actionsJson != null) {
            for (i in 0 until actionsJson.length()) {
                val a = actionsJson.getJSONObject(i)
                topActions.add(
                    MimicIconAction(
                        id = "act_${UUID.randomUUID().toString().take(8)}",
                        label = a.optString("label", "Action"),
                        iconKey = a.optString("iconKey", "search"),
                        isVisible = true
                    )
                )
            }
        }
        if (topActions.isEmpty()) {
            topActions.add(MimicIconAction("act_search", "Search", "search", true))
            topActions.add(MimicIconAction("act_tune", "Filter", "tune", true))
        }

        val tabsJson = obj.optJSONArray("tabs")
        val tabs = mutableListOf<MimicTab>()
        if (tabsJson != null) {
            for (i in 0 until tabsJson.length()) {
                val t = tabsJson.getJSONObject(i)
                tabs.add(
                    MimicTab(
                        id = "tab_$i",
                        label = t.optString("label", "Space"),
                        iconKey = t.optString("iconKey", "home"),
                        isVisible = true
                    )
                )
            }
        }
        if (tabs.isEmpty()) {
            tabs.add(MimicTab("tab_0", "Home", "home", true))
            tabs.add(MimicTab("tab_1", "Tools", "bolt", true))
        }

        val modulesJson = obj.optJSONArray("modules")
        val modules = mutableListOf<MimicModule>()
        if (modulesJson != null) {
            for (i in 0 until modulesJson.length()) {
                val m = modulesJson.getJSONObject(i)
                val tabIdx = m.optInt("tabIndex", 0).coerceIn(0, tabs.lastIndex)
                val typeStr = m.optString("type", "INFO_CARD")
                val type = ModuleType.entries.firstOrNull { it.name == typeStr } ?: ModuleType.INFO_CARD
                val itemsArr = m.optJSONArray("defaultItems")
                val defaultItems = if (itemsArr != null) {
                    (0 until itemsArr.length()).map { idx -> itemsArr.optString(idx) }.filter { it.isNotBlank() }
                } else {
                    emptyList()
                }
                val defaultNote = m.optString("defaultNote", "")
                modules.add(
                    buildModuleFromSpec(
                        tabId = tabs[tabIdx].id,
                        type = type,
                        title = m.optString("title", type.displayName),
                        subtitle = m.optString("subtitle", ""),
                        iconKey = m.optString("iconKey", "spark"),
                        defaultItems = defaultItems,
                        defaultNote = defaultNote
                    )
                )
            }
        }

        val knownWebUrl = com.example.data.KnownWebAppUrls.resolve(app)
        if (knownWebUrl != null && modules.none { it.type == ModuleType.WEB_FRAME }) {
            modules.add(
                0,
                MimicModule(
                    id = "mod_${UUID.randomUUID().toString().take(8)}",
                    tabId = tabs.first().id,
                    type = ModuleType.WEB_FRAME,
                    title = "${app.label} Live in Space",
                    subtitle = "Running embedded inside MimicSpace",
                    iconKey = "explore",
                    webUrl = knownWebUrl
                )
            )
        }

        return MimicAppConfig(
            id = UUID.randomUUID().toString(),
            targetPackageName = app.packageName,
            originalAppName = app.label,
            customName = customName.ifBlank { app.label },
            tagline = tagline,
            outerIconStyle = OuterIconStyle.ORIGINAL,
            customIconUri = null,
            outerBadgeText = if (app.isGame) "GAME" else "SPACE",
            showOuterBadge = true,
            showPackageSubtitle = true,
            showLaunchOriginalButton = false,
            accentColorKey = accent,
            spaceAtmosphere = SpaceAtmosphere.NEBULA,
            showTopBar = true,
            showBottomNav = tabs.size > 1,
            topBarActions = topActions,
            tabs = tabs,
            modules = modules,
            isGame = app.isGame,
            sortOrder = 0,
            createdAt = now,
            updatedAt = now
        )
    }

    suspend fun remixMimicApp(
        current: MimicAppConfig,
        instruction: String
    ): Pair<MimicAppConfig, String> {
        val currentTabsSummary = current.tabs.mapIndexed { idx, t -> "$idx:${t.label}(visible=${t.isVisible})" }
        val currentActionsSummary = current.topBarActions.map { "${it.label}(visible=${it.isVisible})" }
        val currentModulesSummary = current.modules.map { "${it.title}[${it.type.name}]" }

        val prompt = """
            Current MimicSpace app:
            - Custom Name: ${current.customName} (imitating ${current.originalAppName} / ${current.targetPackageName})
            - Tabs: $currentTabsSummary
            - Top Bar Actions: $currentActionsSummary
            - Existing Modules: $currentModulesSummary

            User modification request:
            "$instruction"

            Produce JSON specifying what tabs/top icons/modules to remove or hide, optional rename/recolor, and any new modules to add.
        """.trimIndent()

        val jsonString = runWithFallback(primaryRemixModel, fallbackRemixModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        if (jsonString.isBlank()) {
            throw IllegalStateException("AI returned an empty remix plan.")
        }

        val obj = JSONObject(jsonString)
        val summary = obj.optString("summary", "Updated your MimicSpace app.")

        val removeTabs = obj.optJSONArray("removeTabLabels")?.let { arr ->
            (0 until arr.length()).map { arr.optString(it).lowercase() }
        }.orEmpty()

        val removeActions = obj.optJSONArray("removeTopActionLabels")?.let { arr ->
            (0 until arr.length()).map { arr.optString(it).lowercase() }
        }.orEmpty()

        val removeModules = obj.optJSONArray("removeModuleTitles")?.let { arr ->
            (0 until arr.length()).map { arr.optString(it).lowercase() }
        }.orEmpty()

        val updatedTabs = current.tabs.map { tab ->
            if (removeTabs.any { it.isNotBlank() && tab.label.lowercase().contains(it) }) {
                tab.copy(isVisible = false)
            } else tab
        }

        val updatedActions = current.topBarActions.map { act ->
            if (removeActions.any { it.isNotBlank() && act.label.lowercase().contains(it) }) {
                act.copy(isVisible = false)
            } else act
        }

        val remainingModules = current.modules.filterNot { mod ->
            removeModules.any { it.isNotBlank() && mod.title.lowercase().contains(it) }
        }.toMutableList()

        val visibleTabs = updatedTabs.filter { it.isVisible }.ifEmpty { updatedTabs }
        val addModulesArr = obj.optJSONArray("addModules")
        if (addModulesArr != null) {
            for (i in 0 until addModulesArr.length()) {
                val m = addModulesArr.getJSONObject(i)
                val tabIdx = m.optInt("tabIndex", 0).coerceIn(0, visibleTabs.lastIndex)
                val typeStr = m.optString("type", "INFO_CARD")
                val type = ModuleType.entries.firstOrNull { it.name == typeStr } ?: ModuleType.INFO_CARD
                val itemsArr = m.optJSONArray("defaultItems")
                val defaultItems = if (itemsArr != null) {
                    (0 until itemsArr.length()).map { idx -> itemsArr.optString(idx) }.filter { it.isNotBlank() }
                } else {
                    emptyList()
                }
                remainingModules.add(
                    buildModuleFromSpec(
                        tabId = visibleTabs[tabIdx].id,
                        type = type,
                        title = m.optString("title", type.displayName),
                        subtitle = m.optString("subtitle", ""),
                        iconKey = m.optString("iconKey", "spark"),
                        defaultItems = defaultItems,
                        defaultNote = m.optString("defaultNote", "")
                    )
                )
            }
        }

        val newName = obj.optString("newCustomName", "").takeIf {
            it.isNotBlank() && !it.equals("null", ignoreCase = true)
        } ?: current.customName

        val newAccentRaw = obj.optString("newAccentColorKey", "UNCHANGED")
        val newAccent = if (newAccentRaw.equals("UNCHANGED", ignoreCase = true)) {
            current.accentColorKey
        } else {
            newAccentRaw.lowercase()
        }

        val updatedConfig = current.copy(
            customName = newName,
            accentColorKey = newAccent,
            tabs = updatedTabs,
            topBarActions = updatedActions,
            modules = remainingModules,
            updatedAt = System.currentTimeMillis()
        )
        return updatedConfig to summary
    }

    suspend fun streamCopilotReply(
        appContextName: String,
        persona: String,
        userPrompt: String,
        onChunk: (String) -> Unit
    ): String {
        val fullPrompt = """
            You are an integrated smart assistant inside a custom space version of "$appContextName".
            Role/Persona: ${persona.ifBlank { "Helpful in-app assistant" }}.
            Keep responses concise, practical, and tailored to this app context.
            User request: $userPrompt
        """.trimIndent()

        val result = runWithFallback(primaryChatModel, fallbackChatModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(fullPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onChunk(buffer.toString())
                }
            }
            buffer.toString()
        }
        if (result.isBlank()) {
            throw IllegalStateException("AI Copilot returned an empty response.")
        }
        return result
    }

    private fun buildModuleFromSpec(
        tabId: String,
        type: ModuleType,
        title: String,
        subtitle: String,
        iconKey: String,
        defaultItems: List<String>,
        defaultNote: String
    ): MimicModule {
        val id = "mod_${UUID.randomUUID().toString().take(8)}"
        return when (type) {
            ModuleType.CHECKLIST -> MimicModule(
                id = id,
                tabId = tabId,
                type = type,
                title = title,
                subtitle = subtitle,
                iconKey = iconKey,
                checklistItems = (defaultItems.ifEmpty { listOf("First item", "Quick check") })
                    .mapIndexed { idx, txt ->
                        ChecklistItem("chk_${id}_$idx", txt, false)
                    }
            )
            ModuleType.TOGGLE_GROUP -> MimicModule(
                id = id,
                tabId = tabId,
                type = type,
                title = title,
                subtitle = subtitle,
                iconKey = iconKey,
                toggleOptions = (defaultItems.ifEmpty { listOf("Focus Filter", "Stealth Layout") })
                    .mapIndexed { idx, txt ->
                        ToggleOption("tog_${id}_$idx", txt, idx == 0)
                    }
            )
            ModuleType.NOTE -> MimicModule(
                id = id,
                tabId = tabId,
                type = type,
                title = title,
                subtitle = subtitle,
                iconKey = iconKey,
                noteContent = defaultNote.ifBlank { "Tap to write custom notes inside this space..." }
            )
            ModuleType.AI_HELPER -> MimicModule(
                id = id,
                tabId = tabId,
                type = type,
                title = title,
                subtitle = subtitle.ifBlank { "Ask Gemini inside this app" },
                iconKey = "ai",
                aiPersona = defaultNote.ifBlank { "Smart companion for this app" }
            )
            ModuleType.TIMER -> MimicModule(
                id = id,
                tabId = tabId,
                type = type,
                title = title,
                subtitle = subtitle.ifBlank { "Focus & session countdown" },
                iconKey = "timer",
                timerTotalSeconds = 300,
                timerRemainingSeconds = 300
            )
            ModuleType.COUNTER -> MimicModule(
                id = id,
                tabId = tabId,
                type = type,
                title = title,
                subtitle = subtitle,
                iconKey = iconKey,
                counterValue = 0,
                counterStep = 1,
                counterUnit = defaultNote.take(12)
            )
            ModuleType.ACTION_BUTTON -> MimicModule(
                id = id,
                tabId = tabId,
                type = type,
                title = title,
                subtitle = subtitle.ifBlank { "Run interactive in-space trigger" },
                iconKey = iconKey,
                actionKind = "IN_SPACE_TRIGGER",
                actionData = defaultNote
            )
            ModuleType.WEB_FRAME -> MimicModule(
                id = id,
                tabId = tabId,
                type = type,
                title = title.ifBlank { "Live In-Space View" },
                subtitle = subtitle.ifBlank { "Runs embedded inside MimicSpace" },
                iconKey = "explore",
                webUrl = defaultNote.takeIf { it.startsWith("https://") || it.startsWith("http://") }
                    ?: "https://www.google.com"
            )
            else -> MimicModule(
                id = id,
                tabId = tabId,
                type = type,
                title = title,
                subtitle = subtitle,
                iconKey = iconKey
            )
        }
    }
}
