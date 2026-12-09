package re.ekho.gaming.jungleblast.engine

data class ChapterInfo(
    val chapter: Int,
    val title: String,
    val subtitle: String,
    val bossTitle: String
)

object LevelCatalog {
    val chapters: List<ChapterInfo> = listOf(
        ChapterInfo(1, "Canopée d'Émeraude", "Premières clairières lumineuses", "Totem Mousse"),
        ChapterInfo(2, "Rivière aux Lucioles", "Blocs de jade & reflets d'or", "Gardien Luciole"),
        ChapterInfo(3, "Ruines de Bambou", "Combos en croix dans les vestiges", "Colosse Bambou"),
        ChapterInfo(4, "Cascade Ambre", "Ruissellement & gemmes enfouies", "Esprit Cascade"),
        ChapterInfo(5, "Grotte aux Orchidées", "Cristaux violets & combos purs", "Oracle Orchidée"),
        ChapterInfo(6, "Pont des Lianes", "Enchaînements serrés en hauteur", "Tisserand des Lianes"),
        ChapterInfo(7, "Temple des Toucans", "Autels solaires & bombes coco", "Roi Toucan"),
        ChapterInfo(8, "Marais Bioluminescent", "Brume fluorescente & combos x4", "Hydre des Marais"),
        ChapterInfo(9, "Citadelle de Jade", "Remparts antiques à briser", "Sentinelle Jade"),
        ChapterInfo(10, "Volcan Tropical", "Braise & ambre incandescente", "Titan Magma"),
        ChapterInfo(11, "Sanctuaire Maya", "Puzzles sacrés à haute intensité", "Prêtre Solaire"),
        ChapterInfo(12, "Cœur de la Jungle", "Épreuve suprême de la canopée", "Esprit Suprême")
    )

    // 12 open, symmetrical 8x8 starter board patterns ('.'=empty, 'V'=vine block, 'G'=emerald gem, 'B'=relic bomb)
    // Always leaves >= 70% of the board open so every opening tray is immediately fun and playable.
    val boardTemplates: List<List<String>> = listOf(
        // Template 0 - Clean Awakening
        listOf(
            "........",
            "..G..G..",
            "........",
            "...VV...",
            "...VV...",
            "........",
            "..G..G..",
            "........"
        ),
        // Template 1 - Emerald Corners
        listOf(
            "G......G",
            ".V....V.",
            "........",
            "...GG...",
            "........",
            "........",
            ".V....V.",
            "G......G"
        ),
        // Template 2 - Twin Bridges
        listOf(
            "........",
            "........",
            ".VV..VV.",
            "...GB...",
            "...BG...",
            ".VV..VV.",
            "........",
            "........"
        ),
        // Template 3 - Canopy Diamond
        listOf(
            "........",
            "...GV...",
            "..V..V..",
            ".G....G.",
            "..V..V..",
            "...VG...",
            "........",
            "........"
        ),
        // Template 4 - Bamboo Pillars
        listOf(
            "..G..G..",
            "........",
            ".V....V.",
            ".V.BB.V.",
            ".V....V.",
            "........",
            "..G..G..",
            "........"
        ),
        // Template 5 - Sun Altar
        listOf(
            "........",
            ".GV..VG.",
            "........",
            "...BG...",
            "...GB...",
            "........",
            ".GV..VG.",
            "........"
        ),
        // Template 6 - Rainforest Cross
        listOf(
            "........",
            "...G....",
            "....G...",
            ".VV..VV.",
            ".VV..VV.",
            "...G....",
            "....G...",
            "........"
        ),
        // Template 7 - Orchid Ring
        listOf(
            "........",
            ".VV..VV.",
            ".G....G.",
            "........",
            "........",
            ".G....G.",
            ".VV..VV.",
            "........"
        ),
        // Template 8 - Jade Diagonal
        listOf(
            "G.......",
            ".V....B.",
            "..G.....",
            "........",
            "........",
            ".....G..",
            ".B....V.",
            ".......G"
        ),
        // Template 9 - Maya Steps
        listOf(
            "........",
            "G......G",
            ".VV..VV.",
            "........",
            "...BB...",
            ".VV..VV.",
            "G......G",
            "........"
        ),
        // Template 10 - Volcano Core
        listOf(
            "..V..V..",
            "........",
            "G..BG..G",
            "........",
            "........",
            "G..GB..G",
            "........",
            "..V..V.."
        ),
        // Template 11 - Sanctuary Heart
        listOf(
            "........",
            ".G....G.",
            "..VBBV..",
            "........",
            "........",
            "..VBBV..",
            ".G....G.",
            "........"
        )
    )

    val allMetadata: List<LevelMetadata> = (1..120).map { level ->
        buildCampaignMetadata(level)
    }

    fun forLevel(level: Int): LevelMetadata =
        allMetadata[(level - 1).coerceIn(0, allMetadata.lastIndex)]

    fun endlessWaveLevel(wave: Int): LevelMetadata {
        val w = wave.coerceAtLeast(1)
        val ch = chapters[(w - 1) % chapters.size]
        val archetype = when {
            w % 5 == 0 -> EndlessWaveArchetype.BOSS_GUARDIAN
            w % 5 == 2 -> EndlessWaveArchetype.EMERALD_HUNT
            w % 5 == 3 -> EndlessWaveArchetype.CREEPING_VINES
            w % 5 == 4 -> EndlessWaveArchetype.STONE_RELICS
            w >= 6 -> EndlessWaveArchetype.HEAVY_STORM
            else -> EndlessWaveArchetype.CLASSIC_LINES
        }
        val isBoss = archetype == EndlessWaveArchetype.BOSS_GUARDIAN
        val bossTier = (w / 5).coerceAtLeast(1)
        val bossHp = if (isBoss) (5 + bossTier).coerceIn(5, 12) else 0
        val linesGoal = when (archetype) {
            EndlessWaveArchetype.BOSS_GUARDIAN -> 0
            EndlessWaveArchetype.EMERALD_HUNT -> 0
            EndlessWaveArchetype.CREEPING_VINES -> (5 + w / 3).coerceAtMost(12)
            EndlessWaveArchetype.STONE_RELICS -> (5 + w / 3).coerceAtMost(11)
            EndlessWaveArchetype.HEAVY_STORM -> (6 + w / 3).coerceAtMost(13)
            EndlessWaveArchetype.CLASSIC_LINES -> (4 + (w - 1) / 2).coerceAtMost(10)
        }
        val targetGems = if (archetype == EndlessWaveArchetype.EMERALD_HUNT) {
            (3 + w / 4).coerceAtMost(7)
        } else 0
        val stoneCount = when (archetype) {
            EndlessWaveArchetype.STONE_RELICS -> (2 + w / 4).coerceAtMost(6)
            EndlessWaveArchetype.BOSS_GUARDIAN -> (bossTier + 1).coerceAtMost(5)
            EndlessWaveArchetype.EMERALD_HUNT -> if (w >= 7) ((w - 4) / 3).coerceAtMost(4) else 0
            EndlessWaveArchetype.CREEPING_VINES -> if (w >= 8) 2 else 0
            EndlessWaveArchetype.HEAVY_STORM -> (w / 6).coerceAtMost(4)
            EndlessWaveArchetype.CLASSIC_LINES -> 0
        }
        val vineInterval = when (archetype) {
            EndlessWaveArchetype.CREEPING_VINES -> if (w >= 13) 2 else 3
            EndlessWaveArchetype.BOSS_GUARDIAN -> if (w >= 15) 2 else 3
            else -> 0
        }
        val heavyBias = when (archetype) {
            EndlessWaveArchetype.HEAVY_STORM -> (0.38f + w * 0.03f).coerceAtMost(0.85f)
            EndlessWaveArchetype.BOSS_GUARDIAN -> (0.25f + bossTier * 0.08f).coerceAtMost(0.70f)
            else -> ((w - 1) * 0.03f).coerceAtMost(0.50f)
        }
        val scoreMult = (1f + ((w - 1) / 3) * 0.15f).coerceAtMost(2.5f)
        val multLabel = if (scoreMult > 1.05f) {
            "x${String.format(java.util.Locale.US, "%.2f", scoreMult).trimEnd('0').trimEnd('.')}"
        } else "x1"

        val subtitle = when (archetype) {
            EndlessWaveArchetype.BOSS_GUARDIAN ->
                "Gardien ${ch.bossTitle} ($bossHp PV) • Contre-attaque lianes !"
            EndlessWaveArchetype.EMERALD_HUNT ->
                "Libérez $targetGems gemmes d'émeraude sur un nouveau plateau !"
            EndlessWaveArchetype.CREEPING_VINES ->
                "$linesGoal lignes • Une liane pousse après $vineInterval coups sans ligne !"
            EndlessWaveArchetype.STONE_RELICS ->
                "$linesGoal lignes • Pierres moussues (2 coups) & bombes 3×3 !"
            EndlessWaveArchetype.HEAVY_STORM ->
                "$linesGoal lignes • Pièces géantes & score $multLabel !"
            EndlessWaveArchetype.CLASSIC_LINES ->
                "Complétez $linesGoal lignes ou colonnes ($multLabel)"
        }

        return LevelMetadata(
            number = w,
            chapter = ch.chapter,
            chapterTitle = ch.title,
            title = if (isBoss) "Vague $w • ${ch.bossTitle}" else "Vague $w • ${archetype.badgeLabel}",
            subtitle = subtitle,
            templateIndex = ((w - 1) * 5 + 3) % boardTemplates.size,
            targetGems = targetGems,
            targetLines = linesGoal,
            targetScore = (linesGoal.coerceAtLeast(4)) * 220,
            isBoss = isBoss,
            bossName = if (isBoss) ch.bossTitle else "",
            bossHp = bossHp,
            target2Stars = 1200 + w * 220,
            target3Stars = 2200 + w * 320,
            startShuffleCharges = 2,
            startBombCharges = 1,
            waveArchetype = archetype,
            vinePressureInterval = vineInterval,
            stoneCount = stoneCount,
            heavyPiecesBias = heavyBias,
            scoreMultiplier = scoreMult
        )
    }

    private fun buildCampaignMetadata(level: Int): LevelMetadata {
        val chapter = ((level - 1) / 10) + 1
        val ch = chapters[(chapter - 1).coerceIn(0, chapters.lastIndex)]
        val inChapter = ((level - 1) % 10) + 1
        val isBoss = (inChapter == 10)
        val templateIdx = ((chapter - 1) + (inChapter - 1)) % boardTemplates.size
        val templateGems = boardTemplates[templateIdx].sumOf { r -> r.count { it == 'G' } }

        val targetLines = if (isBoss) 0 else (3 + (chapter / 2) + (inChapter / 4)).coerceAtMost(12)
        val targetGems = if (!isBoss && (inChapter % 2 == 0)) templateGems.coerceAtLeast(2) else 0
        val targetScore = (450 + level * 42).coerceAtLeast(500)
        val bossHp = if (isBoss) (4 + (chapter - 1) / 3).coerceIn(4, 8) else 0

        return LevelMetadata(
            number = level,
            chapter = chapter,
            chapterTitle = ch.title,
            title = if (isBoss) "Niveau $level • ${ch.bossTitle}" else "Niveau $level",
            subtitle = when {
                isBoss -> "Affrontement Boss • Brisez $bossHp lignes pour vaincre ${ch.bossTitle} !"
                targetGems > 0 -> "${ch.title} • Libérez les $targetGems gemmes d'émeraude"
                else -> "${ch.title} • Complétez $targetLines lignes ou colonnes"
            },
            templateIndex = templateIdx,
            targetGems = targetGems,
            targetLines = targetLines,
            targetScore = targetScore,
            isBoss = isBoss,
            bossName = if (isBoss) ch.bossTitle else "",
            bossHp = bossHp,
            target2Stars = targetScore + 480 + chapter * 70,
            target3Stars = targetScore + 1150 + chapter * 130,
            startShuffleCharges = 2,
            startBombCharges = 1
        )
    }
}
