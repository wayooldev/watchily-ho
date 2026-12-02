package com.watchily.android.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import com.watchily.android.R
import com.watchily.android.ui.theme.WatchilyChipShape
import com.watchily.android.ui.theme.WatchilyColors
import com.watchily.android.ui.theme.WatchilySpacing

@Composable
fun WatchStatusChip(
    status: String?,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val (label, bg, fg) = when (status) {
        "watching" -> Triple(
            stringResource(R.string.filter_watching),
            scheme.primary.copy(alpha = 0.9f),
            scheme.onBackground,
        )
        "finished" -> Triple(
            stringResource(R.string.filter_finished),
            WatchilyColors.StatusFinished.copy(alpha = 0.9f),
            scheme.onPrimary,
        )
        else -> return
    }
    Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = fg,
        modifier = modifier
            .clip(WatchilyChipShape)
            .background(bg)
            .padding(horizontal = WatchilySpacing.chipPadH, vertical = WatchilySpacing.chipPadV),
    )
}
