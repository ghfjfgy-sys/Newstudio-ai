package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.model.MimicAppConfig
import com.example.model.MimicModule
import com.example.model.ModuleType
import kotlinx.coroutines.delay

@Composable
fun MimicModuleCard(
    module: MimicModule,
    config: MimicAppConfig,
    accentColor: Color,
    isEditMode: Boolean,
    copilotStreamingText: String?,
    isCopilotLoading: Boolean,
    onLaunchOriginal: () -> Unit,
    onNotify: (String) -> Unit,
    onToggleVisibility: () -> Unit,
    onMoveUp: () -> Unit,
    onRemove: () -> Unit,
    onCounterDelta: (Int) -> Unit,
    onCounterReset: () -> Unit,
    onNoteChange: (String) -> Unit,
    onToggleChecklist: (String) -> Unit,
    onAddChecklistItem: (String) -> Unit,
    onRemoveChecklistItem: (String) -> Unit,
    onFlipToggle: (String) -> Unit,
    onAddToggleOption: (String) -> Unit,
    onEvaluateCalc: (String) -> Unit,
    onAskCopilot: (String) -> Unit,
    onUpdateWebSettings: (String, String) -> Unit,
    onOpenInsideSpace: () -> Unit = {},
    onZapElement: (String) -> Unit = {},
    onUndoZap: () -> Unit = {},
    onClearZaps: () -> Unit = {},
    fullscreenWebToolsOverlay: @Composable (onDismiss: () -> Unit) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val cardAlpha = if (module.isVisible) 1f else 0.48f

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("module_card_${module.id}"),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.78f * cardAlpha),
        border = BorderStroke(
            width = 1.dp,
            color = if (isEditMode) accentColor.copy(alpha = 0.55f)
            else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = accentColor.copy(alpha = 0.16f)
                ) {
                    Icon(
                        imageVector = resolveIconVector(module.iconKey),
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.padding(8.dp).size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = module.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (module.subtitle.isNotBlank()) {
                        Text(
                            text = module.subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (isEditMode) {
                    IconButton(
                        onClick = onMoveUp,
                        modifier = Modifier.testTag("move_up_${module.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ArrowUpward,
                            contentDescription = "Move module up",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = onToggleVisibility,
                        modifier = Modifier.testTag("toggle_vis_${module.id}")
                    ) {
                        Icon(
                            imageVector = if (module.isVisible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                            contentDescription = if (module.isVisible) "Hide module" else "Show module",
                            tint = if (module.isVisible) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = onRemove,
                        modifier = Modifier.testTag("remove_mod_${module.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete module",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            if (!module.isVisible && isEditMode) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Hidden in Mimic Mode (tap eye icon to restore)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.tertiary
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            when (module.type) {
                ModuleType.ACTION_BUTTON -> {
                    val isLegacyLaunch = module.actionKind == "LAUNCH_ORIGINAL"
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                if (isLegacyLaunch) {
                                    onOpenInsideSpace()
                                } else {
                                    onNotify(
                                        module.actionData.ifBlank {
                                            "${module.title} ran inside ${config.customName}"
                                        }
                                    )
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accentColor,
                                contentColor = Color(0xFF070913)
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = resolveIconVector(module.iconKey),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isLegacyLaunch) {
                                    "Open ${config.originalAppName} Inside Space"
                                } else {
                                    "Run ${module.title}"
                                }
                            )
                        }
                    }
                }

                ModuleType.WEB_FRAME -> {
                    InSpaceWebContainer(
                        appDisplayName = config.customName,
                        initialUrl = module.webUrl,
                        hideCssSelectors = module.hideCssSelectors,
                        accentColor = accentColor,
                        isEditMode = isEditMode,
                        onUpdateWebSettings = onUpdateWebSettings,
                        onZapElement = onZapElement,
                        onUndoZap = onUndoZap,
                        onClearZaps = onClearZaps,
                        fullscreenFeaturesOverlay = fullscreenWebToolsOverlay
                    )
                }

                ModuleType.COUNTER -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            FilledTonalButton(
                                onClick = { onCounterDelta(-module.counterStep) },
                                modifier = Modifier.testTag("counter_dec_${module.id}")
                            ) {
                                Icon(Icons.Rounded.Remove, contentDescription = "Decrease", modifier = Modifier.size(18.dp))
                            }
                            Text(
                                text = "${module.counterValue}${if (module.counterUnit.isNotBlank()) " ${module.counterUnit}" else ""}",
                                style = MaterialTheme.typography.headlineMedium,
                                color = accentColor,
                                modifier = Modifier.padding(horizontal = 18.dp)
                            )
                            FilledTonalButton(
                                onClick = { onCounterDelta(module.counterStep) },
                                modifier = Modifier.testTag("counter_inc_${module.id}")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "Increase", modifier = Modifier.size(18.dp))
                            }
                        }
                        IconButton(onClick = onCounterReset) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Reset counter",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                ModuleType.TIMER -> {
                    var remaining by remember(module.id, module.timerTotalSeconds) {
                        mutableIntStateOf(module.timerRemainingSeconds)
                    }
                    var running by remember(module.id) { mutableStateOf(false) }

                    LaunchedEffect(running, remaining) {
                        if (running && remaining > 0) {
                            delay(1000L)
                            remaining -= 1
                            if (remaining == 0) {
                                running = false
                                onNotify("${module.title} finished!")
                            }
                        }
                    }

                    val mins = remaining / 60
                    val secs = remaining % 60
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "%02d:%02d".format(mins, secs),
                            style = MaterialTheme.typography.displaySmall,
                            color = accentColor
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilledTonalButton(
                                onClick = { running = !running },
                                modifier = Modifier.testTag("timer_toggle_${module.id}")
                            ) {
                                Icon(
                                    imageVector = if (running) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (running) "Pause timer" else "Start timer",
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (running) "Pause" else "Start")
                            }
                            OutlinedButton(
                                onClick = {
                                    running = false
                                    remaining = module.timerTotalSeconds
                                }
                            ) {
                                Text("Reset")
                            }
                        }
                    }
                }

                ModuleType.NOTE -> {
                    var draft by remember(module.id) {
                        mutableStateOf(module.noteContent)
                    }
                    OutlinedTextField(
                        value = draft,
                        onValueChange = {
                            draft = it
                            onNoteChange(it)
                        },
                        placeholder = { Text("Write anything in your ${config.customName} pad...") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("note_input_${module.id}"),
                        minLines = 2,
                        maxLines = 5,
                        shape = RoundedCornerShape(14.dp)
                    )
                }

                ModuleType.CHECKLIST -> {
                    var newItemText by remember(module.id) { mutableStateOf("") }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        module.checklistItems.forEach { item ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = item.isChecked,
                                    onCheckedChange = { onToggleChecklist(item.id) },
                                    colors = CheckboxDefaults.colors(checkedColor = accentColor)
                                )
                                Text(
                                    text = item.text,
                                    style = MaterialTheme.typography.bodyLarge,
                                    textDecoration = if (item.isChecked) TextDecoration.LineThrough else TextDecoration.None,
                                    color = if (item.isChecked) MaterialTheme.colorScheme.onSurfaceVariant
                                    else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                if (isEditMode) {
                                    IconButton(onClick = { onRemoveChecklistItem(item.id) }) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Remove checklist item",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = newItemText,
                                onValueChange = { newItemText = it },
                                placeholder = { Text("Add item...") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            )
                            FilledTonalButton(
                                onClick = {
                                    if (newItemText.isNotBlank()) {
                                        onAddChecklistItem(newItemText)
                                        newItemText = ""
                                    }
                                }
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "Add checklist item", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }

                ModuleType.TOGGLE_GROUP -> {
                    var newToggleLabel by remember(module.id) { mutableStateOf("") }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        module.toggleOptions.forEach { opt ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = opt.label,
                                    style = MaterialTheme.typography.bodyLarge,
                                    modifier = Modifier.weight(1f)
                                )
                                Switch(
                                    checked = opt.isEnabled,
                                    onCheckedChange = { onFlipToggle(opt.id) },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color(0xFF070913),
                                        checkedTrackColor = accentColor
                                    )
                                )
                            }
                        }
                        AnimatedVisibility(visible = isEditMode) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = newToggleLabel,
                                    onValueChange = { newToggleLabel = it },
                                    placeholder = { Text("New toggle label...") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                FilledTonalButton(
                                    onClick = {
                                        if (newToggleLabel.isNotBlank()) {
                                            onAddToggleOption(newToggleLabel)
                                            newToggleLabel = ""
                                        }
                                    }
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = "Add toggle", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }

                ModuleType.CALCULATOR -> {
                    var expr by remember(module.id) {
                        mutableStateOf(module.calcExpression)
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = expr,
                                onValueChange = { expr = it },
                                placeholder = { Text("e.g. (24 * 7) + 12") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            )
                            Button(
                                onClick = { onEvaluateCalc(expr) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = accentColor,
                                    contentColor = Color(0xFF070913)
                                )
                            ) {
                                Text("=", fontWeight = FontWeight.Bold)
                            }
                        }
                        Text(
                            text = "Result: ${module.calcResult}",
                            style = MaterialTheme.typography.titleLarge,
                            color = accentColor
                        )
                    }
                }

                ModuleType.AI_HELPER -> {
                    var promptText by remember(module.id) { mutableStateOf("") }
                    val displayedReply = when {
                        isCopilotLoading && !copilotStreamingText.isNullOrEmpty() -> copilotStreamingText
                        !copilotStreamingText.isNullOrEmpty() -> copilotStreamingText
                        else -> module.aiLastReply
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = promptText,
                                onValueChange = { promptText = it },
                                placeholder = { Text("Ask AI inside ${config.customName}...") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            )
                            IconButton(
                                onClick = {
                                    if (promptText.isNotBlank() && !isCopilotLoading) {
                                        onAskCopilot(promptText)
                                        promptText = ""
                                    }
                                }
                            ) {
                                if (isCopilotLoading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp,
                                        color = accentColor
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Send,
                                        contentDescription = "Ask AI",
                                        tint = accentColor,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }
                        if (displayedReply.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = accentColor,
                                        modifier = Modifier.size(16.dp).padding(top = 2.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = displayedReply,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }

                ModuleType.INFO_CARD -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = accentColor.copy(alpha = 0.10f)
                    ) {
                        Text(
                            text = module.noteContent.ifBlank {
                                "Custom feature active inside ${config.customName} (${config.originalAppName} Space)."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.fillMaxWidth().padding(12.dp)
                        )
                    }
                }
            }
        }
    }
}
