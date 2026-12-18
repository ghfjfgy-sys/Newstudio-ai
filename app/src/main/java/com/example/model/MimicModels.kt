package com.example.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.AuroraEmerald
import com.example.ui.theme.CobaltPulse
import com.example.ui.theme.NovaRose
import com.example.ui.theme.PlasmaCyan
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.StarlightViolet

data class InstalledAppInfo(
    val packageName: String,
    val label: String,
    val isSystemApp: Boolean,
    val isGame: Boolean = false,
    val categoryLabel: String,
    val launchActivityName: String? = null
)

enum class OuterIconStyle(val displayName: String) {
    ORIGINAL("Original Icon"),
    COSMIC_PLANET("Orbit Planet"),
    COSMIC_ROCKET("Rocket Shell"),
    COSMIC_SPARK("Nebula Spark"),
    COSMIC_BOLT("Plasma Bolt"),
    COSMIC_SHIELD("Void Shield"),
    COSMIC_TERMINAL("Space Console"),
    CUSTOM_PHOTO("Custom Photo")
}

enum class SpaceAtmosphere(val displayName: String) {
    NEBULA("Nebula Violet"),
    VOID("Obsidian Void"),
    AURORA("Aurora Cyan"),
    SOLAR("Solar Dusk"),
    GLASS("Frosted Orbit")
}

enum class AccentPalette(val key: String, val displayName: String, val color: Color) {
    CYAN("cyan", "Plasma Cyan", PlasmaCyan),
    VIOLET("violet", "Starlight Violet", StarlightViolet),
    AMBER("amber", "Solar Amber", SolarAmber),
    EMERALD("emerald", "Aurora Emerald", AuroraEmerald),
    ROSE("rose", "Nova Rose", NovaRose),
    COBALT("cobalt", "Cobalt Pulse", CobaltPulse);

    companion object {
        fun fromKey(key: String): AccentPalette =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: CYAN
    }
}

enum class ModuleType(val displayName: String, val description: String) {
    ACTION_BUTTON("Quick Action", "One-tap launch, link, or custom trigger"),
    COUNTER("Tally Counter", "Track counts, reps, streaks, or items"),
    TIMER("Focus Timer", "Countdown timer right inside this app"),
    NOTE("Space Pad", "Editable quick notes & scratchpad"),
    CHECKLIST("Checklist", "Add, check off, or remove tasks"),
    TOGGLE_GROUP("Mode Switches", "Custom toggles to enable/disable behaviors"),
    CALCULATOR("Quick Calc", "Instant expression calculator inside the app"),
    AI_HELPER("AI Copilot", "Ask Gemini inside this mimicked app"),
    WEB_FRAME("Live In-Space Web", "Embed and customize a live web app inside this Space"),
    INFO_CARD("Feature Card", "Custom status, banner, or info widget")
}

data class ChecklistItem(
    val id: String,
    val text: String,
    val isChecked: Boolean = false
)

data class ToggleOption(
    val id: String,
    val label: String,
    val isEnabled: Boolean = false
)

data class MimicIconAction(
    val id: String,
    val label: String,
    val iconKey: String,
    val isVisible: Boolean = true
)

data class MimicTab(
    val id: String,
    val label: String,
    val iconKey: String,
    val isVisible: Boolean = true
)

data class MimicModule(
    val id: String,
    val tabId: String,
    val type: ModuleType,
    val title: String,
    val subtitle: String = "",
    val iconKey: String = "spark",
    val isVisible: Boolean = true,
    val counterValue: Int = 0,
    val counterStep: Int = 1,
    val counterUnit: String = "",
    val timerTotalSeconds: Int = 300,
    val timerRemainingSeconds: Int = 300,
    val noteContent: String = "",
    val checklistItems: List<ChecklistItem> = emptyList(),
    val toggleOptions: List<ToggleOption> = emptyList(),
    val actionKind: String = "IN_SPACE_TRIGGER",
    val actionData: String = "",
    val calcExpression: String = "",
    val calcResult: String = "0",
    val aiPersona: String = "",
    val aiLastReply: String = "",
    val webUrl: String = "",
    val hideCssSelectors: String = ""
)

data class MimicAppConfig(
    val id: String,
    val targetPackageName: String,
    val originalAppName: String,
    val customName: String,
    val tagline: String,
    val outerIconStyle: OuterIconStyle,
    val customIconUri: String?,
    val outerBadgeText: String,
    val showOuterBadge: Boolean,
    val showPackageSubtitle: Boolean,
    val showLaunchOriginalButton: Boolean,
    val accentColorKey: String,
    val spaceAtmosphere: SpaceAtmosphere,
    val showTopBar: Boolean,
    val showBottomNav: Boolean,
    val topBarActions: List<MimicIconAction>,
    val tabs: List<MimicTab>,
    val modules: List<MimicModule>,
    val isGame: Boolean = false,
    val sortOrder: Int,
    val createdAt: Long,
    val updatedAt: Long
) {
    val accentPalette: AccentPalette
        get() = AccentPalette.fromKey(accentColorKey)
}
