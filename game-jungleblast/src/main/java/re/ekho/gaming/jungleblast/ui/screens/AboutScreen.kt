package re.ekho.gaming.jungleblast.ui.screens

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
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
import re.ekho.gaming.core.ui.theme.GameTheme

@Composable
fun AboutScreen(
    theme: GameTheme,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current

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
            Text("À PROPOS & RÈGLES", style = MaterialTheme.typography.headlineMedium, color = theme.textPrimary)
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
                                Text("JUNGLEBLAST", style = MaterialTheme.typography.headlineLarge, color = theme.textPrimary, fontWeight = FontWeight.ExtraBold)
                                Text("Puzzle Bloc 8×8 • EkHo Gaming", style = MaterialTheme.typography.bodySmall, color = theme.textSecondary)
                            }
                            Image(
                                painter = painterResource(id = CoreR.drawable.ekho_creator_logo),
                                contentDescription = "EkHo",
                                modifier = Modifier.size(64.dp),
                                contentScale = ContentScale.Fit
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            "Placez vos trios de blocs sur la grille 8×8 sans gravité, réalisez des combos en croix (lignes + colonnes), libérez les gemmes d'émeraude et triomphez des 12 Gardiens Boss.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = theme.textPrimary
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "ekho.re",
                            color = theme.accentSecondary,
                            fontWeight = FontWeight.Bold,
                            textDecoration = TextDecoration.Underline,
                            modifier = Modifier.clickable {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://ekho.re")))
                                }
                            }
                        )
                    }
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = theme.surfaceCard,
                    border = BorderStroke(1.dp, theme.cardBorder)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Mécaniques & Jokers", style = MaterialTheme.typography.titleMedium, color = theme.accentPrimary, fontWeight = FontWeight.Bold)
                        Text("• Gemmes d'Émeraude : complétez la ligne ou colonne traversant une gemme pour la récolter.", style = MaterialTheme.typography.bodySmall, color = theme.textPrimary)
                        Text("• Bombes Reliques dorées : explosent automatiquement sur 3×3 cases dès qu'elles sont prises dans un effacement.", style = MaterialTheme.typography.bodySmall, color = theme.textPrimary)
                        Text("• Mélanger (Shuffle) : renouvelle vos 3 pièces du plateau quand vous cherchez une ouverture.", style = MaterialTheme.typography.bodySmall, color = theme.textPrimary)
                        Text("• Bombe Coco 3×3 : touchez ce bouton puis la grille pour nettoyer instantanément une zone 3×3.", style = MaterialTheme.typography.bodySmall, color = theme.textPrimary)
                        Text("• Mode Infini sauvegardé : quittez à tout moment sans perdre votre vague ni vos pièces en cours.", style = MaterialTheme.typography.bodySmall, color = theme.textPrimary)
                    }
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = theme.surfaceCard,
                    border = BorderStroke(1.dp, theme.cardBorder)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Dédicace", style = MaterialTheme.typography.titleMedium, color = theme.highlightGold, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "Merci à ma famille et à mes enfants Enzo, Maé et Zoé pour l'énergie derrière EkHo Gaming.",
                            style = MaterialTheme.typography.bodySmall,
                            color = theme.textSecondary
                        )
                    }
                }
            }

            ErgonomicBottomBackBar(
                theme = theme,
                onBack = onBack,
                backTestTag = "about_back"
            )
        }
    }
}
