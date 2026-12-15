package com.redmcid.musicplayer.ui

import android.Manifest
import android.content.ComponentName
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.session.MediaController
import coil.compose.AsyncImage
import com.redmcid.musicplayer.R
import com.redmcid.musicplayer.data.AppPreferences
import com.redmcid.musicplayer.data.AudioRepository
import com.redmcid.musicplayer.data.PlayerSettings
import com.redmcid.musicplayer.data.Song
import com.redmcid.musicplayer.service.PlaybackService
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(controller: MediaController?) {
    val context = LocalContext.current
    val preferences = remember(context) { AppPreferences(context) }
    val settings by preferences.settings.collectAsState(initial = PlayerSettings())
    val selectedLanguage = androidx.appcompat.app.AppCompatDelegate.getApplicationLocales().toLanguageTags()
    val scope = rememberCoroutineScope()
    var songs by remember { mutableStateOf<List<Song>>(emptyList()) }
    var hasPermission by remember { mutableStateOf(hasAudioPermission(context)) }
    var showSettings by remember { mutableStateOf(false) }
    var showPlayer by remember { mutableStateOf(false) }
    var position by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableLongStateOf(0L) }
    var isPlaying by remember { mutableStateOf(false) }
    val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasPermission = granted
    }

    LaunchedEffect(hasPermission) {
        if (hasPermission) songs = AudioRepository(context).loadSongs()
    }
    LaunchedEffect(controller) {
        while (true) {
            if (controller != null) {
                position = controller.currentPosition.coerceAtLeast(0L)
                duration = controller.duration.takeIf { it > 0L } ?: 0L
                isPlaying = controller.isPlaying
            }
            delay(400)
        }
    }

    val currentSong = songs.firstOrNull { it.id.toString() == controller?.currentMediaItem?.mediaId }
    Scaffold(containerColor = MaterialTheme.colorScheme.background) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(horizontal = 22.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 24.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(stringResource(R.string.app_name), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    Text(stringResource(R.string.your_music), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                }
                IconButton(onClick = { showSettings = true }) {
                    Icon(Icons.Rounded.Settings, contentDescription = stringResource(R.string.settings))
                }
            }

            if (!hasPermission) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Rounded.Album, contentDescription = null, modifier = Modifier.size(58.dp), tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(16.dp))
                        Text(stringResource(R.string.permission_title), style = MaterialTheme.typography.titleLarge)
                        Text(stringResource(R.string.permission_message), modifier = Modifier.padding(vertical = 10.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Button(onClick = { permissionLauncher.launch(permission) }) { Text(stringResource(R.string.allow_access)) }
                    }
                }
            } else if (songs.isEmpty()) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Rounded.MusicNote, contentDescription = null, modifier = Modifier.size(56.dp), tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(16.dp))
                        Text(stringResource(R.string.no_songs), style = MaterialTheme.typography.titleLarge)
                        Text(stringResource(R.string.no_songs_hint), modifier = Modifier.padding(top = 6.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            } else {
                Text(
                    stringResource(R.string.track_count, songs.size),
                    modifier = Modifier.padding(bottom = 14.dp),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 18.dp)
                ) {
                    itemsIndexed(songs, key = { _, song -> song.id }) { index, song ->
                        SongRow(song, isCurrent = currentSong?.id == song.id, onClick = {
                            val mediaItems = songs.map { it.asMediaItem() }
                            controller?.setMediaItems(mediaItems, index, 0L)
                            controller?.prepare()
                            controller?.play()
                        })
                    }
                }
                AnimatedVisibility(
                    visible = currentSong != null && !showPlayer,
                    enter = fadeIn(spring(dampingRatio = Spring.DampingRatioLowBouncy)),
                    exit = fadeOut()
                ) {
                    currentSong?.let { song ->
                        MiniPlayerBar(
                            song = song,
                            playing = isPlaying,
                            onExpand = { showPlayer = true },
                            onToggle = { if (isPlaying) controller?.pause() else controller?.play() }
                        )
                    }
                }
            }
        }
    }

    if (showSettings) {
        SettingsDialog(
            settings = settings,
            selectedLanguage = selectedLanguage,
            onDismiss = { showSettings = false },
            onTheme = { scope.launch { preferences.setThemeMode(it) } },
            onPalette = { scope.launch { preferences.setPalette(it) } },
            onFlexMode = { scope.launch { preferences.setFlexMode(it) } },
            onDarkStart = { scope.launch { preferences.setDarkStartMinutes(it) } },
            onDarkEnd = { scope.launch { preferences.setDarkEndMinutes(it) } },
            onIcon = { icon ->
                setLauncherIcon(context, icon)
                scope.launch { preferences.setAppIcon(icon) }
            },
            onLanguage = { tag ->
                androidx.appcompat.app.AppCompatDelegate.setApplicationLocales(
                    androidx.core.os.LocaleListCompat.forLanguageTags(tag)
                )
            }
        )
    }
    if (showPlayer && currentSong != null) {
        NowPlayingSheet(
            song = currentSong,
            playing = isPlaying,
            position = position,
            duration = duration,
            onDismiss = { showPlayer = false },
            onToggle = { if (isPlaying) controller?.pause() else controller?.play() },
            onNext = { controller?.seekToNextMediaItem() },
            onPrevious = { controller?.seekToPreviousMediaItem() },
            onSeek = { controller?.seekTo(it) }
        )
    }
}

@Composable
private fun SongRow(song: Song, isCurrent: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
            .background(if (isCurrent) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerLow)
            .clickable(onClick = onClick).padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AlbumArtwork(song, Modifier.size(58.dp), 16.dp)
        Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
            Text(song.title, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold)
            Text(song.artist.ifBlank { stringResource(R.string.unknown_artist) }, maxLines = 1, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        }
        Text(formatTime(song.duration), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun AlbumArtwork(song: Song, modifier: Modifier = Modifier, radius: androidx.compose.ui.unit.Dp = 22.dp) {
    var hasArtwork by remember(song.artworkUri) { mutableStateOf(false) }
    Box(modifier.clip(RoundedCornerShape(radius)).background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
        AsyncImage(
            model = song.artworkUri,
            contentDescription = song.album.ifBlank { song.title },
            modifier = Modifier.fillMaxSize(),
            onSuccess = { hasArtwork = true }
        )
        if (!hasArtwork) {
            Icon(Icons.Rounded.MusicNote, contentDescription = null, modifier = Modifier.size(26.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f))
        }
    }
}

@Composable
private fun MiniPlayerBar(song: Song, playing: Boolean, onExpand: () -> Unit, onToggle: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp).clickable(onClick = onExpand),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 4.dp
    ) {
        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            AlbumArtwork(song, Modifier.size(48.dp), 15.dp)
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(song.title, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold)
                Text(song.artist, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = onToggle) {
                Icon(if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = stringResource(if (playing) R.string.pause else R.string.play))
            }
        }
    }
}

@Composable
private fun SettingsDialog(
    settings: PlayerSettings,
    selectedLanguage: String,
    onDismiss: () -> Unit,
    onTheme: (String) -> Unit,
    onPalette: (String) -> Unit,
    onFlexMode: (Boolean) -> Unit,
    onDarkStart: (Int) -> Unit,
    onDarkEnd: (Int) -> Unit,
    onIcon: (String) -> Unit,
    onLanguage: (String) -> Unit
) {
    var showStartPicker by remember { mutableStateOf(false) }
    var showEndPicker by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.display_settings)) },
        text = {
            LazyColumn {
                item { SettingGroupTitle(stringResource(R.string.theme_mode)) }
                item { ChoiceRow(stringResource(R.string.system_default), settings.themeMode == "system") { onTheme("system") } }
                item { ChoiceRow(stringResource(R.string.light), settings.themeMode == "light") { onTheme("light") } }
                item { ChoiceRow(stringResource(R.string.dark), settings.themeMode == "dark") { onTheme("dark") } }
                item { ChoiceRow(stringResource(R.string.auto_dark_mode), settings.themeMode == "auto") { onTheme("auto") } }
                if (settings.themeMode == "auto") {
                    item {
                        SettingToggleRow(
                            title = stringResource(R.string.flex_mode),
                            description = stringResource(R.string.flex_mode_description),
                            checked = settings.flexMode,
                            onCheckedChange = onFlexMode
                        )
                    }
                    if (settings.flexMode) {
                        item {
                            SettingTimeRow(
                                label = stringResource(R.string.start_time),
                                minutes = settings.darkStartMinutes,
                                onClick = { showStartPicker = true }
                            )
                        }
                        item {
                            SettingTimeRow(
                                label = stringResource(R.string.end_time),
                                minutes = settings.darkEndMinutes,
                                onClick = { showEndPicker = true }
                            )
                        }
                    }
                }
                item { SettingGroupTitle(stringResource(R.string.color_palette)) }
                item { ChoiceRow(stringResource(R.string.palette_blue), settings.palette == "blue") { onPalette("blue") } }
                item { ChoiceRow(stringResource(R.string.palette_red), settings.palette == "red") { onPalette("red") } }
                item { ChoiceRow(stringResource(R.string.palette_green), settings.palette == "green") { onPalette("green") } }
                item { ChoiceRow(stringResource(R.string.palette_mono), settings.palette == "mono") { onPalette("mono") } }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    item { ChoiceRow(stringResource(R.string.dynamic_color), settings.palette == "dynamic") { onPalette("dynamic") } }
                }
                item { SettingGroupTitle(stringResource(R.string.app_icon)) }
                item { ChoiceRow(stringResource(R.string.icon_blue), settings.appIcon == "blue") { onIcon("blue") } }
                item { ChoiceRow(stringResource(R.string.icon_red), settings.appIcon == "red") { onIcon("red") } }
                item { ChoiceRow(stringResource(R.string.icon_green), settings.appIcon == "green") { onIcon("green") } }
                item { ChoiceRow(stringResource(R.string.icon_mono), settings.appIcon == "mono") { onIcon("mono") } }
                item { ChoiceRow(stringResource(R.string.icon_dynamic), settings.appIcon == "dynamic") { onIcon("dynamic") } }
                item { SettingGroupTitle(stringResource(R.string.language)) }
                item { ChoiceRow(stringResource(R.string.system_default), selectedLanguage.isBlank()) { onLanguage("") } }
                item { ChoiceRow(stringResource(R.string.language_english), selectedLanguage == "en") { onLanguage("en") } }
                item { ChoiceRow(stringResource(R.string.language_indonesian), selectedLanguage == "in") { onLanguage("in") } }
                item { ChoiceRow(stringResource(R.string.language_malay), selectedLanguage == "ms") { onLanguage("ms") } }
                item { ChoiceRow(stringResource(R.string.language_japanese), selectedLanguage == "ja") { onLanguage("ja") } }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.done)) } }
    )
    if (showStartPicker) {
        ScheduleTimeDialog(
            title = stringResource(R.string.start_time),
            initialMinutes = settings.darkStartMinutes,
            onDismiss = { showStartPicker = false },
            onConfirm = {
                onDarkStart(it)
                showStartPicker = false
            }
        )
    }
    if (showEndPicker) {
        ScheduleTimeDialog(
            title = stringResource(R.string.end_time),
            initialMinutes = settings.darkEndMinutes,
            onDismiss = { showEndPicker = false },
            onConfirm = {
                onDarkEnd(it)
                showEndPicker = false
            }
        )
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        Modifier.fillMaxWidth().clickable { onCheckedChange(!checked) }.padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f).padding(end = 8.dp)) {
            Text(title)
            Text(description, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SettingTimeRow(label: String, minutes: Int, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(start = 16.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label)
        TextButton(onClick = onClick) {
            Text("%02d:%02d".format(java.util.Locale.ROOT, minutes / 60, minutes % 60))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ScheduleTimeDialog(
    title: String,
    initialMinutes: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    val state = rememberTimePickerState(
        initialHour = initialMinutes / 60,
        initialMinute = initialMinutes % 60,
        is24Hour = true
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { TimePicker(state = state) },
        confirmButton = {
            TextButton(onClick = { onConfirm(state.hour * 60 + state.minute) }) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}

@Composable
private fun SettingGroupTitle(title: String) {
    Text(title, modifier = Modifier.padding(top = 12.dp, bottom = 4.dp), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleSmall)
}

@Composable
private fun ChoiceRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        RadioButton(selected = selected, onClick = onClick)
        Text(label, modifier = Modifier.padding(start = 4.dp))
    }
}

private fun Song.asMediaItem(): MediaItem = MediaItem.Builder()
    .setMediaId(id.toString())
    .setUri(uri)
    .setMediaMetadata(
        MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(artist)
            .setAlbumTitle(album)
            .setArtworkUri(artworkUri)
            .build()
    )
    .build()

private fun hasAudioPermission(context: android.content.Context): Boolean {
    val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }
    return ContextCompat.checkSelfPermission(
        context,
        permission
    ) == PackageManager.PERMISSION_GRANTED
}

private fun setLauncherIcon(context: android.content.Context, icon: String) {
    val aliases = mapOf(
        "blue" to "IconBlue",
        "red" to "IconRed",
        "green" to "IconGreen",
        "mono" to "IconMonochrome",
        "dynamic" to "IconDynamic"
    )
    val packageManager = context.packageManager
    aliases.forEach { (key, name) ->
        packageManager.setComponentEnabledSetting(
            ComponentName(context, "com.redmcid.musicplayer.$name"),
            if (key == icon) PackageManager.COMPONENT_ENABLED_STATE_ENABLED else PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
            PackageManager.DONT_KILL_APP
        )
    }
}

private fun formatTime(duration: Long): String {
    val seconds = duration / 1000
    return "%d:%02d".format(seconds / 60, seconds % 60)
}
