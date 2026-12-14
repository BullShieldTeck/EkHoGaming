package re.ekho.gaming.skywing.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.FlightTakeoff
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import re.ekho.gaming.core.R as CoreR
import re.ekho.gaming.core.ui.components.AnimatedThemeBackground
import re.ekho.gaming.core.ui.components.ErgonomicBottomBackBar
import re.ekho.gaming.core.ui.theme.DangerRed
import re.ekho.gaming.core.ui.theme.GameTheme

@Composable
fun AboutScreen(
    theme: GameTheme,
    appVersionName: String,
    isCheckingUpdate: Boolean = false,
    onCheckUpdate: () -> Unit = {},
    onOpenTutorial: () -> Unit = {},
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val openCreatorWebsite = {
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://ekho.re")))
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedThemeBackground(theme = theme)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .displayCutoutPadding()
                .navigationBarsPadding()
                .widthIn(max = 600.dp)
                .align(Alignment.Center)
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 10.dp)
        ) {
            Text("À PROPOS & GUIDE", style = MaterialTheme.typography.headlineMedium, color = theme.textPrimary)
            Spacer(modifier = Modifier.height(12.dp))

            Column(
                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = theme.surfaceCard,
                    border = BorderStroke(1.5.dp, theme.accentPrimary.copy(alpha = 0.65f))
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("SKYWING", style = MaterialTheme.typography.headlineLarge, color = theme.textPrimary, fontWeight = FontWeight.ExtraBold)
                                Text("Vol Arcade • v$appVersionName", style = MaterialTheme.typography.bodySmall, color = theme.textSecondary)
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "ekho.re",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        textDecoration = TextDecoration.Underline
                                    ),
                                    color = theme.accentPrimary,
                                    modifier = Modifier.clickable { openCreatorWebsite() }
                                )
                            }
                            Image(
                                painter = painterResource(id = CoreR.drawable.ekho_creator_logo),
                                contentDescription = "Logo ekho.re",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(92.dp).clickable { openCreatorWebsite() }
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(onClick = onOpenTutorial, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)) {
                                Icon(Icons.AutoMirrored.Rounded.HelpOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Tutoriel")
                            }
                            OutlinedButton(onClick = onCheckUpdate, enabled = !isCheckingUpdate, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)) {
                                Icon(Icons.Rounded.SystemUpdate, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (isCheckingUpdate) "Vérif..." else "Mises à jour")
                            }
                        }
                    }
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = theme.surfaceCard,
                    border = BorderStroke(1.dp, theme.cardBorder)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.AutoStories, contentDescription = null, tint = theme.accentSecondary, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Histoire", style = MaterialTheme.typography.titleMedium, color = theme.textPrimary, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            text = "Dans les Archipels Célestes, l'oiseau mécanique SkyWing franchit 12 cieux orageux, traverse les courants d'altitude et terrasse les 12 Titans du Vent qui gardent les portes célestes.",
                            style = MaterialTheme.typography.bodySmall,
                            color = theme.textSecondary
                        )
                    }
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = theme.surfaceCard,
                    border = BorderStroke(1.dp, theme.cardBorder)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Guide du Vol, Bonus & Malus", style = MaterialTheme.typography.titleMedium, color = theme.textPrimary, fontWeight = FontWeight.Bold)
                        GuideRow(Icons.Rounded.FlightTakeoff, "Battement d'ailes", "Touchez n'importe où sur l'arène pour battre des ailes. Les courants ascendants vous portent en altitude.", theme.accentPrimary, theme)
                        GuideRow(Icons.Rounded.Bolt, "Orbes d'Énergie & Anneaux", "Les anneaux dorés augmentent votre combo ; les Orbes d'Énergie frappent directement les Titans du Vent Boss.", theme.accentSecondary, theme)
                        GuideRow(Icons.Rounded.Shield, "Bouclier Plume, Flux Ralenti & Aimant", "Le Bouclier absorbe une collision ; Flux Ralenti calme le vent et l'Aimant attire anneaux et bonus.", theme.positiveAccent, theme)
                        GuideRow(Icons.Rounded.Warning, "Malus Rouges à éviter", "Les sphères rouges déclenchent une Rafale Contraire ou une Gravité Lourde temporaire.", DangerRed, theme)
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            ErgonomicBottomBackBar(theme = theme, onBack = onBack, backTestTag = "skywing_about_back")
        }
    }
}

@Composable
private fun GuideRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    description: String,
    tint: androidx.compose.ui.graphics.Color,
    theme: GameTheme
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = tint.copy(alpha = 0.16f),
            modifier = Modifier.size(34.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
            }
        }
        Column {
            Text(text = title, style = MaterialTheme.typography.labelLarge, color = theme.textPrimary, fontWeight = FontWeight.Bold)
            Text(text = description, style = MaterialTheme.typography.bodySmall, color = theme.textSecondary)
        }
    }
}
