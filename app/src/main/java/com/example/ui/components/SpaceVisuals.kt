package com.example.ui.components

import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.model.MimicAppConfig
import com.example.model.OuterIconStyle
import com.example.model.SpaceAtmosphere
import com.example.ui.theme.DeepOrbit
import com.example.ui.theme.VoidBlack

fun resolveIconVector(key: String): ImageVector = when (key.lowercase()) {
    "search" -> Icons.Rounded.Search
    "notifications" -> Icons.Rounded.NotificationsNone
    "share" -> Icons.Rounded.Share
    "tune" -> Icons.Rounded.Tune
    "star" -> Icons.Rounded.StarOutline
    "bolt" -> Icons.Rounded.Bolt
    "person" -> Icons.Rounded.PersonOutline
    "home" -> Icons.Rounded.Home
    "explore" -> Icons.Rounded.Explore
    "library" -> Icons.Rounded.VideoLibrary
    "chat" -> Icons.Rounded.ChatBubbleOutline
    "timer" -> Icons.Rounded.Timer
    "note" -> Icons.Rounded.EditNote
    "check" -> Icons.Rounded.CheckCircleOutline
    "calc" -> Icons.Rounded.Calculate
    "ai" -> Icons.Rounded.AutoAwesome
    "rocket" -> Icons.Rounded.RocketLaunch
    "shield" -> Icons.Rounded.Shield
    "terminal" -> Icons.Rounded.Terminal
    else -> Icons.Rounded.AutoAwesome
}

@Composable
fun SpaceBackdrop(
    atmosphere: SpaceAtmosphere,
    accentColor: Color,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val baseTop = when (atmosphere) {
        SpaceAtmosphere.NEBULA -> Color(0xFF0E1028)
        SpaceAtmosphere.VOID -> VoidBlack
        SpaceAtmosphere.AURORA -> Color(0xFF071A24)
        SpaceAtmosphere.SOLAR -> Color(0xFF1D1018)
        SpaceAtmosphere.GLASS -> Color(0xFF121829)
    }
    val glowSecondary = when (atmosphere) {
        SpaceAtmosphere.NEBULA -> Color(0xFF6D28D9).copy(alpha = 0.24f)
        SpaceAtmosphere.VOID -> accentColor.copy(alpha = 0.10f)
        SpaceAtmosphere.AURORA -> Color(0xFF06B6D4).copy(alpha = 0.22f)
        SpaceAtmosphere.SOLAR -> Color(0xFFF59E0B).copy(alpha = 0.20f)
        SpaceAtmosphere.GLASS -> Color(0xFF38BDF8).copy(alpha = 0.16f)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(baseTop, DeepOrbit, VoidBlack)
                )
            )
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(accentColor.copy(alpha = 0.20f), Color.Transparent),
                        center = Offset(size.width * 0.85f, size.height * 0.12f),
                        radius = size.width * 0.65f
                    ),
                    center = Offset(size.width * 0.85f, size.height * 0.12f),
                    radius = size.width * 0.65f
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(glowSecondary, Color.Transparent),
                        center = Offset(size.width * 0.15f, size.height * 0.72f),
                        radius = size.width * 0.70f
                    ),
                    center = Offset(size.width * 0.15f, size.height * 0.72f),
                    radius = size.width * 0.70f
                )
                // Subtle starfield speckles
                val starOffsets = listOf(
                    Offset(0.12f, 0.08f), Offset(0.36f, 0.14f), Offset(0.68f, 0.06f),
                    Offset(0.91f, 0.22f), Offset(0.22f, 0.34f), Offset(0.77f, 0.41f),
                    Offset(0.08f, 0.56f), Offset(0.54f, 0.62f), Offset(0.88f, 0.78f),
                    Offset(0.31f, 0.87f), Offset(0.63f, 0.91f)
                )
                starOffsets.forEachIndexed { idx, pt ->
                    drawCircle(
                        color = Color.White.copy(alpha = if (idx % 2 == 0) 0.32f else 0.18f),
                        radius = if (idx % 3 == 0) 2.2f else 1.4f,
                        center = Offset(size.width * pt.x, size.height * pt.y)
                    )
                }
            }
    ) {
        content()
    }
}

@Composable
fun MimicAppAvatar(
    config: MimicAppConfig,
    originalIcon: ImageBitmap?,
    size: Dp = 56.dp,
    modifier: Modifier = Modifier
) {
    val accent = config.accentPalette.color
    val shape = RoundedCornerShape((size.value * 0.28f).dp)

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(
                        accent.copy(alpha = 0.26f),
                        Color(0xFF141A33)
                    )
                )
            )
            .border(1.5.dp, accent.copy(alpha = 0.65f), shape),
        contentAlignment = Alignment.Center
    ) {
        when (config.outerIconStyle) {
            OuterIconStyle.CUSTOM_PHOTO if !config.customIconUri.isNullOrBlank() -> {
                AsyncImage(
                    model = Uri.parse(config.customIconUri),
                    contentDescription = "${config.customName} custom icon",
                    modifier = Modifier.fillMaxSize().clip(shape),
                    contentScale = ContentScale.Crop
                )
            }
            OuterIconStyle.ORIGINAL -> {
                if (originalIcon != null) {
                    Image(
                        bitmap = originalIcon,
                        contentDescription = "${config.customName} icon",
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(4.dp)
                            .clip(RoundedCornerShape((size.value * 0.22f).dp)),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Text(
                        text = config.customName.take(2).uppercase(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = accent
                    )
                }
            }
            else -> {
                val glyph = when (config.outerIconStyle) {
                    OuterIconStyle.COSMIC_PLANET -> Icons.Rounded.Public
                    OuterIconStyle.COSMIC_ROCKET -> Icons.Rounded.RocketLaunch
                    OuterIconStyle.COSMIC_SPARK -> Icons.Rounded.AutoAwesome
                    OuterIconStyle.COSMIC_BOLT -> Icons.Rounded.Bolt
                    OuterIconStyle.COSMIC_SHIELD -> Icons.Rounded.Shield
                    OuterIconStyle.COSMIC_TERMINAL -> Icons.Rounded.Terminal
                    else -> Icons.Rounded.AutoAwesome
                }
                Icon(
                    imageVector = glyph,
                    contentDescription = "${config.customName} icon",
                    tint = accent,
                    modifier = Modifier.size(size * 0.54f)
                )
            }
        }
    }
}

@Composable
fun InstalledAppIconBadge(
    label: String,
    bitmap: ImageBitmap?,
    size: Dp = 44.dp,
    accent: Color = MaterialTheme.colorScheme.primary
) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = Modifier
            .size(size)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f), shape),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = "$label icon",
                modifier = Modifier.fillMaxSize().padding(3.dp).clip(RoundedCornerShape(11.dp)),
                contentScale = ContentScale.Crop
            )
        } else {
            Box(
                modifier = Modifier
                    .size(size * 0.68f)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label.take(1).uppercase(),
                    style = MaterialTheme.typography.titleMedium,
                    color = accent
                )
            }
        }
    }
}
