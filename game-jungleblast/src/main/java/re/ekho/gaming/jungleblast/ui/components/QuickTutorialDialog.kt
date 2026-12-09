package re.ekho.gaming.jungleblast.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import re.ekho.gaming.core.ui.theme.GameTheme

private data class TutorialStep(
    val title: String,
    val body: String,
    val tip: String,
    val icon: ImageVector
)

private val tutorialSteps = listOf(
    TutorialStep(
        title = "Glissez les blocs sur la grille 8×8",
        body = "Prenez une pièce dans le plateau du bas et posez-la où vous voulez sur la grille. Aucune gravité : les blocs restent exactement là où vous les placez !",
        tip = "Astuce : gardez toujours un espace 3×3 libre pour les gros carrés.",
        icon = Icons.Rounded.TouchApp
    ),
    TutorialStep(
        title = "Complétez lignes & colonnes",
        body = "Dès qu'une ligne horizontale ou une colonne verticale est pleine, elle explose ! Enchaîner plusieurs lignes d'un coup ou d'affilée multiplie votre Combo.",
        tip = "Vider toute la grille offre +1 200 pts et 1 Tableau Parfait !",
        icon = Icons.Rounded.GridView
    ),
    TutorialStep(
        title = "Gemmes, Bombes Reliques & Boss",
        body = "Explosez les gemmes d'émeraude et les bombes dorées (zone 3×3) prises dans une ligne. En niveau Boss (niveaux 10, 20…), chaque ligne complétée frappe le Gardien.",
        tip = "Deux jokers sont disponibles : Mélanger le plateau ou Bombe Coco 3×3.",
        icon = Icons.Rounded.AutoAwesome
    ),
    TutorialStep(
        title = "Campagne 3★ & Infini sauvegardé",
        body = "Réussissez l'objectif du niveau pour débloquer le suivant et visez les 3 étoiles pour débloquer les thèmes. En Mode Infini, votre partie en cours est sauvegardée si vous quittez !",
        tip = "Bonne exploration dans la Canopée !",
        icon = Icons.Rounded.LocalFireDepartment
    )
)

@Composable
fun QuickTutorialDialog(
    theme: GameTheme,
    onFinish: () -> Unit
) {
    var stepIndex by remember { mutableIntStateOf(0) }
    val step = tutorialSteps[stepIndex]

    AlertDialog(
        onDismissRequest = onFinish,
        containerColor = theme.surfaceCard,
        titleContentColor = theme.textPrimary,
        textContentColor = theme.textSecondary,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = step.icon,
                    contentDescription = null,
                    tint = theme.accentPrimary,
                    modifier = Modifier.size(26.dp)
                )
                Column {
                    Text(
                        text = "GUIDE JUNGLEBLAST (${stepIndex + 1}/${tutorialSteps.size})",
                        style = MaterialTheme.typography.labelSmall,
                        color = theme.accentSecondary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = step.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = theme.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = step.body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = theme.textPrimary
                )
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = theme.bgTop.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, theme.accentPrimary.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = step.tip,
                        style = MaterialTheme.typography.bodySmall,
                        color = theme.accentSecondary,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (stepIndex > 0) {
                    OutlinedButton(onClick = { stepIndex-- }) {
                        Text("Précédent")
                    }
                }
                Button(
                    onClick = {
                        if (stepIndex < tutorialSteps.lastIndex) stepIndex++ else onFinish()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = theme.accentPrimary,
                        contentColor = theme.onAccentPrimary
                    )
                ) {
                    Text(
                        if (stepIndex < tutorialSteps.lastIndex) "Suivant" else "C'est parti !",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onFinish) {
                Text("Passer", color = theme.textSecondary)
            }
        }
    )
}
