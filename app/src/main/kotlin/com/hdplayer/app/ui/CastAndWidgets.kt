package com.hdplayer.app.ui

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBackIos
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.hdplayer.app.widgets.MediumPlayerWidgetProvider
import com.hdplayer.app.widgets.RecentVideoWidgetProvider
import com.hdplayer.app.widgets.SearchWidgetProvider
import com.hdplayer.app.widgets.SmallPlayerWidgetProvider
import com.hdplayer.core.ui.components.GlassWindowEffect
import com.hdplayer.core.ui.components.HdNavBar

/** Opens the first settings screen from [actions] that this phone has. */
private fun openSettings(context: Context, vararg actions: Intent) {
    val opened = actions.any { intent ->
        runCatching { context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess
    }
    if (!opened) Toast.makeText(context, "This setting is not available on this device", Toast.LENGTH_SHORT).show()
}

/** "Before you cast": get both devices on one network before opening the system cast picker. */
@Composable
fun CastIntroDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    Dialog(onDismissRequest = onDismiss) {
        GlassWindowEffect()
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.96f),
            contentColor = MaterialTheme.colorScheme.onSurface,
        ) {
            Box {
                IconButton(onClick = onDismiss, modifier = Modifier.align(Alignment.TopEnd).padding(4.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close")
                }
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("Before you cast", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "Make sure your phone and cast device are on the same Wi-Fi, or connect the cast device to your phone's hotspot.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(24.dp))
                    Button(
                        onClick = { openSettings(context, Intent(android.provider.Settings.ACTION_WIFI_SETTINGS)) },
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        shape = CircleShape,
                    ) { Text("Connect to Wi-Fi") }
                    Spacer(Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = {
                            openSettings(
                                context,
                                Intent().setClassName("com.android.settings", "com.android.settings.TetherSettings"),
                                Intent(android.provider.Settings.ACTION_WIRELESS_SETTINGS),
                            )
                        },
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                    ) { Text("Turn on hotspot") }
                    Spacer(Modifier.height(8.dp))
                    TextButton(
                        onClick = {
                            onDismiss()
                            openSettings(
                                context,
                                Intent(android.provider.Settings.ACTION_CAST_SETTINGS),
                                Intent("android.settings.WIFI_DISPLAY_SETTINGS"),
                            )
                        },
                    ) { Text("Already connected") }
                }
            }
        }
    }
}

private class WidgetOption(val name: String, val size: String, val provider: Class<*>)

/** Lists the app's home-screen widgets with an Add button for each. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WidgetsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val options = listOf(
        WidgetOption("Mini", "2 × 1", SmallPlayerWidgetProvider::class.java),
        WidgetOption("Standard", "4 × 1", MediumPlayerWidgetProvider::class.java),
        WidgetOption("Search", "4 × 2", SearchWidgetProvider::class.java),
        WidgetOption("Recent", "3 × 1", RecentVideoWidgetProvider::class.java),
    )
    Scaffold(
        topBar = {
            HdNavBar(
                title = { Text("Widgets") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBackIos, contentDescription = "Back") }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Text(
                    "Add widgets to your home screen for quick access and control of the player.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            items(options) { option ->
                Row(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainer).padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { WidgetPreview(option.name) }
                    Spacer(Modifier.width(16.dp))
                    Column {
                        Text(option.name, style = MaterialTheme.typography.titleMedium)
                        Text("Size: ${option.size} cells", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(8.dp))
                        Button(onClick = { pinWidget(context, option.provider) }, shape = CircleShape) { Text("Add") }
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

private fun pinWidget(context: Context, provider: Class<*>) {
    val requested = Build.VERSION.SDK_INT >= 26 && runCatching {
        val manager = AppWidgetManager.getInstance(context)
        manager.isRequestPinAppWidgetSupported &&
            manager.requestPinAppWidget(ComponentName(context, provider), null, null)
    }.getOrDefault(false)
    if (!requested) {
        Toast.makeText(context, "Long-press your home screen, then pick Widgets → HD Player", Toast.LENGTH_LONG).show()
    }
}

@Composable
private fun WidgetPreview(name: String) {
    Column(
        modifier = Modifier.clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceContainerHighest).padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        when (name) {
            "Search" -> {
                Icon(Icons.Rounded.Search, contentDescription = null)
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Icon(Icons.Rounded.VideoLibrary, contentDescription = null)
                    Icon(Icons.Rounded.MusicNote, contentDescription = null)
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                }
            }
            "Recent" -> {
                Text("RECENT VIDEO", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                Icon(Icons.Rounded.VideoLibrary, contentDescription = null, modifier = Modifier.size(32.dp))
            }
            else -> {
                Text("HD Player", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Rounded.SkipPrevious, contentDescription = null)
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                    Icon(Icons.Rounded.SkipNext, contentDescription = null)
                }
            }
        }
    }
}
