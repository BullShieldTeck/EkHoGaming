package re.ekho.gaming.pacnova.ui.screens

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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import re.ekho.gaming.core.audio.MusicPackUiState
import re.ekho.gaming.core.audio.MusicPlaybackState
import re.ekho.gaming.core.data.ControlMode
import re.ekho.gaming.core.hub.HubSharedAudioState
import re.ekho.gaming.core.ui.components.AnimatedThemeBackground
import re.ekho.gaming.core.ui.components.ErgonomicBottomBackBar
import re.ekho.gaming.core.ui.components.SfxIcon
import re.ekho.gaming.core.ui.theme.DangerRed
import re.ekho.gaming.core.ui.theme.GameTheme
import re.ekho.gaming.core.ui.theme.SoundTimbre
import re.ekho.gaming.pacnova.data.PacNovaProgress
import java.util.Locale

@Composable
fun SettingsScreen(
    theme: GameTheme,
    progress: PacNovaProgress,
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
            Text("RÉGLAGES PACNOVA", style = MaterialTheme.typography.headlineMedium, color = theme.textPrimary)
            Spacer(modifier = Modifier.height(12.dp))

            Column(
                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Audio & Volumes
                SettingsCard(theme) {
                    Text("Audio & Musique Lo-Fi", style = MaterialTheme.typography.titleMedium, color = theme.textPrimary, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = theme.accentSecondary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (sharedAudio.musicEnabled) musicState.currentTrackTitle else "Musique coupée",
                            style = MaterialTheme.typography.bodyMedium,
                            color = theme.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onPreviousMusic, modifier = Modifier.size(34.dp)) {
                            Icon(Icons.Rounded.SkipPrevious, contentDescription = null, tint = theme.textPrimary)
                        }
                        IconButton(onClick = onToggleMusic, modifier = Modifier.size(34.dp)) {
                            Icon(
                                imageVector = if (sharedAudio.musicEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                                contentDescription = null,
                                tint = theme.accentSecondary
                            )
                        }
                        IconButton(onClick = onNextMusic, modifier = Modifier.size(34.dp)) {
                            Icon(Icons.Rounded.SkipNext, contentDescription = null, tint = theme.textPrimary)
                        }
                    }

                    Text("Volume musique : ${(sharedAudio.musicVolume * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = theme.textSecondary)
                    Slider(
                        value = sharedAudio.musicVolume,
                        onValueChange = onSetMusicVolume,
                        colors = SliderDefaults.colors(thumbColor = theme.accentSecondary, activeTrackColor = theme.accentSecondary)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            SfxIcon(enabled = sharedAudio.soundEnabled, tint = theme.accentPrimary, contentDescription = "Bruitages", modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Bruitages (${(sharedAudio.soundVolume * 100).toInt()}%)", color = theme.textPrimary, fontWeight = FontWeight.Medium)
                        }
                        Switch(
                            checked = sharedAudio.soundEnabled,
                            onCheckedChange = { onToggleSound() },
                            colors = SwitchDefaults.colors(checkedThumbColor = theme.accentPrimary, checkedTrackColor = theme.accentPrimary.copy(alpha = 0.4f))
                        )
                    }
                    Slider(
                        value = sharedAudio.soundVolume,
                        onValueChange = onSetSoundVolume,
                        onValueChangeFinished = onPreviewSfxVolume,
                        colors = SliderDefaults.colors(thumbColor = theme.accentPrimary, activeTrackColor = theme.accentPrimary)
                    )

                    // Shared Open Lo-Fi Pack Management
                    when (musicPackState) {
                        is MusicPackUiState.NotInstalled -> {
                            OutlinedButton(onClick = onDownloadMusicPack, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Télécharger pack Lo-Fi complet (+${musicPackState.extraAvailableCount} pistes)")
                            }
                        }
                        is MusicPackUiState.Downloading -> {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(musicPackState.phase, style = MaterialTheme.typography.bodySmall, color = theme.accentSecondary)
                                LinearProgressIndicator(
                                    progress = { musicPackState.progress ?: 0.5f },
                                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(50))
                                )
                                TextButton(onClick = onCancelMusicPackDownload) { Text("Annuler", color = DangerRed) }
                            }
                        }
                        is MusicPackUiState.Installed -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = theme.positiveAccent, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("${musicPackState.bundledCount + musicPackState.extraCount} pistes installées", style = MaterialTheme.typography.bodySmall, color = theme.textPrimary)
                                }
                                TextButton(onClick = { showDeletePackConfirm = true }) { Text("Supprimer pack", color = DangerRed) }
                            }
                        }
                        is MusicPackUiState.Error -> {
                            Text(musicPackState.message, style = MaterialTheme.typography.bodySmall, color = DangerRed)
                            TextButton(onClick = onDownloadMusicPack) { Text("Réessayer", color = theme.accentPrimary) }
                        }
                    }
                }

                // Controls & Haptics
                SettingsCard(theme) {
                    Text("Contrôles & Sensations", style = MaterialTheme.typography.titleMedium, color = theme.textPrimary, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { onSetControlMode(ControlMode.TOUCH) },
                            modifier = Modifier.weight(1f).height(42.dp),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 6.dp),
                            border = BorderStroke(1.3.dp, if (progress.controlMode == ControlMode.TOUCH) theme.accentPrimary else theme.cardBorder)
                        ) {
                            Icon(Icons.Rounded.TouchApp, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Tactile", maxLines = 1, softWrap = false)
                        }
                        OutlinedButton(
                            onClick = { if (isTiltAvailable) onSetControlMode(ControlMode.TILT) },
                            enabled = isTiltAvailable,
                            modifier = Modifier.weight(1f).height(42.dp),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 6.dp),
                            border = BorderStroke(1.3.dp, if (progress.controlMode == ControlMode.TILT) theme.accentSecondary else theme.cardBorder)
                        ) {
                            Icon(Icons.Rounded.ScreenRotation, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Inclinaison", maxLines = 1, softWrap = false)
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Sensibilité glissement : ${String.format(Locale.FRANCE, "%.1fx", progress.touchSensitivity)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = theme.textSecondary
                    )
                    Slider(
                        value = ((progress.touchSensitivity - 0.6f) / 1.2f).coerceIn(0f, 1f),
                        onValueChange = { onSetSensitivity(0.6f + it * 1.2f) },
                        colors = SliderDefaults.colors(thumbColor = theme.accentPrimary, activeTrackColor = theme.accentPrimary)
                    )

                    if (isTiltAvailable) {
                        Text(
                            text = "Sensibilité inclinaison : ${String.format(Locale.FRANCE, "%.1fx", progress.tiltSensitivity)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = theme.textSecondary
                        )
                        Slider(
                            value = ((progress.tiltSensitivity - 0.6f) / 1.2f).coerceIn(0f, 1f),
                            onValueChange = { onSetTiltSensitivity(0.6f + it * 1.2f) },
                            colors = SliderDefaults.colors(thumbColor = theme.accentSecondary, activeTrackColor = theme.accentSecondary)
                        )
                    }

                    SwitchRow("Vibrations haptiques", sharedAudio.hapticsEnabled, theme, onToggleHaptics)
                    SwitchRow("Secousses d'écran", sharedAudio.screenShakeEnabled, theme, onToggleScreenShake)
                    SwitchRow("Débloquer tous les thèmes (Sandbox)", sharedAudio.unlockAllThemes, theme) {
                        onSetUnlockAllThemes(!sharedAudio.unlockAllThemes)
                    }
                }

                // Sound Timbre override
                SettingsCard(theme) {
                    Text("Pack sonore PacNova", style = MaterialTheme.typography.titleMedium, color = theme.textPrimary, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(6.dp))
                    TextButton(onClick = { onSetSoundPackOverride(null) }) {
                        Text(
                            text = if (progress.soundPackOverride == null) "✓ Automatique (suit le thème)" else "Revenir au mode automatique",
                            color = theme.accentPrimary
                        )
                    }
                    SoundTimbre.entries.forEach { timbre ->
                        val selected = progress.soundPackOverride == timbre
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = timbre.displayName,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (selected) theme.accentPrimary else theme.textPrimary,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                TextButton(onClick = { onPreviewSound(timbre) }) { Text("Tester", fontSize = 12.sp) }
                                TextButton(onClick = { onSetSoundPackOverride(timbre) }) {
                                    Text(if (selected) "Actif" else "Choisir", fontSize = 12.sp, color = theme.accentSecondary)
                                }
                            }
                        }
                    }
                }

                // Maintenance & Help
                SettingsCard(theme) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = onOpenTutorial, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)) {
                            Icon(Icons.AutoMirrored.Rounded.HelpOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Tutoriel", maxLines = 1)
                        }
                        OutlinedButton(onClick = onCheckUpdate, enabled = !isCheckingUpdate, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)) {
                            Icon(Icons.Rounded.SystemUpdate, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(if (isCheckingUpdate) "Vérif..." else "Mises à jour", maxLines = 1)
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { showResetConfirm = true },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.65f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = DangerRed)
                    ) {
                        Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Réinitialiser la progression PacNova")
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("EkHo Gaming v$appVersionName", style = MaterialTheme.typography.labelSmall, color = theme.textSecondary)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            ErgonomicBottomBackBar(theme = theme, onBack = onBack, backTestTag = "pacnova_settings_back")
        }

        if (showResetConfirm) {
            AlertDialog(
                onDismissRequest = { showResetConfirm = false },
                containerColor = theme.surfaceElevated,
                title = { Text("Réinitialiser PacNova ?", color = theme.textPrimary) },
                text = { Text("Vos niveaux, étoiles, records et badges PacNova seront remis à zéro.", color = theme.textSecondary) },
                confirmButton = {
                    TextButton(onClick = {
                        onResetProgress()
                        showResetConfirm = false
                    }) {
                        Text("Effacer", color = DangerRed, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showResetConfirm = false }) { Text("Annuler", color = theme.accentPrimary) }
                }
            )
        }

        if (showDeletePackConfirm) {
            AlertDialog(
                onDismissRequest = { showDeletePackConfirm = false },
                containerColor = theme.surfaceElevated,
                title = { Text("Supprimer le pack Lo-Fi étendu ?", color = theme.textPrimary) },
                text = { Text("Les 15 pistes Lo-Fi intégrées d'origine seront conservées.", color = theme.textSecondary) },
                confirmButton = {
                    TextButton(onClick = {
                        onDeleteMusicPack()
                        showDeletePackConfirm = false
                    }) {
                        Text("Supprimer", color = DangerRed, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDeletePackConfirm = false }) { Text("Annuler", color = theme.accentPrimary) }
                }
            )
        }
    }
}

@Composable
private fun SettingsCard(theme: GameTheme, content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = theme.surfaceCard,
        border = BorderStroke(1.dp, theme.cardBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp)) { content() }
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, theme: GameTheme, onToggle: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = theme.textPrimary)
        Switch(
            checked = checked,
            onCheckedChange = { onToggle() },
            colors = SwitchDefaults.colors(checkedThumbColor = theme.accentPrimary, checkedTrackColor = theme.accentPrimary.copy(alpha = 0.4f))
        )
    }
}
