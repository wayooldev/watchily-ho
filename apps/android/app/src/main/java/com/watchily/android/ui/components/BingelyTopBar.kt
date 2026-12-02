package com.watchily.android.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.clerk.ui.userbutton.UserButton
import com.watchily.android.R
import com.watchily.android.ui.theme.WatchilySpacing
import com.watchily.android.ui.theme.watchilyTopBarBrush

enum class TopDest {
    Library,
    Search,
    Settings,
}

@Composable
fun BingelyTopBar(
    signedIn: Boolean,
    current: TopDest?,
    menuOpen: Boolean,
    onToggleMenu: () -> Unit,
    onNavigate: (TopDest) -> Unit,
    showPlatformStrip: Boolean = !signedIn,
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(watchilyTopBarBrush())
            .border(
                width = WatchilySpacing.borderHairline,
                color = scheme.outlineVariant,
                shape = RoundedCornerShape(0),
            )
            .statusBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(WatchilySpacing.topBarHeight)
                .padding(horizontal = WatchilySpacing.lg),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(
                painter = painterResource(R.drawable.bingely_mark),
                contentDescription = null,
                modifier = Modifier.size(WatchilySpacing.iconMd),
            )
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(start = WatchilySpacing.sm),
            )
            Spacer(modifier = Modifier.weight(1f))
            if (signedIn) {
                IconButton(onClick = { onNavigate(TopDest.Search) }) {
                    Icon(
                        Icons.Default.Search,
                        contentDescription = stringResource(R.string.nav_search),
                        tint = if (current == TopDest.Search) scheme.onBackground else scheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = { onNavigate(TopDest.Library) }) {
                    Icon(
                        painter = painterResource(R.drawable.ic_library),
                        contentDescription = stringResource(R.string.nav_library),
                        tint = if (current == TopDest.Library) scheme.onBackground else scheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onToggleMenu) {
                    Icon(
                        if (menuOpen) Icons.Default.Close else Icons.Default.Menu,
                        contentDescription = stringResource(
                            if (menuOpen) R.string.close_menu else R.string.open_menu,
                        ),
                    )
                }
            } else if (showPlatformStrip) {
                PlatformStrip()
            }
        }
        AnimatedVisibility(
            visible = signedIn && menuOpen,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(width = WatchilySpacing.borderHairline, color = scheme.outlineVariant)
                    .padding(horizontal = WatchilySpacing.lg, vertical = WatchilySpacing.md),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = { onNavigate(TopDest.Settings) }) {
                    Icon(
                        Icons.Default.Settings,
                        contentDescription = null,
                        modifier = Modifier.size(WatchilySpacing.iconSm),
                    )
                    Text(
                        text = stringResource(R.string.nav_settings),
                        modifier = Modifier.padding(start = WatchilySpacing.sm),
                    )
                }
                UserButton()
            }
        }
    }
}

@Composable
fun BingelyFooter(modifier: Modifier = Modifier) {
    Text(
        text = stringResource(R.string.footer_copy),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.End,
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = WatchilySpacing.lg),
    )
}
