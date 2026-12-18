package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.MimicAppConfig
import com.example.model.ModuleType
import com.example.ui.AiOperationState
import com.example.ui.MimicViewModel
import com.example.ui.components.MimicAppAvatar
import com.example.ui.components.MimicModuleCard
import com.example.ui.components.SpaceBackdrop
import com.example.ui.components.resolveIconVector
import com.example.ui.theme.VoidBlack
import kotlinx.coroutines.launch

enum class StudioMode(val label: String) {
    MIMIC("Mimic"),
    INSIDE("Inside Edit"),
    OUTSIDE("Outside Edit")
}

@Composable
fun MimicWorkspaceScreen(
    config: MimicAppConfig?,
    originalIcon: ImageBitmap?,
    startInEditMode: Boolean,
    aiState: AiOperationState,
    copilotStreaming: Map<String, String>,
    copilotLoadingIds: Set<String>,
    viewModel: MimicViewModel,
    onBack: () -> Unit
) {
    if (config == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    var studioMode by remember(config.id) {
        mutableStateOf(if (startInEditMode) StudioMode.INSIDE else StudioMode.MIMIC)
    }

    BackHandler(enabled = studioMode != StudioMode.MIMIC) {
        studioMode = StudioMode.MIMIC
    }

    val visibleTabs = remember(config.tabs) {
        config.tabs.filter { it.isVisible }.ifEmpty { config.tabs.take(1) }
    }
    var selectedTabId by remember(config.id, visibleTabs) {
        mutableStateOf(visibleTabs.firstOrNull()?.id ?: "tab_0")
    }
    if (visibleTabs.none { it.id == selectedTabId } && visibleTabs.isNotEmpty()) {
        selectedTabId = visibleTabs.first().id
    }

    var showAddModuleDialog by remember { mutableStateOf(false) }
    var showAddChromeDialog by remember { mutableStateOf(false) }
    var aiRemixInput by remember { mutableStateOf("") }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val accent = config.accentPalette.color

    LaunchedEffect(config.id) {
        if (config.showLaunchOriginalButton ||
            config.modules.any { it.actionKind == "LAUNCH_ORIGINAL" }
        ) {
            viewModel.openAppInsideSpaceWeb(config, selectedTabId)
        }
    }

    LaunchedEffect(aiState) {
        when (aiState) {
            is AiOperationState.Success -> {
                snackbarHostState.showSnackbar(aiState.message)
                viewModel.clearAiState()
            }
            is AiOperationState.Error -> {
                snackbarHostState.showSnackbar(aiState.message)
                viewModel.clearAiState()
            }
            else -> Unit
        }
    }

    SpaceBackdrop(
        atmosphere = config.spaceAtmosphere,
        accentColor = accent
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(VoidBlack.copy(alpha = 0.55f))
                        .statusBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Studio Control Strip
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("workspace_back_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to Space")
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StudioMode.entries.forEach { mode ->
                                val selected = studioMode == mode
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .clickable { studioMode = mode }
                                        .testTag("mode_${mode.name.lowercase()}"),
                                    shape = RoundedCornerShape(50),
                                    color = if (selected) accent else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                                ) {
                                    Text(
                                        text = mode.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) VoidBlack else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.size(48.dp))
                    }

                    // Mimicked App Inner Top Bar (can be hidden/customized!)
                    if (config.showTopBar || studioMode == StudioMode.INSIDE) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.30f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                MimicAppAvatar(
                                    config = config,
                                    originalIcon = originalIcon,
                                    size = 36.dp
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = config.customName,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (config.tagline.isNotBlank()) {
                                        Text(
                                            text = config.tagline,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                // Top-bar action icons (removable/hideable in Inside Edit!)
                                val actionsToShow = if (studioMode == StudioMode.INSIDE) {
                                    config.topBarActions
                                } else {
                                    config.topBarActions.filter { it.isVisible }
                                }

                                actionsToShow.forEach { action ->
                                    if (studioMode == StudioMode.INSIDE) {
                                        IconButton(
                                            onClick = { viewModel.toggleTopActionVisibility(config, action.id) }
                                        ) {
                                            Icon(
                                                imageVector = resolveIconVector(action.iconKey),
                                                contentDescription = "Toggle ${action.label} icon",
                                                tint = if (action.isVisible) accent
                                                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    } else {
                                        IconButton(
                                            onClick = {
                                                scope.launch {
                                                    snackbarHostState.showSnackbar("${action.label} triggered in ${config.customName}")
                                                }
                                            }
                                        ) {
                                            Icon(
                                                imageVector = resolveIconVector(action.iconKey),
                                                contentDescription = action.label,
                                                tint = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }

                                if (studioMode == StudioMode.INSIDE) {
                                    IconButton(onClick = { showAddChromeDialog = true }) {
                                        Icon(
                                            imageVector = Icons.Rounded.Add,
                                            contentDescription = "Add icon or tab",
                                            tint = accent
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            bottomBar = {
                if (studioMode != StudioMode.OUTSIDE && (config.showBottomNav || studioMode == StudioMode.INSIDE)) {
                    val navTabs = if (studioMode == StudioMode.INSIDE) config.tabs else visibleTabs
                    if (navTabs.isNotEmpty()) {
                        NavigationBar(
                            containerColor = VoidBlack.copy(alpha = 0.86f),
                            modifier = Modifier.navigationBarsPadding()
                        ) {
                            navTabs.forEach { tab ->
                                val isSelected = selectedTabId == tab.id
                                NavigationBarItem(
                                    selected = isSelected,
                                    onClick = { selectedTabId = tab.id },
                                    icon = {
                                        Icon(
                                            imageVector = resolveIconVector(tab.iconKey),
                                            contentDescription = tab.label,
                                            tint = if (!tab.isVisible) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                                            else if (isSelected) accent
                                            else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = if (tab.isVisible) tab.label else "${tab.label} (Off)",
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.TopCenter
            ) {
                if (studioMode == StudioMode.OUTSIDE) {
                    OutsideEditorPanel(
                        config = config,
                        originalIcon = originalIcon,
                        onMutateShell = { transform -> viewModel.mutateShell(config, transform) },
                        onLaunchOriginal = {
                            viewModel.openAppInsideSpaceWeb(config, selectedTabId)
                        },
                        onDeleteClone = {
                            viewModel.deleteMimicApp(config.id)
                            onBack()
                        },
                        modifier = Modifier.widthIn(max = 760.dp)
                    )
                } else {
                    val isEdit = studioMode == StudioMode.INSIDE
                    val tabModules = remember(config.modules, selectedTabId, isEdit) {
                        val forTab = config.modules.filter { it.tabId == selectedTabId }
                        if (isEdit) forTab else forTab.filter { it.isVisible }
                    }

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 760.dp),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (isEdit) {
                            item {
                                InsideStudioToolbar(
                                    config = config,
                                    selectedTabId = selectedTabId,
                                    accentColor = accent,
                                    aiRemixInput = aiRemixInput,
                                    isAiLoading = aiState is AiOperationState.Loading,
                                    onAiInputChange = { aiRemixInput = it },
                                    onRunAiRemix = {
                                        viewModel.remixAppWithAi(config, aiRemixInput)
                                        aiRemixInput = ""
                                    },
                                    onAddModuleClick = { showAddModuleDialog = true },
                                    onToggleTabVisibility = { viewModel.toggleTabVisibility(config, selectedTabId) },
                                    onAddChromeClick = { showAddChromeDialog = true }
                                )
                            }
                        }

                        val hasVisibleWebFrame = config.modules.any {
                            it.type == ModuleType.WEB_FRAME && it.isVisible
                        }
                        if (!hasVisibleWebFrame) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = accent.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Open ${config.originalAppName} Live Inside Space",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = accent
                                            )
                                            Text(
                                                text = "Run & edit directly inside MimicSpace without leaving.",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Button(
                                            onClick = {
                                                viewModel.openAppInsideSpaceWeb(config, selectedTabId)
                                            },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = accent,
                                                contentColor = VoidBlack
                                            ),
                                            modifier = Modifier.testTag("open_live_in_space_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Public,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Open Inside")
                                        }
                                    }
                                }
                            }
                        }

                        if (tabModules.isEmpty()) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = "No features on this tab yet",
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = "Add custom buttons, timers, checklists, notes, or AI tools freely.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(modifier = Modifier.height(12.dp))
                                        Button(
                                            onClick = {
                                                studioMode = StudioMode.INSIDE
                                                showAddModuleDialog = true
                                            },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = accent,
                                                contentColor = VoidBlack
                                            )
                                        ) {
                                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Add Custom Feature")
                                        }
                                    }
                                }
                            }
                        } else {
                            items(tabModules, key = { it.id }) { module ->
                                MimicModuleCard(
                                    module = module,
                                    config = config,
                                    accentColor = accent,
                                    isEditMode = isEdit,
                                    copilotStreamingText = copilotStreaming[module.id],
                                    isCopilotLoading = module.id in copilotLoadingIds,
                                    onLaunchOriginal = {
                                        viewModel.openAppInsideSpaceWeb(config, module.tabId)
                                    },
                                    onNotify = { msg ->
                                        scope.launch { snackbarHostState.showSnackbar(msg) }
                                    },
                                    onToggleVisibility = { viewModel.toggleModuleVisibility(config, module.id) },
                                    onMoveUp = { viewModel.moveModuleUp(config, module.id) },
                                    onRemove = { viewModel.removeModule(config, module.id) },
                                    onCounterDelta = { delta -> viewModel.updateCounter(config, module.id, delta) },
                                    onCounterReset = { viewModel.resetCounter(config, module.id) },
                                    onNoteChange = { txt -> viewModel.updateNote(config, module.id, txt) },
                                    onToggleChecklist = { itemId -> viewModel.toggleChecklistItem(config, module.id, itemId) },
                                    onAddChecklistItem = { txt -> viewModel.addChecklistItem(config, module.id, txt) },
                                    onRemoveChecklistItem = { itemId -> viewModel.removeChecklistItem(config, module.id, itemId) },
                                    onFlipToggle = { optId -> viewModel.flipToggleOption(config, module.id, optId) },
                                    onAddToggleOption = { lbl -> viewModel.addToggleOption(config, module.id, lbl) },
                                    onEvaluateCalc = { expr -> viewModel.evaluateCalculator(config, module.id, expr) },
                                    onAskCopilot = { prompt -> viewModel.askModuleCopilot(config, module.id, prompt) },
                                    onUpdateWebSettings = { url, css -> viewModel.updateWebModule(config, module.id, url, css) },
                                    onOpenInsideSpace = { viewModel.openAppInsideSpaceWeb(config, module.tabId) },
                                    onZapElement = { selector -> viewModel.zapElementInWebModule(config, module.id, selector) },
                                    onUndoZap = { viewModel.undoLastZapInWebModule(config, module.id) },
                                    onClearZaps = { viewModel.clearZapsInWebModule(config, module.id) },
                                    fullscreenWebToolsOverlay = { dismissOverlay ->
                                        val otherTools = config.modules.filter {
                                            it.type != ModuleType.WEB_FRAME && it.isVisible
                                        }
                                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                            Button(
                                                onClick = {
                                                    dismissOverlay()
                                                    studioMode = StudioMode.INSIDE
                                                    showAddModuleDialog = true
                                                },
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = accent,
                                                    contentColor = VoidBlack
                                                ),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Add Custom Feature to ${config.customName}")
                                            }
                                            otherTools.forEach { tool ->
                                                MimicModuleCard(
                                                    module = tool,
                                                    config = config,
                                                    accentColor = accent,
                                                    isEditMode = true,
                                                    copilotStreamingText = copilotStreaming[tool.id],
                                                    isCopilotLoading = tool.id in copilotLoadingIds,
                                                    onLaunchOriginal = {
                                                        viewModel.openAppInsideSpaceWeb(config, tool.tabId)
                                                    },
                                                    onNotify = { msg ->
                                                        scope.launch { snackbarHostState.showSnackbar(msg) }
                                                    },
                                                    onToggleVisibility = { viewModel.toggleModuleVisibility(config, tool.id) },
                                                    onMoveUp = { viewModel.moveModuleUp(config, tool.id) },
                                                    onRemove = { viewModel.removeModule(config, tool.id) },
                                                    onCounterDelta = { delta -> viewModel.updateCounter(config, tool.id, delta) },
                                                    onCounterReset = { viewModel.resetCounter(config, tool.id) },
                                                    onNoteChange = { txt -> viewModel.updateNote(config, tool.id, txt) },
                                                    onToggleChecklist = { itemId -> viewModel.toggleChecklistItem(config, tool.id, itemId) },
                                                    onAddChecklistItem = { txt -> viewModel.addChecklistItem(config, tool.id, txt) },
                                                    onRemoveChecklistItem = { itemId -> viewModel.removeChecklistItem(config, tool.id, itemId) },
                                                    onFlipToggle = { optId -> viewModel.flipToggleOption(config, tool.id, optId) },
                                                    onAddToggleOption = { lbl -> viewModel.addToggleOption(config, tool.id, lbl) },
                                                    onEvaluateCalc = { expr -> viewModel.evaluateCalculator(config, tool.id, expr) },
                                                    onAskCopilot = { prompt -> viewModel.askModuleCopilot(config, tool.id, prompt) },
                                                    onUpdateWebSettings = { u, c -> viewModel.updateWebModule(config, tool.id, u, c) },
                                                    onOpenInsideSpace = { viewModel.openAppInsideSpaceWeb(config, tool.tabId) }
                                                )
                                            }
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddModuleDialog) {
        AddModuleDialog(
            accentColor = accent,
            onDismiss = { showAddModuleDialog = false },
            onAdd = { type, title, subtitle, extraInput ->
                viewModel.addModule(config, selectedTabId, type, title, subtitle, extraInput)
                showAddModuleDialog = false
            }
        )
    }

    if (showAddChromeDialog) {
        AddChromeDialog(
            config = config,
            accentColor = accent,
            onDismiss = { showAddChromeDialog = false },
            onAddTab = { label, iconKey ->
                viewModel.addTab(config, label, iconKey)
                showAddChromeDialog = false
            },
            onAddTopIcon = { label, iconKey ->
                viewModel.addTopAction(config, label, iconKey)
                showAddChromeDialog = false
            },
            onRemoveTopIcon = { actionId ->
                viewModel.removeTopAction(config, actionId)
            }
        )
    }
}

@Composable
private fun InsideStudioToolbar(
    config: MimicAppConfig,
    selectedTabId: String,
    accentColor: Color,
    aiRemixInput: String,
    isAiLoading: Boolean,
    onAiInputChange: (String) -> Unit,
    onRunAiRemix: () -> Unit,
    onAddModuleClick: () -> Unit,
    onToggleTabVisibility: () -> Unit,
    onAddChromeClick: () -> Unit
) {
    val activeTab = config.tabs.firstOrNull { it.id == selectedTabId }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.50f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Inside Studio · ${activeTab?.label ?: "Tab"}",
                    style = MaterialTheme.typography.titleMedium,
                    color = accentColor
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = onToggleTabVisibility) {
                        Icon(
                            imageVector = if (activeTab?.isVisible == true) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                            contentDescription = "Toggle tab visibility",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (activeTab?.isVisible == true) "Hide Tab" else "Show Tab")
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onAddModuleClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accentColor,
                        contentColor = VoidBlack
                    ),
                    modifier = Modifier.weight(1f).testTag("add_feature_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add Feature", fontWeight = FontWeight.SemiBold)
                }
                OutlinedButton(
                    onClick = onAddChromeClick,
                    modifier = Modifier.weight(1f).testTag("manage_icons_tabs_button")
                ) {
                    Text("Icons & Tabs")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = aiRemixInput,
                    onValueChange = onAiInputChange,
                    placeholder = { Text("Ask AI: e.g. Add timer, remove alerts...") },
                    leadingIcon = {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = accentColor)
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).testTag("ai_remix_input")
                )
                IconButton(
                    onClick = onRunAiRemix,
                    enabled = aiRemixInput.isNotBlank() && !isAiLoading,
                    modifier = Modifier.testTag("ai_remix_send")
                ) {
                    if (isAiLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = accentColor
                        )
                    } else {
                        Icon(Icons.Rounded.Send, contentDescription = "Apply AI modification", tint = accentColor)
                    }
                }
            }

            Text(
                text = "Tap any top-bar icon above to hide it, or use trash/eye icons on cards below.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun AddModuleDialog(
    accentColor: Color,
    onDismiss: () -> Unit,
    onAdd: (ModuleType, String, String, String) -> Unit
) {
    var selectedType by remember { mutableStateOf(ModuleType.COUNTER) }
    var title by remember { mutableStateOf("") }
    var subtitle by remember { mutableStateOf("") }
    var extraInput by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Custom Feature") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Choose capability type:",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ModuleType.entries.forEach { type ->
                        FilterChip(
                            selected = selectedType == type,
                            onClick = { selectedType = type },
                            label = { Text(type.displayName) }
                        )
                    }
                }
                Text(
                    text = selectedType.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = accentColor
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Feature Title") },
                    placeholder = { Text(selectedType.displayName) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("new_module_title_input")
                )
                OutlinedTextField(
                    value = subtitle,
                    onValueChange = { subtitle = it },
                    label = { Text("Subtitle (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (selectedType == ModuleType.WEB_FRAME) {
                    OutlinedTextField(
                        value = extraInput,
                        onValueChange = { extraInput = it },
                        label = { Text("Web App URL (runs inside Space)") },
                        placeholder = { Text("https://...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onAdd(selectedType, title, subtitle, extraInput) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = accentColor,
                    contentColor = VoidBlack
                ),
                modifier = Modifier.testTag("confirm_add_module")
            ) {
                Text("Add to Space")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun AddChromeDialog(
    config: MimicAppConfig,
    accentColor: Color,
    onDismiss: () -> Unit,
    onAddTab: (String, String) -> Unit,
    onAddTopIcon: (String, String) -> Unit,
    onRemoveTopIcon: (String) -> Unit
) {
    var modeTab by remember { mutableStateOf(true) }
    var label by remember { mutableStateOf("") }
    var iconKey by remember { mutableStateOf("star") }
    val iconChoices = listOf("home", "explore", "bolt", "star", "search", "tune", "notifications", "share", "chat")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Manage Icons & Tabs") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = modeTab,
                        onClick = { modeTab = true },
                        label = { Text("Add Tab") }
                    )
                    FilterChip(
                        selected = !modeTab,
                        onClick = { modeTab = false },
                        label = { Text("Top Icons") }
                    )
                }
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text(if (modeTab) "Tab Name" else "Top Icon Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    iconChoices.forEach { key ->
                        FilterChip(
                            selected = iconKey == key,
                            onClick = { iconKey = key },
                            leadingIcon = {
                                Icon(
                                    imageVector = resolveIconVector(key),
                                    contentDescription = key,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text(key) }
                        )
                    }
                }
                AnimatedVisibility(visible = !modeTab && config.topBarActions.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Existing Top Icons (tap X to delete):",
                            style = MaterialTheme.typography.labelLarge
                        )
                        config.topBarActions.forEach { act ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(act.label, style = MaterialTheme.typography.bodyMedium)
                                IconButton(onClick = { onRemoveTopIcon(act.id) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Delete ${act.label}",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (modeTab) onAddTab(label, iconKey)
                    else onAddTopIcon(label, iconKey)
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = accentColor,
                    contentColor = VoidBlack
                )
            ) {
                Text(if (modeTab) "Add Tab" else "Add Icon")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Done")
            }
        }
    )
}
