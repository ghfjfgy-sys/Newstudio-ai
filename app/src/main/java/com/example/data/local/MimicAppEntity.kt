package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.MimicJsonCodec
import com.example.model.MimicAppConfig
import com.example.model.OuterIconStyle
import com.example.model.SpaceAtmosphere

@Entity(tableName = "mimic_apps")
data class MimicAppEntity(
    @PrimaryKey val id: String,
    val targetPackageName: String,
    val originalAppName: String,
    val customName: String,
    val tagline: String,
    val outerIconStyle: String,
    val customIconUri: String?,
    val outerBadgeText: String,
    val showOuterBadge: Boolean,
    val showPackageSubtitle: Boolean,
    val showLaunchOriginalButton: Boolean,
    val accentColorKey: String,
    val spaceAtmosphere: String,
    val showTopBar: Boolean,
    val showBottomNav: Boolean,
    val topBarActionsJson: String,
    val tabsJson: String,
    val modulesJson: String,
    val isGame: Boolean = false,
    val sortOrder: Int,
    val createdAt: Long,
    val updatedAt: Long
)

fun MimicAppEntity.toDomain(): MimicAppConfig = MimicAppConfig(
    id = id,
    targetPackageName = targetPackageName,
    originalAppName = originalAppName,
    customName = customName,
    tagline = tagline,
    outerIconStyle = OuterIconStyle.entries.firstOrNull { it.name == outerIconStyle }
        ?: OuterIconStyle.ORIGINAL,
    customIconUri = customIconUri,
    outerBadgeText = outerBadgeText,
    showOuterBadge = showOuterBadge,
    showPackageSubtitle = showPackageSubtitle,
    showLaunchOriginalButton = showLaunchOriginalButton,
    accentColorKey = accentColorKey,
    spaceAtmosphere = SpaceAtmosphere.entries.firstOrNull { it.name == spaceAtmosphere }
        ?: SpaceAtmosphere.NEBULA,
    showTopBar = showTopBar,
    showBottomNav = showBottomNav,
    topBarActions = MimicJsonCodec.decodeActions(topBarActionsJson),
    tabs = MimicJsonCodec.decodeTabs(tabsJson),
    modules = MimicJsonCodec.decodeModules(modulesJson),
    isGame = isGame,
    sortOrder = sortOrder,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun MimicAppConfig.toEntity(): MimicAppEntity = MimicAppEntity(
    id = id,
    targetPackageName = targetPackageName,
    originalAppName = originalAppName,
    customName = customName,
    tagline = tagline,
    outerIconStyle = outerIconStyle.name,
    customIconUri = customIconUri,
    outerBadgeText = outerBadgeText,
    showOuterBadge = showOuterBadge,
    showPackageSubtitle = showPackageSubtitle,
    showLaunchOriginalButton = showLaunchOriginalButton,
    accentColorKey = accentColorKey,
    spaceAtmosphere = spaceAtmosphere.name,
    showTopBar = showTopBar,
    showBottomNav = showBottomNav,
    topBarActionsJson = MimicJsonCodec.encodeActions(topBarActions),
    tabsJson = MimicJsonCodec.encodeTabs(tabs),
    modulesJson = MimicJsonCodec.encodeModules(modules),
    isGame = isGame,
    sortOrder = sortOrder,
    createdAt = createdAt,
    updatedAt = updatedAt
)
