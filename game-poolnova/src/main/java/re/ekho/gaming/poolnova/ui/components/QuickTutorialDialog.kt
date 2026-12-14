package re.ekho.gaming.poolnova.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import re.ekho.gaming.core.ui.theme.GameTheme

private data class TutorialSlide(
    val icon: ImageVector,
    val title: String,
    val body: String
)

private val TutorialSlides = listOf(
    TutorialSlide(
        icon = Icons.Rounded.TouchApp,
        title = "Visée & Bille Fantôme",
        body = "Bienvenue dans les Salons Néon du Club EkHo :\n• Glissez sur la table pour orienter la queue et afficher la ligne de visée avec le point d'impact fantôme.\n• Ajustez la sensibilité de visée à tout moment dans les Réglages ou le menu Pause."
    ),
    TutorialSlide(
        icon = Icons.Rounded.AutoAwesome,
        title = "Puissance & Annulation du Tir",
        body = "• Tirez la jauge de queue en bas vers la droite pour doser la puissance (0% à 100%) et relâchez pour frapper.\n• Ramenez le curseur dans la zone « Annuler » (< 10%) avant de relâcher pour annuler le coup sans tirer !"
    ),
    TutorialSlide(
        icon = Icons.Rounded.Star,
        title = "Règles 8-Pool & Bille en Main",
        body = "• Table ouverte : la première boule Jaune ou Rouge empochée sans faute fixe votre couleur.\n• Empocher toutes vos boules puis la Noire n°8 = Victoire !\n• Faute (blanche empochée ou mauvais premier contact) : l'adversaire obtient la bille en main — glissez la blanche pour la replacer."
    ),
    TutorialSlide(
        icon = Icons.Rounded.MusicNote,
        title = "Campagne, Infini & Duel 2J",
        body = "• Affrontez 120 niveaux et 12 Champions Boss, enchaînez les tables en Arcade Infini (sauvegarde auto) ou jouez en Duel 2 Joueurs local !\n• Le thème Prisme Absolu et le lecteur Open Lo-Fi vous accompagnent partout."
    )
)

@Composable
fun QuickTutorialDialog(
    theme: GameTheme,
    onFinish: () -> Unit
) {
    var step by remember { mutableIntStateOf(0) }
    val slide = TutorialSlides[step]
    val accent = when (step) {
        1 -> theme.highlightGold
        2 -> theme.accentSecondary
        else -> theme.accentPrimary
    }

    Dialog(onDismissRequest = onFinish) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .testTag("quick_tutorial_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = theme.surfaceElevated,
            border = BorderStroke(1.5.dp, accent.copy(alpha = 0.7f))
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = accent.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = "Tutoriel • ${step + 1}/${TutorialSlides.size}",
                            style = MaterialTheme.typography.labelMedium,
                            color = accent,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    TextButton(
                        onClick = onFinish,
                        modifier = Modifier.testTag("tutorial_skip_button")
                    ) {
                        Text("Passer", color = theme.textSecondary)
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = slide.icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(34.dp)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = slide.title,
                    style = MaterialTheme.typography.headlineMedium.copy(fontSize = 20.sp),
                    color = theme.textPrimary,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = slide.body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = theme.textSecondary,
                    lineHeight = 20.sp
                )

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TutorialSlides.indices.forEach { idx ->
                        val active = idx == step
                        Box(
                            modifier = Modifier
                                .height(6.dp)
                                .width(if (active) 22.dp else 8.dp)
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (active) theme.accentPrimary else theme.textSecondary.copy(alpha = 0.3f)
                                )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (step > 0) {
                        OutlinedButton(
                            onClick = { step = (step - 1).coerceAtLeast(0) },
                            modifier = Modifier.weight(1f).height(46.dp),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                            border = BorderStroke(1.dp, theme.cardBorder),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = theme.textPrimary)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Précédent", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    val isLast = step == TutorialSlides.lastIndex
                    Button(
                        onClick = { if (isLast) onFinish() else step++ },
                        modifier = Modifier.weight(1f).height(46.dp),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = theme.accentPrimary,
                            contentColor = theme.onAccentPrimary
                        )
                    ) {
                        Text(
                            text = if (isLast) "C'est parti !" else "Suivant",
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            fontWeight = FontWeight.Bold
                        )
                        if (!isLast) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }
}
