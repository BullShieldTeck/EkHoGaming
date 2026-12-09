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
        val isBoss = (w % 5 == 0)
        val bossTier = (w / 5).coerceAtLeast(1)
        val linesGoal = (4 + (w - 1) / 2).coerceAtMost(14)
        val bossHp = if (isBoss) (3 + bossTier).coerceIn(4, 7) else 0

        return LevelMetadata(
            number = w,
            chapter = ch.chapter,
            chapterTitle = ch.title,
            title = if (isBoss) "Vague $w • ${ch.bossTitle}" else "Vague $w • Infini Jungle",
            subtitle = if (isBoss) "Alignez des lignes pour vaincre le Gardien !" else ch.subtitle,
            templateIndex = ((w - 1) * 3) % boardTemplates.size,
            targetGems = 0,
            targetLines = linesGoal,
            targetScore = linesGoal * 180,
            isBoss = isBoss,
            bossName = if (isBoss) ch.bossTitle else "",
            bossHp = bossHp,
            target2Stars = 1200 + w * 220,
            target3Stars = 2200 + w * 320,
            startShuffleCharges = 2,
            startBombCharges = 1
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
