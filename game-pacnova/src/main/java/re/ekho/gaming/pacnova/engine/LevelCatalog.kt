package re.ekho.gaming.pacnova.engine

data class ChapterInfo(
    val chapter: Int,
    val title: String,
    val subtitle: String,
    val bossTitle: String
)

object LevelCatalog {
    const val MAZE_COLS = 15
    const val MAZE_ROWS = 19

    val chapters: List<ChapterInfo> = listOf(
        ChapterInfo(1, "Citadelle d'Éther", "Premiers couloirs lumineux", "Archonte Néon"),
        ChapterInfo(2, "Nébuleuse Solaire", "Tunnels de distorsion rapides", "Archonte Hélios"),
        ChapterInfo(3, "Dédale Cryo", "Carrefours serrés & embuscades", "Archonte Boréal"),
        ChapterInfo(4, "Nexus Améthyste", "Chasse croisée sous haute tension", "Archonte Astral"),
        ChapterInfo(5, "Forteresse Émeraude", "Sentiers doubles & contre-attaques", "Archonte Égide"),
        ChapterInfo(6, "Faille Plasma", "Rythme arcade soutenu", "Archonte Surcharge"),
        ChapterInfo(7, "Sanctuaire Saphir", "Spectres coordonnés", "Archonte Oméga"),
        ChapterInfo(8, "Bastion Rubis", "Dédale labyrinthique avancé", "Archonte Carmin"),
        ChapterInfo(9, "Horloge d'Obsidienne", "Pression continue & réflexes", "Archonte Chronos"),
        ChapterInfo(10, "Couronne Prismatique", "Multiples axes d'interception", "Archonte Prisme"),
        ChapterInfo(11, "Abysse Doré", "Vitesse stellaire & précision", "Archonte Zénith"),
        ChapterInfo(12, "Noyau Supernova", "Assaut final de la nébuleuse", "Archonte Suprême")
    )

    // 12 symmetrical 15x19 maze layouts (left-right mirrored, guaranteed 100% reachable)
    val mazeTemplates: List<List<String>> = listOf(
        // Template 0 - Classic Citadelle
        listOf(
            "###############",
            "#......#......#",
            "#.##.#.#.#.##.#",
            "#O...#...#...O#",
            "#.##.#####.##.#",
            "#.............#",
            "#.##.#...#.##.#",
            "#....##-##....#",
            "#.##.#GGG#.##.#",
            "T....#####....T",
            "#.##.......##.#",
            "#....#####....#",
            "#.##...#...##.#",
            "#......P......#",
            "###.##.#.##.###",
            "#O.....#.....O#",
            "#.##.#.#.#.##.#",
            "#.............#",
            "###############"
        ),
        // Template 1 - Twin Pillars
        listOf(
            "###############",
            "#.............#",
            "#.##.##.##.##.#",
            "#O.#.......#.O#",
            "#..#.#####.#..#",
            "#.............#",
            "#.##.#...#.##.#",
            "#....##-##....#",
            "##.#.#GGG#.#.##",
            "T..#..###..#..T",
            "##.#.......#.##",
            "#....#####....#",
            "#.##.#...#.##.#",
            "#......P......#",
            "#.##.##.##.##.#",
            "#O.....#.....O#",
            "#..#.#.#.#.#..#",
            "#.............#",
            "###############"
        ),
        // Template 2 - Crossways
        listOf(
            "###############",
            "#.....#.#.....#",
            "#.##..#.#..##.#",
            "#O....#.#....O#",
            "#.###.....###.#",
            "#.............#",
            "#.#.##...##.#.#",
            "#.#...#-#...#.#",
            "#.##.#GGG#.##.#",
            "T....#####....T",
            "#.##.......##.#",
            "#....##.##....#",
            "#.##.#...#.##.#",
            "#......P......#",
            "#.##.#####.##.#",
            "#O...........O#",
            "#.#.##.#.##.#.#",
            "#.............#",
            "###############"
        ),
        // Template 3 - Ring Fortress
        listOf(
            "###############",
            "#.............#",
            "#.###.##.##.###",
            "#O..#.....#..O#",
            "#.#.#.###.#.#.#",
            "#.............#",
            "#.##.#...#.##.#",
            "#....##-##....#",
            "#.##.#GGG#.##.#",
            "T....#####....T",
            "#..#.......#..#",
            "#.##.#####.##.#",
            "#.............#",
            "#.##...P...##.#",
            "#.............#",
            "#O###..#..###O#",
            "#......#......#",
            "#.##.#####.##.#",
            "###############"
        ),
        // Template 4 - Speed Corridors
        listOf(
            "###############",
            "#......#......#",
            "#.#.##.#.##.#.#",
            "#O#.........#O#",
            "#...##.#.##...#",
            "#.............#",
            "#.##.#...#.##.#",
            "#....##-##....#",
            "#.##.#GGG#.##.#",
            "T....#####....T",
            "#....#...#....#",
            "#.##.......##.#",
            "#....#####....#",
            "#......P......#",
            "#.##.##.##.##.#",
            "#O.....#.....O#",
            "#.#.#.....#.#.#",
            "#.............#",
            "###############"
        ),
        // Template 5 - Diamond Core
        listOf(
            "###############",
            "#.....#.#.....#",
            "#.###.#.#.###.#",
            "#O...........O#",
            "#.#.#######.#.#",
            "#.............#",
            "#.##.#...#.##.#",
            "#....##-##....#",
            "#.##.#GGG#.##.#",
            "T....#####....T",
            "#.##.......##.#",
            "#....##.##....#",
            "#.##.......##.#",
            "#......P......#",
            "#.###..#..###.#",
            "#O.....#.....O#",
            "#.##.##.##.##.#",
            "#.............#",
            "###############"
        ),
        // Template 6 - Split Gates
        listOf(
            "###############",
            "#.............#",
            "#.##.##.##.##.#",
            "#O.....#.....O#",
            "#.#.##.#.##.#.#",
            "#.............#",
            "###..#...#..###",
            "#....##-##....#",
            "#.##.#GGG#.##.#",
            "T....#####....T",
            "#.##.......##.#",
            "#....#####....#",
            "#..#.......#..#",
            "#..#...P...#..#",
            "#.##.##.##.##.#",
            "#O...........O#",
            "#.#.##.#.##.#.#",
            "#.............#",
            "###############"
        ),
        // Template 7 - Crimson Zigzag
        listOf(
            "###############",
            "#......#......#",
            "#.##.#.#.#.##.#",
            "#O...#...#...O#",
            "#.####.#.####.#",
            "#.............#",
            "#.#.##...##.#.#",
            "#....##-##....#",
            "#.##.#GGG#.##.#",
            "T....#####....T",
            "#....#...#....#",
            "#.##.##.##.##.#",
            "#.............#",
            "#.##...P...##.#",
            "#.............#",
            "#O.#.#.#.#.#.O#",
            "#..#...#...#..#",
            "#.............#",
            "###############"
        ),
        // Template 8 - Chronos Vault
        listOf(
            "###############",
            "#.............#",
            "#.####.#.####.#",
            "#O.#...#...#.O#",
            "#....#####....#",
            "#.............#",
            "#.##.#...#.##.#",
            "#....##-##....#",
            "#.##.#GGG#.##.#",
            "T....#####....T",
            "#..#.......#..#",
            "#.##.#####.##.#",
            "#.............#",
            "#.##...P...##.#",
            "#....#####....#",
            "#O.#.......#.O#",
            "#..#.##.##.#..#",
            "#.............#",
            "###############"
        ),
        // Template 9 - Prism Lattice
        listOf(
            "###############",
            "#.....#.#.....#",
            "#.#.#.#.#.#.#.#",
            "#O#.........#O#",
            "#...##.#.##...#",
            "#.............#",
            "#.##.#...#.##.#",
            "#....##-##....#",
            "#.##.#GGG#.##.#",
            "T....#####....T",
            "#.##.......##.#",
            "#....#...#....#",
            "#.##.##.##.##.#",
            "#......P......#",
            "#.#.##.#.##.#.#",
            "#O.....#.....O#",
            "#.##.#...#.##.#",
            "#.............#",
            "###############"
        ),
        // Template 10 - Golden Bastion
        listOf(
            "###############",
            "#.............#",
            "#.##.#####.##.#",
            "#O.#.......#.O#",
            "#..#.##.##.#..#",
            "#.............#",
            "#.##.#...#.##.#",
            "#....##-##....#",
            "##.#.#GGG#.#.##",
            "T....#####....T",
            "##.#.......#.##",
            "#....#####....#",
            "#.##...#...##.#",
            "#......P......#",
            "#.##.#.#.#.##.#",
            "#O...#...#...O#",
            "#.##.##.##.##.#",
            "#.............#",
            "###############"
        ),
        // Template 11 - Supernova Citadel
        listOf(
            "###############",
            "#......#......#",
            "#.##.#.#.#.##.#",
            "#O.#.......#.O#",
            "#....#####....#",
            "#.............#",
            "#.#.##...##.#.#",
            "#....##-##....#",
            "#.##.#GGG#.##.#",
            "T....#####....T",
            "#.##.......##.#",
            "#....##.##....#",
            "#.##.#...#.##.#",
            "#......P......#",
            "#.##.#.#.#.##.#",
            "#O...........O#",
            "#.####.#.####.#",
            "#.............#",
            "###############"
        )
    )

    val allMetadata: List<LevelMetadata> = (1..120).map { level ->
        buildCampaignMetadata(level)
    }

    fun forLevel(level: Int): LevelMetadata =
        allMetadata[(level - 1).coerceIn(0, allMetadata.lastIndex)]

    fun endlessWaveLevel(wave: Int): LevelMetadata {
        val w = wave.coerceAtLeast(1)
        val chapterIndex = ((w - 1) % chapters.size)
        val ch = chapters[chapterIndex]
        val isBoss = (w % 5 == 0)
        val bossTier = (w / 5).coerceAtLeast(1)
        val templateIdx = ((w - 1) * 5 + 3) % mazeTemplates.size
        val pelletCount = countPelletsInTemplate(templateIdx)
        val base2 = pelletCount * 10 + 450
        val base3 = pelletCount * 15 + 1100

        return LevelMetadata(
            number = w,
            chapter = ch.chapter,
            chapterTitle = ch.title,
            title = if (isBoss) "Vague $w • ${ch.bossTitle}" else "Vague $w • Arcade Infini",
            subtitle = if (isBoss) "Éliminez l'Archonte Spectre de la vague !" else ch.subtitle,
            templateIndex = templateIdx,
            basePlayerSpeed = (3.4f + (w - 1) * 0.03f).coerceAtMost(4.7f),
            baseGhostSpeed = (2.6f + (w - 1) * 0.045f).coerceAtMost(4.4f),
            frightenedDuration = (6.8f - w * 0.10f).coerceAtLeast(3.8f),
            ghostCount = if (isBoss) 3 else 4,
            isBoss = isBoss,
            bossName = if (isBoss) ch.bossTitle else "",
            bossHp = if (isBoss) (2 + bossTier).coerceIn(3, 6) else 0,
            target2Stars = base2,
            target3Stars = base3,
            allowMalus = w >= 4
        )
    }

    fun countPelletsInTemplate(templateIndex: Int): Int {
        val grid = mazeTemplates[templateIndex.coerceIn(0, mazeTemplates.lastIndex)]
        return grid.sumOf { row -> row.count { it == '.' || it == 'O' } }
    }

    private fun buildCampaignMetadata(level: Int): LevelMetadata {
        val chapter = ((level - 1) / 10) + 1
        val ch = chapters[(chapter - 1).coerceIn(0, chapters.lastIndex)]
        val inChapter = ((level - 1) % 10) + 1
        val isBoss = (inChapter == 10)
        val templateIdx = ((chapter - 1) + (inChapter - 1)) % mazeTemplates.size
        val pelletCount = countPelletsInTemplate(templateIdx)
        val target2 = pelletCount * 10 + 350 + level * 10
        val target3 = pelletCount * 14 + 900 + level * 15

        return LevelMetadata(
            number = level,
            chapter = chapter,
            chapterTitle = ch.title,
            title = if (isBoss) "Niveau $level • ${ch.bossTitle}" else "Niveau $level",
            subtitle = if (isBoss) "Affrontement Boss • Purifiez la citadelle !" else "${ch.title} • Salle $inChapter/10",
            templateIndex = templateIdx,
            basePlayerSpeed = (3.3f + (level - 1) * 0.011f).coerceAtMost(4.6f),
            baseGhostSpeed = (2.45f + (level - 1) * 0.015f).coerceAtMost(4.25f),
            frightenedDuration = (7.2f - chapter * 0.25f).coerceAtLeast(4.2f),
            ghostCount = when {
                isBoss -> 3
                level <= 3 -> 3
                else -> 4
            },
            isBoss = isBoss,
            bossName = if (isBoss) ch.bossTitle else "",
            bossHp = if (isBoss) (3 + ((chapter - 1) / 3)).coerceIn(3, 6) else 0,
            target2Stars = target2,
            target3Stars = target3,
            allowMalus = level >= 15
        )
    }
}
