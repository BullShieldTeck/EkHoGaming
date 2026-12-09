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
import re.ekho.gaming.core.ui.components.AnimatedThemeBackground
import re.ekho.gaming.core.ui.components.ErgonomicBottomBackBar
import re.ekho.gaming.core.ui.components.GamingBadgeEmblem
import re.ekho.gaming.core.ui.theme.GameTheme
import re.ekho.gaming.jungleblast.data.BadgeCatalog
import re.ekho.gaming.jungleblast.data.GameBadge
import re.ekho.gaming.jungleblast.data.JungleBlastProgress

@Composable
fun StatsBadgesScreen(
    theme: GameTheme,
    progress: JungleBlastProgress,
    bestStreakDays: Int,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val unlockedSet = BadgeCatalog.unlockedIds(progress, bestStreakDays)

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

            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 12.dp)
            ) {
                item(span = { GridItemSpan(2) }) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = theme.surfaceCard,
                        border = BorderStroke(1.dp, theme.cardBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                StatPair("Étoiles Campagne", "${progress.totalStars} / 360", theme)
                                StatPair("Niveaux débloqués", "${progress.highestUnlockedLevel} / 120", theme)
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                StatPair("Record Infini", "${progress.endlessHighScore}", theme)
                                StatPair("Meilleure vague", "Vague ${progress.endlessBestWave}", theme)
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                StatPair("Lignes complétées", "${progress.totalLinesCleared}", theme)
                                StatPair("Gemmes récoltées", "${progress.totalGemsCollected}", theme)
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                StatPair("Max Combo / Parfaits", "x${progress.maxComboEver} • ${progress.perfectClears}", theme)
                                StatPair("Meilleure série", "$bestStreakDays j", theme)
                            }
                        }
                    }
                }

                items(BadgeCatalog.all, key = { it.id }) { badge ->
                    BadgeCard(
                        badge = badge,
                        unlocked = badge.id in unlockedSet,
                        progressText = badge.progressText(progress, bestStreakDays),
                        theme = theme
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            ErgonomicBottomBackBar(theme = theme, onBack = onBack, backTestTag = "jungleblast_stats_back")
        }
    }
}

@Composable
private fun StatPair(label: String, value: String, theme: GameTheme) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = theme.textSecondary)
        Text(value, style = MaterialTheme.typography.titleMedium, color = theme.textPrimary, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun BadgeCard(
    badge: GameBadge,
    unlocked: Boolean,
    progressText: String,
    theme: GameTheme
) {
    val tierColor = badge.tier.borderColor
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = if (unlocked) theme.surfaceCard else theme.surfaceCard.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, if (unlocked) tierColor.copy(alpha = 0.8f) else theme.cardBorder.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(contentAlignment = Alignment.TopEnd) {
                GamingBadgeEmblem(
                    iconKind = badge.iconKind,
                    tier = badge.tier,
                    unlocked = unlocked,
                    size = 48.dp
                )
                if (unlocked) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = tierColor, modifier = Modifier.size(16.dp))
                } else {
                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = theme.textSecondary.copy(alpha = 0.7f), modifier = Modifier.size(14.dp))
                }
            }
            Text(badge.title, style = MaterialTheme.typography.labelLarge, color = theme.textPrimary, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(badge.description, style = MaterialTheme.typography.bodySmall, color = theme.textSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(
                text = if (unlocked) "Débloqué" else progressText,
                style = MaterialTheme.typography.labelSmall,
                color = if (unlocked) tierColor else theme.accentSecondary,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
