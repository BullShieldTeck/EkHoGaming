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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import re.ekho.gaming.core.audio.MusicPlaybackState
import re.ekho.gaming.core.hub.HubSharedAudioState
import re.ekho.gaming.core.ui.components.AnimatedThemeBackground
import re.ekho.gaming.core.ui.theme.GameTheme
import re.ekho.gaming.jungleblast.data.BadgeCatalog
import re.ekho.gaming.jungleblast.data.JungleBlastProgress

@Composable
fun HomeScreen(
    theme: GameTheme,
    progress: JungleBlastProgress,
    sharedAudio: HubSharedAudioState = HubSharedAudioState(),
    appVersionName: String = "1.5.0",
    onPlayCampaign: () -> Unit,
    onPlayEndless: () -> Unit,
    onOpenThemes: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenLeaderboard: () -> Unit = {},
    onToggleMusic: () -> Unit = {},
    musicState: MusicPlaybackState = MusicPlaybackState(),
    onPreviousMusic: () -> Unit = {},
    onNextMusic: () -> Unit = {},
    onReturnToHub: () -> Unit = {}
) {
    BackHandler(onBack = onReturnToHub)
    val unlockedBadgesCount = BadgeCatalog.unlockedIds(progress, sharedAudio.bestStreakDays).size

    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedThemeBackground(theme = theme)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .displayCutoutPadding()
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 12.dp)
                .widthIn(max = 560.dp)
                .align(Alignment.Center)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "JUNGLEBLAST",
                style = MaterialTheme.typography.displayLarge.copy(fontSize = 34.sp),
                color = theme.textPrimary,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Bloc & Canopée 8×8 • EkHo Gaming v$appVersionName",
                style = MaterialTheme.typography.bodyMedium.copy(letterSpacing = 0.6.sp),
                color = theme.textSecondary
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Open Lo-Fi Mini Player
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_music_player"),
                shape = RoundedCornerShape(18.dp),
                color = theme.surfaceCard,
                border = BorderStroke(1.dp, theme.cardBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = if (sharedAudio.musicEnabled) theme.accentSecondary else theme.textSecondary.copy(alpha = 0.55f),
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (sharedAudio.musicEnabled) {
                                musicState.currentTrackTitle.ifBlank { "Open Lo-Fi" }
                            } else {
                                "Musique coupée"
                            },
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                            color = theme.textPrimary,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${musicState.totalTracks} pistes Lo-Fi",
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
                            color = theme.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = onPreviousMusic, modifier = Modifier.size(38.dp)) {
                        Icon(Icons.Rounded.SkipPrevious, contentDescription = "Piste précédente", tint = theme.textPrimary)
                    }
                    IconButton(onClick = onToggleMusic, modifier = Modifier.size(38.dp)) {
                        Icon(
                            imageVector = if (sharedAudio.musicEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                            contentDescription = "Activer ou couper la musique",
                            tint = if (sharedAudio.musicEnabled) theme.accentSecondary else theme.textSecondary
                        )
                    }
                    IconButton(onClick = onNextMusic, modifier = Modifier.size(38.dp)) {
                        Icon(Icons.Rounded.SkipNext, contentDescription = "Piste suivante", tint = theme.textPrimary)
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Stats Summary Card
            Surface(
                onClick = onOpenStats,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = theme.surfaceCard,
                border = BorderStroke(1.dp, theme.cardBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HomeStatMetric(label = "Niveau", value = "${progress.highestUnlockedLevel}/120", theme = theme)
                    HomeStatMetric(label = "Étoiles", value = "${progress.totalStars}/360", theme = theme)
                    HomeStatMetric(label = "Record Infini", value = "${progress.endlessHighScore}", theme = theme)
                    HomeStatMetric(label = "Badges", value = "$unlockedBadgesCount/${BadgeCatalog.all.size}", theme = theme)
                }
            }

            Spacer(modifier = Modifier.weight(0.55f, fill = true))
            Spacer(modifier = Modifier.height(22.dp))

            Button(
                onClick = onPlayCampaign,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp),
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = theme.accentPrimary,
                    contentColor = theme.onAccentPrimary
                )
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(28.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Column(horizontalAlignment = Alignment.Start) {
                    Text(
                        "CAMPAGNE EXPÉDITION",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        "120 Niveaux • 12 Gardiens Boss",
                        style = MaterialTheme.typography.bodySmall,
                        color = theme.onAccentPrimary.copy(alpha = 0.85f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            OutlinedButton(
                onClick = onPlayEndless,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.5.dp, theme.accentSecondary),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = theme.textPrimary)
            ) {
                Icon(Icons.Rounded.AllInclusive, contentDescription = null, tint = theme.accentSecondary)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (progress.hasSavedEndlessRun) {
                        "CONTINUER INFINI (Vague ${progress.savedEndlessWave})"
                    } else {
                        "ARCADE INFINI"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.weight(0.95f, fill = true))
            Spacer(modifier = Modifier.height(24.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickNavButton(
                    icon = Icons.Rounded.Palette,
                    label = "Thèmes",
                    theme = theme,
                    onClick = onOpenThemes,
                    modifier = Modifier.weight(1f)
                )
                QuickNavButton(
                    icon = Icons.Rounded.EmojiEvents,
                    label = "Stats & Badges",
                    theme = theme,
                    onClick = onOpenStats,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickNavButton(
                    icon = Icons.Rounded.Settings,
                    label = "Paramètres",
                    theme = theme,
                    onClick = onOpenSettings,
                    modifier = Modifier.weight(1f)
                )
                QuickNavButton(
                    icon = Icons.Rounded.Info,
                    label = "À propos",
                    theme = theme,
                    onClick = onOpenAbout,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = onOpenLeaderboard,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.2.dp, theme.highlightGold.copy(alpha = 0.72f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = theme.highlightGold)
            ) {
                Icon(Icons.Rounded.Leaderboard, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Classement Mondial En Ligne", fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = onReturnToHub,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, theme.cardBorder),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = theme.textSecondary)
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Retour à EkHo Gaming")
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Rounded.Star, contentDescription = null, tint = theme.highlightGold, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    "Thème actif : ${theme.title} • ekho.re",
                    style = MaterialTheme.typography.bodySmall,
                    color = theme.textSecondary
                )
            }
        }
    }
}

@Composable
private fun HomeStatMetric(label: String, value: String, theme: GameTheme) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium, color = theme.textPrimary, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = theme.textSecondary)
    }
}

@Composable
private fun QuickNavButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    theme: GameTheme,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.height(50.dp),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, theme.cardBorder),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = theme.textPrimary),
        contentPadding = PaddingValues(horizontal = 10.dp)
    ) {
        Icon(icon, contentDescription = null, tint = theme.accentPrimary, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelLarge)
    }
}
