package re.ekho.gaming.crowncheckers.ui.screens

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import re.ekho.gaming.core.hub.HubSharedAudioState
import re.ekho.gaming.core.ui.components.AnimatedThemeBackground
import re.ekho.gaming.core.ui.components.ErgonomicBottomBackBar
import re.ekho.gaming.core.ui.components.GamingBadgeEmblem
import re.ekho.gaming.core.ui.theme.GameTheme
import re.ekho.gaming.crowncheckers.data.BadgeCatalog
import re.ekho.gaming.crowncheckers.data.CrownCheckersProgress
import re.ekho.gaming.crowncheckers.data.GameBadge

@Composable
fun StatsBadgesScreen(
    theme: GameTheme,
    progress: CrownCheckersProgress,
    sharedAudio: HubSharedAudioState,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val unlockedSet = BadgeCatalog.unlockedIds(progress, sharedAudio.bestStreakDays)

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
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "STATS & BADGES",
                    style = MaterialTheme.typography.headlineMedium,
                    color = theme.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 10.dp)
                )
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = theme.surfaceCard,
                    border = BorderStroke(1.2.dp, theme.highlightGold.copy(alpha = 0.65f)),
                    modifier = Modifier.testTag("stats_badges_counter_badge")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(
                            text = "Badges débloqués",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = theme.textSecondary,
                            maxLines = 1
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = theme.highlightGold, modifier = Modifier.size(18.dp))
                            Text(
                                text = "${unlockedSet.size} / ${BadgeCatalog.all.size}",
                                style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp),
                                color = theme.textPrimary,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            val statCards = listOf(
                Triple("Étoiles Campagne", "${progress.totalStars} / 360 ★", theme.highlightGold),
                Triple("Niveaux débloqués", "${progress.highestUnlockedLevel} / 120", theme.accentPrimary),
                Triple("Record Infini", "${progress.endlessHighScore}", theme.accentSecondary),
                Triple("Meilleure vague", "Vague ${progress.endlessBestWave}", theme.accentPrimary),
                Triple("Pions capturés", "${progress.totalCaptures}", theme.accentSecondary),
                Triple("Rafles multiples", "${progress.totalMultiCaptures}", theme.positiveAccent),
                Triple("Dames promues", "${progress.totalKingsPromoted}", theme.highlightGold),
                Triple("Souverains vaincus", "${progress.bossesDefeated} / 12", theme.accentPrimary)
            )

            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 152.dp),
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 10.dp)
            ) {
                items(statCards) { (label, valText, accent) ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = theme.surfaceCard,
                        border = BorderStroke(1.dp, theme.cardBorder)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(label, style = MaterialTheme.typography.labelMedium, color = theme.textSecondary)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(valText, style = MaterialTheme.typography.titleLarge, color = accent, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }

                item(span = { GridItemSpan(maxLineSpan) }) {
                    Spacer(modifier = Modifier.height(4.dp))
                }

                items(BadgeCatalog.all, key = { it.id }) { badge ->
                    val unlocked = badge.id in unlockedSet
                    BadgeCard(badge, unlocked, progress, sharedAudio.bestStreakDays, theme)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            ErgonomicBottomBackBar(theme = theme, onBack = onBack, backTestTag = "crowncheckers_stats_back")
        }
    }
}

@Composable
private fun BadgeCard(
    badge: GameBadge,
    unlocked: Boolean,
    progress: CrownCheckersProgress,
    bestStreakDays: Int,
    theme: GameTheme
) {
    val tierColor = when {
        !unlocked -> theme.textSecondary.copy(alpha = 0.45f)
        badge.tier.name == "PRISM" -> theme.accentPrimary
        badge.tier.name == "GOLD" -> theme.highlightGold
        badge.tier.name == "SILVER" -> Color(0xFFCBD5E1)
        else -> Color(0xFFD97706)
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (unlocked) theme.surfaceCard else theme.surfaceCard.copy(alpha = 0.55f),
        border = BorderStroke(1.1.dp, if (unlocked) tierColor.copy(alpha = 0.65f) else theme.cardBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                GamingBadgeEmblem(
                    iconKind = badge.iconKind,
                    tier = badge.tier,
                    unlocked = unlocked,
                    size = 42.dp
                )
                Icon(
                    imageVector = if (unlocked) Icons.Rounded.CheckCircle else Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = if (unlocked) theme.positiveAccent else theme.textSecondary.copy(alpha = 0.5f),
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = badge.title,
                style = MaterialTheme.typography.titleSmall,
                color = if (unlocked) theme.textPrimary else theme.textSecondary,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = badge.description,
                style = MaterialTheme.typography.bodySmall,
                color = theme.textSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = badge.progressText(progress, bestStreakDays),
                style = MaterialTheme.typography.labelSmall,
                color = if (unlocked) tierColor else theme.textSecondary,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
