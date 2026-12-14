package re.ekho.gaming.data

import androidx.annotation.DrawableRes
import re.ekho.gaming.astrastack.AstraStackGameMeta
import re.ekho.gaming.astrastack.R as AstraR
import re.ekho.gaming.core.hub.EkHoGameDefinition
import re.ekho.gaming.crowncheckers.CrownCheckersGameMeta
import re.ekho.gaming.crowncheckers.R as CrownCheckersR
import re.ekho.gaming.fuse2048.Fuse2048GameMeta
import re.ekho.gaming.fuse2048.R as Fuse2048R
import re.ekho.gaming.gridduel.GridDuelGameMeta
import re.ekho.gaming.gridduel.R as GridDuelR
import re.ekho.gaming.jungleblast.JungleBlastGameMeta
import re.ekho.gaming.jungleblast.R as JungleBlastR
import re.ekho.gaming.orbstrike.OrbStrikeGameMeta
import re.ekho.gaming.orbstrike.R as OrbStrikeR
import re.ekho.gaming.pacnova.PacNovaGameMeta
import re.ekho.gaming.pacnova.R as PacNovaR
import re.ekho.gaming.poolnova.PoolNovaGameMeta
import re.ekho.gaming.poolnova.R as PoolNovaR
import re.ekho.gaming.prismbreak.PrismBreakGameMeta
import re.ekho.gaming.prismbreak.R as PrismR
import re.ekho.gaming.rexdash.R as RexDashR
import re.ekho.gaming.rexdash.RexDashGameMeta
import re.ekho.gaming.skywing.R as SkyWingR
import re.ekho.gaming.skywing.SkyWingGameMeta
import re.ekho.gaming.starvanguard.R as StarVanguardR
import re.ekho.gaming.starvanguard.StarVanguardGameMeta
import re.ekho.gaming.viperflux.R as ViperFluxR
import re.ekho.gaming.viperflux.ViperFluxGameMeta

object GameRegistry {
    const val GAME_ASTRASTACK = "astrastack"
    const val GAME_PRISMBREAK = "prismbreak"
    const val GAME_PACNOVA = "pacnova"
    const val GAME_JUNGLEBLAST = "jungleblast"
    const val GAME_VIPERFLUX = "viperflux"
    const val GAME_ORBSTRIKE = "orbstrike"
    const val GAME_FUSE2048 = "fuse2048"
    const val GAME_STARVANGUARD = "starvanguard"
    const val GAME_SKYWING = "skywing"
    const val GAME_REXDASH = "rexdash"
    const val GAME_GRIDDUEL = "gridduel"
    const val GAME_CROWNCHECKERS = "crowncheckers"
    const val GAME_POOLNOVA = "poolnova"

    val allGames: List<EkHoGameDefinition> = listOf(
        AstraStackGameMeta.definition,
        PrismBreakGameMeta.definition,
        PacNovaGameMeta.definition,
        JungleBlastGameMeta.definition,
        ViperFluxGameMeta.definition,
        OrbStrikeGameMeta.definition,
        Fuse2048GameMeta.definition,
        StarVanguardGameMeta.definition,
        SkyWingGameMeta.definition,
        RexDashGameMeta.definition,
        GridDuelGameMeta.definition,
        CrownCheckersGameMeta.definition,
        PoolNovaGameMeta.definition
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
        GAME_VIPERFLUX -> ViperFluxR.drawable.viperflux_game_cover
        GAME_ORBSTRIKE -> OrbStrikeR.drawable.orbstrike_game_cover
        GAME_FUSE2048 -> Fuse2048R.drawable.fuse2048_game_cover
        GAME_STARVANGUARD -> StarVanguardR.drawable.starvanguard_game_cover
        GAME_SKYWING -> SkyWingR.drawable.skywing_game_cover
        GAME_REXDASH -> RexDashR.drawable.rexdash_game_cover
        GAME_GRIDDUEL -> GridDuelR.drawable.gridduel_game_cover
        GAME_CROWNCHECKERS -> CrownCheckersR.drawable.crowncheckers_game_cover
        GAME_POOLNOVA -> PoolNovaR.drawable.poolnova_game_cover
        else -> AstraR.drawable.astra_game_cover
    }
}
