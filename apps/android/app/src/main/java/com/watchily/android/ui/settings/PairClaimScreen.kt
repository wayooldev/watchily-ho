package com.watchily.android.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.watchily.android.R
import com.watchily.android.ui.theme.ThemePreviews
import com.watchily.android.ui.theme.WatchilySpacing
import com.watchily.android.ui.theme.WatchilyTheme
import com.watchily.android.ui.watchilyAppViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PairClaimScreen(
    onBack: () -> Unit,
    viewModel: PairClaimViewModel = watchilyAppViewModel { api, app -> PairClaimViewModel(api, app) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(stringResource(R.string.pair_title)) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.back),
                    )
                }
            },
        )
        Column(
            Modifier
                .fillMaxSize()
                .padding(WatchilySpacing.lg),
            verticalArrangement = Arrangement.spacedBy(WatchilySpacing.md),
        ) {
            Text(stringResource(R.string.pair_description))
            OutlinedTextField(
                value = state.code,
                onValueChange = viewModel::onCode,
                label = { Text(stringResource(R.string.pair_code_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Button(onClick = viewModel::claim, enabled = !state.loading) {
                Text(
                    if (state.loading) {
                        stringResource(R.string.pair_claiming)
                    } else {
                        stringResource(R.string.pair_claim)
                    },
                )
            }
            state.message?.let { Text(it) }
            state.error?.let {
                Text(it, color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@ThemePreviews
@Composable
private fun PairClaimScreenPreview() {
    WatchilyTheme {
        Surface {
            Text(
                text = stringResource(R.string.pair_title),
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(WatchilySpacing.lg),
            )
        }
    }
}
