package re.ekho.gaming.ui.screens

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import re.ekho.gaming.core.R as CoreR
import re.ekho.gaming.core.audio.MusicPlaybackState
import re.ekho.gaming.core.data.BadgeIconKind
import re.ekho.gaming.core.data.BadgeTier
import re.ekho.gaming.core.hub.EkHoGameDefinition
import re.ekho.gaming.core.hub.GameSummaryStats
import re.ekho.gaming.core.ui.components.AnimatedThemeBackground
import re.ekho.gaming.core.ui.components.GamingBadgeEmblem
import re.ekho.gaming.core.ui.theme.DangerRed
import re.ekho.gaming.core.ui.theme.GameTheme
import re.ekho.gaming.data.GameRegistry
import re.ekho.gaming.data.HubState

@Composable
fun HubHomeScreen(
    theme: GameTheme,
    hubState: HubState,
    appVersionName: String,
    gameStats: Map<String, GameSummaryStats>,
    musicState: MusicPlaybackState,
    statusBanner: String?,
    isCheckingUpdate: Boolean,
    showReminderOnboardingDialog: Boolean,
    showStreakWelcomeDialog: Boolean,
    onDismissBanner: () -> Unit,
    onAcceptReminderOnboarding: () -> Unit,
    onDeclineReminderOnboarding: () -> Unit,
    onDismissStreakDialog: () -> Unit,
    onPlayGame: (String) -> Unit,
    onInstallGame: (String) -> Unit,
    onUninstallGame: (String) -> Unit,
    onHideGame: (String) -> Unit,
    onUnhideGame: (String) -> Unit,
    onEraseGameSave: (String) -> Unit,
    onToggleMusic: () -> Unit,
    onPreviousMusic: () -> Unit,
    onNextMusic: () -> Unit,
    onOpenThemes: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAbout: () -> Unit,
    onCheckUpdates: () -> Unit
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Mes jeux, 1 = Catalogue, 2 = Masqués
    var eraseConfirmTarget by remember { mutableStateOf<EkHoGameDefinition?>(null) }
    var showExitConfirm by remember { mutableStateOf(false) }

    BackHandler { showExitConfirm = true }

    val myGames = remember(hubState) {
        GameRegistry.allGames.filter { it.id in hubState.installedGameIds && it.id !in hubState.hiddenGameIds }
    }
    val catalogGames = remember(hubState) {
        GameRegistry.allGames.filter { it.id !in hubState.hiddenGameIds }
    }
    val hiddenGames = remember(hubState) {
        GameRegistry.allGames.filter { it.id in hubState.hiddenGameIds }
    }

    val visibleGames = when (selectedTab) {
        0 -> myGames
        1 -> catalogGames
        else -> hiddenGames
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedThemeBackground(theme = theme)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .displayCutoutPadding()
                .navigationBarsPadding()
                .widthIn(max = 620.dp)
                .align(Alignment.Center)
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            // Top Hub Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = painterResource(id = CoreR.drawable.ekho_creator_logo),
                    contentDescription = "Logo EkHo Gaming",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(38.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "EKHO GAMING",
                        style = MaterialTheme.typography.titleLarge,
                        color = theme.textPrimary,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Hub Arcade • v$appVersionName",
                        style = MaterialTheme.typography.labelMedium,
                        color = theme.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Global Streak Pill
                Surface(
                    shape = RoundedCornerShape(50),
                    color = theme.accentPrimary.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, theme.accentPrimary.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocalFireDepartment,
                            contentDescription = null,
                            tint = theme.highlightGold,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${hubState.currentStreakDays} j",
                            style = MaterialTheme.typography.labelMedium,
                            color = theme.textPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.width(4.dp))

                IconButton(
                    onClick = onCheckUpdates,
                    enabled = !isCheckingUpdate,
                    modifier = Modifier
                        .size(38.dp)
                        .testTag("hub_check_updates_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SystemUpdate,
                        contentDescription = "Vérifier les mises à jour",
                        tint = if (isCheckingUpdate) theme.textSecondary else theme.accentPrimary
                    )
                }

                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .size(38.dp)
                        .testTag("hub_header_settings_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = "Réglages",
                        tint = theme.textPrimary
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Compact Shared Open Lo-Fi Mini Player
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("hub_music_player"),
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
                        tint = if (hubState.musicEnabled) theme.accentSecondary else theme.textSecondary.copy(alpha = 0.55f),
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (hubState.musicEnabled) {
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
                            text = "${musicState.totalTracks} pistes Lo-Fi partagées",
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
                            color = theme.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onPreviousMusic,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipPrevious,
                            contentDescription = "Piste précédente",
                            tint = theme.textPrimary
                        )
                    }
                    IconButton(
                        onClick = onToggleMusic,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Icon(
                            imageVector = if (hubState.musicEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                            contentDescription = "Activer ou couper la musique",
                            tint = if (hubState.musicEnabled) theme.accentSecondary else theme.textSecondary
                        )
                    }
                    IconButton(
                        onClick = onNextMusic,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = "Piste suivante",
                            tint = theme.textPrimary
                        )
                    }
                }
            }

            if (!statusBanner.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = theme.accentPrimary.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, theme.accentPrimary.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = statusBanner,
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                            color = theme.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onDismissBanner, modifier = Modifier.size(28.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Fermer",
                                tint = theme.textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 3 Library Filter Tabs
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HubTabChip(
                    label = "Mes jeux (${myGames.size})",
                    selected = selectedTab == 0,
                    accent = theme.accentPrimary,
                    theme = theme,
                    onClick = { selectedTab = 0 },
                    modifier = Modifier.weight(1f)
                )
                HubTabChip(
                    label = "Catalogue (${catalogGames.size})",
                    selected = selectedTab == 1,
                    accent = theme.accentSecondary,
                    theme = theme,
                    onClick = { selectedTab = 1 },
                    modifier = Modifier.weight(1f)
                )
                HubTabChip(
                    label = "Masqués (${hiddenGames.size})",
                    selected = selectedTab == 2,
                    accent = theme.highlightGold,
                    theme = theme,
                    onClick = { selectedTab = 2 },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Games Feed
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 10.dp)
            ) {
                if (visibleGames.isEmpty()) {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            color = theme.surfaceCard,
                            border = BorderStroke(1.dp, theme.cardBorder)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = when (selectedTab) {
                                        0 -> "Aucun jeu actif dans « Mes jeux »"
                                        1 -> "Tous les jeux visibles sont déjà gérés."
                                        else -> "Aucun jeu masqué."
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = theme.textPrimary,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = if (selectedTab == 0) {
                                        "Ouvrez l'onglet Catalogue pour installer AstraStack ou PrismBreak (vos sauvegardes restent conservées)."
                                    } else {
                                        "Utilisez « Masquer » sur un jeu pour l'écarter sans perdre sa progression."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = theme.textSecondary,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                } else {
                    items(visibleGames, key = { it.id }) { game ->
                        val isInstalled = game.id in hubState.installedGameIds
                        val isHidden = game.id in hubState.hiddenGameIds
                        val stats = gameStats[game.id] ?: GameSummaryStats(
                            maxStars = game.maxStars,
                            totalBadges = game.badgeCount
                        )
                        HubGameCard(
                            game = game,
                            stats = stats,
                            theme = theme,
                            isInstalled = isInstalled,
                            isHidden = isHidden,
                            onPlay = { onPlayGame(game.id) },
                            onInstall = { onInstallGame(game.id) },
                            onUninstall = { onUninstallGame(game.id) },
                            onHide = { onHideGame(game.id) },
                            onUnhide = { onUnhideGame(game.id) },
                            onRequestEraseSave = { eraseConfirmTarget = game }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Quick Bottom Navigation Shortcuts
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HubShortcutButton(
                    icon = Icons.Rounded.Palette,
                    label = "Thèmes",
                    accent = theme.accentPrimary,
                    theme = theme,
                    onClick = onOpenThemes,
                    modifier = Modifier.weight(1f)
                )
                HubShortcutButton(
                    icon = Icons.Rounded.Settings,
                    label = "Réglages",
                    accent = theme.accentSecondary,
                    theme = theme,
                    onClick = onOpenSettings,
                    modifier = Modifier.weight(1f)
                )
                HubShortcutButton(
                    icon = Icons.Rounded.Info,
                    label = "À propos",
                    accent = theme.highlightGold,
                    theme = theme,
                    onClick = onOpenAbout,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .clickable {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://ekho.re")))
                        }
                    }
                    .padding(horizontal = 8.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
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

        if (showReminderOnboardingDialog) {
            HubReminderOnboardingDialog(
                theme = theme,
                onAccept = onAcceptReminderOnboarding,
                onDecline = onDeclineReminderOnboarding
            )
        } else if (showStreakWelcomeDialog) {
            HubStreakWelcomeDialog(
                theme = theme,
                currentStreak = hubState.currentStreakDays,
                bestStreak = hubState.bestStreakDays,
                onDismiss = onDismissStreakDialog
            )
        }

        eraseConfirmTarget?.let { target ->
            AlertDialog(
                onDismissRequest = { eraseConfirmTarget = null },
                containerColor = theme.surfaceElevated,
                title = {
                    Text("Effacer la sauvegarde de ${target.title} ?", color = theme.textPrimary)
                },
                text = {
                    Text(
                        "Tous les niveaux débloqués, étoiles, records et badges de ${target.title} seront supprimés sur cet appareil. Le Hub et les autres jeux ne seront pas affectés.",
                        color = theme.textSecondary
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        onEraseGameSave(target.id)
                        eraseConfirmTarget = null
                    }) {
                        Text("Effacer", color = DangerRed, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { eraseConfirmTarget = null }) {
                        Text("Annuler", color = theme.accentPrimary)
                    }
                }
            )
        }

        if (showExitConfirm) {
            AlertDialog(
                onDismissRequest = { showExitConfirm = false },
                containerColor = theme.surfaceElevated,
                title = { Text("Quitter EkHo Gaming ?", color = theme.textPrimary) },
                text = { Text("Voulez-vous fermer le Hub EkHo Gaming ?", color = theme.textSecondary) },
                confirmButton = {
                    TextButton(onClick = {
                        showExitConfirm = false
                        (context as? Activity)?.finish()
                    }) {
                        Text("Quitter", color = theme.accentSecondary)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showExitConfirm = false }) {
                        Text("Annuler", color = theme.accentPrimary)
                    }
                }
            )
        }
    }
}

@Composable
private fun HubTabChip(
    label: String,
    selected: Boolean,
    accent: Color,
    theme: GameTheme,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(40.dp),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) accent.copy(alpha = 0.22f) else theme.surfaceCard,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) accent else theme.cardBorder
        )
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) theme.textPrimary else theme.textSecondary,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun HubGameCard(
    game: EkHoGameDefinition,
    stats: GameSummaryStats,
    theme: GameTheme,
    isInstalled: Boolean,
    isHidden: Boolean,
    onPlay: () -> Unit,
    onInstall: () -> Unit,
    onUninstall: () -> Unit,
    onHide: () -> Unit,
    onUnhide: () -> Unit,
    onRequestEraseSave: () -> Unit
) {
    val accent = Color(game.accentPrimaryHex)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hub_game_card_${game.id}"),
        shape = RoundedCornerShape(22.dp),
        color = theme.surfaceCard,
        border = BorderStroke(1.2.dp, accent.copy(alpha = 0.45f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = painterResource(id = GameRegistry.coverDrawableRes(game.id)),
                    contentDescription = game.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(76.dp)
                        .clip(RoundedCornerShape(16.dp))
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = game.title,
                            style = MaterialTheme.typography.titleLarge,
                            color = theme.textPrimary,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = accent.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = game.category,
                                style = MaterialTheme.typography.labelSmall,
                                color = accent,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = game.tagline,
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                        color = theme.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = null,
                                tint = theme.highlightGold,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "${stats.totalStars}/${game.maxStars}",
                                style = MaterialTheme.typography.labelMedium,
                                color = theme.textPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "Niv. ${stats.highestUnlockedLevel}/${game.levelCount}",
                            style = MaterialTheme.typography.labelMedium,
                            color = theme.accentPrimary
                        )
                        Text(
                            text = "${stats.unlockedBadges}/${game.badgeCount} badges",
                            style = MaterialTheme.typography.labelMedium,
                            color = theme.textSecondary
                        )
                    }
                }
            }

            if (!isInstalled && stats.hasSavedData) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = theme.positiveAccent.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, theme.positiveAccent.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = "Sauvegarde conservée (${stats.totalStars} ★ • Niv. ${stats.highestUnlockedLevel})",
                        style = MaterialTheme.typography.labelSmall,
                        color = theme.positiveAccent,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (isHidden) {
                OutlinedButton(
                    onClick = onUnhide,
                    modifier = Modifier.fillMaxWidth().height(42.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, theme.accentPrimary.copy(alpha = 0.65f))
                ) {
                    Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Réafficher dans le Hub")
                }
            } else if (isInstalled) {
                Button(
                    onClick = onPlay,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .testTag("hub_play_${game.id}"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent,
                        contentColor = Color(0xFF060913)
                    )
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(22.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Jouer à ${game.title}", fontWeight = FontWeight.ExtraBold)
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onUninstall,
                        modifier = Modifier.weight(1f).height(38.dp),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                        border = BorderStroke(1.dp, theme.cardBorder)
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Retirer", fontSize = 12.sp, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onHide,
                        modifier = Modifier.weight(1f).height(38.dp),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                        border = BorderStroke(1.dp, theme.cardBorder)
                    ) {
                        Icon(Icons.Rounded.VisibilityOff, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Masquer", fontSize = 12.sp, maxLines = 1)
                    }
                    if (stats.hasSavedData) {
                        OutlinedButton(
                            onClick = onRequestEraseSave,
                            modifier = Modifier.weight(1f).height(38.dp),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                            border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.5f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = DangerRed)
                        ) {
                            Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Effacer", fontSize = 12.sp, maxLines = 1)
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onInstall,
                        modifier = Modifier.weight(1.6f).height(44.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = theme.accentPrimary,
                            contentColor = theme.onAccentPrimary
                        )
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (stats.hasSavedData) "Réinstaller" else "Installer",
                            fontWeight = FontWeight.Bold
                        )
                    }
                    OutlinedButton(
                        onClick = onHide,
                        modifier = Modifier.weight(1f).height(44.dp),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, theme.cardBorder)
                    ) {
                        Icon(Icons.Rounded.VisibilityOff, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Masquer", fontSize = 12.sp, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun HubShortcutButton(
    icon: ImageVector,
    label: String,
    accent: Color,
    theme: GameTheme,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(50.dp),
        shape = RoundedCornerShape(16.dp),
        color = theme.surfaceCard,
        border = BorderStroke(1.dp, theme.cardBorder)
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = theme.textPrimary,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun HubStreakWelcomeDialog(
    theme: GameTheme,
    currentStreak: Int,
    bestStreak: Int,
    onDismiss: () -> Unit
) {
    val streak = currentStreak.coerceAtLeast(1)
    val iconKind = when {
        streak >= 7 -> BadgeIconKind.ROYAL_CROWN
        streak >= 3 -> BadgeIconKind.LIGHTNING_TWIN
        else -> BadgeIconKind.FLAME_CHEVRON
    }
    val tier = when {
        streak >= 30 -> BadgeTier.PRISM
        streak >= 7 -> BadgeTier.GOLD
        streak >= 3 -> BadgeTier.SILVER
        else -> BadgeTier.BRONZE
    }
    val litDays = ((streak - 1) % 7) + 1

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(26.dp),
            color = theme.surfaceElevated,
            border = BorderStroke(1.5.dp, theme.accentPrimary.copy(alpha = 0.7f))
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                GamingBadgeEmblem(
                    iconKind = iconKind,
                    tier = tier,
                    unlocked = true,
                    size = 64.dp
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "SÉRIE EKHO GAMING",
                    style = MaterialTheme.typography.labelLarge,
                    color = theme.accentPrimary,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (streak == 1) "Jour 1 validé !" else "$streak jours d'affilée !",
                    style = MaterialTheme.typography.headlineMedium,
                    color = theme.textPrimary,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Votre série est partagée entre tous vos jeux du Hub EkHo Gaming !",
                    style = MaterialTheme.typography.bodyMedium,
                    color = theme.textSecondary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    for (day in 1..7) {
                        val lit = day <= litDays
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .background(
                                    color = if (lit) theme.accentPrimary else theme.surfaceCard,
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "$day",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (lit) theme.onAccentPrimary else theme.textSecondary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Record global : $bestStreak jour(s)",
                    style = MaterialTheme.typography.labelMedium,
                    color = theme.highlightGold
                )
                Spacer(modifier = Modifier.height(18.dp))
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = theme.accentPrimary,
                        contentColor = theme.onAccentPrimary
                    )
                ) {
                    Text("C'est parti !", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun HubReminderOnboardingDialog(
    theme: GameTheme,
    onAccept: () -> Unit,
    onDecline: () -> Unit
) {
    Dialog(onDismissRequest = onDecline) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(26.dp),
            color = theme.surfaceElevated,
            border = BorderStroke(1.5.dp, theme.accentPrimary.copy(alpha = 0.7f))
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(62.dp)
                        .background(theme.accentPrimary.copy(alpha = 0.16f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsActive,
                        contentDescription = null,
                        tint = theme.accentPrimary,
                        modifier = Modifier.size(34.dp)
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "NE BRISEZ PAS VOTRE SÉRIE !",
                    style = MaterialTheme.typography.labelLarge,
                    color = theme.accentPrimary,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Activer le rappel quotidien ?",
                    style = MaterialTheme.typography.headlineSmall,
                    color = theme.textPrimary,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Recevez une petite notification 100% locale chaque soir à 20h00 pour garder votre série globale EkHo Gaming.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = theme.textSecondary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(20.dp))
                Button(
                    onClick = onAccept,
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = theme.accentPrimary,
                        contentColor = theme.onAccentPrimary
                    )
                ) {
                    Text("Activer le rappel", fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onDecline,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, theme.cardBorder),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = theme.textSecondary)
                ) {
                    Text("Non, pas de rappel")
                }
            }
        }
    }
}
