package com.example.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.screens.AppPickerScreen
import com.example.ui.screens.MimicWorkspaceScreen
import com.example.ui.screens.SpaceHomeScreen

const val ROUTE_SPACE_HOME = "space_home"
const val ROUTE_APP_PICKER = "app_picker"
const val ROUTE_MIMIC_WORKSPACE = "mimic_workspace"

@Composable
fun MimicSpaceApp(
    viewModel: MimicViewModel = viewModel()
) {
    val navController = rememberNavController()
    val mimicApps by viewModel.mimicApps.collectAsStateWithLifecycle()
    val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
    val isScanning by viewModel.isScanningApps.collectAsStateWithLifecycle()
    val appIcons by viewModel.appIcons.collectAsStateWithLifecycle()
    val aiState by viewModel.aiState.collectAsStateWithLifecycle()
    val copilotStreaming by viewModel.copilotStreaming.collectAsStateWithLifecycle()
    val copilotLoadingIds by viewModel.copilotLoadingIds.collectAsStateWithLifecycle()

    NavHost(
        navController = navController,
        startDestination = ROUTE_SPACE_HOME
    ) {
        composable(ROUTE_SPACE_HOME) {
            SpaceHomeScreen(
                mimicApps = mimicApps,
                installedAppCount = installedApps.size,
                appIcons = appIcons,
                onEnsureIconLoaded = { viewModel.ensureAppIconLoaded(it) },
                onPickAimApp = { navController.navigate(ROUTE_APP_PICKER) },
                onOpenWorkspace = { cloneId, startInEditMode ->
                    navController.navigate("$ROUTE_MIMIC_WORKSPACE/$cloneId?edit=$startInEditMode")
                },
                onLaunchOriginalApp = { pkg -> viewModel.launchOriginalApp(pkg) }
            )
        }

        composable(ROUTE_APP_PICKER) {
            AppPickerScreen(
                installedApps = installedApps,
                clonedPackages = mimicApps.map { it.targetPackageName }.toSet(),
                isScanning = isScanning,
                appIcons = appIcons,
                aiState = aiState,
                onRefresh = { viewModel.refreshInstalledApps() },
                onBack = { navController.popBackStack() },
                onClearAiState = { viewModel.clearAiState() },
                onCreateSmartMimic = { app, customName ->
                    viewModel.createSmartMimicApp(app, customName) { cloneId ->
                        navController.navigate("$ROUTE_MIMIC_WORKSPACE/$cloneId?edit=false") {
                            popUpTo(ROUTE_SPACE_HOME)
                        }
                    }
                },
                onCreateBlankMimic = { app, customName, accentKey ->
                    viewModel.createBlankMimicApp(app, customName, accentKey) { cloneId ->
                        navController.navigate("$ROUTE_MIMIC_WORKSPACE/$cloneId?edit=true") {
                            popUpTo(ROUTE_SPACE_HOME)
                        }
                    }
                },
                onBatchClone = { apps ->
                    viewModel.batchCloneApps(apps) {
                        navController.popBackStack()
                    }
                }
            )
        }

        composable(
            route = "$ROUTE_MIMIC_WORKSPACE/{cloneId}?edit={edit}",
            arguments = listOf(
                navArgument("cloneId") { type = NavType.StringType },
                navArgument("edit") { type = NavType.BoolType; defaultValue = false }
            )
        ) { backStackEntry ->
            val cloneId = backStackEntry.arguments?.getString("cloneId").orEmpty()
            val startEdit = backStackEntry.arguments?.getBoolean("edit") ?: false
            val config by viewModel.observeMimicApp(cloneId)
                .collectAsStateWithLifecycle(initialValue = null)

            LaunchedEffect(config?.targetPackageName) {
                config?.targetPackageName?.let { viewModel.ensureAppIconLoaded(it) }
            }

            MimicWorkspaceScreen(
                config = config,
                originalIcon = config?.targetPackageName?.let { appIcons[it] },
                startInEditMode = startEdit,
                aiState = aiState,
                copilotStreaming = copilotStreaming,
                copilotLoadingIds = copilotLoadingIds,
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }
    }
}
