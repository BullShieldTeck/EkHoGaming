package re.ekho.gaming.ui.screens

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.zIndex
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.launch
import re.ekho.gaming.core.R as CoreR
import re.ekho.gaming.core.audio.MusicPlaybackState
import re.ekho.gaming.core.data.BadgeIconKind
import re.ekho.gaming.core.data.BadgeTier
import re.ekho.gaming.core.hub.EkHoGameDefinition
import re.ekho.gaming.core.hub.GameSummaryStats
import re.ekho.gaming.core.ui.components.AnimatedThemeBackground
import re.ekho.gaming.core.ui.components.GamingBadgeEmblem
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
    onToggleMusic: () -> Unit,
    onPreviousMusic: () -> Unit,
    onNextMusic: () -> Unit,
    onOpenData: () -> Unit,
    onOpenLeaderboard: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAbout: () -> Unit,
    onCheckUpdates: () -> Unit,
    onReorderGames: (List<String>) -> Unit = {},
    onReorderHapticTick: () -> Unit = {},
    gamesListState: LazyListState = rememberLazyListState(),
    selectedGenre: String? = null,
    onSelectGenre: (String?) -> Unit = {}
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var showFilterMenu by remember { mutableStateOf(false) }
    var showExitConfirm by remember { mutableStateOf(false) }

    BackHandler { showExitConfirm = true }

    val activeGames = remember(hubState.hiddenGameIds, hubState.gameOrder) {
        GameRegistry.orderedGames(hubState.gameOrder).filter { it.id !in hubState.hiddenGameIds }
    }
    var localOrder by remember { mutableStateOf(activeGames) }
    var draggingGameId by remember { mutableStateOf<String?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    val itemHeightsPx = remember { mutableStateMapOf<String, Int>() }
    val spacingPx = with(LocalDensity.current) { 14.dp.toPx() }
    val latestLocalOrder by rememberUpdatedState(localOrder)

    LaunchedEffect(activeGames, draggingGameId) {
        if (draggingGameId == null) {
            localOrder = activeGames
        }
    }

    val availableGenres = remember(localOrder) {
        localOrder.map { it.category }.distinct()
    }
    val visibleGames = remember(localOrder, selectedGenre) {
        if (selectedGenre != null) {
            localOrder.filter { it.category == selectedGenre }
        } else {
            localOrder
        }
    }
    val canReorder = selectedGenre == null && visibleGames.size > 1
    val canScrollForward by remember { derivedStateOf { gamesListState.canScrollForward } }
    val canScrollBackward by remember { derivedStateOf { gamesListState.canScrollBackward } }
    val showScrollbar = canScrollForward || canScrollBackward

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

            Spacer(modifier = Modifier.height(14.dp))

            // Compact, airy Games Section Header + Filter Dropdown
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "Mes jeux (${visibleGames.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = theme.textPrimary,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (selectedGenre != null) {
                        val chipAccent = readableAccentForTheme(theme.accentSecondary, theme.isLight)
                        Surface(
                            onClick = { onSelectGenre(null) },
                            shape = RoundedCornerShape(50),
                            color = chipAccent.copy(alpha = if (theme.isLight) 0.14f else 0.18f),
                            border = BorderStroke(1.dp, chipAccent.copy(alpha = 0.65f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = selectedGenre!!,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = chipAccent,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Retirer le filtre",
                                    tint = chipAccent,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                    }
                }

                if (availableGenres.size > 1) {
                    val filterAccent = readableAccentForTheme(
                        if (selectedGenre != null) theme.accentSecondary else theme.accentPrimary,
                        theme.isLight
                    )
                    Box {
                        Surface(
                            onClick = { showFilterMenu = true },
                            modifier = Modifier.testTag("hub_filter_btn"),
                            shape = RoundedCornerShape(12.dp),
                            color = if (selectedGenre != null) {
                                filterAccent.copy(alpha = if (theme.isLight) 0.14f else 0.18f)
                            } else if (theme.isLight) {
                                Color.White
                            } else {
                                theme.surfaceCard
                            },
                            border = BorderStroke(
                                width = if (selectedGenre != null) 1.3.dp else 1.dp,
                                color = if (selectedGenre != null) {
                                    filterAccent
                                } else if (theme.isLight) {
                                    Color(0x470F172A)
                                } else {
                                    theme.cardBorder
                                }
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.FilterList,
                                    contentDescription = null,
                                    tint = filterAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Filtrer",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = theme.textPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                        }
                        DropdownMenu(
                            expanded = showFilterMenu,
                            onDismissRequest = { showFilterMenu = false },
                            containerColor = theme.surfaceElevated
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "Tous les genres (${activeGames.size})",
                                        color = if (selectedGenre == null) filterAccent else theme.textPrimary,
                                        fontWeight = if (selectedGenre == null) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                trailingIcon = if (selectedGenre == null) {
                                    {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = filterAccent,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                } else null,
                                onClick = {
                                    onSelectGenre(null)
                                    showFilterMenu = false
                                }
                            )
                            availableGenres.forEach { genre ->
                                val count = activeGames.count { it.category == genre }
                                val isSelected = selectedGenre == genre
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = "$genre ($count)",
                                            color = if (isSelected) filterAccent else theme.textPrimary,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    trailingIcon = if (isSelected) {
                                        {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                tint = filterAccent,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    } else null,
                                    onClick = {
                                        onSelectGenre(if (isSelected) null else genre)
                                        showFilterMenu = false
                                    }
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Games Feed with Visible Scrollbar & Bottom "Plus de jeux" Scroll Cue
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                LazyColumn(
                    state = gamesListState,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(end = if (showScrollbar) 10.dp else 0.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    contentPadding = PaddingValues(top = 2.dp, bottom = if (canScrollForward) 44.dp else 14.dp)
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
                                        text = if (selectedGenre != null) {
                                            "Aucun jeu dans la catégorie « $selectedGenre »"
                                        } else {
                                            "Tous les jeux sont actuellement masqués"
                                        },
                                        style = MaterialTheme.typography.titleMedium,
                                        color = theme.textPrimary,
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = if (selectedGenre != null) {
                                            "Retirez le filtre pour revoir tous vos jeux."
                                        } else {
                                            "Ouvrez « Données » en bas de l'accueil pour réafficher vos jeux."
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = theme.textSecondary,
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    OutlinedButton(
                                        onClick = {
                                            if (selectedGenre != null) onSelectGenre(null) else onOpenData()
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, theme.accentPrimary.copy(alpha = 0.7f))
                                    ) {
                                        Text(if (selectedGenre != null) "Afficher tous les genres" else "Ouvrir Données")
                                    }
                                }
                            }
                        }
                    } else {
                        items(visibleGames, key = { it.id }) { game ->
                            val stats = gameStats[game.id] ?: GameSummaryStats(
                                maxStars = game.maxStars,
                                totalBadges = game.badgeCount
                            )
                            val isDragging = draggingGameId == game.id
                            val handleModifier = Modifier.pointerInput(game.id, canReorder) {
                                if (!canReorder) return@pointerInput
                                detectDragGestures(
                                    onDragStart = {
                                        draggingGameId = game.id
                                        dragOffsetY = 0f
                                        onReorderHapticTick()
                                    },
                                    onDragEnd = {
                                        val finalIds = latestLocalOrder.map { it.id }
                                        draggingGameId = null
                                        dragOffsetY = 0f
                                        onReorderGames(finalIds)
                                    },
                                    onDragCancel = {
                                        val finalIds = latestLocalOrder.map { it.id }
                                        draggingGameId = null
                                        dragOffsetY = 0f
                                        onReorderGames(finalIds)
                                    },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        dragOffsetY += dragAmount.y
                                        val orderNow = latestLocalOrder
                                        val idx = orderNow.indexOfFirst { it.id == game.id }
                                        if (idx >= 0) {
                                            val ownH = (itemHeightsPx[game.id] ?: 360).toFloat() + spacingPx
                                            if (dragOffsetY > ownH * 0.55f && idx < orderNow.lastIndex) {
                                                val nextId = orderNow[idx + 1].id
                                                val nextH = (itemHeightsPx[nextId] ?: ownH.toInt()).toFloat() + spacingPx
                                                val mutable = orderNow.toMutableList()
                                                val tmp = mutable[idx]
                                                mutable[idx] = mutable[idx + 1]
                                                mutable[idx + 1] = tmp
                                                localOrder = mutable
                                                dragOffsetY -= nextH
                                                onReorderHapticTick()
                                            } else if (dragOffsetY < -ownH * 0.55f && idx > 0) {
                                                val prevId = orderNow[idx - 1].id
                                                val prevH = (itemHeightsPx[prevId] ?: ownH.toInt()).toFloat() + spacingPx
                                                val mutable = orderNow.toMutableList()
                                                val tmp = mutable[idx]
                                                mutable[idx] = mutable[idx - 1]
                                                mutable[idx - 1] = tmp
                                                localOrder = mutable
                                                dragOffsetY += prevH
                                                onReorderHapticTick()
                                            }
                                        }
                                    }
                                )
                            }

                            HubGameCard(
                                game = game,
                                stats = stats,
                                theme = theme,
                                canReorder = canReorder,
                                isDragging = isDragging,
                                cardModifier = Modifier
                                    .onSizeChanged { itemHeightsPx[game.id] = it.height }
                                    .zIndex(if (isDragging) 2f else 0f)
                                    .graphicsLayer {
                                        translationY = if (isDragging) dragOffsetY else 0f
                                        val scale = if (isDragging) 1.02f else 1f
                                        scaleX = scale
                                        scaleY = scale
                                    },
                                dragHandleModifier = handleModifier,
                                onPlay = { onPlayGame(game.id) },
                                onCategoryClick = {
                                    onSelectGenre(if (selectedGenre == game.category) null else game.category)
                                }
                            )
                        }
                    }
                }

                if (showScrollbar) {
                    val thumbColor = if (theme.isLight) theme.accentPrimary.copy(alpha = 0.85f) else Color(0xFFFACC15).copy(alpha = 0.85f)
                    val trackColor = if (theme.isLight) Color(0x1F0F172A) else Color.White.copy(alpha = 0.14f)
                    Canvas(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .width(4.dp)
                            .fillMaxHeight()
                            .padding(vertical = 6.dp)
                    ) {
                        val layoutInfo = gamesListState.layoutInfo
                        val totalItems = layoutInfo.totalItemsCount.coerceAtLeast(1)
                        val visibleItems = layoutInfo.visibleItemsInfo.size.coerceAtLeast(1)
                        val trackHeight = size.height
                        val thumbFraction = (visibleItems.toFloat() / totalItems.toFloat()).coerceIn(0.22f, 0.88f)
                        val thumbHeight = (trackHeight * thumbFraction).coerceAtLeast(24.dp.toPx())
                        val firstIndex = gamesListState.firstVisibleItemIndex
                        val firstItemSize = layoutInfo.visibleItemsInfo.firstOrNull()?.size?.coerceAtLeast(1) ?: 1
                        val scrollOffsetFraction = gamesListState.firstVisibleItemScrollOffset.toFloat() / firstItemSize.toFloat()
                        val maxStart = (totalItems - visibleItems).coerceAtLeast(1).toFloat()
                        val progress = ((firstIndex + scrollOffsetFraction) / maxStart).coerceIn(0f, 1f)
                        val thumbTop = (trackHeight - thumbHeight) * progress
                        val radius = CornerRadius(size.width / 2f, size.width / 2f)

                        drawRoundRect(
                            color = trackColor,
                            topLeft = Offset.Zero,
                            size = Size(size.width, trackHeight),
                            cornerRadius = radius
                        )
                        drawRoundRect(
                            color = thumbColor,
                            topLeft = Offset(0f, thumbTop),
                            size = Size(size.width, thumbHeight),
                            cornerRadius = radius
                        )
                    }
                }

                androidx.compose.animation.AnimatedVisibility(
                    visible = canScrollForward,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                ) {
                    val cueAccent = if (theme.isLight) theme.accentPrimary else Color(0xFFFACC15)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color.Transparent, theme.bgBottom.copy(alpha = 0.92f))
                                )
                            )
                            .padding(top = 18.dp, bottom = 4.dp),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Surface(
                            onClick = {
                                coroutineScope.launch {
                                    val nextIdx = (gamesListState.firstVisibleItemIndex + 1)
                                        .coerceAtMost((visibleGames.size - 1).coerceAtLeast(0))
                                    gamesListState.animateScrollToItem(nextIdx)
                                }
                            },
                            modifier = Modifier.testTag("hub_scroll_more_cue"),
                            shape = RoundedCornerShape(50),
                            color = theme.surfaceElevated.copy(alpha = 0.96f),
                            border = BorderStroke(1.dp, cueAccent.copy(alpha = 0.72f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = null,
                                    tint = cueAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Plus de jeux",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = theme.textPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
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
private fun HubGameCard(
    game: EkHoGameDefinition,
    stats: GameSummaryStats,
    theme: GameTheme,
    canReorder: Boolean = false,
    isDragging: Boolean = false,
    cardModifier: Modifier = Modifier,
    dragHandleModifier: Modifier = Modifier,
    onPlay: () -> Unit,
    onCategoryClick: () -> Unit
) {
    val accent = readableAccentForTheme(Color(game.accentPrimaryHex), theme.isLight)
    val playButtonContainer = if (!theme.isLight) Color(0xFFFACC15) else accent
    val playButtonContent = if (!theme.isLight) Color(0xFF060913) else Color.White
    Surface(
        modifier = cardModifier
            .fillMaxWidth()
            .testTag("hub_game_card_${game.id}"),
        shape = RoundedCornerShape(22.dp),
        color = if (isDragging) theme.surfaceElevated else theme.surfaceCard,
        border = BorderStroke(
            width = if (isDragging) 1.8.dp else 1.2.dp,
            color = if (isDragging) accent else accent.copy(alpha = if (theme.isLight) 0.55f else 0.45f)
        )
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
                        if (game.isNew) {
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
                        Spacer(modifier = Modifier.weight(1f))
                        if (canReorder) {
                            Icon(
                                imageVector = Icons.Rounded.DragHandle,
                                contentDescription = "Glisser pour réorganiser",
                                tint = if (isDragging) accent else theme.textSecondary.copy(alpha = 0.72f),
                                modifier = dragHandleModifier
                                    .size(28.dp)
                                    .padding(4.dp)
                                    .testTag("hub_drag_handle_${game.id}")
                            )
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

            Spacer(modifier = Modifier.height(10.dp))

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
