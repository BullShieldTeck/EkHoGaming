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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Storage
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
import re.ekho.gaming.ui.components.GameLogoArtwork
import re.ekho.gaming.ui.components.HubAccountOnboardingDialog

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
    showAccountOnboardingDialog: Boolean,
    isAuthBusy: Boolean,
    authError: String?,
    showAuthSupportContact: Boolean = false,
    onDismissBanner: () -> Unit,
    onAcceptReminderOnboarding: () -> Unit,
    onDeclineReminderOnboarding: () -> Unit,
    onDismissStreakDialog: () -> Unit,
    onClearAuthError: () -> Unit,
    onRegisterAccount: (String, String, () -> Unit) -> Unit,
    onLoginAccount: (String, String, () -> Unit) -> Unit,
    onPlayGuestOnboarding: () -> Unit,
    onPlayGame: (String) -> Unit,
    onInstallGame: (String) -> Unit,
    onUninstallGame: (String) -> Unit,
    onHideGame: (String) -> Unit,
    onUnhideGame: (String) -> Unit,
    onEraseGameSave: (String) -> Unit,
    onToggleMusic: () -> Unit,
    onPreviousMusic: () -> Unit,
    onNextMusic: () -> Unit,
    onOpenData: () -> Unit,
    onOpenLeaderboard: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAbout: () -> Unit,
    onCheckUpdates: () -> Unit
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Mes jeux, 1 = Catalogue, 2 = Masqués
    var selectedGenre by remember { mutableStateOf<String?>(null) }
    var eraseConfirmTarget by remember { mutableStateOf<EkHoGameDefinition?>(null) }
    var uninstallConfirmTarget by remember { mutableStateOf<EkHoGameDefinition?>(null) }
    var hideConfirmTarget by remember { mutableStateOf<EkHoGameDefinition?>(null) }
    var showExitConfirm by remember { mutableStateOf(false) }

    BackHandler { showExitConfirm = true }

    val availableGenres = remember {
        GameRegistry.allGames.map { it.category }.distinct()
    }
    val myGames = remember(hubState) {
        GameRegistry.allGames.filter { it.id in hubState.installedGameIds && it.id !in hubState.hiddenGameIds }
    }
    val catalogGames = remember(hubState) {
        GameRegistry.allGames.filter { it.id !in hubState.installedGameIds && it.id !in hubState.hiddenGameIds }
    }
    val newCatalogGames = remember(catalogGames) {
        catalogGames.filter { it.isNew }
    }
    val hasNewInCatalog = newCatalogGames.isNotEmpty()
    val hiddenGames = remember(hubState) {
        GameRegistry.allGames.filter { it.id in hubState.hiddenGameIds }
    }

    val tabGames = when (selectedTab) {
        0 -> myGames
        1 -> catalogGames
        else -> hiddenGames
    }
    val tabAvailableGenres = remember(tabGames) {
        tabGames.map { it.category }.distinct()
    }
    val visibleGames = if (selectedTab != 2 && selectedGenre != null) {
        tabGames.filter { it.category == selectedGenre }
    } else {
        tabGames
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedThemeBackground(theme = theme)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.displayCutout.union(WindowInsets.statusBars))
                .navigationBarsPadding()
                .widthIn(max = 620.dp)
                .align(Alignment.Center)
                .padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 14.dp)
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
                    color = if (theme.isLight) Color.White else theme.accentPrimary.copy(alpha = 0.16f),
                    border = BorderStroke(
                        width = if (theme.isLight) 1.3.dp else 1.dp,
                        color = theme.accentPrimary.copy(alpha = if (theme.isLight) 0.85f else 0.55f)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocalFireDepartment,
                            contentDescription = null,
                            tint = if (theme.isLight) Color(0xFFD97706) else theme.highlightGold,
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

                Spacer(modifier = Modifier.width(6.dp))

                Surface(
                    onClick = { showExitConfirm = true },
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("hub_exit_btn"),
                    shape = CircleShape,
                    color = if (theme.isLight) Color.White else theme.surfaceCard,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (theme.isLight) Color(0x470F172A) else theme.cardBorder
                    )
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Quitter EkHo Gaming",
                            tint = if (theme.isLight) Color(0xFF334155) else theme.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Compact Shared Open Lo-Fi Mini Player
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("hub_music_player"),
                shape = RoundedCornerShape(20.dp),
                color = theme.surfaceCard,
                border = BorderStroke(1.dp, theme.cardBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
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

            Spacer(modifier = Modifier.height(12.dp))

            // Ligne d'actions rapides : Classement & Mises à jour
            val updateAccent = readableAccentForTheme(theme.accentPrimary, theme.isLight)
            val goldAccent = if (theme.isLight) Color(0xFFD97706) else theme.highlightGold
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    onClick = onOpenLeaderboard,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("hub_leaderboard_btn"),
                    shape = RoundedCornerShape(18.dp),
                    color = if (theme.isLight) Color.White else goldAccent.copy(alpha = 0.12f),
                    border = BorderStroke(
                        width = if (theme.isLight) 1.3.dp else 1.1.dp,
                        color = goldAccent.copy(alpha = if (theme.isLight) 0.78f else 0.62f)
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EmojiEvents,
                            contentDescription = null,
                            tint = goldAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Classement",
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.sp),
                            color = theme.textPrimary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    onClick = onCheckUpdates,
                    enabled = !isCheckingUpdate,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("hub_check_updates_btn"),
                    shape = RoundedCornerShape(18.dp),
                    color = if (theme.isLight) Color.White else updateAccent.copy(alpha = 0.12f),
                    border = BorderStroke(
                        width = if (theme.isLight) 1.3.dp else 1.1.dp,
                        color = updateAccent.copy(alpha = if (theme.isLight) 0.78f else 0.62f)
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SystemUpdate,
                            contentDescription = null,
                            tint = if (isCheckingUpdate) theme.textSecondary else updateAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isCheckingUpdate) "Vérif..." else "Mises à jour",
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.sp),
                            color = if (isCheckingUpdate) theme.textSecondary else theme.textPrimary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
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

            Spacer(modifier = Modifier.height(16.dp))

            // 3 Library Filter Tabs
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HubTabChip(
                    label = "Mes jeux (${myGames.size})",
                    selected = selectedTab == 0,
                    accent = theme.accentPrimary,
                    theme = theme,
                    onClick = {
                        selectedTab = 0
                        selectedGenre = null
                    },
                    modifier = Modifier.weight(1f)
                )
                HubTabChip(
                    label = "Catalogue (${catalogGames.size})",
                    selected = selectedTab == 1,
                    accent = theme.accentSecondary,
                    theme = theme,
                    showNotificationDot = hasNewInCatalog && selectedTab != 1,
                    onClick = {
                        selectedTab = 1
                        selectedGenre = null
                    },
                    modifier = Modifier.weight(1f)
                )
                HubTabChip(
                    label = "Masqués (${hiddenGames.size})",
                    selected = selectedTab == 2,
                    accent = theme.highlightGold,
                    theme = theme,
                    onClick = {
                        selectedTab = 2
                        selectedGenre = null
                    },
                    modifier = Modifier.weight(1f)
                )
            }

            if (selectedTab != 2 && tabGames.isNotEmpty() && tabAvailableGenres.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        HubGenreFilterChip(
                            label = "Tous",
                            selected = selectedGenre == null,
                            accent = theme.accentPrimary,
                            theme = theme,
                            onClick = { selectedGenre = null }
                        )
                    }
                    items(tabAvailableGenres) { genre ->
                        val isGenreSelected = selectedGenre == genre
                        HubGenreFilterChip(
                            label = genre,
                            selected = isGenreSelected,
                            accent = theme.accentSecondary,
                            theme = theme,
                            onClick = {
                                selectedGenre = if (isGenreSelected) null else genre
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Games Feed
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(top = 2.dp, bottom = 18.dp)
            ) {
                if (selectedTab == 0 && hasNewInCatalog) {
                    item(key = "hub_new_catalog_banner") {
                        val dotColor = if (theme.isLight) Color(0xFF047857) else Color(0xFFFACC15)
                        Surface(
                            onClick = {
                                selectedTab = 1
                                selectedGenre = null
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("hub_new_catalog_banner"),
                            shape = RoundedCornerShape(16.dp),
                            color = dotColor.copy(alpha = if (theme.isLight) 0.12f else 0.14f),
                            border = BorderStroke(1.2.dp, dotColor.copy(alpha = 0.65f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color(0xFF10B981).copy(alpha = 0.22f),
                                    border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.7f))
                                ) {
                                    Text(
                                        text = "NOUVEAU",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (theme.isLight) Color(0xFF047857) else Color(0xFF10B981),
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                    )
                                }
                                Text(
                                    text = "Disponible dans Catalogue : ${newCatalogGames.joinToString(", ") { it.title }}",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                                    color = theme.textPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "Voir",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = dotColor,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.width(2.dp))
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                        contentDescription = null,
                                        tint = dotColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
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
                                    text = when {
                                        selectedTab != 2 && selectedGenre != null -> "Aucun jeu dans la catégorie « $selectedGenre »"
                                        selectedTab == 0 -> "Aucun jeu actif dans « Mes jeux »"
                                        selectedTab == 1 -> "Aucun nouveau jeu pour le moment"
                                        else -> "Aucun jeu masqué."
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = theme.textPrimary,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = when {
                                        selectedTab != 2 && selectedGenre != null -> "Touchez « Tous » pour afficher l'ensemble des genres disponibles."
                                        selectedTab == 0 -> "Ouvrez l'onglet Catalogue ou Masqués pour ajouter ou réafficher un jeu."
                                        selectedTab == 1 -> "Surveillez les mises à jour du Hub pour découvrir les prochains jeux !"
                                        else -> "Ouvrez « Données » en bas de l'accueil pour masquer un jeu sans perdre sa progression."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = theme.textSecondary,
                                    textAlign = TextAlign.Center
                                )
                                if (selectedTab != 2 && selectedGenre != null) {
                                    Spacer(modifier = Modifier.height(12.dp))
                                    OutlinedButton(
                                        onClick = { selectedGenre = null },
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, theme.accentPrimary.copy(alpha = 0.7f))
                                    ) {
                                        Text("Afficher tous les genres")
                                    }
                                } else if (selectedTab == 1) {
                                    Spacer(modifier = Modifier.height(14.dp))
                                    val catalogUpdateAccent = readableAccentForTheme(theme.accentPrimary, theme.isLight)
                                    OutlinedButton(
                                        onClick = onCheckUpdates,
                                        enabled = !isCheckingUpdate,
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.2.dp, catalogUpdateAccent.copy(alpha = 0.75f))
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.SystemUpdate,
                                            contentDescription = null,
                                            tint = catalogUpdateAccent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (isCheckingUpdate) "Vérification..." else "Vérifier les mises à jour",
                                            color = theme.textPrimary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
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
                            allowManagement = (selectedTab == 1),
                            isPreinstalled = GameRegistry.isPreinstalled(game.id),
                            onPlay = { onPlayGame(game.id) },
                            onInstall = { onInstallGame(game.id) },
                            onRequestUninstall = { uninstallConfirmTarget = game },
                            onRequestHide = { hideConfirmTarget = game },
                            onUnhide = { onUnhideGame(game.id) },
                            onRequestEraseSave = { eraseConfirmTarget = game },
                            onCategoryClick = {
                                if (selectedTab != 2) {
                                    selectedGenre = if (selectedGenre == game.category) null else game.category
                                }
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Clean 3-Button Bottom Navigation Shortcuts (Données, Réglages & À propos)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HubShortcutButton(
                    icon = Icons.Rounded.Storage,
                    label = "Données",
                    accent = readableAccentForTheme(theme.accentPrimary, theme.isLight),
                    theme = theme,
                    onClick = onOpenData,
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
                    accent = if (theme.isLight) Color(0xFFD97706) else theme.highlightGold,
                    theme = theme,
                    onClick = onOpenAbout,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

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
        } else if (showAccountOnboardingDialog) {
            HubAccountOnboardingDialog(
                theme = theme,
                isBusy = isAuthBusy,
                errorMessage = authError,
                showSupportContact = showAuthSupportContact,
                onClearError = onClearAuthError,
                onRegisterAccount = onRegisterAccount,
                onLoginAccount = onLoginAccount,
                onPlayGuest = onPlayGuestOnboarding
            )
        }

        uninstallConfirmTarget?.let { target ->
            AlertDialog(
                onDismissRequest = { uninstallConfirmTarget = null },
                containerColor = theme.surfaceElevated,
                title = {
                    Text("Retirer ${target.title} ?", color = theme.textPrimary)
                },
                text = {
                    Text(
                        "Le jeu sera retiré de « Mes jeux », mais votre sauvegarde sera conservée. Vous pourrez le réinstaller à tout moment depuis le Catalogue.",
                        color = theme.textSecondary
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        onUninstallGame(target.id)
                        uninstallConfirmTarget = null
                    }) {
                        Text("Retirer", color = DangerRed, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { uninstallConfirmTarget = null }) {
                        Text("Annuler", color = theme.accentPrimary)
                    }
                }
            )
        }

        hideConfirmTarget?.let { target ->
            AlertDialog(
                onDismissRequest = { hideConfirmTarget = null },
                containerColor = theme.surfaceElevated,
                title = {
                    Text("Masquer ${target.title} ?", color = theme.textPrimary)
                },
                text = {
                    Text(
                        "Le jeu sera masqué de « Mes jeux » et du « Catalogue » sans perdre votre sauvegarde. Vous pourrez le réafficher à tout moment dans l'onglet Masqués.",
                        color = theme.textSecondary
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        onHideGame(target.id)
                        hideConfirmTarget = null
                    }) {
                        Text("Masquer", color = theme.accentSecondary, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { hideConfirmTarget = null }) {
                        Text("Annuler", color = theme.accentPrimary)
                    }
                }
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

/** Assombrit légèrement les couleurs fluo en thème clair pour conserver un contraste net. */
private fun readableAccentForTheme(rawAccent: Color, isLightTheme: Boolean): Color {
    if (!isLightTheme) return rawAccent
    val luminance = 0.2126f * rawAccent.red + 0.7152f * rawAccent.green + 0.0722f * rawAccent.blue
    if (luminance <= 0.46f) return rawAccent
    val factor = 0.50f
    return Color(
        red = (rawAccent.red * factor).coerceIn(0f, 1f),
        green = (rawAccent.green * factor).coerceIn(0f, 1f),
        blue = (rawAccent.blue * factor).coerceIn(0f, 1f),
        alpha = rawAccent.alpha
    )
}

@Composable
private fun HubTabChip(
    label: String,
    selected: Boolean,
    accent: Color,
    theme: GameTheme,
    showNotificationDot: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val effectiveAccent = readableAccentForTheme(accent, theme.isLight)
    val bgColor = when {
        theme.isLight && selected -> effectiveAccent
        theme.isLight -> Color.White
        selected -> effectiveAccent.copy(alpha = 0.22f)
        else -> theme.surfaceCard
    }
    val borderColor = when {
        selected -> effectiveAccent
        theme.isLight -> Color(0x470F172A)
        else -> theme.cardBorder
    }
    val textColor = when {
        theme.isLight && selected -> Color.White
        theme.isLight -> Color(0xFF334155)
        selected -> theme.textPrimary
        else -> theme.textSecondary
    }
    Surface(
        onClick = onClick,
        modifier = modifier.height(42.dp),
        shape = RoundedCornerShape(14.dp),
        color = bgColor,
        border = BorderStroke(
            width = if (selected) 1.5.dp else if (theme.isLight) 1.2.dp else 1.dp,
            color = borderColor
        )
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                if (showNotificationDot) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(if (theme.isLight) Color(0xFF10B981) else Color(0xFFFACC15))
                    )
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = textColor,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun HubGenreFilterChip(
    label: String,
    selected: Boolean,
    accent: Color,
    theme: GameTheme,
    onClick: () -> Unit
) {
    val effectiveAccent = readableAccentForTheme(accent, theme.isLight)
    val bgColor = when {
        theme.isLight && selected -> effectiveAccent
        theme.isLight -> Color.White
        selected -> effectiveAccent.copy(alpha = 0.22f)
        else -> theme.surfaceCard
    }
    val borderColor = when {
        selected -> effectiveAccent
        theme.isLight -> Color(0x470F172A)
        else -> theme.cardBorder
    }
    val textColor = when {
        theme.isLight && selected -> Color.White
        theme.isLight -> Color(0xFF334155)
        selected -> theme.textPrimary
        else -> theme.textSecondary
    }
    Surface(
        onClick = onClick,
        modifier = Modifier.height(34.dp),
        shape = RoundedCornerShape(50),
        color = bgColor,
        border = BorderStroke(
            width = if (selected) 1.4.dp else if (theme.isLight) 1.2.dp else 1.dp,
            color = borderColor
        )
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = textColor,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                softWrap = false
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
    allowManagement: Boolean,
    isPreinstalled: Boolean,
    onPlay: () -> Unit,
    onInstall: () -> Unit,
    onRequestUninstall: () -> Unit,
    onRequestHide: () -> Unit,
    onUnhide: () -> Unit,
    onRequestEraseSave: () -> Unit,
    onCategoryClick: () -> Unit
) {
    val accent = readableAccentForTheme(Color(game.accentPrimaryHex), theme.isLight)
    val playButtonContainer = if (!theme.isLight) Color(0xFFFACC15) else accent
    val playButtonContent = if (!theme.isLight) Color(0xFF060913) else Color.White
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hub_game_card_${game.id}"),
        shape = RoundedCornerShape(22.dp),
        color = theme.surfaceCard,
        border = BorderStroke(1.2.dp, accent.copy(alpha = if (theme.isLight) 0.55f else 0.45f))
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GameLogoArtwork(
                    game = game,
                    modifier = Modifier.size(66.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                            onClick = onCategoryClick,
                            shape = RoundedCornerShape(8.dp),
                            color = accent.copy(alpha = if (theme.isLight) 0.14f else 0.16f),
                            border = BorderStroke(1.dp, accent.copy(alpha = if (theme.isLight) 0.50f else 0.35f))
                        ) {
                            Text(
                                text = game.category,
                                style = MaterialTheme.typography.labelSmall,
                                color = accent,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                        if (game.isNew && !isInstalled && !isHidden) {
                            val newCol = Color(0xFF10B981)
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = newCol.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, newCol.copy(alpha = 0.65f))
                            ) {
                                Text(
                                    text = "NOUVEAU",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (theme.isLight) Color(0xFF047857) else newCol,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = game.tagline,
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                        color = theme.accentPrimary,
                        fontWeight = FontWeight.Medium,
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
                                tint = if (theme.isLight) Color(0xFFD97706) else theme.highlightGold,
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
                    modifier = Modifier.fillMaxWidth().height(38.dp),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                    border = BorderStroke(1.dp, theme.accentPrimary.copy(alpha = 0.65f))
                ) {
                    Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Réafficher dans le Hub", style = MaterialTheme.typography.labelLarge)
                }
            } else if (!allowManagement) {
                Button(
                    onClick = onPlay,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(38.dp)
                        .testTag("hub_play_${game.id}"),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = playButtonContainer,
                        contentColor = playButtonContent
                    )
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Jouer à ${game.title}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else if (isInstalled) {
                Button(
                    onClick = onPlay,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(38.dp)
                        .testTag("hub_play_${game.id}"),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = playButtonContainer,
                        contentColor = playButtonContent
                    )
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Jouer à ${game.title}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (!isPreinstalled) {
                        OutlinedButton(
                            onClick = onRequestUninstall,
                            modifier = Modifier.weight(1f).height(38.dp),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                            border = BorderStroke(1.dp, theme.cardBorder)
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Retirer", fontSize = 12.sp, maxLines = 1)
                        }
                    }
                    OutlinedButton(
                        onClick = onRequestHide,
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
                Button(
                    onClick = onInstall,
                    modifier = Modifier.fillMaxWidth().height(38.dp),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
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

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onRequestHide,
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
        border = BorderStroke(1.dp, if (theme.isLight) Color(0x3D0F172A) else theme.cardBorder)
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
