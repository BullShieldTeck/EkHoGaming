package re.ekho.gaming.prismbreak.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Star
import androidx.compose.ui.text.style.TextOverflow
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.window.Dialog
import re.ekho.gaming.prismbreak.R
import re.ekho.gaming.core.R as CoreR
import re.ekho.gaming.core.audio.MusicPlaybackState
import re.ekho.gaming.core.hub.HubSharedAudioState
import re.ekho.gaming.prismbreak.data.PrismBreakProgress
import re.ekho.gaming.core.ui.components.AnimatedThemeBackground
import re.ekho.gaming.core.ui.theme.GameTheme

@Composable
fun HomeScreen(
    theme: GameTheme,
    progress: PrismBreakProgress,
    sharedAudio: HubSharedAudioState = HubSharedAudioState(),
    appVersionName: String = "1.0.0",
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
    onReturnToHub: () -> Unit
) {
    BackHandler(onBack = onReturnToHub)
    val context = LocalContext.current
    val unlockedBadgesCount = remember(progress, sharedAudio.bestStreakDays) {
        re.ekho.gaming.prismbreak.data.BadgeCatalog.unlockedIds(progress, sharedAudio.bestStreakDays).size
    }
    val totalBadgesCount = re.ekho.gaming.prismbreak.data.BadgeCatalog.all.size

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
            // Hero Title Block
            Text(
                text = "PRISMBREAK",
                style = MaterialTheme.typography.displayLarge.copy(fontSize = 36.sp),
                color = theme.textPrimary,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "PrismBreak • EkHo Gaming v$appVersionName",
                style = MaterialTheme.typography.bodyMedium.copy(letterSpacing = 0.8.sp),
                color = theme.textSecondary
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Compact Open Lo-Fi Mini Player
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
                    IconButton(
                        onClick = onPreviousMusic,
                        modifier = Modifier
                            .size(38.dp)
                            .testTag("home_music_prev")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipPrevious,
                            contentDescription = "Piste précédente",
                            tint = theme.textPrimary
                        )
                    }
                    IconButton(
                        onClick = onToggleMusic,
                        modifier = Modifier
                            .size(38.dp)
                            .testTag("home_music_toggle")
                    ) {
                        Icon(
                            imageVector = if (sharedAudio.musicEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                            contentDescription = "Activer ou couper la musique",
                            tint = if (sharedAudio.musicEnabled) theme.accentSecondary else theme.textSecondary
                        )
                    }
                    IconButton(
                        onClick = onNextMusic,
                        modifier = Modifier
                            .size(38.dp)
                            .testTag("home_music_next")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = "Piste suivante",
                            tint = theme.textPrimary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Stats Glass Card (tappable to view Stats & Badges)
            Surface(
                onClick = onOpenStats,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_stats_card"),
                shape = RoundedCornerShape(22.dp),
                color = theme.surfaceCard,
                border = BorderStroke(1.dp, theme.cardBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 15.dp, horizontal = 12.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    StatColumn(
                        label = "ÉTOILES",
                        value = "${progress.totalStars} / 360",
                        accent = theme.highlightGold,
                        labelColor = theme.textSecondary
                    )
                    StatColumn(
                        label = "SÉRIE",
                        value = "${sharedAudio.currentStreakDays} j",
                        accent = theme.accentPrimary,
                        labelColor = theme.textSecondary
                    )
                    StatColumn(
                        label = "RECORD INFINI",
                        value = "${progress.endlessHighScore}",
                        accent = theme.accentSecondary,
                        labelColor = theme.textSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            val goldTint = if (theme.isLight) Color(0xFFD97706) else theme.highlightGold
            Surface(
                onClick = onOpenLeaderboard,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .testTag("home_leaderboard_button"),
                shape = RoundedCornerShape(16.dp),
                color = theme.surfaceCard,
                border = BorderStroke(1.dp, goldTint.copy(alpha = 0.55f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.EmojiEvents,
                            contentDescription = null,
                            tint = goldTint,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Classement en ligne",
                            style = MaterialTheme.typography.labelLarge,
                            color = theme.textPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "Campagne & Infini",
                        style = MaterialTheme.typography.labelMedium,
                        color = theme.textSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Spacer(modifier = Modifier.weight(1f, fill = true))

            // Primary Campaign CTA
            Button(
                onClick = onPlayCampaign,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .testTag("campaign_button"),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = theme.accentPrimary,
                    contentColor = theme.onAccentPrimary
                )
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(28.dp))
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = stringResource(CoreR.string.action_play_campaign),
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "12 chapitres • Boss tous les 10 niveaux",
                        style = MaterialTheme.typography.bodyMedium,
                        color = theme.onAccentPrimary.copy(alpha = 0.8f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Endless Arcade Mode CTA
            OutlinedButton(
                onClick = onPlayEndless,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (progress.hasSavedEndlessRun) 64.dp else 60.dp)
                    .testTag("endless_button"),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.5.dp, theme.accentSecondary.copy(alpha = 0.85f)),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = theme.surfaceCard,
                    contentColor = theme.textPrimary
                )
            ) {
                Icon(
                    Icons.Rounded.AllInclusive,
                    contentDescription = null,
                    tint = theme.accentSecondary,
                    modifier = Modifier.size(26.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                if (progress.hasSavedEndlessRun) {
                    Column {
                        Text(
                            text = "Reprendre Arcade Infini",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "Vague ${progress.savedEndlessWave} • ${progress.savedEndlessScore} pts",
                            style = MaterialTheme.typography.bodyMedium,
                            color = theme.accentSecondary
                        )
                    }
                } else {
                    Text(
                        text = stringResource(CoreR.string.action_play_endless),
                        style = MaterialTheme.typography.titleLarge
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1.1f, fill = true))
            Spacer(modifier = Modifier.height(24.dp))

            // Secondary Menu Tiles (2x2 clean grid)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MenuTile(
                    icon = Icons.Rounded.Palette,
                    title = "Thèmes",
                    subtitle = "${re.ekho.gaming.core.ui.theme.GameThemes.all.size} ambiances + créateur",
                    accent = theme.accentPrimary,
                    theme = theme,
                    onClick = onOpenThemes,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("themes_button")
                )
                MenuTile(
                    icon = Icons.Rounded.EmojiEvents,
                    title = "Stats & Badges",
                    subtitle = "$unlockedBadgesCount/$totalBadgesCount badges",
                    accent = theme.highlightGold,
                    theme = theme,
                    onClick = onOpenStats,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("stats_badges_button")
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MenuTile(
                    icon = Icons.Rounded.Settings,
                    title = "Réglages",
                    subtitle = "Contrôles & sons",
                    accent = theme.accentTertiary,
                    theme = theme,
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("settings_button")
                )
                MenuTile(
                    icon = Icons.Rounded.Info,
                    title = "Crédits",
                    subtitle = "Guide",
                    accent = theme.accentSecondary,
                    theme = theme,
                    onClick = onOpenAbout,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("about_button")
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Dedicated Return to Hub Button
            OutlinedButton(
                onClick = onReturnToHub,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("home_quit_button"),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, theme.accentSecondary.copy(alpha = 0.55f)),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = theme.surfaceCard,
                    contentColor = theme.textPrimary
                )
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = null,
                    tint = theme.accentSecondary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Retour à EkHo Gaming",
                    style = MaterialTheme.typography.titleMedium
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Clickable Creator Signature Footer with transparent logo
            Row(
                modifier = Modifier
                    .clickable {
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse("https://ekho.re"))
                            )
                        }
                    }
                    .padding(horizontal = 8.dp, vertical = 4.dp)
                    .testTag("home_creator_website"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Image(
                    painter = painterResource(id = CoreR.drawable.ekho_creator_logo),
                    contentDescription = "Logo ekho.re",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Créé par ",
                    style = MaterialTheme.typography.labelMedium,
                    color = theme.textSecondary
                )
                Text(
                    text = "ekho.re",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        textDecoration = TextDecoration.Underline
                    ),
                    color = theme.accentPrimary
                )
            }
        }
    }
}

@Composable
private fun StatColumn(label: String, value: String, accent: Color, labelColor: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = labelColor
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium,
            color = accent
        )
    }
}

@Composable
private fun MenuTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    theme: GameTheme,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(92.dp),
        shape = RoundedCornerShape(18.dp),
        color = theme.surfaceCard,
        border = BorderStroke(1.dp, theme.cardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(26.dp))
            Spacer(modifier = Modifier.height(6.dp))
            Text(text = title, style = MaterialTheme.typography.titleMedium, color = theme.textPrimary)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
                color = theme.textSecondary
            )
        }
    }
}
