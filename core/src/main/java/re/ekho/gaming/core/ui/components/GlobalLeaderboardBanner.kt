package re.ekho.gaming.core.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import re.ekho.gaming.core.hub.HubSharedAudioState
import re.ekho.gaming.core.ui.theme.GameTheme

/**
 * Bannière globale de classement partagée sur l'accueil de chaque jeu,
 * affichant le positionnement Campagne & Infini du joueur juste en dessous.
 */
@Composable
fun GlobalLeaderboardBanner(
    theme: GameTheme,
    sharedAudio: HubSharedAudioState,
    onOpenLeaderboard: () -> Unit,
    modifier: Modifier = Modifier
) {
    val goldTint = if (theme.isLight) Color(0xFFD97706) else theme.highlightGold
    Surface(
        onClick = onOpenLeaderboard,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = theme.surfaceCard,
        border = BorderStroke(1.dp, goldTint.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 9.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = null,
                        tint = goldTint,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Classement global",
                        style = MaterialTheme.typography.labelLarge,
                        color = theme.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = "Campagne & Infini",
                    style = MaterialTheme.typography.labelMedium,
                    color = goldTint
                )
            }
            Spacer(modifier = Modifier.height(3.dp))
            val rankText = when {
                sharedAudio.campaignRank != null || sharedAudio.endlessRank != null -> {
                    val camp = sharedAudio.campaignRank?.let { r ->
                        if (sharedAudio.campaignTotalPlayers > 0) "#$r/${sharedAudio.campaignTotalPlayers}" else "#$r"
                    } ?: "—"
                    val end = sharedAudio.endlessRank?.let { r ->
                        if (sharedAudio.endlessTotalPlayers > 0) "#$r/${sharedAudio.endlessTotalPlayers}" else "#$r"
                    } ?: "—"
                    "Votre rang : Campagne $camp  •  Infini $end"
                }
                sharedAudio.leaderboardEnabled -> "Compte connecté • Synchronisation du rang en cours..."
                else -> "Mode invité • Touchez pour consulter le classement"
            }
            Text(
                text = rankText,
                style = MaterialTheme.typography.labelSmall,
                color = if (sharedAudio.campaignRank != null || sharedAudio.endlessRank != null) {
                    theme.textPrimary.copy(alpha = 0.88f)
                } else {
                    theme.textSecondary
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
