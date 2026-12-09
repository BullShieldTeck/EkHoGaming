package re.ekho.gaming.jungleblast.ui.screens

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
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.SystemUpdate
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
import re.ekho.gaming.core.audio.MusicPackUiState
import re.ekho.gaming.core.audio.MusicPlaybackState
import re.ekho.gaming.core.hub.HubSharedAudioState
import re.ekho.gaming.core.ui.components.AnimatedThemeBackground
import re.ekho.gaming.core.ui.components.ErgonomicBottomBackBar
import re.ekho.gaming.core.ui.components.SfxIcon
import re.ekho.gaming.core.ui.theme.DangerRed
import re.ekho.gaming.core.ui.theme.GameTheme
import re.ekho.gaming.core.ui.theme.SoundTimbre
import re.ekho.gaming.jungleblast.data.JungleBlastProgress
import java.util.Locale

@Composable
fun SettingsScreen(
    theme: GameTheme,
    progress: JungleBlastProgress,
    sharedAudio: HubSharedAudioState = HubSharedAudioState(),
    appVersionName: String = "1.5.0",
    musicState: MusicPlaybackState = MusicPlaybackState(),
    musicPackState: MusicPackUiState = MusicPackUiState.NotInstalled(bundledCount = 15),
    isCheckingUpdate: Boolean = false,
    onToggleSound: () -> Unit,
    onToggleMusic: () -> Unit = {},
    onPreviousMusic: () -> Unit = {},
    onNextMusic: () -> Unit = {},
    onSetMusicVolume: (Float) -> Unit = {},
    onSetSoundVolume: (Float) -> Unit = {},
    onPreviewSfxVolume: () -> Unit = {},
    onToggleHaptics: () -> Unit,
    onToggleScreenShake: () -> Unit,
    onSetUnlockAllThemes: (Boolean) -> Unit,
    onSetSoundPackOverride: (SoundTimbre?) -> Unit,
    onPreviewSound: (SoundTimbre) -> Unit,
    onDownloadMusicPack: () -> Unit = {},
    onCancelMusicPackDownload: () -> Unit = {},
    onDeleteMusicPack: () -> Unit = {},
    onOpenTutorial: () -> Unit = {},
    onCheckUpdate: () -> Unit = {},
    onResetProgress: () -> Unit,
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
            Text("PARAMÈTRES JUNGLEBLAST", style = MaterialTheme.typography.headlineMedium, color = theme.textPrimary)
            Spacer(modifier = Modifier.height(10.dp))

            Column(
                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SettingsCard(theme = theme) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = theme.accentSecondary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Audio & Musique Open Lo-Fi", style = MaterialTheme.typography.titleMedium, color = theme.textPrimary, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (sharedAudio.musicEnabled) musicState.currentTrackTitle.ifBlank { "Open Lo-Fi" } else "Musique coupée",
                                style = MaterialTheme.typography.bodyMedium,
                                color = theme.textPrimary,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text("${musicState.totalTracks} pistes disponibles", style = MaterialTheme.typography.bodySmall, color = theme.textSecondary)
                        }
                        IconButton(onClick = onPreviousMusic) {
                            Icon(Icons.Rounded.SkipPrevious, contentDescription = "Précédente", tint = theme.textPrimary)
                        }
                        IconButton(onClick = onToggleMusic) {
                            Icon(
                                imageVector = if (sharedAudio.musicEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                                contentDescription = "Musique",
                                tint = if (sharedAudio.musicEnabled) theme.accentSecondary else theme.textSecondary
                            )
                        }
                        IconButton(onClick = onNextMusic) {
                            Icon(Icons.Rounded.SkipNext, contentDescription = "Suivante", tint = theme.textPrimary)
                        }
                    }

                    Text("Volume musique : ${(sharedAudio.musicVolume * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = theme.textSecondary)
                    Slider(
                        value = sharedAudio.musicVolume.coerceIn(0f, 1f),
                        onValueChange = onSetMusicVolume,
                        colors = SliderDefaults.colors(thumbColor = theme.accentSecondary, activeTrackColor = theme.accentSecondary)
                    )

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SfxIcon(enabled = sharedAudio.soundEnabled, tint = theme.accentPrimary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text("Volume bruitages : ${(sharedAudio.soundVolume * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = theme.textSecondary)
                    }
                    Slider(
                        value = sharedAudio.soundVolume.coerceIn(0f, 1f),
                        onValueChange = onSetSoundVolume,
                        onValueChangeFinished = onPreviewSfxVolume,
                        colors = SliderDefaults.colors(thumbColor = theme.accentPrimary, activeTrackColor = theme.accentPrimary)
                    )

                    SwitchRow("Effets sonores", sharedAudio.soundEnabled, theme, onToggleSound)
                    SwitchRow("Vibrations haptiques", sharedAudio.hapticsEnabled, theme, onToggleHaptics)
                    SwitchRow("Secousses d'impact", sharedAudio.screenShakeEnabled, theme, onToggleScreenShake)
                }

                SettingsCard(theme = theme) {
                    Text("Pack Lo-Fi complet partagé", style = MaterialTheme.typography.titleMedium, color = theme.textPrimary, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(6.dp))
                    when (val pack = musicPackState) {
                        is MusicPackUiState.NotInstalled -> {
                            Text("15 pistes incluses. Téléchargez le pack complet pour varier encore plus vos parties (~${pack.estimatedSizeMb} Mo).", style = MaterialTheme.typography.bodySmall, color = theme.textSecondary)
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(
                                onClick = onDownloadMusicPack,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = theme.accentSecondary, contentColor = theme.onAccentPrimary)
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Télécharger le pack complet (${pack.extraAvailableCount} pistes)")
                            }
                        }
                        is MusicPackUiState.Downloading -> {
                            val mbDone = String.format(Locale.FRANCE, "%.1f", pack.downloadedBytes / (1024f * 1024f))
                            val mbTotal = if (pack.totalBytes > 0L) String.format(Locale.FRANCE, " / %.1f Mo", pack.totalBytes / (1024f * 1024f)) else ""
                            Text("${pack.phase} ($mbDone$mbTotal)", style = MaterialTheme.typography.bodySmall, color = theme.textPrimary)
                            Spacer(modifier = Modifier.height(6.dp))
                            val p = pack.progress
                            if (p != null) {
                                LinearProgressIndicator(
                                    progress = { p.coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
                                    color = theme.accentSecondary
                                )
                            } else {
                                LinearProgressIndicator(
                                    modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
                                    color = theme.accentSecondary
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            TextButton(onClick = onCancelMusicPackDownload) { Text("Annuler", color = DangerRed) }
                        }
                        is MusicPackUiState.Installed -> {
                            val mb = String.format(Locale.FRANCE, "%.1f Mo", pack.diskSizeBytes / (1024f * 1024f))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = theme.accentSecondary, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Pack complet installé (${pack.extraCount} pistes • $mb)", style = MaterialTheme.typography.bodySmall, color = theme.textPrimary)
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedButton(onClick = { showDeletePackConfirm = true }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = DangerRed, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Supprimer le pack étendu", color = DangerRed)
                            }
                        }
                        is MusicPackUiState.Error -> {
                            Text("Erreur : ${pack.message}", style = MaterialTheme.typography.bodySmall, color = DangerRed)
                            Spacer(modifier = Modifier.height(6.dp))
                            Button(onClick = onDownloadMusicPack) { Text("Réessayer") }
                        }
                    }
                }

                SettingsCard(theme = theme) {
                    Text("Timbre sonore & Thèmes", style = MaterialTheme.typography.titleMedium, color = theme.textPrimary, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { onSetSoundPackOverride(null) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, if (progress.soundPackOverride == null) theme.accentPrimary else theme.cardBorder)
                    ) {
                        Text("Suivre le thème actif (${theme.soundTimbre.displayName})", color = if (progress.soundPackOverride == null) theme.accentPrimary else theme.textPrimary)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SoundTimbre.entries.take(3).forEach { timbre ->
                            val selected = progress.soundPackOverride == timbre
                            OutlinedButton(
                                onClick = {
                                    onSetSoundPackOverride(timbre)
                                    onPreviewSound(timbre)
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp),
                                border = BorderStroke(1.dp, if (selected) theme.accentPrimary else theme.cardBorder)
                            ) {
                                Text(timbre.displayName, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelSmall, color = if (selected) theme.accentPrimary else theme.textPrimary)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SoundTimbre.entries.drop(3).forEach { timbre ->
                            val selected = progress.soundPackOverride == timbre
                            OutlinedButton(
                                onClick = {
                                    onSetSoundPackOverride(timbre)
                                    onPreviewSound(timbre)
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp),
                                border = BorderStroke(1.dp, if (selected) theme.accentPrimary else theme.cardBorder)
                            ) {
                                Text(timbre.displayName, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelSmall, color = if (selected) theme.accentPrimary else theme.textPrimary)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    SwitchRow("Débloquer tous les thèmes", sharedAudio.unlockAllThemes, theme) {
                        onSetUnlockAllThemes(!sharedAudio.unlockAllThemes)
                    }
                }

                SettingsCard(theme = theme) {
                    Text("Aide, Mises à jour & Données", style = MaterialTheme.typography.titleMedium, color = theme.textPrimary, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                        Text("Réinitialiser la progression JungleBlast")
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("EkHo Gaming v$appVersionName", style = MaterialTheme.typography.labelSmall, color = theme.textSecondary)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            ErgonomicBottomBackBar(theme = theme, onBack = onBack, backTestTag = "jungleblast_settings_back")
        }

        if (showResetConfirm) {
            AlertDialog(
                onDismissRequest = { showResetConfirm = false },
                containerColor = theme.surfaceElevated,
                title = { Text("Réinitialiser JungleBlast ?", color = theme.textPrimary) },
                text = { Text("Vos niveaux, étoiles, records et badges JungleBlast seront remis à zéro.", color = theme.textSecondary) },
                confirmButton = {
                    TextButton(onClick = {
                        onResetProgress()
                        showResetConfirm = false
                    }) { Text("Effacer", color = DangerRed, fontWeight = FontWeight.Bold) }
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
                    }) { Text("Supprimer", color = DangerRed, fontWeight = FontWeight.Bold) }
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
