package com.rexinsta.android.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.rexinsta.android.core.filter.FeedFilterEngine
import com.rexinsta.android.core.gallery.PrivateGalleryStore
import com.rexinsta.android.core.mc.ParamsMapParser
import com.rexinsta.android.core.prefs.RexPrefs
import com.rexinsta.android.core.theme.FontsourceClient
import com.rexinsta.android.core.theme.ThemePresetManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

data class ToggleItem(
    val section: String,
    val key: String,
    val title: String,
    val subtitle: String
)

class SettingsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = RexPrefs.modulePrefs(this)

        val allItems = listOf(
            // Instagram (General, Feed, Declutter)
            ToggleItem("Instagram", RexPrefs.HIDE_FEED_ADS, "Hide Feed Ads", "Filter sponsored posts from Home feed"),
            ToggleItem("Instagram", RexPrefs.HIDE_STORY_ADS, "Hide Story Ads", "Skip sponsored story cards"),
            ToggleItem("Instagram", RexPrefs.HIDE_REELS_ADS, "Hide Reels Ads", "Filter sponsored reels"),
            ToggleItem("Instagram", RexPrefs.HIDE_EXPLORE_ADS, "Hide Explore Ads", "Filter sponsored Explore tiles"),
            ToggleItem("Instagram", RexPrefs.HIDE_SUGGESTED_POSTS, "Hide Suggested Posts", "Remove suggested-for-you units"),
            ToggleItem("Instagram", RexPrefs.HIDE_META_AI, "Hide Meta AI & Muse", "Remove Meta AI prompts and Muse cards"),
            ToggleItem("Instagram", RexPrefs.HIDE_SURVEYS_UPSELLS, "Hide Surveys & Upsells", "Remove surveys and upsell overlays"),
            ToggleItem("Instagram", RexPrefs.FILTER_AI_POSTS, "Filter AI-Labeled Posts", "Hide posts labeled as AI-generated"),
            ToggleItem("Instagram", RexPrefs.FILTER_PAID_PARTNERSHIPS, "Filter Paid Partnerships", "Hide branded content posts"),
            ToggleItem("Instagram", RexPrefs.HIDE_WATCHED_STORIES, "Hide Watched Stories", "Remove already-seen stories from tray"),
            ToggleItem("Instagram", RexPrefs.CLOSE_FRIENDS_STORIES_ONLY, "Close Friends Stories Only", "Show only Close Friends in story tray"),
            ToggleItem("Instagram", RexPrefs.KEEP_MY_PLACE, "Keep My Place", "Prevent hot-start refresh from jumping back to Home"),
            ToggleItem("Instagram", RexPrefs.CLEAN_SHARED_LINKS, "Clean Shared Links", "Strip l.instagram.com, igsh, fbclid & UTM params"),
            ToggleItem("Instagram", RexPrefs.UNLIMITED_ACCOUNTS, "Unlimited Accounts", "Bypass Instagram's logged-in account limit"),

            // Reels & Media Quality
            ToggleItem("Reels & Media", RexPrefs.MAX_VIDEO_QUALITY, "Max Video Quality (DASH)", "Force highest-bitrate DASH representation"),
            ToggleItem("Reels & Media", RexPrefs.MAX_PHOTO_QUALITY, "Max Photo Quality", "Load full-resolution photos on any network"),
            ToggleItem("Reels & Media", RexPrefs.PLAY_MUTED_AUDIO, "Play Region-Muted Audio", "Play songs Instagram mutes in your region"),
            ToggleItem("Reels & Media", RexPrefs.START_VIDEOS_WITH_SOUND, "Start Videos With Sound", "Always unmute videos on start"),
            ToggleItem("Reels & Media", RexPrefs.SILENT_CAMERA_SHUTTER, "Silent Camera Shutter", "Silence camera shutter sound"),
            ToggleItem("Reels & Media", RexPrefs.REELS_AUTO_SCROLL, "Reels Auto-Scroll", "Auto-advance reels, skipping ads & photos"),
            ToggleItem("Reels & Media", RexPrefs.REELS_PLAYBACK_PANEL, "Reels Playback Panel", "Show speed, seek, brightness, volume & PiP panel"),
            ToggleItem("Reels & Media", RexPrefs.DISABLE_AUTOPLAY, "Disable Video Autoplay", "Stop feed videos from auto-playing"),

            // Privacy & Control
            ToggleItem("Privacy & Control", RexPrefs.GHOST_MODE, "Ghost Mode", "Hide story views, DM seen & typing at once"),
            ToggleItem("Privacy & Control", RexPrefs.STORY_MANUAL_MARK_SEEN, "Manual Story Mark Seen", "Keep stories unseen until you tap Mark Seen"),
            ToggleItem("Privacy & Control", RexPrefs.DM_LOCAL_SEEN_ONLY, "Local DM Seen Only", "Read chats on-device without sending seen receipts"),
            ToggleItem("Privacy & Control", RexPrefs.DM_HIDE_TYPING, "Hide Typing Indicator", "Prevent sending typing status in DMs"),
            ToggleItem("Privacy & Control", RexPrefs.STORY_MUSIC_45S, "45s Story Music", "Unlock extended story music duration picker"),
            ToggleItem("Privacy & Control", RexPrefs.GIPHY_LINK_PASTE, "Giphy Link Paste & Pinned GIFs", "Paste Giphy links in GIF search & pin favorites"),
            ToggleItem("Privacy & Control", RexPrefs.CONFIRM_LIKES, "Confirm Likes", "Ask or start undo timer before liking"),
            ToggleItem("Privacy & Control", RexPrefs.CONFIRM_FOLLOWS, "Confirm Follows", "Ask or start undo timer before following"),
            ToggleItem("Privacy & Control", RexPrefs.CONFIRM_USE_UNDO_TIMER, "Use Countdown Undo Timer", "3-second undo dialog instead of confirm alert"),

            // Look & Feel
            ToggleItem("Look & Feel", RexPrefs.OLED_DARK_THEME, "OLED Pure Black Theme", "True black backgrounds across tabs"),
            ToggleItem("Look & Feel", RexPrefs.HIDE_REELS_TAB, "Hide Reels Tab", "Remove Reels from bottom navigation"),
            ToggleItem("Look & Feel", RexPrefs.HIDE_EXPLORE_TAB, "Hide Explore Tab", "Remove Explore from bottom navigation"),
            ToggleItem("Look & Feel", RexPrefs.NOTIFICATION_PILL_ENABLED, "Notification Pill", "Show RexInsta floating status pill"),
            ToggleItem("Look & Feel", RexPrefs.FOLLOWS_YOU_BACK_BADGE, "Follows-You-Back Badge", "Show indicator on profiles"),
            ToggleItem("Look & Feel", RexPrefs.FULL_EXACT_COUNTS, "Full Exact Counts", "Display exact follower/like numbers"),
            ToggleItem("Look & Feel", RexPrefs.MESSAGES_ONLY_MODE, "Messages-Only Mode", "Hide non-DM tabs"),

            // Feature Lab & App
            ToggleItem("Feature Lab & App", RexPrefs.FEATURE_LAB_ENABLED, "Enable MobileConfig Feature Lab", "Apply live MobileConfig overrides via MobileConfigOverridesTableHolder"),
            ToggleItem("Feature Lab & App", "unlock_ig_dev_options", "Unlock IG Developer Options", "Enable Instagram's hidden internal Developer Options & Quick Experiments"),
            ToggleItem("Feature Lab & App", "block_analytics", "Block Analytics & Telemetry", "Drop Falco, Loom & logging_client_events tracking beacons"),
            ToggleItem("Feature Lab & App", "long_press_search_rex_menu", "Long-Press Search Tab → RexInsta", "Open RexInsta Quick Shortcuts by holding the Explore/Search tab"),
            ToggleItem("Feature Lab & App", RexPrefs.BIOMETRIC_APP_LOCK, "Biometric App Lock", "Require fingerprint/face/PIN unlock on launch"),
            ToggleItem("Feature Lab & App", RexPrefs.SAFE_MODE_ONCE, "Safe Mode (Disable All Hooks)", "Launch Instagram cleanly without RexInsta")
        )

        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                var selectedTab by remember { mutableIntStateOf(0) }

                Scaffold(
                    topBar = {
                        @OptIn(ExperimentalMaterial3Api::class)
                        TopAppBar(title = { Text("RexInsta · IG 458+") })
                    },
                    bottomBar = {
                        NavigationBar {
                            NavigationBarItem(
                                selected = selectedTab == 0,
                                onClick = { selectedTab = 0 },
                                icon = { Icon(Icons.Default.Settings, contentDescription = "Settings") },
                                label = { Text("Settings") }
                            )
                            NavigationBarItem(
                                selected = selectedTab == 1,
                                onClick = { selectedTab = 1 },
                                icon = { Icon(Icons.Default.Palette, contentDescription = "Themes") },
                                label = { Text("Themes") }
                            )
                            NavigationBarItem(
                                selected = selectedTab == 2,
                                onClick = { selectedTab = 2 },
                                icon = { Icon(Icons.Default.Science, contentDescription = "Feature Lab") },
                                label = { Text("Lab") }
                            )
                            NavigationBarItem(
                                selected = selectedTab == 3,
                                onClick = { selectedTab = 3 },
                                icon = { Icon(Icons.Default.Backup, contentDescription = "Backup") },
                                label = { Text("Backup") }
                            )
                        }
                    }
                ) { padding ->
                    Box(modifier = Modifier.fillMaxSize().padding(padding)) {
                        when (selectedTab) {
                            0 -> SettingsListTab(allItems, prefs)
                            1 -> ThemesAndGalleryTab(this@SettingsActivity)
                            2 -> FeatureLabTab(this@SettingsActivity, prefs)
                            3 -> BackupTab(this@SettingsActivity)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsListTab(
    allItems: List<ToggleItem>,
    prefs: android.content.SharedPreferences
) {
    var query by remember { mutableStateOf("") }
    val stateMap = remember {
        mutableStateMapOf<String, Boolean>().apply {
            for (it in allItems) this[it.key] = prefs.getBoolean(it.key, false)
        }
    }
    val filtered = remember(query) {
        if (query.isBlank()) allItems
        else allItems.filter {
            it.title.contains(query, ignoreCase = true) ||
                it.subtitle.contains(query, ignoreCase = true) ||
                it.section.contains(query, ignoreCase = true)
        }
    }
    val grouped = remember(filtered) { filtered.groupBy { it.section } }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            label = { Text("Search settings...") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
        )
        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxSize()) {
            grouped.forEach { (section, itemsInSection) ->
                item(key = "hdr_$section") {
                    Text(
                        text = section,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 12.dp, bottom = 4.dp)
                    )
                }
                items(itemsInSection, key = { it.key }) { item ->
                    val checked = stateMap[item.key] ?: false
                    Surface(
                        tonalElevation = 2.dp,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.title, style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    item.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = checked,
                                onCheckedChange = { v ->
                                    stateMap[item.key] = v
                                    prefs.edit().putBoolean(item.key, v).apply()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemesAndGalleryTab(context: Context) {
    val scope = rememberCoroutineScope()
    val presets = remember { ThemePresetManager.builtInPresets() }
    val galleryCount = remember { PrivateGalleryStore.listItems(context).size }
    val todayStats = remember { FeedFilterEngine.getTodayStats() }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Text("Theme Presets", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
        }
        items(presets) { p ->
            Surface(tonalElevation = 2.dp, shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().padding(14.dp)
                ) {
                    Text(p.name, modifier = Modifier.weight(1f))
                    Button(onClick = {
                        ThemePresetManager.saveActivePreset(context, p)
                        Toast.makeText(context, "Applied ${p.name}", Toast.LENGTH_SHORT).show()
                    }) { Text("Apply") }
                }
            }
        }
        item {
            Text("Custom Fonts (Fontsource)", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
        }
        items(FontsourceClient.POPULAR_FONTS) { (slug, label) ->
            Surface(tonalElevation = 2.dp, shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().padding(14.dp)
                ) {
                    Text(label, modifier = Modifier.weight(1f))
                    OutlinedButton(onClick = {
                        scope.launch {
                            val f = withContext(Dispatchers.IO) { FontsourceClient.downloadAndActivate(context, slug) }
                            Toast.makeText(
                                context,
                                if (f != null) "Installed $label" else "Download failed",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }) { Text("Install") }
                }
            }
        }
        item {
            Surface(tonalElevation = 2.dp, shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("Private Gallery: $galleryCount saved items", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        "Declutter Today: ${if (todayStats.isEmpty()) "0 items filtered yet" else todayStats.toString()}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun FeatureLabTab(context: Context, prefs: android.content.SharedPreferences) {
    var pidInput by remember { mutableStateOf("") }
    var valInput by remember { mutableStateOf("true") }
    var searchConfig by remember { mutableStateOf("") }
    var overridesRaw by remember {
        mutableStateOf(prefs.getString(RexPrefs.FEATURE_LAB_OVERRIDES_JSON, "{}") ?: "{}")
    }
    val configs = remember { ParamsMapParser.loadFromInstagramAssets(context) }
    val matchingConfigs = remember(searchConfig, configs) {
        if (searchConfig.isBlank()) configs.take(20)
        else configs.filter { it.configId.toString().contains(searchConfig) || it.hexKey.contains(searchConfig, true) }.take(30)
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            "MobileConfig Feature Lab (${configs.size} config groups from params_map.txt)",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = pidInput,
                onValueChange = { pidInput = it },
                label = { Text("Param ID (long)") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = valInput,
                onValueChange = { valInput = it },
                label = { Text("Value") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }
        Button(
            onClick = {
                val pid = pidInput.trim().toLongOrNull()
                if (pid == null) {
                    Toast.makeText(context, "Enter a numeric Param ID", Toast.LENGTH_SHORT).show()
                    return@Button
                }
                val obj = try { JSONObject(overridesRaw) } catch (_: Throwable) { JSONObject() }
                val trimmed = valInput.trim()
                when {
                    trimmed.equals("true", true) -> obj.put(pid.toString(), true)
                    trimmed.equals("false", true) -> obj.put(pid.toString(), false)
                    trimmed.toLongOrNull() != null -> obj.put(pid.toString(), trimmed.toLong())
                    trimmed.toDoubleOrNull() != null -> obj.put(pid.toString(), trimmed.toDouble())
                    else -> obj.put(pid.toString(), trimmed)
                }
                overridesRaw = obj.toString(2)
                prefs.edit()
                    .putBoolean(RexPrefs.FEATURE_LAB_ENABLED, true)
                    .putString(RexPrefs.FEATURE_LAB_OVERRIDES_JSON, overridesRaw)
                    .apply()
                Toast.makeText(context, "Saved override for $pid", Toast.LENGTH_SHORT).show()
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Add / Update Override") }

        OutlinedTextField(
            value = searchConfig,
            onValueChange = { searchConfig = it },
            label = { Text("Search config ID / hex key...") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
            items(matchingConfigs) { c ->
                Surface(tonalElevation = 1.dp, shape = MaterialTheme.shapes.small, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "Config #${c.configId} (${c.hexKey}) · ${c.paramSlots.size} slots",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun BackupTab(context: Context) {
    var password by remember { mutableStateOf("") }
    var backupText by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Backup & Restore (Optional AES-256-GCM)", style = MaterialTheme.typography.titleSmall)
        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Password (leave blank for plain JSON)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = {
                    backupText = RexPrefs.exportBackup(context, password.ifBlank { null })
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText("RexInsta Backup", backupText))
                    Toast.makeText(context, "Exported & copied to clipboard", Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.weight(1f)
            ) { Text("Export") }
            OutlinedButton(
                onClick = {
                    val ok = try {
                        RexPrefs.importBackup(context, backupText, password.ifBlank { null })
                    } catch (_: Throwable) { false }
                    Toast.makeText(context, if (ok) "Backup restored!" else "Restore failed (check JSON/password)", Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.weight(1f)
            ) { Text("Import") }
        }
        OutlinedTextField(
            value = backupText,
            onValueChange = { backupText = it },
            label = { Text("Backup JSON payload") },
            modifier = Modifier.fillMaxWidth().weight(1f)
        )
    }
}
