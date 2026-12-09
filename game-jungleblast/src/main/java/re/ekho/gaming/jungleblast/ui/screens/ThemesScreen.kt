package re.ekho.gaming.jungleblast.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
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
import androidx.compose.ui.platform.LocalContext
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
    unlockAllThemes: Boolean = false,
    customThemes: List<CustomThemeSpec>,
    statusBanner: String?,
    onDismissBanner: () -> Unit,
    onSelectTheme: (String) -> Unit,
    onCreateTheme: () -> Unit,
    onEditTheme: (String) -> Unit,
    onDeleteTheme: (String) -> Unit,
    onExportTheme: (CustomThemeSpec, Uri) -> Unit,
    onImportTheme: (Uri) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val isSystemDark = isSystemInDarkTheme()

    var pendingExportSpec by remember { mutableStateOf<CustomThemeSpec?>(null) }
    var pendingDeleteSpec by remember { mutableStateOf<CustomThemeSpec?>(null) }
    var lockedThemeTarget by remember { mutableStateOf<GameTheme?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val spec = pendingExportSpec
        pendingExportSpec = null
        if (uri != null && spec != null) onExportTheme(spec, uri)
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onImportTheme(uri)
    }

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
            // Header with prominent Stars counter in top-right on same row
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
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(
                            text = "Vos étoiles",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = activeTheme.textSecondary,
                            maxLines = 1,
                            softWrap = false
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "${progress.totalStars}",
                                style = MaterialTheme.typography.titleLarge.copy(fontSize = 22.sp, fontWeight = FontWeight.ExtraBold),
                                color = activeTheme.highlightGold,
                                maxLines = 1,
                                softWrap = false
                            )
                            Icon(Icons.Rounded.Star, contentDescription = null, tint = activeTheme.highlightGold, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }

            if (!statusBanner.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = activeTheme.accentPrimary.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, activeTheme.accentPrimary.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(statusBanner, style = MaterialTheme.typography.bodySmall, color = activeTheme.textPrimary, modifier = Modifier.weight(1f))
                        IconButton(onClick = onDismissBanner, modifier = Modifier.size(26.dp)) {
                            Icon(Icons.Rounded.Close, contentDescription = "Fermer", tint = activeTheme.textSecondary, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onCreateTheme,
                    modifier = Modifier.weight(1f).height(44.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = activeTheme.accentPrimary,
                        contentColor = activeTheme.onAccentPrimary
                    )
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Créer un thème", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = { importLauncher.launch(arrayOf("application/json")) },
                    modifier = Modifier.height(44.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, activeTheme.cardBorder)
                ) {
                    Icon(Icons.Rounded.FileUpload, contentDescription = null, tint = activeTheme.accentSecondary, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Importer", color = activeTheme.textPrimary)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 10.dp)
            ) {
                if (customThemes.isNotEmpty()) {
                    item {
                        Text("Thèmes personnalisés", style = MaterialTheme.typography.titleMedium, color = activeTheme.textPrimary, fontWeight = FontWeight.Bold)
                    }
                    items(customThemes, key = { it.id }) { spec ->
                        val resolved = spec.toGameTheme()
                        val selected = progress.selectedThemeId == spec.id
                        Surface(
                            onClick = { onSelectTheme(spec.id) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = activeTheme.surfaceCard,
                            border = BorderStroke(if (selected) 1.8.dp else 1.dp, if (selected) activeTheme.accentPrimary else activeTheme.cardBorder)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Text(spec.name, style = MaterialTheme.typography.titleMedium, color = activeTheme.textPrimary, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                    if (selected) {
                                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = activeTheme.accentPrimary, modifier = Modifier.size(20.dp))
                                    }
                                }
                                CoreThemeMiniPreviewCanvas(themeItem = resolved, previewStyle = ThemePreviewStyle.JUNGLEBLAST)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedButton(onClick = { onEditTheme(spec.id) }, modifier = Modifier.weight(1f).height(36.dp), shape = RoundedCornerShape(10.dp), contentPadding = PaddingValues(horizontal = 6.dp)) {
                                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Modifier", fontSize = 12.sp)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            pendingExportSpec = spec
                                            exportLauncher.launch("${spec.name.lowercase().replace(' ', '_')}.json")
                                        },
                                        modifier = Modifier.weight(1f).height(36.dp),
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 6.dp)
                                    ) {
                                        Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Exporter", fontSize = 12.sp)
                                    }
                                    IconButton(onClick = { pendingDeleteSpec = spec }, modifier = Modifier.size(36.dp)) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Supprimer", tint = DangerRed)
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Text("Ambiances intégrées (${GameThemes.all.size})", style = MaterialTheme.typography.titleMedium, color = activeTheme.textPrimary, fontWeight = FontWeight.Bold)
                }

                items(GameThemes.all, key = { it.id }) { rawTheme ->
                    val resolved = remember(rawTheme.id, isSystemDark) {
                        GameThemes.resolveForContext(rawTheme, context, isSystemDark)
                    }
                    val unlocked = progress.isThemeUnlocked(rawTheme.id, unlockAllThemes)
                    val selected = progress.selectedThemeId == rawTheme.id

                    Surface(
                        onClick = { if (unlocked) onSelectTheme(rawTheme.id) else lockedThemeTarget = rawTheme },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = activeTheme.surfaceCard,
                        border = BorderStroke(
                            width = if (selected) 1.8.dp else 1.dp,
                            color = if (selected) activeTheme.accentPrimary else activeTheme.cardBorder
                        )
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(rawTheme.title, style = MaterialTheme.typography.titleMedium, color = activeTheme.textPrimary, fontWeight = FontWeight.Bold)
                                    Text(rawTheme.subtitle, style = MaterialTheme.typography.bodySmall, color = activeTheme.textSecondary)
                                }
                                if (selected) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = activeTheme.accentPrimary, modifier = Modifier.size(22.dp))
                                } else if (!unlocked) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Icon(Icons.Rounded.Lock, contentDescription = null, tint = activeTheme.textSecondary, modifier = Modifier.size(16.dp))
                                        Text("${rawTheme.requiredStars} ★", style = MaterialTheme.typography.labelMedium, color = activeTheme.highlightGold, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                            CoreThemeMiniPreviewCanvas(themeItem = resolved, previewStyle = ThemePreviewStyle.JUNGLEBLAST)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            ErgonomicBottomBackBar(theme = activeTheme, onBack = onBack, backTestTag = "jungleblast_themes_back")
        }

        lockedThemeTarget?.let { target ->
            AlertDialog(
                onDismissRequest = { lockedThemeTarget = null },
                containerColor = activeTheme.surfaceElevated,
                title = { Text("Thème « ${target.title} » verrouillé", color = activeTheme.textPrimary) },
                text = {
                    Text(
                        text = "Il faut ${target.requiredStars} étoiles en Campagne pour débloquer ce thème (vous avez actuellement ${progress.totalStars} ★).",
                        color = activeTheme.textSecondary
                    )
                },
                confirmButton = {
                    TextButton(onClick = { lockedThemeTarget = null }) {
                        Text("OK", color = activeTheme.accentPrimary, fontWeight = FontWeight.Bold)
                    }
                }
            )
        }

        pendingDeleteSpec?.let { target ->
            AlertDialog(
                onDismissRequest = { pendingDeleteSpec = null },
                containerColor = activeTheme.surfaceElevated,
                title = { Text("Supprimer « ${target.name} » ?", color = activeTheme.textPrimary) },
                text = { Text("Ce thème personnalisé sera définitivement supprimé.", color = activeTheme.textSecondary) },
                confirmButton = {
                    TextButton(onClick = {
                        onDeleteTheme(target.id)
                        pendingDeleteSpec = null
                    }) {
                        Text("Supprimer", color = DangerRed, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { pendingDeleteSpec = null }) {
                        Text("Annuler", color = activeTheme.accentPrimary)
                    }
                }
            )
        }
    }
}
