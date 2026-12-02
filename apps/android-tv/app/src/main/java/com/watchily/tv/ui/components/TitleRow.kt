package com.watchily.tv.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import coil.compose.AsyncImage
import com.watchily.android.core.model.TitleSummary

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun TitleRow(
    title: String,
    titles: List<TitleSummary>,
    onOpen: (String) -> Unit,
) {
    Column {
        Text(title, modifier = Modifier.padding(bottom = 8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(titles, key = { it.resolvedId() }) { t ->
                Surface(
                    onClick = { onOpen(t.resolvedId()) },
                    scale = ClickableSurfaceDefaults.scale(focusedScale = 1.1f),
                    modifier = Modifier.width(140.dp),
                ) {
                    Column(Modifier.padding(8.dp)) {
                        AsyncImage(
                            model = t.resolvedPoster(),
                            contentDescription = t.resolvedName(),
                            modifier = Modifier.height(180.dp).width(120.dp),
                            contentScale = ContentScale.Crop,
                        )
                        Text(t.resolvedName())
                    }
                }
            }
        }
    }
}
