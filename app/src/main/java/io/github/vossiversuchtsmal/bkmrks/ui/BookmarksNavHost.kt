package io.github.vossiversuchtsmal.bkmrks.ui

import android.app.Activity
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.*
import androidx.navigation.compose.*
import io.github.vossiversuchtsmal.bkmrks.auth.AuthViewModel
import io.github.vossiversuchtsmal.bkmrks.ui.components.WhatsNewDialog
import io.github.vossiversuchtsmal.bkmrks.ui.screens.applock.AppLockScreen
import io.github.vossiversuchtsmal.bkmrks.ui.screens.detail.BookmarkDetailScreen
import io.github.vossiversuchtsmal.bkmrks.ui.screens.detail.BookmarkDetailViewModel
import io.github.vossiversuchtsmal.bkmrks.ui.screens.edit.EditBookmarkScreen
import io.github.vossiversuchtsmal.bkmrks.ui.screens.list.BookmarkListScreen
import io.github.vossiversuchtsmal.bkmrks.ui.screens.login.LoginScreen
import io.github.vossiversuchtsmal.bkmrks.ui.screens.settings.SettingsScreen
import io.github.vossiversuchtsmal.bkmrks.update.WhatsNewViewModel

object Routes {
    const val APP_LOCK = "app_lock"
    const val LOGIN    = "login"
    const val LIST     = "list"
    const val EDIT     = "edit/{bookmarkId}"
    const val ADD      = "edit/-1"
    const val DETAIL   = "detail/{bookmarkId}"
    const val SETTINGS = "settings"

    fun edit(id: Long)   = "edit/$id"
    fun detail(id: Long) = "detail/$id"
}

@Composable
fun BookmarksNavHost(
    sharedUrl:   String? = null,
    sharedTitle: String? = null,
) {
    val navController   = rememberNavController()
    val authVm: AuthViewModel = hiltViewModel()
    val authState by authVm.authState.collectAsState()
    val activity = LocalContext.current as? Activity

    val startDest = when {
        !authState.isLoggedIn      -> Routes.LOGIN
        authState.biometricEnabled -> Routes.APP_LOCK
        else                       -> Routes.LIST
    }

    LaunchedEffect(sharedUrl, authState.isLoggedIn) {
        // After a rotation the editor is already open
        val open = navController.currentDestination?.route == Routes.EDIT
        if (sharedUrl != null && authState.isLoggedIn && !authState.biometricEnabled && !open) {
            navController.navigate(Routes.ADD)
        }
    }

    NavHost(navController = navController, startDestination = startDest) {

        composable(Routes.APP_LOCK) {
            AppLockScreen(
                onUnlocked = {
                    val dest = if (sharedUrl != null) Routes.ADD else Routes.LIST
                    navController.navigate(dest) { popUpTo(Routes.APP_LOCK) { inclusive = true } }
                }
            )
        }

        composable(Routes.LOGIN) {
            LoginScreen(
                onLoggedIn = {
                    navController.navigate(Routes.LIST) { popUpTo(Routes.LOGIN) { inclusive = true } }
                }
            )
        }

        composable(Routes.LIST) {
            BookmarkListScreen(
                onAdd      = { navController.navigate(Routes.ADD) },
                onEdit     = { id -> navController.navigate(Routes.edit(id)) },
                onOpen     = { id -> navController.navigate(Routes.detail(id)) },
                onSettings = { navController.navigate(Routes.SETTINGS) },
            )
            val whatsNew: WhatsNewViewModel = hiltViewModel()
            if (whatsNew.visible) WhatsNewDialog(onDismiss = whatsNew::dismiss)
        }

        composable(
            route     = Routes.DETAIL,
            arguments = listOf(navArgument("bookmarkId") { type = NavType.LongType }),
        ) { back ->
            val id = back.arguments?.getLong("bookmarkId") ?: return@composable
            val vm: BookmarkDetailViewModel = hiltViewModel()
            val state by vm.uiState.collectAsState()
            LaunchedEffect(id) { vm.load(id) }
            state.bookmark?.let { bm ->
                BookmarkDetailScreen(
                    url          = bm.url,
                    title        = bm.title,
                    onBack       = { navController.popBackStack() },
                    onEdit       = {
                        navController.navigate(Routes.edit(id)) {
                            popUpTo(Routes.detail(id)) { inclusive = true }
                        }
                    },
                )
            }
        }

        composable(
            route     = Routes.EDIT,
            arguments = listOf(navArgument("bookmarkId") { type = NavType.LongType }),
        ) { back ->
            val bookmarkId = back.arguments?.getLong("bookmarkId") ?: -1L
            val close = {
                // A shared page goes back to the app it came from. After the app lock there
                // is no other screen behind the editor to return to.
                if (bookmarkId == -1L && sharedUrl != null) activity?.finish()
                else navController.popBackStack(Routes.EDIT, inclusive = true)
                Unit
            }
            EditBookmarkScreen(
                prefillUrl   = if (bookmarkId == -1L) sharedUrl else null,
                prefillTitle = if (bookmarkId == -1L) sharedTitle else null,
                onSaved      = close,
                onDismiss    = close,
            )
        }

        composable(Routes.SETTINGS) {
            SettingsScreen(
                onBack      = { navController.popBackStack() },
                onLoggedOut = {
                    navController.navigate(Routes.LOGIN) { popUpTo(0) { inclusive = true } }
                },
            )
        }
    }
}
