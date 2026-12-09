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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Star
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import re.ekho.gaming.core.data.CustomThemeSpec
import re.ekho.gaming.core.ui.components.AnimatedThemeBackground
import re.ekho.gaming.core.ui.components.CoreThemeMiniPreviewCanvas
import re.ekho.gaming.core.ui.components.ErgonomicBottomBackBar
import re.ekho.gaming.core.ui.components.ThemePreviewStyle
import re.ekho.gaming.core.ui.theme.DangerRed
import re.ekho.gaming.core.ui.theme.GameTheme
import re.ekho.gaming.core.ui.theme.GameThemes
import re.ekho.gaming.jungleblast.data.JungleBlastProgress

@Composable
fun ThemesScreen(
    activeTheme: GameTheme,
    progress: JungleBlastProgress,
    customThemes: List<CustomThemeSpec>,
    unlockAllThemes: Boolean = false,
    statusBanner: String?,
    onDismissBanner: () -> Unit,
    onSelectTheme: (String) -> Unit,
    onCreateCustomTheme: () -> Unit,
    onEditCustomTheme: (CustomThemeSpec) -> Unit,
    onDeleteCustomTheme: (CustomThemeSpec) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    var pendingDeleteSpec by remember { mutableStateOf<CustomThemeSpec?>(null) }
    var lockedThemeTarget by remember { mutableStateOf<GameTheme?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedThemeBackground(theme = activeTheme)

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
                    text = "THÈMES VISUELS",
                    style = MaterialTheme.typography.headlineMedium,
                    color = activeTheme.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 10.dp)
                )
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = activeTheme.surfaceCard,
                    border = BorderStroke(1.2.dp, activeTheme.highlightGold.copy(alpha = 0.65f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Star, contentDescription = null, tint = activeTheme.highlightGold, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("${progress.totalStars}", color = activeTheme.textPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                    }
                }
            }

            statusBanner?.let { msg ->
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = activeTheme.accentPrimary.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, activeTheme.accentPrimary),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(msg, style = MaterialTheme.typography.bodySmall, color = activeTheme.textPrimary, modifier = Modifier.weight(1f))
                        IconButton(onClick = onDismissBanner, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Rounded.Close, contentDescription = null, tint = activeTheme.textSecondary, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Button(
                onClick = onCreateCustomTheme,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = activeTheme.accentPrimary, contentColor = activeTheme.onAccentPrimary)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Créer un thème personnalisé", fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(10.dp))

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 10.dp)
            ) {
                if (customThemes.isNotEmpty()) {
                    items(customThemes, key = { it.id }) { spec ->
                        val previewTheme = spec.toGameTheme()
                        val selected = progress.selectedThemeId == spec.id
                        ThemeCardRow(
                            themeItem = previewTheme,
                            activeTheme = activeTheme,
                            selected = selected,
                            unlocked = true,
                            requiredStars = 0,
                            isCustom = true,
                            onSelect = { onSelectTheme(spec.id) },
                            onEdit = { onEditCustomTheme(spec) },
                            onDelete = { pendingDeleteSpec = spec }
                        )
                    }
                }

                items(GameThemes.all, key = { it.id }) { item ->
                    val unlocked = progress.isThemeUnlocked(item.id, unlockAllThemes)
                    val selected = progress.selectedThemeId == item.id
                    ThemeCardRow(
                        themeItem = item,
                        activeTheme = activeTheme,
                        selected = selected,
                        unlocked = unlocked,
                        requiredStars = if (item.id == GameThemes.JungleCanopy.id) 0 else item.requiredStars,
                        isCustom = false,
                        onSelect = {
                            if (unlocked) onSelectTheme(item.id) else lockedThemeTarget = item
                        }
                    )
                }
            }

            ErgonomicBottomBackBar(
                theme = activeTheme,
                onBack = onBack,
                backTestTag = "themes_back"
            )
        }
    }

    lockedThemeTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { lockedThemeTarget = null },
            containerColor = activeTheme.surfaceCard,
            title = { Text("Thème « ${target.title} » verrouillé", color = activeTheme.textPrimary) },
            text = {
                Text(
                    "Vous avez actuellement ${progress.totalStars} ★. Récoltez ${target.requiredStars} ★ en Campagne (ou activez le déblocage libre dans Paramètres) pour débloquer ce thème.",
                    color = activeTheme.textSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = { lockedThemeTarget = null }) {
                    Text("Compris", color = activeTheme.accentPrimary, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    pendingDeleteSpec?.let { spec ->
        AlertDialog(
            onDismissRequest = { pendingDeleteSpec = null },
            containerColor = activeTheme.surfaceCard,
            title = { Text("Supprimer « ${spec.name} » ?", color = activeTheme.textPrimary) },
            text = { Text("Cette action supprimera définitivement votre thème personnalisé.", color = activeTheme.textSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteCustomTheme(spec)
                        pendingDeleteSpec = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DangerRed)
                ) { Text("Supprimer") }
            },
            dismissButton = {
                OutlinedButton(onClick = { pendingDeleteSpec = null }) { Text("Annuler") }
            }
        )
    }
}

@Composable
private fun ThemeCardRow(
    themeItem: GameTheme,
    activeTheme: GameTheme,
    selected: Boolean,
    unlocked: Boolean,
    requiredStars: Int,
    isCustom: Boolean,
    onSelect: () -> Unit,
    onEdit: () -> Unit = {},
    onDelete: () -> Unit = {}
) {
    Surface(
        onClick = onSelect,
        shape = RoundedCornerShape(18.dp),
        color = activeTheme.surfaceCard,
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) activeTheme.accentPrimary else activeTheme.cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CoreThemeMiniPreviewCanvas(
                themeItem = themeItem,
                previewStyle = ThemePreviewStyle.JUNGLEBLAST,
                modifier = Modifier.size(64.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(themeItem.title, style = MaterialTheme.typography.titleMedium, color = activeTheme.textPrimary, fontWeight = FontWeight.Bold)
                Text(themeItem.subtitle, style = MaterialTheme.typography.bodySmall, color = activeTheme.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (!unlocked) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, tint = activeTheme.highlightGold, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("$requiredStars ★ requises", style = MaterialTheme.typography.labelSmall, color = activeTheme.highlightGold)
                    }
                }
            }
            if (isCustom) {
                IconButton(onClick = onEdit, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Éditer", tint = activeTheme.accentPrimary)
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Rounded.Delete, contentDescription = "Supprimer", tint = DangerRed)
                }
            } else if (selected) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = "Actif", tint = activeTheme.accentPrimary, modifier = Modifier.size(24.dp))
            }
        }
    }
}
