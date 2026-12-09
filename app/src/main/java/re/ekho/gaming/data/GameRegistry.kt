package re.ekho.gaming.data

import androidx.annotation.DrawableRes
import re.ekho.gaming.astrastack.AstraStackGameMeta
import re.ekho.gaming.astrastack.R as AstraR
import re.ekho.gaming.core.hub.EkHoGameDefinition
import re.ekho.gaming.jungleblast.JungleBlastGameMeta
import re.ekho.gaming.jungleblast.R as JungleBlastR
import re.ekho.gaming.pacnova.PacNovaGameMeta
import re.ekho.gaming.pacnova.R as PacNovaR
import re.ekho.gaming.prismbreak.PrismBreakGameMeta
import re.ekho.gaming.prismbreak.R as PrismR

object GameRegistry {
    const val GAME_ASTRASTACK = "astrastack"
    const val GAME_PRISMBREAK = "prismbreak"
    const val GAME_PACNOVA = "pacnova"
    const val GAME_JUNGLEBLAST = "jungleblast"

    val allGames: List<EkHoGameDefinition> = listOf(
        AstraStackGameMeta.definition,
        PrismBreakGameMeta.definition,
        PacNovaGameMeta.definition,
        JungleBlastGameMeta.definition
    )

    val defaultInstalledIds: Set<String> = allGames.map { it.id }.toSet()

    val preinstalledGameIds: Set<String> = allGames.map { it.id }.toSet()

    fun isPreinstalled(gameId: String): Boolean = gameId in preinstalledGameIds

    fun byId(gameId: String): EkHoGameDefinition? =
        allGames.firstOrNull { it.id == gameId }

    fun orderedGames(savedOrder: List<String>): List<EkHoGameDefinition> {
        if (savedOrder.isEmpty()) return allGames
        val byIdMap = allGames.associateBy { it.id }
        val result = ArrayList<EkHoGameDefinition>(allGames.size)
        val seen = HashSet<String>(allGames.size)
        for (id in savedOrder) {
            val def = byIdMap[id]
            if (def != null && seen.add(id)) {
                result.add(def)
            }
        }
        for (def in allGames) {
            if (seen.add(def.id)) {
                result.add(def)
            }
        }
        return result
    }

    @DrawableRes
    fun coverDrawableRes(gameId: String): Int = when (gameId) {
        GAME_ASTRASTACK -> AstraR.drawable.astra_game_cover
        GAME_PRISMBREAK -> PrismR.drawable.prism_game_cover
        GAME_PACNOVA -> PacNovaR.drawable.pacnova_game_cover
        GAME_JUNGLEBLAST -> JungleBlastR.drawable.jungleblast_game_cover
        else -> AstraR.drawable.astra_game_cover
    }
}
