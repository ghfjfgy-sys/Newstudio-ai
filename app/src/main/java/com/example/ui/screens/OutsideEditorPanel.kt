package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.AccentPalette
import com.example.model.MimicAppConfig
import com.example.model.OuterIconStyle
import com.example.model.SpaceAtmosphere
import com.example.ui.components.MimicAppAvatar

@Composable
fun OutsideEditorPanel(
    config: MimicAppConfig,
    originalIcon: ImageBitmap?,
    onMutateShell: ((MimicAppConfig) -> MimicAppConfig) -> Unit,
    onLaunchOriginal: () -> Unit,
    onDeleteClone: () -> Unit,
    modifier: Modifier = Modifier
) {
    var nameDraft by remember(config.id) { mutableStateOf(config.customName) }
    var taglineDraft by remember(config.id) { mutableStateOf(config.tagline) }
    var badgeDraft by remember(config.id) { mutableStateOf(config.outerBadgeText) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) {
                onMutateShell { latest ->
                    latest.copy(
                        outerIconStyle = OuterIconStyle.CUSTOM_PHOTO,
                        customIconUri = uri.toString()
                    )
                }
            }
        }
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Preview Header
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.78f),
            border = BorderStroke(1.dp, config.accentPalette.color.copy(alpha = 0.45f))
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MimicAppAvatar(
                    config = config,
                    originalIcon = originalIcon,
                    size = 64.dp
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = config.customName,
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "Mimicking ${config.originalAppName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = config.accentPalette.color
                    )
                    Text(
                        text = config.targetPackageName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Outer Identity Fields
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Outer Shell & Identity", style = MaterialTheme.typography.titleMedium)

                OutlinedTextField(
                    value = nameDraft,
                    onValueChange = {
                        nameDraft = it
                        onMutateShell { latest ->
                            latest.copy(customName = it.ifBlank { latest.originalAppName })
                        }
                    },
                    label = { Text("Custom App Name") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("outside_name_input")
                )

                OutlinedTextField(
                    value = taglineDraft,
                    onValueChange = {
                        taglineDraft = it
                        onMutateShell { latest -> latest.copy(tagline = it) }
                    },
                    label = { Text("Tagline / Subtitle") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("outside_tagline_input")
                )

                OutlinedTextField(
                    value = badgeDraft,
                    onValueChange = {
                        badgeDraft = it
                        onMutateShell { latest -> latest.copy(outerBadgeText = it) }
                    },
                    label = { Text("Outer Badge Label (clear to remove)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("outside_badge_input")
                )
            }
        }

        // Outer Icon Style & Photo Picker
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Outer Icon", style = MaterialTheme.typography.titleMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OuterIconStyle.entries.filter { it != OuterIconStyle.CUSTOM_PHOTO }.forEach { style ->
                        FilterChip(
                            selected = config.outerIconStyle == style,
                            onClick = { onMutateShell { latest -> latest.copy(outerIconStyle = style) } },
                            label = { Text(style.displayName) }
                        )
                    }
                }
                OutlinedButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.fillMaxWidth().testTag("pick_custom_icon_photo")
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Pick Custom Icon Image from Phone")
                }
            }
        }

        // Accent & Space Atmosphere
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Space Atmosphere & Color", style = MaterialTheme.typography.titleMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AccentPalette.entries.forEach { palette ->
                        FilterChip(
                            selected = config.accentColorKey.equals(palette.key, ignoreCase = true),
                            onClick = { onMutateShell { latest -> latest.copy(accentColorKey = palette.key) } },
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
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SpaceAtmosphere.entries.forEach { atmo ->
                        FilterChip(
                            selected = config.spaceAtmosphere == atmo,
                            onClick = { onMutateShell { latest -> latest.copy(spaceAtmosphere = atmo) } },
                            label = { Text(atmo.displayName) }
                        )
                    }
                }
            }
        }

        // Remove Unwanted Chrome & Outer Elements
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Show / Hide Elements", style = MaterialTheme.typography.titleMedium)
                VisibilityToggleRow(
                    label = "Show Outer Badge",
                    checked = config.showOuterBadge,
                    onToggle = { onMutateShell { latest -> latest.copy(showOuterBadge = it) } }
                )
                VisibilityToggleRow(
                    label = "Show Aim Package Subtitle",
                    checked = config.showPackageSubtitle,
                    onToggle = { onMutateShell { latest -> latest.copy(showPackageSubtitle = it) } }
                )
                VisibilityToggleRow(
                    label = "Show App Top Bar Inside",
                    checked = config.showTopBar,
                    onToggle = { onMutateShell { latest -> latest.copy(showTopBar = it) } }
                )
                VisibilityToggleRow(
                    label = "Show Bottom Tab Bar Inside",
                    checked = config.showBottomNav,
                    onToggle = { onMutateShell { latest -> latest.copy(showBottomNav = it) } }
                )
            }
        }

        Button(
            onClick = { showDeleteConfirm = true },
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.error.copy(alpha = 0.20f),
                contentColor = MaterialTheme.colorScheme.error
            ),
            modifier = Modifier.fillMaxWidth().testTag("delete_clone_button")
        ) {
            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Delete Space")
        }

        Spacer(modifier = Modifier.height(24.dp))
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete ${config.customName}?") },
            text = { Text("This removes your custom MimicSpace replica. The original app on your phone stays untouched.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteClone()
                    }
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun VisibilityToggleRow(
    label: String,
    checked: Boolean,
    onToggle: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onToggle
        )
    }
}
