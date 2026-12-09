package re.ekho.gaming.astrastack.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.rounded.SystemUpdate
import re.ekho.gaming.core.audio.MusicPackUiState
import re.ekho.gaming.core.audio.MusicPlaybackState
import re.ekho.gaming.core.data.ControlMode
import re.ekho.gaming.core.hub.HubSharedAudioState
import re.ekho.gaming.astrastack.data.AstraStackProgress
import re.ekho.gaming.core.ui.components.AnimatedThemeBackground
import re.ekho.gaming.core.ui.components.ErgonomicBottomBackBar
import re.ekho.gaming.core.ui.components.SfxIcon
import re.ekho.gaming.core.ui.theme.DangerRed
import re.ekho.gaming.core.ui.theme.GameTheme
import re.ekho.gaming.core.ui.theme.SoundTimbre
import java.util.Locale

@Composable
fun SettingsScreen(
    theme: GameTheme,
    progress: AstraStackProgress,
    sharedAudio: HubSharedAudioState = HubSharedAudioState(),
    appVersionName: String = "1.0.0",
    isTiltAvailable: Boolean,
    onToggleSound: () -> Unit,
    onToggleMusic: () -> Unit = {},
    musicState: MusicPlaybackState = MusicPlaybackState(),
    onPreviousMusic: () -> Unit = {},
    onNextMusic: () -> Unit = {},
    onSetMusicVolume: (Float) -> Unit = {},
    onSetSoundVolume: (Float) -> Unit = {},
    onPreviewSfxVolume: () -> Unit = {},
    musicPackState: MusicPackUiState = MusicPackUiState.NotInstalled(bundledCount = 15),
    onDownloadMusicPack: () -> Unit = {},
    onCancelMusicPackDownload: () -> Unit = {},
    onDeleteMusicPack: () -> Unit = {},
    onToggleHaptics: () -> Unit,
    onToggleScreenShake: () -> Unit,
    onSetSensitivity: (Float) -> Unit,
    onSetControlMode: (ControlMode) -> Unit,
    onSetTiltSensitivity: (Float) -> Unit,
    onSetSoundPackOverride: (SoundTimbre?) -> Unit,
    onPreviewSound: (SoundTimbre) -> Unit,
    onSetUnlockAllThemes: (Boolean) -> Unit,
    onResetProgress: () -> Unit,
    isCheckingUpdate: Boolean = false,
    onCheckUpdate: () -> Unit = {},
    onOpenTutorial: () -> Unit = {},
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    var showResetConfirm by remember { mutableStateOf(false) }
    var showDeletePackConfirm by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedThemeBackground(theme = theme)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .displayCutoutPadding()
                .navigationBarsPadding()
                .widthIn(max = 600.dp)
                .align(Alignment.Center)
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 10.dp)
        ) {
            Text(
                text = "RÉGLAGES",
                style = MaterialTheme.typography.headlineMedium,
                color = theme.textPrimary
            )

            Spacer(modifier = Modifier.height(12.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
            ) {

            // Control Mode Card (Touch vs Tilt)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = theme.surfaceCard,
                border = BorderStroke(1.dp, theme.cardBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Mode de contrôle des pièces",
                        style = MaterialTheme.typography.titleMedium,
                        color = theme.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Choisissez entre les gestes tactiles + boutons ou l'inclinaison du téléphone",
                        style = MaterialTheme.typography.bodyMedium,
                        color = theme.textSecondary
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ControlModeOptionCard(
                            icon = Icons.Rounded.TouchApp,
                            title = "Tactile",
                            subtitle = "Glisser & boutons",
                            selected = progress.controlMode == ControlMode.TOUCH,
                            enabled = true,
                            accent = theme.accentPrimary,
                            theme = theme,
                            onClick = { onSetControlMode(ControlMode.TOUCH) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("control_mode_touch")
                        )
                        ControlModeOptionCard(
                            icon = Icons.Rounded.ScreenRotation,
                            title = "Inclinaison",
                            subtitle = if (isTiltAvailable) "Pencher l'appareil" else "Capteur absent",
                            selected = progress.controlMode == ControlMode.TILT,
                            enabled = isTiltAvailable,
                            accent = theme.accentSecondary,
                            theme = theme,
                            onClick = { if (isTiltAvailable) onSetControlMode(ControlMode.TILT) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("control_mode_tilt")
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    if (progress.controlMode == ControlMode.TILT) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Sensibilité d'inclinaison",
                                style = MaterialTheme.typography.titleMedium,
                                color = theme.textPrimary
                            )
                            Text(
                                text = "${(progress.tiltSensitivity * 100).toInt()}%",
                                style = MaterialTheme.typography.labelLarge,
                                color = theme.accentSecondary
                            )
                        }
                        Slider(
                            value = progress.tiltSensitivity,
                            onValueChange = onSetTiltSensitivity,
                            valueRange = 0.6f..1.8f,
                            colors = SliderDefaults.colors(
                                thumbColor = theme.accentSecondary,
                                activeTrackColor = theme.accentSecondary
                            )
                        )
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Sensibilité tactile",
                                style = MaterialTheme.typography.titleMedium,
                                color = theme.textPrimary
                            )
                            Text(
                                text = "${(progress.touchSensitivity * 100).toInt()}%",
                                style = MaterialTheme.typography.labelLarge,
                                color = theme.accentPrimary
                            )
                        }
                        Slider(
                            value = progress.touchSensitivity,
                            onValueChange = onSetSensitivity,
                            valueRange = 0.75f..1.5f,
                            colors = SliderDefaults.colors(
                                thumbColor = theme.accentPrimary,
                                activeTrackColor = theme.accentPrimary
                            )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Audio & Haptics Toggles
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = theme.surfaceCard,
                border = BorderStroke(1.dp, theme.cardBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    SettingToggleRow(
                        title = "Musique d'ambiance Lo-Fi",
                        subtitle = "Playlist hors ligne (accueil et en partie)",
                        checked = sharedAudio.musicEnabled,
                        accent = theme.accentSecondary,
                        theme = theme,
                        onCheckedChange = { onToggleMusic() },
                        testTag = "setting_music",
                        leadingIcon = {
                            Icon(
                                imageVector = if (sharedAudio.musicEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                                contentDescription = null,
                                tint = if (sharedAudio.musicEnabled) theme.accentSecondary else theme.textSecondary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Volume musique",
                            style = MaterialTheme.typography.titleMedium,
                            color = theme.textPrimary
                        )
                        Text(
                            text = "${(sharedAudio.musicVolume * 100).toInt()}%",
                            style = MaterialTheme.typography.labelLarge,
                            color = theme.accentSecondary
                        )
                    }
                    Slider(
                        value = sharedAudio.musicVolume,
                        onValueChange = onSetMusicVolume,
                        valueRange = 0f..1f,
                        enabled = sharedAudio.musicEnabled,
                        modifier = Modifier.testTag("setting_music_volume"),
                        colors = SliderDefaults.colors(
                            thumbColor = theme.accentSecondary,
                            activeTrackColor = theme.accentSecondary
                        )
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = theme.textPrimary.copy(alpha = 0.04f),
                        border = BorderStroke(1.dp, theme.cardBorder)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "Lecteur rapide (${musicState.totalTracks} pistes)",
                                style = MaterialTheme.typography.labelMedium,
                                color = theme.accentSecondary,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (sharedAudio.musicEnabled) {
                                    musicState.currentTrackTitle.ifBlank { "Open Lo-Fi" }
                                } else {
                                    "Musique désactivée"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = theme.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = onPreviousMusic,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(42.dp)
                                        .testTag("setting_music_prev"),
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                    border = BorderStroke(1.dp, theme.cardBorder),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = theme.textPrimary)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SkipPrevious,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Précédente",
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                OutlinedButton(
                                    onClick = onNextMusic,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(42.dp)
                                        .testTag("setting_music_next"),
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                    border = BorderStroke(1.dp, theme.accentSecondary.copy(alpha = 0.65f)),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = theme.textPrimary)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SkipNext,
                                        contentDescription = null,
                                        tint = theme.accentSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Suivante",
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    SettingToggleRow(
                        title = "Effets sonores synthétisés",
                        subtitle = "Synthèse audio 100% locale sans latence",
                        checked = sharedAudio.soundEnabled,
                        accent = theme.accentPrimary,
                        theme = theme,
                        onCheckedChange = { onToggleSound() },
                        testTag = "setting_sound",
                        leadingIcon = {
                            SfxIcon(
                                enabled = sharedAudio.soundEnabled,
                                tint = if (sharedAudio.soundEnabled) theme.accentPrimary else theme.textSecondary,
                                contentDescription = null,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Volume bruitages",
                            style = MaterialTheme.typography.titleMedium,
                            color = theme.textPrimary
                        )
                        Text(
                            text = "${(sharedAudio.soundVolume * 100).toInt()}%",
                            style = MaterialTheme.typography.labelLarge,
                            color = theme.accentPrimary
                        )
                    }
                    Slider(
                        value = sharedAudio.soundVolume,
                        onValueChange = onSetSoundVolume,
                        onValueChangeFinished = onPreviewSfxVolume,
                        valueRange = 0f..1f,
                        enabled = sharedAudio.soundEnabled,
                        modifier = Modifier.testTag("setting_sound_volume"),
                        colors = SliderDefaults.colors(
                            thumbColor = theme.accentPrimary,
                            activeTrackColor = theme.accentPrimary
                        )
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    SettingToggleRow(
                        title = "Retours haptiques",
                        subtitle = "Vibrations subtiles aux impacts et explosions",
                        checked = sharedAudio.hapticsEnabled,
                        accent = theme.accentPrimary,
                        theme = theme,
                        onCheckedChange = { onToggleHaptics() },
                        testTag = "setting_haptics"
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    SettingToggleRow(
                        title = "Tremblements d'écran",
                        subtitle = "Micro-secousses lors des bombes et impacts Boss",
                        checked = sharedAudio.screenShakeEnabled,
                        accent = theme.accentPrimary,
                        theme = theme,
                        onCheckedChange = { onToggleScreenShake() },
                        testTag = "setting_shake"
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Open Lo-Fi Full Audio Pack Card
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("setting_music_pack_card"),
                shape = RoundedCornerShape(20.dp),
                color = theme.surfaceCard,
                border = BorderStroke(1.dp, theme.cardBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.MusicNote,
                            contentDescription = null,
                            tint = theme.accentSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Pack audio complet (Open Lo-Fi)",
                            style = MaterialTheme.typography.titleMedium,
                            color = theme.textPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))

                    when (val pack = musicPackState) {
                        is MusicPackUiState.NotInstalled -> {
                            Text(
                                text = "${pack.bundledCount} pistes incluses hors ligne. Téléchargez les ${pack.extraAvailableCount} pistes supplémentaires (${pack.bundledCount + pack.extraAvailableCount} au total, ~${pack.estimatedSizeMb} Mo) en un seul clic.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = theme.textSecondary
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = onDownloadMusicPack,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("setting_music_pack_download"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = theme.accentPrimary,
                                    contentColor = theme.onAccentPrimary
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Download,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Télécharger le pack complet (~${pack.estimatedSizeMb} Mo)")
                            }
                        }

                        is MusicPackUiState.Downloading -> {
                            val pctText = pack.progress?.let { "${(it * 100).toInt()}% • " } ?: ""
                            val downloadedMb = formatSizeMb(pack.downloadedBytes)
                            val sizeSummary = if (pack.totalBytes > 0L) {
                                "${pctText}${downloadedMb} / ${formatSizeMb(pack.totalBytes)} Mo"
                            } else {
                                "${downloadedMb} Mo"
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = pack.phase,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = theme.textPrimary,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = sizeSummary,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = theme.accentSecondary
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            val downloadProgress = pack.progress
                            if (downloadProgress != null) {
                                LinearProgressIndicator(
                                    progress = { downloadProgress.coerceIn(0f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(50)),
                                    color = theme.accentSecondary,
                                    trackColor = theme.cardBorder
                                )
                            } else {
                                LinearProgressIndicator(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(50)),
                                    color = theme.accentSecondary,
                                    trackColor = theme.cardBorder
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            OutlinedButton(
                                onClick = onCancelMusicPackDownload,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(46.dp)
                                    .testTag("setting_music_pack_cancel"),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.7f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = DangerRed)
                            ) {
                                Text("Annuler")
                            }
                        }

                        is MusicPackUiState.Installed -> {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = theme.positiveAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Pack complet installé • ${pack.bundledCount + pack.extraCount} pistes disponibles (${formatSizeMb(pack.diskSizeBytes)} Mo)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = theme.positiveAccent,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "La suppression libère l'espace tout en conservant les ${pack.bundledCount} pistes incluses.",
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                                color = theme.textSecondary
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            OutlinedButton(
                                onClick = { showDeletePackConfirm = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("setting_music_pack_delete"),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.75f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = DangerRed)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Supprimer le pack téléchargé")
                            }
                        }

                        is MusicPackUiState.Error -> {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (pack.isOffline) Icons.Rounded.WifiOff else Icons.Rounded.MusicNote,
                                    contentDescription = null,
                                    tint = DangerRed,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = pack.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = DangerRed
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = onDownloadMusicPack,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("setting_music_pack_retry"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = theme.accentPrimary,
                                    contentColor = theme.onAccentPrimary
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Download,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Réessayer")
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Sound Pack Selector (9 packs + Follow Theme)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = theme.surfaceCard,
                border = BorderStroke(1.dp, theme.cardBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.MusicNote,
                            contentDescription = null,
                            tint = theme.accentPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Pack sonore du jeu",
                            style = MaterialTheme.typography.titleMedium,
                            color = theme.textPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Touchez un pack pour l'écouter et l'appliquer dans AstraStack",
                        style = MaterialTheme.typography.bodyMedium,
                        color = theme.textSecondary
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    SoundPackRow(
                        title = "Suivre le thème actif",
                        subtitle = "Utilise la signature sonore du thème (${theme.soundTimbre.displayName})",
                        selected = progress.soundPackOverride == null,
                        accent = theme.accentPrimary,
                        theme = theme,
                        onClick = {
                            onSetSoundPackOverride(null)
                            onPreviewSound(theme.soundTimbre)
                        },
                        testTag = "sound_pack_auto"
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    SoundTimbre.entries.forEach { pack ->
                        SoundPackRow(
                            title = pack.displayName,
                            subtitle = pack.subtitle,
                            selected = progress.soundPackOverride == pack,
                            accent = theme.accentSecondary,
                            theme = theme,
                            onClick = {
                                onSetSoundPackOverride(pack)
                                onPreviewSound(pack)
                            },
                            testTag = "sound_pack_${pack.name.lowercase()}"
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = theme.surfaceCard,
                border = BorderStroke(1.dp, theme.cardBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    SettingToggleRow(
                        title = "Débloquer tous les thèmes (Libre)",
                        subtitle = "Accéder immédiatement aux ${re.ekho.gaming.core.ui.theme.GameThemes.all.size} thèmes visuels",
                        checked = sharedAudio.unlockAllThemes,
                        accent = theme.accentSecondary,
                        theme = theme,
                        onCheckedChange = onSetUnlockAllThemes,
                        testTag = "setting_unlock_themes"
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = theme.surfaceCard,
                border = BorderStroke(1.dp, theme.cardBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Mises à jour",
                        style = MaterialTheme.typography.titleMedium,
                        color = theme.textPrimary
                    )
                    Text(
                        text = "Version Hub : v$appVersionName • Mises à jour via EkHo Gaming",
                        style = MaterialTheme.typography.bodyMedium,
                        color = theme.textSecondary
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = onCheckUpdate,
                        enabled = !isCheckingUpdate,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_check_update_button"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, theme.accentPrimary.copy(alpha = 0.7f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = theme.textPrimary)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SystemUpdate,
                            contentDescription = null,
                            tint = theme.accentPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            if (isCheckingUpdate) "Vérification..." else "Vérifier les mises à jour"
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onOpenTutorial,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_tutorial_button"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, theme.accentSecondary.copy(alpha = 0.7f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = theme.textPrimary)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                            contentDescription = null,
                            tint = theme.accentSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Revoir le tutoriel rapide")
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            OutlinedButton(
                onClick = { showResetConfirm = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("reset_progress_button"),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.75f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = DangerRed)
            ) {
                Icon(Icons.Rounded.DeleteForever, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Réinitialiser la progression locale")
            }

            Spacer(modifier = Modifier.height(12.dp))
            }

            ErgonomicBottomBackBar(
                theme = theme,
                onBack = onBack,
                backTestTag = "settings_back"
            )
        }

        if (showDeletePackConfirm) {
            val installedPack = musicPackState as? MusicPackUiState.Installed
            val extraCount = installedPack?.extraCount ?: 151
            val bundledCount = installedPack?.bundledCount ?: 15
            AlertDialog(
                onDismissRequest = { showDeletePackConfirm = false },
                containerColor = theme.surfaceElevated,
                title = { Text("Supprimer le pack audio ?", color = theme.textPrimary) },
                text = {
                    Text(
                        "Les $extraCount pistes téléchargées seront supprimées pour libérer l'espace de stockage. Les $bundledCount pistes incluses avec le jeu restent disponibles hors ligne.",
                        color = theme.textSecondary
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        onDeleteMusicPack()
                        showDeletePackConfirm = false
                    }) {
                        Text("Supprimer", color = DangerRed)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDeletePackConfirm = false }) {
                        Text("Annuler", color = theme.accentPrimary)
                    }
                }
            )
        }

        if (showResetConfirm) {
            AlertDialog(
                onDismissRequest = { showResetConfirm = false },
                containerColor = theme.surfaceElevated,
                title = { Text("Effacer la progression ?", color = theme.textPrimary) },
                text = {
                    Text(
                        "Tous les niveaux débloqués, étoiles et records locaux seront remis à zéro.",
                        color = theme.textSecondary
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        onResetProgress()
                        showResetConfirm = false
                    }) {
                        Text("Effacer", color = DangerRed)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showResetConfirm = false }) {
                        Text("Annuler", color = theme.accentPrimary)
                    }
                }
            )
        }
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    accent: Color,
    theme: GameTheme,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
    leadingIcon: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        if (leadingIcon != null) {
            leadingIcon()
            Spacer(modifier = Modifier.width(12.dp))
        }
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium, color = theme.textPrimary)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = theme.textSecondary
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
            colors = SwitchDefaults.colors(
                checkedThumbColor = theme.onAccentPrimary,
                checkedTrackColor = accent
            )
        )
    }
}

@Composable
private fun ControlModeOptionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    selected: Boolean,
    enabled: Boolean,
    accent: Color,
    theme: GameTheme,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(86.dp),
        shape = RoundedCornerShape(16.dp),
        color = if (selected) accent.copy(alpha = 0.18f) else theme.textPrimary.copy(alpha = 0.04f),
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) accent else theme.cardBorder
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = when {
                    !enabled -> theme.textSecondary.copy(alpha = 0.4f)
                    selected -> accent
                    else -> theme.textPrimary.copy(alpha = 0.78f)
                },
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = if (enabled) theme.textPrimary else theme.textSecondary.copy(alpha = 0.5f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
                color = if (enabled) theme.textSecondary else theme.textSecondary.copy(alpha = 0.45f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SoundPackRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    accent: Color,
    theme: GameTheme,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) accent.copy(alpha = 0.16f) else theme.textPrimary.copy(alpha = 0.04f),
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) accent else theme.cardBorder
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = theme.textPrimary,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                    color = theme.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Sélectionné",
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

private fun formatSizeMb(bytes: Long): String =
    String.format(Locale.getDefault(), "%.1f", bytes / (1024f * 1024f))

