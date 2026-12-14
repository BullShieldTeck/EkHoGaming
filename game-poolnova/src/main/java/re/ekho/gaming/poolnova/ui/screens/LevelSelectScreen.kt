package re.ekho.gaming.poolnova.ui.screens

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import re.ekho.gaming.core.ui.components.AnimatedThemeBackground
import re.ekho.gaming.core.ui.components.ErgonomicBottomBackBar
import re.ekho.gaming.core.ui.theme.GameTheme
import re.ekho.gaming.poolnova.data.PoolNovaProgress
import re.ekho.gaming.poolnova.engine.LevelCatalog
import re.ekho.gaming.poolnova.engine.LevelMetadata
import re.ekho.gaming.poolnova.engine.MatchMode

private val chapterLabels = (1..12).map { ch ->
    val romans = listOf("I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X", "XI", "XII")
    ch to "Ch. ${romans[ch - 1]}"
}

@Composable
fun LevelSelectScreen(
    theme: GameTheme,
    progress: PoolNovaProgress,
    onSelectLevel: (Int) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    var selectedChapter by remember {
        mutableIntStateOf(((progress.highestUnlockedLevel - 1) / 10 + 1).coerceIn(1, 12))
    }
    var lockedTarget by remember { mutableStateOf<LevelMetadata?>(null) }
    val chapterRowState = rememberLazyListState()

    LaunchedEffect(selectedChapter) {
        chapterRowState.animateScrollToItem((selectedChapter - 1).coerceIn(0, 11))
    }

    val chapterLevels = remember(selectedChapter) {
        LevelCatalog.allMetadata.filter { it.chapter == selectedChapter }
    }
    val chapterInfo = remember(selectedChapter) {
        LevelCatalog.chapters.firstOrNull { it.chapter == selectedChapter } ?: LevelCatalog.chapters.first()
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
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "CAMPAGNE",
                    style = MaterialTheme.typography.headlineMedium,
                    color = theme.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = theme.surfaceCard,
                    border = BorderStroke(1.2.dp, theme.highlightGold.copy(alpha = 0.65f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = "${progress.totalStars}/360",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = theme.highlightGold
                        )
                        Icon(Icons.Rounded.Star, contentDescription = null, tint = theme.highlightGold, modifier = Modifier.size(18.dp))
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            LazyRow(
                state = chapterRowState,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(chapterLabels) { (ch, label) ->
                    val selected = selectedChapter == ch
                    FilterChip(
                        selected = selected,
                        onClick = { selectedChapter = ch },
                        label = { Text(label, fontWeight = FontWeight.SemiBold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = theme.accentPrimary,
                            selectedLabelColor = theme.onAccentPrimary,
                            containerColor = theme.surfaceCard,
                            labelColor = theme.textSecondary
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = theme.surfaceCard,
                border = BorderStroke(1.dp, theme.cardBorder)
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    Text(
                        text = "${chapterInfo.chapter}. ${chapterInfo.title}",
                        style = MaterialTheme.typography.titleMedium,
                        color = theme.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${chapterInfo.subtitle} • Boss : ${chapterInfo.bossTitle}",
                        style = MaterialTheme.typography.bodySmall,
                        color = theme.textSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 148.dp),
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 8.dp)
            ) {
                items(chapterLevels, key = { it.number }) { level ->
                    val unlocked = level.number <= progress.highestUnlockedLevel
                    val stars = progress.levelStars[level.number] ?: 0
                    val bestScore = progress.levelBestScores[level.number] ?: 0
                    val accent = if (level.isBoss) theme.accentSecondary else theme.accentPrimary

                    Surface(
                        onClick = {
                            if (unlocked) onSelectLevel(level.number) else lockedTarget = level
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("poolnova_level_${level.number}"),
                        shape = RoundedCornerShape(18.dp),
                        color = if (unlocked) theme.surfaceCard else theme.surfaceCard.copy(alpha = 0.52f),
                        border = BorderStroke(
                            width = if (unlocked && level.isBoss) 1.5.dp else 1.dp,
                            color = if (unlocked) accent.copy(alpha = 0.55f) else theme.cardBorder
                        )
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (level.isBoss) "BOSS ${level.number}" else "Niv. ${level.number}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (unlocked) accent else theme.textSecondary,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                if (!unlocked) {
                                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = theme.textSecondary, modifier = Modifier.size(16.dp))
                                } else if (level.isBoss) {
                                    Icon(Icons.Rounded.Warning, contentDescription = null, tint = theme.accentSecondary, modifier = Modifier.size(16.dp))
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (level.isBoss) level.bossName else level.title,
                                style = MaterialTheme.typography.bodySmall,
                                color = theme.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (level.matchMode == MatchMode.VS_AI) "Match IA" else "Défi ${level.shotLimit} coups",
                                style = MaterialTheme.typography.labelSmall,
                                color = theme.textSecondary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                    for (s in 1..3) {
                                        Icon(
                                            imageVector = if (s <= stars) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                            contentDescription = null,
                                            tint = if (s <= stars) theme.highlightGold else theme.textSecondary.copy(alpha = 0.35f),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                if (bestScore > 0) {
                                    Text(
                                        text = "$bestScore pts",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = theme.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            ErgonomicBottomBackBar(theme = theme, onBack = onBack, backTestTag = "poolnova_levels_back")
        }

        lockedTarget?.let { target ->
            AlertDialog(
                onDismissRequest = { lockedTarget = null },
                containerColor = theme.surfaceElevated,
                title = { Text("Niveau ${target.number} verrouillé", color = theme.textPrimary) },
                text = {
                    Text(
                        text = "Remportez d'abord le niveau ${target.number - 1} pour accéder à cette table du Club EkHo.",
                        color = theme.textSecondary
                    )
                },
                confirmButton = {
                    TextButton(onClick = { lockedTarget = null }) {
                        Text("Compris", color = theme.accentPrimary, fontWeight = FontWeight.Bold)
                    }
                }
            )
        }
    }
}
