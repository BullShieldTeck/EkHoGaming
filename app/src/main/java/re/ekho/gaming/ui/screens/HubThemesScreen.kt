package re.ekho.gaming.ui.screens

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

@Composable
fun HubThemesScreen(
    activeTheme: GameTheme,
    selectedThemeId: String,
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

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val spec = pendingExportSpec
        pendingExportSpec = null
        if (uri != null && spec != null) {
            onExportTheme(spec, uri)
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onImportTheme(uri)
        }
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
            Text(
                text = "THÈMES DU HUB",
                style = MaterialTheme.typography.headlineLarge,
                color = activeTheme.textPrimary
            )
            Text(
                text = "Les thèmes personnalisés créés ici sont partagés avec tous les jeux.",
                style = MaterialTheme.typography.bodyMedium,
                color = activeTheme.textSecondary
            )

            if (!statusBanner.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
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
                        Text(
                            text = statusBanner,
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                            color = activeTheme.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onDismissBanner, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Rounded.Close, contentDescription = "Fermer", tint = activeTheme.textSecondary)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onCreateTheme,
                    modifier = Modifier.weight(1.3f).height(46.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = activeTheme.accentPrimary,
                        contentColor = activeTheme.onAccentPrimary
                    )
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Créer un thème", fontWeight = FontWeight.Bold, maxLines = 1)
                }
                OutlinedButton(
                    onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                    modifier = Modifier.weight(1f).height(46.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, activeTheme.accentSecondary.copy(alpha = 0.65f))
                ) {
                    Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Importer", maxLines = 1)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 8.dp)
            ) {
                if (customThemes.isNotEmpty()) {
                    item {
                        Text(
                            text = "THÈMES PERSONNALISÉS PARTAGÉS",
                            style = MaterialTheme.typography.labelLarge,
                            color = activeTheme.accentSecondary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    items(customThemes, key = { it.id }) { spec ->
                        val previewTheme = remember(spec) { spec.toGameTheme() }
                        val selected = spec.id == selectedThemeId
                        Surface(
                            onClick = { onSelectTheme(spec.id) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = activeTheme.surfaceCard,
                            border = BorderStroke(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) activeTheme.accentPrimary else activeTheme.cardBorder
                            )
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                CoreThemeMiniPreviewCanvas(
                                    themeItem = previewTheme,
                                    previewStyle = ThemePreviewStyle.GENERIC
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = spec.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = activeTheme.textPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = previewTheme.subtitle,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                                            color = activeTheme.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (selected) {
                                        Icon(
                                            Icons.Rounded.CheckCircle,
                                            contentDescription = "Actif",
                                            tint = activeTheme.accentPrimary
                                        )
                                    }
                                    IconButton(onClick = { onEditTheme(spec.id) }) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "Modifier", tint = activeTheme.textPrimary)
                                    }
                                    IconButton(onClick = {
                                        pendingExportSpec = spec
                                        exportLauncher.launch("${spec.name.lowercase().replace(" ", "_")}.ekhotheme.json")
                                    }) {
                                        Icon(Icons.Rounded.FileUpload, contentDescription = "Exporter", tint = activeTheme.accentSecondary)
                                    }
                                    IconButton(onClick = { pendingDeleteSpec = spec }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Supprimer", tint = DangerRed)
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "AMBIANCES DU HUB (${GameThemes.all.size})",
                        style = MaterialTheme.typography.labelLarge,
                        color = activeTheme.accentPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }

                items(GameThemes.all, key = { it.id }) { rawItem ->
                    val resolved = remember(rawItem, isSystemDark) {
                        GameThemes.resolveForContext(rawItem, context, isSystemDark)
                    }
                    val selected = rawItem.id == selectedThemeId
                    Surface(
                        onClick = { onSelectTheme(rawItem.id) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = activeTheme.surfaceCard,
                        border = BorderStroke(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) activeTheme.accentPrimary else activeTheme.cardBorder
                        )
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            CoreThemeMiniPreviewCanvas(
                                themeItem = resolved,
                                previewStyle = ThemePreviewStyle.GENERIC
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = resolved.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = activeTheme.textPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = resolved.subtitle,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                                        color = activeTheme.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = "Actif",
                                        tint = activeTheme.accentPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            ErgonomicBottomBackBar(
                theme = activeTheme,
                onBack = onBack,
                backTestTag = "hub_themes_back"
            )
        }

        pendingDeleteSpec?.let { target ->
            AlertDialog(
                onDismissRequest = { pendingDeleteSpec = null },
                containerColor = activeTheme.surfaceElevated,
                title = { Text("Supprimer « ${target.name} » ?", color = activeTheme.textPrimary) },
                text = { Text("Ce thème personnalisé ne sera plus disponible dans vos jeux.", color = activeTheme.textSecondary) },
                confirmButton = {
                    TextButton(onClick = {
                        onDeleteTheme(target.id)
                        pendingDeleteSpec = null
                    }) {
                        Text("Supprimer", color = DangerRed)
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
