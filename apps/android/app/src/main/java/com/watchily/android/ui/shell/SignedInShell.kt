package com.watchily.android.ui.shell

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.watchily.android.ui.components.BingelyTopBar
import com.watchily.android.ui.components.TopDest
import com.watchily.android.ui.library.LibraryScreen
import com.watchily.android.ui.lists.ListDetailScreen
import com.watchily.android.ui.search.SearchScreen
import com.watchily.android.ui.settings.PairClaimScreen
import com.watchily.android.ui.settings.SettingsScreen
import com.watchily.android.ui.theme.WatchilyAtmosphereBox
import com.watchily.android.ui.title.TitleDetailScreen

@Composable
fun SignedInShell() {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val route = backStack?.destination?.route
    var menuOpen by remember { mutableStateOf(false) }

    val current = when {
        route == "library" -> TopDest.Library
        route == "search" -> TopDest.Search
        route == "settings" -> TopDest.Settings
        else -> null
    }
    // Keep Bingely header on title/list detail (PWA-style chrome); hide only on pairing.
    val showChrome = route != "pair"
    /** Bumped when Library/Search is re-selected while already there → scroll to top. */
    var libraryScrollToTopTick by remember { mutableStateOf(0) }
    var searchScrollToTopTick by remember { mutableStateOf(0) }

    fun go(dest: TopDest) {
        menuOpen = false
        if (dest == TopDest.Library && route == "library") {
            libraryScrollToTopTick += 1
            return
        }
        if (dest == TopDest.Search && route == "search") {
            searchScrollToTopTick += 1
            return
        }
        val target = when (dest) {
            TopDest.Library -> "library"
            TopDest.Search -> "search"
            TopDest.Settings -> "settings"
        }
        navController.navigate(target) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    WatchilyAtmosphereBox {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = androidx.compose.ui.graphics.Color.Transparent,
            contentWindowInsets = WindowInsets.navigationBars,
        ) { padding ->
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(padding),
            ) {
                AnimatedContent(
                    targetState = showChrome,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "chrome",
                ) { visible ->
                    if (visible) {
                        BingelyTopBar(
                            signedIn = true,
                            current = current,
                            menuOpen = menuOpen,
                            onToggleMenu = { menuOpen = !menuOpen },
                            onNavigate = ::go,
                        )
                    }
                }
                NavHost(
                    navController = navController,
                    startDestination = "library",
                    modifier = Modifier.weight(1f),
                    enterTransition = {
                        fadeIn() + slideInHorizontally { it / 8 }
                    },
                    exitTransition = {
                        fadeOut() + slideOutHorizontally { -it / 8 }
                    },
                    popEnterTransition = {
                        fadeIn() + slideInHorizontally { -it / 8 }
                    },
                    popExitTransition = {
                        fadeOut() + slideOutHorizontally { it / 8 }
                    },
                ) {
                    composable("library") {
                        LibraryScreen(
                            onOpenTitle = { id -> navController.navigate("title/$id") },
                            onOpenList = { id -> navController.navigate("list/$id") },
                            scrollToTopTick = libraryScrollToTopTick,
                        )
                    }
                    composable("search") {
                        SearchScreen(
                            onOpenTitle = { id -> navController.navigate("title/$id") },
                            scrollToTopTick = searchScrollToTopTick,
                        )
                    }
                    composable("settings") {
                        SettingsScreen(onPairTv = { navController.navigate("pair") })
                    }
                    composable(
                        route = "title/{titleId}",
                        arguments = listOf(navArgument("titleId") { type = NavType.StringType }),
                    ) { entry ->
                        TitleDetailScreen(
                            titleId = entry.arguments?.getString("titleId").orEmpty(),
                            onBack = { navController.popBackStack() },
                        )
                    }
                    composable(
                        route = "list/{listId}",
                        arguments = listOf(navArgument("listId") { type = NavType.StringType }),
                    ) { entry ->
                        ListDetailScreen(
                            listId = entry.arguments?.getString("listId").orEmpty(),
                            onBack = { navController.popBackStack() },
                            onOpenTitle = { id -> navController.navigate("title/$id") },
                        )
                    }
                    composable("pair") {
                        PairClaimScreen(onBack = { navController.popBackStack() })
                    }
                }
            }
        }
    }
}
