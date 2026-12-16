package inc.trilokia.publishly.kit.sample

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import inc.trilokia.publishly.kit.compose.DropCard
import inc.trilokia.publishly.kit.compose.DropChip
import inc.trilokia.publishly.kit.compose.DropPart
import inc.trilokia.publishly.kit.compose.DropSettings
import inc.trilokia.publishly.kit.compose.DropSheet
import inc.trilokia.publishly.kit.drops.DropCardView
import inc.trilokia.publishly.kit.drops.DropLinks
import inc.trilokia.publishly.kit.drops.DropSample
import inc.trilokia.publishly.kit.drops.Drops

/** What each sample shows, in the order people would see them. */
private val SAMPLES = listOf(
    null to "No drop",
    DropSample.IN_DAYS to "In days",
    DropSample.SOON to "In 2 minutes",
    DropSample.ANY_MINUTE to "Any minute",
    DropSample.STARTING to "Starting",
    DropSample.LIVE to "Live, link",
    DropSample.ENDING to "Live, no count",
    DropSample.LIVE_IN_APP to "Live, in the app",
    DropSample.BUSY to "Busy",
    DropSample.LAST_CODE_GONE to "Last code gone",
    DropSample.CLAIMED to "All claimed",
)

/**
 * Every state of a code drop: pick one, and the timer in the top bar, the Compose card, the View
 * card, a card drawn by the app and the settings rows all show it. The samples work in debug builds.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun DropsScreen(drops: Drops, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    var sample by remember { mutableStateOf(drops.sample) }
    // Comes up by itself, once per live drop
    DropSheet(drops)
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Code drops") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back") } },
                actions = { DropChip(drops, Modifier.padding(end = 12.dp)) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp, end = 16.dp, top = padding.calculateTopPadding() + 8.dp, bottom = padding.calculateBottomPadding() + 16.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SAMPLES.forEach { (which, label) ->
                        FilterChip(selected = sample == which, onClick = { drops.sample = which; sample = which }, label = { Text(label) })
                    }
                }
            }
            item { Labelled("DropCard") { DropCard(drops) } }
            item {
                // The same card for View apps, in the colours of SyncKitTheme
                Labelled("DropCardView") { AndroidView(factory = { DropCardView(it).apply { this.drops = drops } }, modifier = Modifier.fillMaxWidth()) }
            }
            item { Labelled("Drawn by the app") { DropCard(drops) { OwnCard(it) } } }
            item {
                Labelled("DropSettings") {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) { DropSettings(drops) }
                }
            }
            item {
                Labelled("communityLink()") {
                    // Read again with each state, so it can be seen to follow the drop
                    val shown by drops.state.collectAsStateWithLifecycle()
                    val link = remember(shown?.drop, shown?.state) { drops.communityLink() }
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                        ListItem(
                            modifier = Modifier.clickable(enabled = link != null) { link?.let { DropLinks.open(context, it) } },
                            headlineContent = { Text(link ?: "None: pick a sample") },
                            supportingContent = { Text("Your Community button. It follows the drop") },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        )
                    }
                }
            }
        }
    }
}

/** The content slot: the same drop, words and buttons in a look of the app's own. */
@Composable
private fun OwnCard(part: DropPart) {
    Row(
        Modifier.fillMaxWidth().border(2.dp, MaterialTheme.colorScheme.onSurface).clickable(onClick = part::openSheet).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(part.text.title.uppercase(), fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold)
            Text(part.text.line, fontFamily = FontFamily.Serif)
        }
        part.text.button?.let {
            Text(
                "[ $it ]",
                Modifier.clickable(onClick = part::press).padding(12.dp),
                fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun Labelled(name: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(name, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(start = 4.dp))
        content()
    }
}
