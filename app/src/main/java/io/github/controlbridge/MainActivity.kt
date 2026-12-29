/*
 * Copyright (C) 2026 Ishan
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the Free Software Foundation, version 3 only.
 *
 * This program is distributed without any warranty. See the GNU General Public License for more details.
 */

package io.github.controlbridge

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.core.content.IntentCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.lifecycleScope
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import io.github.controlbridge.dialogs.AlertDialogHost
import io.github.controlbridge.dialogs.AlertDialogQueue
import io.github.controlbridge.dialogs.AppDialog
import io.github.controlbridge.profile.PresetCodec
import io.github.controlbridge.profile.PresetIO
import io.github.controlbridge.profile.PresetImportBus
import io.github.controlbridge.profile.ProfileStorage
import io.github.controlbridge.ui.components.WireBottomBar
import io.github.controlbridge.ui.components.WireNavItem
import io.github.controlbridge.ui.main.AboutScreen
import io.github.controlbridge.ui.main.GPEmulationScreen
import io.github.controlbridge.ui.main.ProfilesScreen
import io.github.controlbridge.ui.main.SetupScreen
import io.github.controlbridge.ui.remap.MacroListScreen
import io.github.controlbridge.ui.remap.RemapScreen
import io.github.controlbridge.ui.settings.AdvancedSettingsScreen
import io.github.controlbridge.ui.settings.CoreSettingsScreen
import io.github.controlbridge.ui.settings.DisclaimerScreen
import io.github.controlbridge.ui.settings.DisplaySettingsScreen
import io.github.controlbridge.ui.settings.SettingsScreen
import io.github.controlbridge.ui.settings.ThemeSettingsScreen
import io.github.controlbridge.utils.settings.GlobalConfig
import io.github.controlbridge.viewmodel.GPEmulationViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    private val gpEmulationViewModel by viewModels<GPEmulationViewModel>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        if (savedInstanceState == null) {
            handlePresetIntent(intent)
        }
        setContent {
            ControlBridgeTheme {
                ControlBridgeApp(viewmodel = remember { gpEmulationViewModel })
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handlePresetIntent(intent)
    }

    private fun handlePresetIntent(intent: Intent?) {
        intent ?: return
        when (intent.action) {
            Intent.ACTION_VIEW -> {
                val uri = intent.data ?: return
                if (uri.scheme == PresetCodec.LINK_SCHEME) {
                    PresetImportBus.submitLink(uri.toString())
                } else {
                    readPresetUri(uri)
                }
            }
            Intent.ACTION_SEND -> {
                val stream = IntentCompat.getParcelableExtra(
                    intent,
                    Intent.EXTRA_STREAM,
                    Uri::class.java
                )
                if (stream != null) {
                    readPresetUri(stream)
                } else {
                    intent.getStringExtra(Intent.EXTRA_TEXT)
                        ?.trim()
                        ?.takeIf { it.startsWith("${PresetCodec.LINK_SCHEME}://") }
                        ?.let { PresetImportBus.submitLink(it) }
                }
            }
        }
    }

    private fun readPresetUri(uri: Uri) {
        lifecycleScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching { PresetIO.readText(this@MainActivity, uri) }
            }
            result.onSuccess { PresetImportBus.submitFile(it) }
                .onFailure {
                    PresetImportBus.submitError(
                        it.message ?: "Could not read the preset file."
                    )
                }
        }
    }
}

@Composable
fun ControlBridgeApp(viewmodel: GPEmulationViewModel) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val selectedDestination = remember(currentRoute) {
        AppDestinations.entries.find { it.name == currentRoute } ?: AppDestinations.HOME
    }

    val navItems = remember {
        AppDestinations.entries.map {
            WireNavItem(id = it.name, label = it.label, icon = it.icon)
        }
    }

    LaunchedEffect(navController) {
        navController.addOnDestinationChangedListener { controller, destination, arguments ->
            Log.d("NAV_DEBUG", "----- Destination Changed -----")
            Log.d("NAV_DEBUG", "Current Route: ${destination.route}")
            Log.d("NAV_DEBUG", "Arguments: $arguments")

            controller.previousBackStackEntry?.let {
                Log.d("NAV_DEBUG", "Previous Route: ${it.destination.route}")
            }

            Log.d("NAV_DEBUG", "-------------------------------")
        }
    }

    val showBottomBar by remember(currentRoute) {
        derivedStateOf {
            currentRoute != null && AppDestinations.entries.find { it.name == currentRoute } != null
        }
    }

    val warningTitle = stringResource(R.string.game_ban_warning_title)
    val warningMessage = stringResource(R.string.game_ban_warning_message)

    LaunchedEffect(Unit) {
        if (!GlobalConfig.GAME_BAN_WARNING_ACKNOWLEDGED.boolean) {
            AlertDialogQueue.show(
                AppDialog.Message(
                    title = warningTitle,
                    message = warningMessage,
                    confirmText = "I Understand",
                    dismissible = false,
                    centered = true,
                    onConfirm = {
                        GlobalConfig.GAME_BAN_WARNING_ACKNOWLEDGED.boolean = true
                    }
                )
            )
        }
    }

    AlertDialogHost()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WireTheme.colors.background)
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            HomeNavGraph(navController, viewmodel)
        }

        if (showBottomBar) {
            WireBottomBar(
                items = navItems,
                selectedId = selectedDestination.name,
                onSelect = { targetRoute ->
                    if (currentRoute != targetRoute) {
                        navController.navigate(targetRoute) {
                            popUpTo(AppDestinations.HOME.name) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                }
            )
        }
    }
}

@Composable
fun HomeNavGraph(navController: NavHostController, viewModel: GPEmulationViewModel) {
    val context = LocalContext.current

    val animSpec = tween<IntOffset>(
        durationMillis = 200,
        easing = FastOutSlowInEasing
    )
    val fadeSpec = tween<Float>(durationMillis = 160)

    NavHost(
        navController = navController,
        startDestination = if (GlobalConfig.INITIAL_SETUP_FINISHED.boolean) "HOME" else "SETUP",
        enterTransition = {
            slideInHorizontally(animSpec, initialOffsetX = { it / 4 }) + fadeIn(fadeSpec)
        },
        exitTransition = {
            slideOutHorizontally(animSpec, targetOffsetX = { -it / 4 }) + fadeOut(fadeSpec)
        },
        popEnterTransition = {
            slideInHorizontally(animSpec, initialOffsetX = { -it / 4 }) + fadeIn(fadeSpec)
        },
        popExitTransition = {
            slideOutHorizontally(animSpec, targetOffsetX = { it / 4 }) + fadeOut(fadeSpec)
        }
    ) {
        composable("HOME") {
            ProfilesScreen(
                navigateTo = {
                    navController.navigate(it)
                },
                viewModel
            )
        }

        composable("SETUP") {
            SetupScreen(viewModel, navigateTo = {
                navController.navigate(it) {
                    popUpTo("SETUP") {
                        inclusive = true
                    }
                }
            })
        }

        composable("SETTINGS") {
            SettingsScreen(navigateTo = {
                navController.navigate(it)
            })
        }

        composable("advanced_settings") {
            AdvancedSettingsScreen(navigateTo = {
                navController.navigate(it)
            }, navigateBack = navController::navigateUp)
        }

        composable(route = "core_settings") {
            CoreSettingsScreen(navigateBack = navController::navigateUp)
        }

        composable(route = "display_settings") {
            DisplaySettingsScreen(navigateBack = navController::navigateUp)
        }

        composable("theme_settings") {
            ThemeSettingsScreen(navigateBack = navController::navigateUp)
        }

        composable("about") {
            AboutScreen(onBack = navController::navigateUp)
        }

        composable("disclaimer") {
            DisclaimerScreen(navigateBack = navController::navigateUp)
        }

        // Emulation screen - now uses profile ID
        composable(
            route = "emulation/{profileId}/{isEditMode}",
            arguments = listOf(
                navArgument("profileId") { type = NavType.StringType },
                navArgument("isEditMode") { type = NavType.BoolType }
            )
        ) { backStackEntry ->
            val profileId = backStackEntry.arguments?.getString("profileId")!!
            val isEditMode = backStackEntry.arguments?.getBoolean("isEditMode") ?: false

            val profile = remember(profileId) {
                ProfileStorage.load(context, profileId)
            }

            if (profile != null) {
                GPEmulationScreen(
                    profile = profile,
                    viewModel,
                    isEditMode
                )
            }
        }

        // Remap screen
        composable(
            route = "remap/{profileId}",
            arguments = listOf(
                navArgument("profileId") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val profileId = backStackEntry.arguments?.getString("profileId")!!
            RemapScreen(
                profileId = profileId,
                navigateBack = { navController.navigateUp() },
                navigateToMacros = { pId, modeId ->
                    navController.navigate("macros/$pId/$modeId")
                }
            )
        }

        // Macro list screen
        composable(
            route = "macros/{profileId}/{modeId}",
            arguments = listOf(
                navArgument("profileId") { type = NavType.StringType },
                navArgument("modeId") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val profileId = backStackEntry.arguments?.getString("profileId")!!
            val modeId = backStackEntry.arguments?.getString("modeId")!!
            MacroListScreen(
                profileId = profileId,
                modeId = modeId,
                navigateBack = { navController.navigateUp() }
            )
        }
    }
}

enum class AppDestinations(
    val label: String,
    val icon: Int,
) {
    HOME("Profiles", R.drawable.ic_home),
    SETTINGS("Options", R.drawable.ic_settings),
}
