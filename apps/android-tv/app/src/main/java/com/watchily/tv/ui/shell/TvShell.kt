package com.watchily.tv.ui.shell

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.clerk.api.Clerk
import com.watchily.android.core.network.WatchilyApi
import com.watchily.tv.R
import com.watchily.tv.ui.library.LibraryScreen
import com.watchily.tv.ui.popular.PopularScreen
import com.watchily.tv.ui.search.SearchScreen
import com.watchily.tv.ui.settings.SettingsScreen
import com.watchily.tv.ui.title.TitleDetailScreen
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun TvShell(
    api: WatchilyApi,
    onSignedOut: () -> Unit,
) {
    val nav = rememberNavController()
    Column(Modifier.fillMaxSize()) {
        TvNavBar(nav)
        NavHost(
            navController = nav,
            startDestination = "library",
            modifier = Modifier.weight(1f),
        ) {
            composable("library") {
                LibraryScreen(api = api, onOpenTitle = { id -> nav.navigate("title/$id") })
            }
            composable("popular") {
                PopularScreen(api = api, onOpenTitle = { id -> nav.navigate("title/$id") })
            }
            composable("search") {
                SearchScreen(api = api, onOpenTitle = { id -> nav.navigate("title/$id") })
            }
            composable("settings") {
                SettingsScreen(
                    api = api,
                    onSignOut = {
                        CoroutineScope(Dispatchers.Main).launch {
                            Clerk.auth.signOut()
                            onSignedOut()
                        }
                    },
                )
            }
            composable("title/{id}") { entry ->
                val id = entry.arguments?.getString("id").orEmpty()
                TitleDetailScreen(api = api, titleId = id, onBack = { nav.popBackStack() })
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun TvNavBar(nav: NavHostController) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(24.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        NavChip(stringResource(R.string.nav_library)) { nav.navigate("library") }
        NavChip(stringResource(R.string.nav_popular)) { nav.navigate("popular") }
        NavChip(stringResource(R.string.nav_search)) { nav.navigate("search") }
        NavChip(stringResource(R.string.nav_settings)) { nav.navigate("settings") }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun NavChip(label: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.08f),
    ) {
        Text(text = label, modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp))
    }
}
