package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LibraryAdd
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.example.model.AccentPalette
import com.example.model.InstalledAppInfo
import com.example.model.SpaceAtmosphere
import com.example.ui.AiOperationState
import com.example.ui.components.InstalledAppIconBadge
import com.example.ui.components.SpaceBackdrop
import com.example.ui.theme.PlasmaCyan
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.VoidBlack

private enum class AppFilter(val label: String) {
    ALL("All"),
    APPS("Apps"),
    GAMES("Games"),
    SYSTEM("System")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppPickerScreen(
    installedApps: List<InstalledAppInfo>,
    clonedPackages: Set<String>,
    isScanning: Boolean,
    appIcons: Map<String, ImageBitmap>,
    aiState: AiOperationState,
    onRefresh: () -> Unit,
    onBack: () -> Unit,
    onClearAiState: () -> Unit,
    onCreateSmartMimic: (app: InstalledAppInfo, customName: String) -> Unit,
    onCreateBlankMimic: (app: InstalledAppInfo, customName: String, accentKey: String) -> Unit,
    onBatchClone: (apps: List<InstalledAppInfo>) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(AppFilter.ALL) }
    var selectedAimApp by remember { mutableStateOf<InstalledAppInfo?>(null) }
    var showBatchConfirm by remember { mutableStateOf(false) }

    val gamesCount = remember(installedApps) { installedApps.count { it.isGame } }
    val userAppsCount = remember(installedApps) { installedApps.count { !it.isSystemApp && !it.isGame } }
    val systemCount = remember(installedApps) { installedApps.count { it.isSystemApp && !it.isGame } }

    val filtered = remember(installedApps, query, filter) {
        installedApps.filter { app ->
            val matchesFilter = when (filter) {
                AppFilter.ALL -> true
                AppFilter.APPS -> !app.isSystemApp && !app.isGame
                AppFilter.GAMES -> app.isGame
                AppFilter.SYSTEM -> app.isSystemApp && !app.isGame
            }
            val matchesQuery = query.isBlank() ||
                app.label.contains(query, ignoreCase = true) ||
                app.packageName.contains(query, ignoreCase = true) ||
                app.categoryLabel.contains(query, ignoreCase = true)
            matchesFilter && matchesQuery
        }
    }

    val remainingToClone = remember(filtered, clonedPackages) {
        filtered.filterNot { it.packageName in clonedPackages }
    }

    SpaceBackdrop(
        atmosphere = SpaceAtmosphere.NEBULA,
        accentColor = PlasmaCyan
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text("Select Aim App or Game", style = MaterialTheme.typography.titleLarge)
                            Text(
                                text = "${installedApps.size} detected · $gamesCount games",
                                style = MaterialTheme.typography.labelSmall,
                                color = PlasmaCyan
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("picker_back_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = onRefresh,
                            modifier = Modifier.testTag("picker_refresh_button")
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Rescan phone apps and games")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent
                    )
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 760.dp)
                        .padding(horizontal = 16.dp)
                ) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text("Search apps, games, or package ID...") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            if (query.isNotEmpty()) {
                                IconButton(onClick = { query = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("aim_app_search")
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AppFilter.entries.forEach { item ->
                            val count = when (item) {
                                AppFilter.ALL -> installedApps.size
                                AppFilter.APPS -> userAppsCount
                                AppFilter.GAMES -> gamesCount
                                AppFilter.SYSTEM -> systemCount
                            }
                            FilterChip(
                                selected = filter == item,
                                onClick = { filter = item },
                                leadingIcon = if (item == AppFilter.GAMES) {
                                    {
                                        Icon(
                                            imageVector = Icons.Rounded.SportsEsports,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                } else null,
                                label = { Text("${item.label} ($count)") },
                                modifier = Modifier.testTag("filter_${item.name.lowercase()}")
                            )
                        }
                    }

                    if (remainingToClone.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        FilledTonalButton(
                            onClick = {
                                if (remainingToClone.size > 5) {
                                    showBatchConfirm = true
                                } else {
                                    onBatchClone(remainingToClone)
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("batch_clone_button")
                        ) {
                            Icon(Icons.Rounded.LibraryAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            val targetWord = when (filter) {
                                AppFilter.GAMES -> "Games"
                                AppFilter.APPS -> "Apps"
                                AppFilter.SYSTEM -> "System Apps"
                                AppFilter.ALL -> "Apps & Games"
                            }
                            Text("Clone All ${remainingToClone.size} Remaining $targetWord")
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    if (isScanning && installedApps.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator(color = PlasmaCyan)
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "Scanning all apps and games on your phone...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else if (filtered.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = if (filter == AppFilter.GAMES) Icons.Rounded.SportsEsports else Icons.Rounded.Search,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(36.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = if (filter == AppFilter.GAMES && gamesCount == 0) {
                                        "No games detected on this device yet."
                                    } else {
                                        "No apps or games matched your filter."
                                    },
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = 32.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(filtered, key = { it.packageName }) { app ->
                                InstalledAppRow(
                                    app = app,
                                    isCloned = app.packageName in clonedPackages,
                                    iconBitmap = appIcons[app.packageName],
                                    onSelect = {
                                        onClearAiState()
                                        selectedAimApp = app
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showBatchConfirm) {
        AlertDialog(
            onDismissRequest = { showBatchConfirm = false },
            title = { Text("Clone ${remainingToClone.size} items into Space?") },
            text = {
                Text("This will create customizable Space wrappers for all ${remainingToClone.size} items in this view so you can edit or launch any of them immediately.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showBatchConfirm = false
                        onBatchClone(remainingToClone)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PlasmaCyan,
                        contentColor = VoidBlack
                    )
                ) {
                    Text("Clone All")
                }
            },
            dismissButton = {
                TextButton(onClick = { showBatchConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    val target = selectedAimApp
    if (target != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var customName by remember(target.packageName) { mutableStateOf(target.label) }
        var selectedAccent by remember(target.packageName) {
            mutableStateOf(if (target.isGame) AccentPalette.AMBER else AccentPalette.CYAN)
        }

        ModalBottomSheet(
            onDismissRequest = {
                if (aiState !is AiOperationState.Loading) {
                    selectedAimApp = null
                }
            },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    InstalledAppIconBadge(
                        label = target.label,
                        bitmap = appIcons[target.packageName],
                        size = 52.dp
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Aim: ${target.label}",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "${target.categoryLabel} · ${target.packageName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = customName,
                    onValueChange = { customName = it },
                    label = { Text("Outer Name in Space") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("clone_custom_name_input")
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Space Accent",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AccentPalette.entries.forEach { palette ->
                        val isChosen = selectedAccent == palette
                        FilterChip(
                            selected = isChosen,
                            onClick = { selectedAccent = palette },
                            leadingIcon = {
                                Surface(
                                    modifier = Modifier.size(12.dp),
                                    shape = CircleShape,
                                    color = palette.color
                                ) {}
                            },
                            label = { Text(palette.displayName) }
                        )
                    }
                }

                if (aiState is AiOperationState.Error) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = aiState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.fillMaxWidth().padding(12.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Button(
                    onClick = {
                        onCreateSmartMimic(target, customName.ifBlank { target.label })
                    },
                    enabled = aiState !is AiOperationState.Loading,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = selectedAccent.color,
                        contentColor = VoidBlack
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("smart_ai_mimic_button")
                ) {
                    if (aiState is AiOperationState.Loading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = VoidBlack
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(aiState.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    } else {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Smart AI Mimic", fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedButton(
                    onClick = {
                        onCreateBlankMimic(
                            target,
                            customName.ifBlank { target.label },
                            selectedAccent.key
                        )
                        selectedAimApp = null
                    },
                    enabled = aiState !is AiOperationState.Loading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("blank_space_mimic_button")
                ) {
                    Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Start Blank Custom Space")
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun InstalledAppRow(
    app: InstalledAppInfo,
    isCloned: Boolean,
    iconBitmap: ImageBitmap?,
    onSelect: () -> Unit
) {
    val badgeColor = if (app.isGame) SolarAmber else PlasmaCyan
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onSelect)
            .testTag("installed_app_${app.packageName}"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
        border = BorderStroke(
            width = 1.dp,
            color = if (app.isGame) SolarAmber.copy(alpha = 0.45f)
            else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
        )
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            InstalledAppIconBadge(
                label = app.label,
                bitmap = iconBitmap,
                size = 46.dp,
                accent = badgeColor
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = app.label,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (app.isGame) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = SolarAmber.copy(alpha = 0.18f)
                        ) {
                            Text(
                                text = "GAME",
                                style = MaterialTheme.typography.labelSmall,
                                color = SolarAmber,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text(
                    text = "${app.categoryLabel} · ${app.packageName}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                shape = RoundedCornerShape(50),
                color = if (isCloned) MaterialTheme.colorScheme.secondary.copy(alpha = 0.18f)
                else badgeColor.copy(alpha = 0.14f)
            ) {
                Text(
                    text = if (isCloned) "In Space" else "Aim",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isCloned) MaterialTheme.colorScheme.secondary else badgeColor,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
    }
}
