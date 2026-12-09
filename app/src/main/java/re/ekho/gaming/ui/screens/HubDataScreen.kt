package re.ekho.gaming.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import re.ekho.gaming.core.hub.EkHoGameDefinition
import re.ekho.gaming.core.hub.GameSummaryStats
import re.ekho.gaming.core.ui.components.AnimatedThemeBackground
import re.ekho.gaming.core.ui.components.ErgonomicBottomBackBar
import re.ekho.gaming.core.ui.theme.DangerRed
import re.ekho.gaming.core.ui.theme.GameTheme
import re.ekho.gaming.data.GameRegistry
import re.ekho.gaming.data.HubState
import re.ekho.gaming.ui.components.GameLogoArtwork

@Composable
fun HubDataScreen(
    theme: GameTheme,
    hubState: HubState,
    gameStats: Map<String, GameSummaryStats>,
    statusBanner: String?,
    onDismissBanner: () -> Unit,
    onUninstallGame: (String) -> Unit,
    onHideGame: (String) -> Unit,
    onUnhideGame: (String) -> Unit,
    onEraseGameSave: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    var hideConfirmTarget by remember { mutableStateOf<EkHoGameDefinition?>(null) }
    var uninstallConfirmTarget by remember { mutableStateOf<EkHoGameDefinition?>(null) }
    var eraseConfirmTarget by remember { mutableStateOf<EkHoGameDefinition?>(null) }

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
            Text(
                text = "DONNÉES DES JEUX",
                style = MaterialTheme.typography.headlineLarge,
                color = theme.textPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Masquez un jeu, retirez un jeu téléchargé ou effacez sa progression.",
                style = MaterialTheme.typography.bodyMedium,
                color = theme.textSecondary
            )

            if (!statusBanner.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(12.dp))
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

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(top = 2.dp, bottom = 14.dp)
            ) {
                items(GameRegistry.allGames, key = { it.id }) { game ->
                    val isInstalled = game.id in hubState.installedGameIds
                    val isHidden = game.id in hubState.hiddenGameIds
                    val isPreinstalled = GameRegistry.isPreinstalled(game.id)
                    val stats = gameStats[game.id] ?: GameSummaryStats(
                        maxStars = game.maxStars,
                        totalBadges = game.badgeCount
                    )

                    val statusLabel = when {
                        isHidden -> "Masqué"
                        isInstalled -> "Installé"
                        else -> "Non installé"
                    }
                    val statusColor = when {
                        isHidden -> if (theme.isLight) Color(0xFFB45309) else theme.highlightGold
                        isInstalled -> theme.positiveAccent
                        else -> theme.textSecondary
                    }
                    val secondaryBorder = if (theme.isLight) Color(0x3D0F172A) else theme.cardBorder

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = theme.surfaceCard,
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (theme.isLight) Color(0x330F172A) else theme.cardBorder
                        )
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                GameLogoArtwork(
                                    game = game,
                                    modifier = Modifier.size(56.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = game.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = theme.textPrimary,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = statusColor.copy(alpha = if (theme.isLight) 0.14f else 0.16f),
                                            border = BorderStroke(
                                                1.dp,
                                                statusColor.copy(alpha = if (theme.isLight) 0.55f else 0.35f)
                                            )
                                        ) {
                                            Text(
                                                text = statusLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = statusColor,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = if (stats.hasSavedData) {
                                            "${stats.totalStars}/${game.maxStars} ★ • Niv. ${stats.highestUnlockedLevel}/${game.levelCount} • ${stats.unlockedBadges}/${game.badgeCount} badges"
                                        } else {
                                            "Aucune progression enregistrée"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = theme.textSecondary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (isHidden) {
                                    OutlinedButton(
                                        onClick = { onUnhideGame(game.id) },
                                        modifier = Modifier.weight(1f).height(38.dp),
                                        shape = RoundedCornerShape(12.dp),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                        border = BorderStroke(1.dp, theme.accentPrimary.copy(alpha = 0.7f))
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Visibility,
                                            contentDescription = null,
                                            tint = theme.accentPrimary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = "Réafficher",
                                            color = theme.textPrimary,
                                            fontSize = 12.sp,
                                            maxLines = 1
                                        )
                                    }
                                } else {
                                    OutlinedButton(
                                        onClick = { hideConfirmTarget = game },
                                        modifier = Modifier.weight(1f).height(38.dp),
                                        shape = RoundedCornerShape(12.dp),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                        border = BorderStroke(1.dp, secondaryBorder)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.VisibilityOff,
                                            contentDescription = null,
                                            tint = theme.textPrimary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = "Masquer",
                                            color = theme.textPrimary,
                                            fontSize = 12.sp,
                                            maxLines = 1
                                        )
                                    }
                                }

                                if (isInstalled && !isPreinstalled) {
                                    OutlinedButton(
                                        onClick = { uninstallConfirmTarget = game },
                                        modifier = Modifier.weight(1f).height(38.dp),
                                        shape = RoundedCornerShape(12.dp),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                        border = BorderStroke(1.dp, secondaryBorder)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = null,
                                            tint = theme.textPrimary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = "Retirer",
                                            color = theme.textPrimary,
                                            fontSize = 12.sp,
                                            maxLines = 1
                                        )
                                    }
                                }

                                OutlinedButton(
                                    onClick = { eraseConfirmTarget = game },
                                    enabled = stats.hasSavedData,
                                    modifier = Modifier.weight(1f).height(38.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                    border = BorderStroke(
                                        width = 1.dp,
                                        color = if (stats.hasSavedData) {
                                            DangerRed.copy(alpha = 0.6f)
                                        } else {
                                            secondaryBorder.copy(alpha = 0.45f)
                                        }
                                    ),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = DangerRed,
                                        disabledContentColor = theme.textSecondary.copy(alpha = 0.45f)
                                    )
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteForever,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = "Effacer",
                                        fontSize = 12.sp,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            ErgonomicBottomBackBar(
                theme = theme,
                onBack = onBack,
                backTestTag = "hub_data_back"
            )
        }

        hideConfirmTarget?.let { target ->
            AlertDialog(
                onDismissRequest = { hideConfirmTarget = null },
                containerColor = theme.surfaceElevated,
                title = { Text("Masquer ${target.title} ?", color = theme.textPrimary) },
                text = {
                    Text(
                        "${target.title} sera déplacé dans l'onglet « Masqués ». Votre progression est conservée et vous pourrez le réafficher à tout moment.",
                        color = theme.textSecondary
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        onHideGame(target.id)
                        hideConfirmTarget = null
                    }) {
                        Text("Masquer", color = theme.accentPrimary, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { hideConfirmTarget = null }) {
                        Text("Annuler", color = theme.textSecondary)
                    }
                }
            )
        }

        uninstallConfirmTarget?.let { target ->
            AlertDialog(
                onDismissRequest = { uninstallConfirmTarget = null },
                containerColor = theme.surfaceElevated,
                title = { Text("Retirer ${target.title} ?", color = theme.textPrimary) },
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

        eraseConfirmTarget?.let { target ->
            AlertDialog(
                onDismissRequest = { eraseConfirmTarget = null },
                containerColor = theme.surfaceElevated,
                title = { Text("Effacer la sauvegarde de ${target.title} ?", color = theme.textPrimary) },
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
    }
}
