package com.example.ai

import com.example.data.KnownWebAppUrls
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
import java.util.UUID

object MimicBlueprintFactory {

    fun createBlankSpace(
        app: InstalledAppInfo,
        customName: String,
        accentColorKey: String
    ): MimicAppConfig {
        val now = System.currentTimeMillis()
        val tabMainId = "tab_0"
        val tabToolsId = "tab_1"
        val isGame = app.isGame
        val resolvedWebUrl = KnownWebAppUrls.resolve(app)

        val tabs = if (isGame) {
            listOf(
                MimicTab(tabMainId, "Play", "rocket", true),
                MimicTab(tabToolsId, "Loadout", "bolt", true)
            )
        } else {
            listOf(
                MimicTab(tabMainId, "Space", "home", true),
                MimicTab(tabToolsId, "Tools", "bolt", true)
            )
        }

        val modules = mutableListOf<MimicModule>()

        if (resolvedWebUrl != null) {
            modules.add(
                MimicModule(
                    id = "mod_${UUID.randomUUID().toString().take(8)}",
                    tabId = tabMainId,
                    type = ModuleType.WEB_FRAME,
                    title = "${app.label} Live in Space",
                    subtitle = "Running embedded inside MimicSpace",
                    iconKey = "explore",
                    webUrl = resolvedWebUrl
                )
            )
        }

        if (isGame) {
            modules.addAll(
                listOf(
                    MimicModule(
                        id = "mod_${UUID.randomUUID().toString().take(8)}",
                        tabId = tabMainId,
                        type = ModuleType.COUNTER,
                        title = "Score & Win Streak",
                        subtitle = "Track matches, wins, or levels inside ${app.label}",
                        iconKey = "star",
                        counterValue = 0,
                        counterStep = 1,
                        counterUnit = "wins"
                    ),
                    MimicModule(
                        id = "mod_${UUID.randomUUID().toString().take(8)}",
                        tabId = tabMainId,
                        type = ModuleType.TIMER,
                        title = "Cooldown & Session Timer",
                        subtitle = "Track stamina recharge or play session limit",
                        iconKey = "timer",
                        timerTotalSeconds = 900,
                        timerRemainingSeconds = 900
                    ),
                    MimicModule(
                        id = "mod_${UUID.randomUUID().toString().take(8)}",
                        tabId = tabToolsId,
                        type = ModuleType.TOGGLE_GROUP,
                        title = "Game Space Controls",
                        subtitle = "Customize features inside this game space",
                        iconKey = "tune",
                        toggleOptions = listOf(
                            ToggleOption("tog_1", "Focus Mode (Hide Clutter)", true),
                            ToggleOption("tog_2", "Keep Session Notes Ready", true)
                        )
                    ),
                    MimicModule(
                        id = "mod_${UUID.randomUUID().toString().take(8)}",
                        tabId = tabToolsId,
                        type = ModuleType.NOTE,
                        title = "Strategy & Loadout Notes",
                        subtitle = "Save builds, codes, or tips for ${app.label}",
                        iconKey = "note",
                        noteContent = ""
                    )
                )
            )
        } else {
            modules.addAll(
                listOf(
                    MimicModule(
                        id = "mod_${UUID.randomUUID().toString().take(8)}",
                        tabId = tabMainId,
                        type = ModuleType.ACTION_BUTTON,
                        title = "${app.label} Quick Trigger",
                        subtitle = "In-space interactive workflow action",
                        iconKey = "bolt",
                        actionKind = "IN_SPACE_TRIGGER",
                        actionData = "${app.label} space action activated!"
                    ),
                    MimicModule(
                        id = "mod_${UUID.randomUUID().toString().take(8)}",
                        tabId = tabMainId,
                        type = ModuleType.NOTE,
                        title = "Space Scratchpad",
                        subtitle = "Custom notes & ideas inside ${app.label}",
                        iconKey = "note",
                        noteContent = ""
                    ),
                    MimicModule(
                        id = "mod_${UUID.randomUUID().toString().take(8)}",
                        tabId = tabToolsId,
                        type = ModuleType.TOGGLE_GROUP,
                        title = "Space Controls",
                        subtitle = "Customize how this space behaves",
                        iconKey = "tune",
                        toggleOptions = listOf(
                            ToggleOption("tog_1", "Distraction-Free View", true),
                            ToggleOption("tog_2", "Compact Layout", false)
                        )
                    )
                )
            )
        }

        return MimicAppConfig(
            id = UUID.randomUUID().toString(),
            targetPackageName = app.packageName,
            originalAppName = app.label,
            customName = customName.ifBlank { app.label },
            tagline = if (isGame) "Game space mirror inside MimicSpace" else "Running inside MimicSpace",
            outerIconStyle = OuterIconStyle.ORIGINAL,
            customIconUri = null,
            outerBadgeText = if (isGame) "GAME" else "SPACE",
            showOuterBadge = true,
            showPackageSubtitle = true,
            showLaunchOriginalButton = false,
            accentColorKey = accentColorKey,
            spaceAtmosphere = SpaceAtmosphere.NEBULA,
            showTopBar = true,
            showBottomNav = true,
            topBarActions = listOf(
                MimicIconAction("act_search", "Search", "search", true),
                MimicIconAction("act_star", "Pin", "star", true),
                MimicIconAction("act_tune", "Filter", "tune", true)
            ),
            tabs = tabs,
            modules = modules,
            isGame = isGame,
            sortOrder = 0,
            createdAt = now,
            updatedAt = now
        )
    }

    fun createNewModule(
        tabId: String,
        type: ModuleType,
        title: String,
        subtitle: String,
        extraInput: String = ""
    ): MimicModule {
        val id = "mod_${UUID.randomUUID().toString().take(8)}"
        val safeTitle = title.ifBlank { type.displayName }
        return when (type) {
            ModuleType.COUNTER -> MimicModule(
                id = id,
                tabId = tabId,
                type = type,
                title = safeTitle,
                subtitle = subtitle.ifBlank { "Tap + or - to track" },
                iconKey = "bolt",
                counterValue = 0,
                counterStep = 1
            )
            ModuleType.TIMER -> MimicModule(
                id = id,
                tabId = tabId,
                type = type,
                title = safeTitle,
                subtitle = subtitle.ifBlank { "5 minute countdown" },
                iconKey = "timer",
                timerTotalSeconds = 300,
                timerRemainingSeconds = 300
            )
            ModuleType.NOTE -> MimicModule(
                id = id,
                tabId = tabId,
                type = type,
                title = safeTitle,
                subtitle = subtitle.ifBlank { "Editable space note" },
                iconKey = "note",
                noteContent = ""
            )
            ModuleType.CHECKLIST -> MimicModule(
                id = id,
                tabId = tabId,
                type = type,
                title = safeTitle,
                subtitle = subtitle.ifBlank { "Custom checklist" },
                iconKey = "check",
                checklistItems = listOf(
                    ChecklistItem("chk_${id}_0", "New task", false)
                )
            )
            ModuleType.TOGGLE_GROUP -> MimicModule(
                id = id,
                tabId = tabId,
                type = type,
                title = safeTitle,
                subtitle = subtitle.ifBlank { "Custom feature switches" },
                iconKey = "tune",
                toggleOptions = listOf(
                    ToggleOption("tog_${id}_0", "Custom Mode", true),
                    ToggleOption("tog_${id}_1", "Compact View", false)
                )
            )
            ModuleType.CALCULATOR -> MimicModule(
                id = id,
                tabId = tabId,
                type = type,
                title = safeTitle,
                subtitle = subtitle.ifBlank { "Quick math inside this app" },
                iconKey = "calc",
                calcExpression = "",
                calcResult = "0"
            )
            ModuleType.AI_HELPER -> MimicModule(
                id = id,
                tabId = tabId,
                type = type,
                title = safeTitle,
                subtitle = subtitle.ifBlank { "Gemini copilot inside this app" },
                iconKey = "ai",
                aiPersona = "Helpful in-app assistant"
            )
            ModuleType.WEB_FRAME -> {
                val normalizedUrl = normalizeWebUrl(extraInput.ifBlank { "https://www.google.com" })
                MimicModule(
                    id = id,
                    tabId = tabId,
                    type = type,
                    title = safeTitle,
                    subtitle = subtitle.ifBlank { "Runs embedded inside MimicSpace" },
                    iconKey = "explore",
                    webUrl = normalizedUrl
                )
            }
            ModuleType.ACTION_BUTTON -> MimicModule(
                id = id,
                tabId = tabId,
                type = type,
                title = safeTitle,
                subtitle = subtitle.ifBlank { "Interactive in-space action button" },
                iconKey = "bolt",
                actionKind = "IN_SPACE_TRIGGER",
                actionData = extraInput.ifBlank { "$safeTitle triggered inside Space" }
            )
            ModuleType.INFO_CARD -> MimicModule(
                id = id,
                tabId = tabId,
                type = type,
                title = safeTitle,
                subtitle = subtitle.ifBlank { "Custom capability card" },
                iconKey = "spark"
            )
        }
    }

    fun normalizeWebUrl(raw: String): String {
        val trimmed = raw.trim()
        return when {
            trimmed.startsWith("https://", ignoreCase = true) -> trimmed
            trimmed.startsWith("http://", ignoreCase = true) -> trimmed
            trimmed.isBlank() -> "https://www.google.com"
            else -> "https://$trimmed"
        }
    }
}
