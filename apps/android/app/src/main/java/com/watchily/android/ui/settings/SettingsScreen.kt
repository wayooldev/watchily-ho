package com.watchily.android.ui.settings

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.clerk.api.Clerk
import com.watchily.android.R
import com.watchily.android.WatchilyApp
import com.watchily.android.push.LocalPush
import com.watchily.android.ui.components.PlatformBrandIcon
import com.watchily.android.ui.components.SettingsPlatforms
import com.watchily.android.ui.locale.AppLang
import com.watchily.android.ui.theme.ThemePreviews
import com.watchily.android.ui.theme.WatchilyShapes
import com.watchily.android.ui.theme.WatchilySpacing
import com.watchily.android.ui.theme.WatchilyTheme
import com.watchily.android.ui.watchilyViewModel
import kotlinx.coroutines.launch

private suspend fun setPushEnabled(
    ctx: android.content.Context,
    enabled: Boolean,
): Boolean {
    val api = (ctx.applicationContext as WatchilyApp).container.api
    val deviceId = LocalPush.deviceId(ctx)
    runCatching { api.registerAndroidPush(deviceId, enabled) }
    LocalPush.setEnabled(ctx, enabled)
    if (enabled) LocalPush.showTest(ctx)
    return enabled
}

private val Countries = listOf(
    "US" to "United States",
    "ES" to "Spain",
    "MX" to "México",
    "AR" to "Argentina",
    "CO" to "Colombia",
    "CL" to "Chile",
    "BR" to "Brazil",
    "GB" to "United Kingdom",
    "DE" to "Germany",
    "FR" to "France",
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    onPairTv: () -> Unit,
    viewModel: SettingsViewModel = watchilyViewModel { SettingsViewModel(it) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val localeStore = (context.applicationContext as WatchilyApp).localeStore
    val appLang by localeStore.lang.collectAsStateWithLifecycle()
    var pushEnabled by remember { mutableStateOf(LocalPush.isEnabled(context)) }
    var pushMessage by remember { mutableStateOf<String?>(null) }
    var langMenuOpen by remember { mutableStateOf(false) }
    var countryMenuOpen by remember { mutableStateOf(false) }
    val scheme = MaterialTheme.colorScheme
    val msgPushOn = stringResource(R.string.push_on)
    val msgPushOff = stringResource(R.string.push_off)
    val msgPushDenied = stringResource(R.string.push_permission_denied)
    val msgPushTestSent = stringResource(R.string.push_test_sent)
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            scope.launch {
                pushEnabled = setPushEnabled(context, true)
                pushMessage = msgPushOn
            }
        } else {
            pushMessage = msgPushDenied
        }
    }
    LaunchedEffect(Unit) {
        viewModel.load()
        LocalPush.ensureChannel(context)
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(WatchilySpacing.lg),
        verticalArrangement = Arrangement.spacedBy(WatchilySpacing.md),
    ) {
        Text(
            text = stringResource(R.string.nav_settings),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.fillMaxWidth(),
        )

        if (state.loading) {
            CircularProgressIndicator(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(WatchilySpacing.xxl),
            )
            return@Column
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(WatchilyShapes.large)
                .border(WatchilySpacing.border, scheme.outline, WatchilyShapes.large)
                .background(scheme.surface.copy(alpha = 0.55f))
                .padding(WatchilySpacing.lg),
            verticalArrangement = Arrangement.spacedBy(WatchilySpacing.lg),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(WatchilySpacing.xs)) {
                Text(
                    text = stringResource(R.string.settings_email),
                    style = MaterialTheme.typography.labelMedium,
                    color = scheme.onSurfaceVariant,
                )
                Text(
                    text = state.email.ifBlank { "—" },
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                )
                Text(
                    text = stringResource(R.string.settings_signed_in_with),
                    style = MaterialTheme.typography.labelMedium,
                    color = scheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = WatchilySpacing.sm),
                )
                Text(
                    text = if (state.signedInWithGoogle) {
                        stringResource(R.string.settings_auth_google)
                    } else {
                        stringResource(R.string.settings_auth_email)
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(WatchilySpacing.sm)) {
                Text(stringResource(R.string.settings_language), style = MaterialTheme.typography.labelLarge)
                DropdownField(
                    label = if (appLang == AppLang.EN) {
                        stringResource(R.string.lang_en)
                    } else {
                        stringResource(R.string.lang_es)
                    },
                    expanded = langMenuOpen,
                    onExpandedChange = { langMenuOpen = it },
                ) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.lang_en)) },
                        onClick = {
                            localeStore.set(AppLang.EN)
                            langMenuOpen = false
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.lang_es)) },
                        onClick = {
                            localeStore.set(AppLang.ES)
                            langMenuOpen = false
                        },
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(WatchilySpacing.sm)) {
                Text(stringResource(R.string.settings_country), style = MaterialTheme.typography.labelLarge)
                val countryLabel = Countries.firstOrNull { it.first == state.countryCode }
                    ?.let { "${it.second} (${it.first})" }
                    ?: state.countryCode
                DropdownField(
                    label = countryLabel,
                    expanded = countryMenuOpen,
                    onExpandedChange = { countryMenuOpen = it },
                ) {
                    Countries.forEach { (code, name) ->
                        DropdownMenuItem(
                            text = { Text("$name ($code)") },
                            onClick = {
                                viewModel.onCountry(code)
                                countryMenuOpen = false
                            },
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(WatchilySpacing.sm)) {
                Text(
                    text = stringResource(R.string.settings_providers),
                    style = MaterialTheme.typography.titleSmall,
                    color = scheme.primary,
                )
                Text(
                    text = stringResource(R.string.settings_providers_help),
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(WatchilySpacing.sm),
                    verticalArrangement = Arrangement.spacedBy(WatchilySpacing.sm),
                ) {
                    val catalog = state.providers.ifEmpty {
                        SettingsPlatforms.map {
                            com.watchily.android.core.model.ProviderInfo(it.id, it.label)
                        }
                    }
                    catalog.forEach { provider ->
                        val chip = SettingsPlatforms.firstOrNull { it.id == provider.id }
                        val selected = provider.id in state.selectedIds
                        Row(
                            modifier = Modifier
                                .clip(WatchilyShapes.medium)
                                .border(
                                    width = WatchilySpacing.border,
                                    color = if (selected) scheme.primary else scheme.outline,
                                    shape = WatchilyShapes.medium,
                                )
                                .background(
                                    if (selected) scheme.primary.copy(alpha = 0.12f)
                                    else scheme.onBackground.copy(alpha = 0.04f),
                                )
                                .clickable { viewModel.toggleProvider(provider.id) }
                                .padding(
                                    horizontal = WatchilySpacing.md,
                                    vertical = WatchilySpacing.sm,
                                ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(WatchilySpacing.sm),
                        ) {
                            if (selected) {
                                Icon(
                                    Icons.Default.Check,
                                    contentDescription = null,
                                    tint = scheme.primary,
                                    modifier = Modifier.size(WatchilySpacing.iconSm),
                                )
                            }
                            if (chip != null) {
                                PlatformBrandIcon(
                                    platform = chip,
                                    size = WatchilySpacing.platformChip,
                                    circular = true,
                                )
                            }
                            Text(
                                text = provider.name,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) scheme.onBackground else scheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(WatchilySpacing.sm),
            ) {
                OutlinedButton(
                    onClick = viewModel::cancel,
                    enabled = !state.saving,
                    modifier = Modifier.weight(1f),
                ) { Text(stringResource(R.string.settings_cancel)) }
                Button(
                    onClick = viewModel::save,
                    enabled = !state.saving,
                    modifier = Modifier.weight(1f),
                ) {
                    if (state.saving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(WatchilySpacing.iconSm),
                            strokeWidth = WatchilySpacing.strokeThin,
                            color = scheme.onPrimary,
                        )
                    } else {
                        Text(stringResource(R.string.settings_save))
                    }
                }
            }

            state.message?.let {
                Text(it, color = scheme.tertiary, style = MaterialTheme.typography.bodySmall)
            }
            state.error?.let {
                Text(it, color = scheme.error, style = MaterialTheme.typography.bodySmall)
            }
        }

        Text(
            text = stringResource(R.string.push_title),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(top = WatchilySpacing.sm),
        )
        Text(
            text = stringResource(R.string.push_description),
            style = MaterialTheme.typography.bodySmall,
            color = scheme.onSurfaceVariant,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(WatchilySpacing.sm)) {
            Button(
                onClick = {
                    if (Build.VERSION.SDK_INT >= 33 && !LocalPush.hasPermission(context)) {
                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        scope.launch {
                            pushEnabled = setPushEnabled(context, true)
                            pushMessage = msgPushOn
                        }
                    }
                },
                enabled = !pushEnabled,
            ) { Text(stringResource(R.string.push_enable)) }
            OutlinedButton(
                onClick = {
                    scope.launch {
                        pushEnabled = setPushEnabled(context, false)
                        pushMessage = msgPushOff
                    }
                },
                enabled = pushEnabled,
            ) { Text(stringResource(R.string.push_disable)) }
            if (pushEnabled) {
                TextButton(
                    onClick = {
                        LocalPush.showTest(context)
                        scope.launch {
                            runCatching {
                                (context.applicationContext as WatchilyApp).container.api.sendPushTest()
                            }
                        }
                        pushMessage = msgPushTestSent
                    },
                ) { Text(stringResource(R.string.push_test)) }
            }
        }
        pushMessage?.let {
            Text(it, color = scheme.tertiary, style = MaterialTheme.typography.bodySmall)
        }

        TextButton(onClick = onPairTv) {
            Text(stringResource(R.string.settings_pair_tv))
        }
        TextButton(
            onClick = {
                scope.launch {
                    val userId = Clerk.user?.id
                    val store = (context.applicationContext as WatchilyApp).container.librarySnapshotStore
                    if (userId != null) store.clearUser(userId) else store.clearAll()
                    Clerk.auth.signOut()
                }
            },
        ) {
            Text(stringResource(R.string.settings_sign_out))
        }
    }
}

@Composable
private fun DropdownField(
    label: String,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    menuContent: @Composable () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(WatchilyShapes.medium)
                .border(WatchilySpacing.border, scheme.outline, WatchilyShapes.medium)
                .clickable { onExpandedChange(!expanded) }
                .padding(horizontal = WatchilySpacing.md, vertical = WatchilySpacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(label, style = MaterialTheme.typography.bodyLarge)
            Icon(Icons.Default.KeyboardArrowDown, contentDescription = null)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { onExpandedChange(false) }) {
            menuContent()
        }
    }
}

@ThemePreviews
@Composable
private fun SettingsScreenPreview() {
    WatchilyTheme {
        Text(
            text = "Settings",
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(WatchilySpacing.lg),
        )
    }
}
