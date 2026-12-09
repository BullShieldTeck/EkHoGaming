package re.ekho.gaming.data

import androidx.annotation.DrawableRes
import re.ekho.gaming.astrastack.AstraStackGameMeta
import re.ekho.gaming.astrastack.R as AstraR
import re.ekho.gaming.core.hub.EkHoGameDefinition
import re.ekho.gaming.pacnova.PacNovaGameMeta
import re.ekho.gaming.pacnova.R as PacNovaR
import re.ekho.gaming.prismbreak.PrismBreakGameMeta
import re.ekho.gaming.prismbreak.R as PrismR

object GameRegistry {
    const val GAME_ASTRASTACK = "astrastack"
    const val GAME_PRISMBREAK = "prismbreak"
    const val GAME_PACNOVA = "pacnova"

    val allGames: List<EkHoGameDefinition> = listOf(
        AstraStackGameMeta.definition,
        PrismBreakGameMeta.definition,
        PacNovaGameMeta.definition
    )

    val defaultInstalledIds: Set<String> = setOf(
        GAME_ASTRASTACK,
        GAME_PRISMBREAK
    )

    val preinstalledGameIds: Set<String> = setOf(
        GAME_ASTRASTACK,
        GAME_PRISMBREAK
    )

    fun isPreinstalled(gameId: String): Boolean = gameId in preinstalledGameIds

    fun byId(gameId: String): EkHoGameDefinition? =
        allGames.firstOrNull { it.id == gameId }

    @DrawableRes
    fun coverDrawableRes(gameId: String): Int = when (gameId) {
        GAME_ASTRASTACK -> AstraR.drawable.astra_game_cover
        GAME_PRISMBREAK -> PrismR.drawable.prism_game_cover
        GAME_PACNOVA -> PacNovaR.drawable.pacnova_game_cover
        else -> AstraR.drawable.astra_game_cover
    }
}
