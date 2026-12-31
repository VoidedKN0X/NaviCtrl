package com.vknxworks.navictrl.ui.playlists

import com.vknxworks.navictrl.ui.components.linesAt
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.outlined.Radio
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vknxworks.navictrl.R
import com.vknxworks.navictrl.container
import com.vknxworks.navictrl.data.api.RadioStation
import com.vknxworks.navictrl.data.api.Song
import com.vknxworks.navictrl.data.api.radioStations
import com.vknxworks.navictrl.ui.components.LoadContent
import com.vknxworks.navictrl.ui.components.MessageView
import com.vknxworks.navictrl.ui.components.ScreenTopBar
import com.vknxworks.navictrl.ui.components.rememberLoader
import com.vknxworks.navictrl.ui.components.topDivider
import com.vknxworks.navictrl.ui.theme.CtrlColors
import com.vknxworks.navictrl.ui.theme.CtrlShapes
import com.vknxworks.navictrl.ui.theme.CtrlType
import com.vknxworks.navictrl.ui.theme.Gutter
import com.vknxworks.navictrl.ui.theme.pulseBackground

/** The internet radio stations on your server's list; tap one to listen. */
@Composable
fun StationsScreen() {
    val c = LocalContext.current.container
    val loader = rememberLoader("stations") { c.api.radioStations().sortedBy { it.name.lowercase() } }
    val playing by c.music.currentId.collectAsStateWithLifecycle()
    Scaffold(
        modifier = Modifier.pulseBackground(),
        contentWindowInsets = WindowInsets(0),
        containerColor = Color.Transparent, contentColor = MaterialTheme.colorScheme.onBackground,
        topBar = { ScreenTopBar(stringResource(R.string.radio)) },
    ) { padding ->
        LoadContent(loader, Modifier.padding(padding)) { list ->
            if (list.isEmpty()) {
                Box(Modifier.padding(padding).fillMaxSize()) {
                    MessageView(Icons.Outlined.Radio, stringResource(R.string.radio_none), stringResource(R.string.radio_none_body))
                }
            } else {
                LazyColumn(Modifier.padding(padding).fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
                    items(list, key = { it.id }) { s -> StationRow(s, playing == Song.RADIO_PREFIX + s.id) { c.music.playStation(s) } }
                    item(key = "note") {
                        Text(
                            stringResource(R.string.radio_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = CtrlColors.Muted,
                            modifier = Modifier.navigationBarsPadding().padding(horizontal = Gutter, vertical = 16.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StationRow(s: RadioStation, playing: Boolean, onClick: () -> Unit) {
    val host = android.net.Uri.parse(s.streamUrl).host.orEmpty()
    val plain = s.streamUrl.startsWith("http://", ignoreCase = true)
    Row(
        Modifier.fillMaxWidth().topDivider().clickable(onClick = onClick).padding(horizontal = Gutter, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(48.dp).clip(CtrlShapes.Art).background(CtrlColors.Raised), contentAlignment = Alignment.Center) {
            Icon(if (playing) Icons.Filled.GraphicEq else Icons.Outlined.Radio, null, Modifier.size(22.dp), tint = if (playing) CtrlColors.AccentText else CtrlColors.Text)
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                s.name.ifBlank { host },
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = if (playing) CtrlColors.AccentText else CtrlColors.Text,
                maxLines = 2, overflow = TextOverflow.Ellipsis,
            )
            Text(
                if (plain) "$host  ·  " + stringResource(R.string.radio_not_encrypted) else host,
                style = CtrlType.Mono, color = CtrlColors.Muted, maxLines = linesAt(1), overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
