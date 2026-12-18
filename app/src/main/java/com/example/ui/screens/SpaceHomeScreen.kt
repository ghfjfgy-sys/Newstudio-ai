package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.MimicAppConfig
import com.example.model.SpaceAtmosphere
import com.example.ui.components.MimicAppAvatar
import com.example.ui.components.SpaceBackdrop
import com.example.ui.theme.PlasmaCyan
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.FilterChip
import com.example.ui.theme.VoidBlack

private enum class SpaceFilter(val label: String) {
    ALL("All"),
    APPS("Apps"),
    GAMES("Games")
}

@Composable
fun SpaceHomeScreen(
    mimicApps: List<MimicAppConfig>,
    installedAppCount: Int,
    appIcons: Map<String, ImageBitmap>,
    onEnsureIconLoaded: (String) -> Unit,
    onPickAimApp: () -> Unit,
    onOpenWorkspace: (cloneId: String, startInEditMode: Boolean) -> Unit,
    onLaunchOriginalApp: (packageName: String) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var spaceFilter by remember { mutableStateOf(SpaceFilter.ALL) }

    val filteredApps = remember(mimicApps, searchQuery, spaceFilter) {
        mimicApps.filter { app ->
            val matchesFilter = when (spaceFilter) {
                SpaceFilter.ALL -> true
                SpaceFilter.APPS -> !app.isGame
                SpaceFilter.GAMES -> app.isGame
            }
            val matchesQuery = searchQuery.isBlank() ||
                app.customName.contains(searchQuery, ignoreCase = true) ||
                app.originalAppName.contains(searchQuery, ignoreCase = true) ||
                app.targetPackageName.contains(searchQuery, ignoreCase = true)
            matchesFilter && matchesQuery
        }
    }

    SpaceBackdrop(
        atmosphere = SpaceAtmosphere.NEBULA,
        accentColor = PlasmaCyan
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            floatingActionButton = {
                ExtendedFloatingActionButton(
                    onClick = onPickAimApp,
                    icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                    text = { Text("Select Aim App") },
                    containerColor = PlasmaCyan,
                    contentColor = VoidBlack,
                    modifier = Modifier
                        .navigationBarsPadding()
                        .testTag("pick_aim_app_fab")
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.TopCenter
            ) {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 164.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 840.dp),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 12.dp,
                        bottom = 96.dp
                    ),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        CosmicHeroHeader(
                            mimicCount = mimicApps.size,
                            installedCount = installedAppCount,
                            onPickAimApp = onPickAimApp
                        )
                    }

                    if (mimicApps.isNotEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    placeholder = { Text("Search your cloned space apps & games...") },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.Search, contentDescription = null)
                                    },
                                    trailingIcon = {
                                        if (searchQuery.isNotEmpty()) {
                                            IconButton(onClick = { searchQuery = "" }) {
                                                Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                                            }
                                        }
                                    },
                                    singleLine = true,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("space_search_input")
                                )

                                val gamesTotal = mimicApps.count { it.isGame }
                                val appsTotal = mimicApps.size - gamesTotal
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    SpaceFilter.entries.forEach { item ->
                                        val count = when (item) {
                                            SpaceFilter.ALL -> mimicApps.size
                                            SpaceFilter.APPS -> appsTotal
                                            SpaceFilter.GAMES -> gamesTotal
                                        }
                                        FilterChip(
                                            selected = spaceFilter == item,
                                            onClick = { spaceFilter = item },
                                            leadingIcon = if (item == SpaceFilter.GAMES) {
                                                {
                                                    Icon(
                                                        imageVector = Icons.Rounded.SportsEsports,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            } else null,
                                            label = { Text("${item.label} ($count)") }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (filteredApps.isEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            EmptySpaceCard(
                                isSearching = searchQuery.isNotBlank(),
                                onPickAimApp = onPickAimApp
                            )
                        }
                    } else {
                        items(filteredApps, key = { it.id }) { app ->
                            LaunchedEffect(app.targetPackageName) {
                                onEnsureIconLoaded(app.targetPackageName)
                            }
                            MimicSpaceAppCard(
                                config = app,
                                originalIcon = appIcons[app.targetPackageName],
                                onOpen = { onOpenWorkspace(app.id, false) },
                                onModify = { onOpenWorkspace(app.id, true) },
                                onLaunchOriginal = { onLaunchOriginalApp(app.targetPackageName) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CosmicHeroHeader(
    mimicCount: Int,
    installedCount: Int,
    onPickAimApp: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding(),
        shape = RoundedCornerShape(26.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(id = R.drawable.img_space_nebula_banner_1797548514261),
                contentDescription = "MimicSpace cosmic banner",
                modifier = Modifier
                    .matchParentSize()
                    .clip(RoundedCornerShape(26.dp)),
                contentScale = ContentScale.Crop,
                alpha = 0.38f
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0xCC070913),
                                Color(0xE60D1124)
                            )
                        )
                    )
            )
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = PlasmaCyan.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, PlasmaCyan.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = PlasmaCyan,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "$mimicCount Cloned · $installedCount Phone Apps",
                                style = MaterialTheme.typography.labelSmall,
                                color = PlasmaCyan
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "MimicSpace",
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Pick any app on your phone as the aim, imitate it inside your own space, and freely add or remove features & icons inside and out.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = onPickAimApp,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PlasmaCyan,
                        contentColor = VoidBlack
                    ),
                    modifier = Modifier.testTag("pick_aim_app_button")
                ) {
                    Icon(Icons.Rounded.Apps, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Choose Phone App to Imitate", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun MimicSpaceAppCard(
    config: MimicAppConfig,
    originalIcon: ImageBitmap?,
    onOpen: () -> Unit,
    onModify: () -> Unit,
    onLaunchOriginal: () -> Unit
) {
    val accent = config.accentPalette.color
    val visibleModulesCount = config.modules.count { it.isVisible }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onOpen)
            .testTag("mimic_card_${config.id}"),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.80f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.38f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                MimicAppAvatar(
                    config = config,
                    originalIcon = originalIcon,
                    size = 54.dp
                )
                if (config.showOuterBadge && config.outerBadgeText.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = accent.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = config.outerBadgeText,
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = config.customName,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            if (config.showPackageSubtitle) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Aim: ${config.originalAppName}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "$visibleModulesCount active features",
                style = MaterialTheme.typography.bodyMedium,
                color = accent.copy(alpha = 0.9f),
                maxLines = 1
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onModify,
                    modifier = Modifier.testTag("modify_card_${config.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Modify ${config.customName}",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }

                if (config.showLaunchOriginalButton) {
                    IconButton(
                        onClick = onLaunchOriginal,
                        modifier = Modifier.testTag("launch_real_${config.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.OpenInNew,
                            contentDescription = "Launch real ${config.originalAppName}",
                            tint = accent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptySpaceCard(
    isSearching: Boolean,
    onPickAimApp: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier.padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Rounded.RocketLaunch,
                contentDescription = null,
                tint = PlasmaCyan,
                modifier = Modifier.size(44.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = if (isSearching) "No matching space apps" else "Your Cosmic Space is Ready",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (isSearching) {
                    "Try a different search or clone a new app from your phone."
                } else {
                    "Select any app installed on your phone to imitate its layout, strip out clutter, and add custom features."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (!isSearching) {
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = onPickAimApp,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PlasmaCyan,
                        contentColor = VoidBlack
                    )
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Pick Your First Aim App")
                }
            }
        }
    }
}
