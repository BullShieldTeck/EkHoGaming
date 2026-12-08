package re.ekho.gaming.astrastack.engine

import kotlin.random.Random

object LevelCatalog {

    val chapters: List<ChapterLore> = listOf(
        ChapterLore(
            chapter = 1,
            title = "Éveil de la Matrice",
            subtitle = "Secteur I • La Faille Initiale",
            storyText = "Les cristaux d'éther de l'Anneau Stellaire vacillent. Alignez vos premiers blocs pour rétablir le flux d'énergie et défier la Sentinelle Binaire.",
            bossName = "Sentinelle Binaire"
        ),
        ChapterLore(
            chapter = 2,
            title = "Prisme Solaire",
            subtitle = "Secteur II • Les Miroirs Ardents",
            storyText = "Les réflecteurs solaires ont été brisés par des scories métalliques. Faites exploser les cœurs instables avant que le Golem Photovoltaïque ne surcharge le réacteur.",
            bossName = "Golem Photovoltaïque"
        ),
        ChapterLore(
            chapter = 3,
            title = "Nexus Quantique",
            subtitle = "Secteur III • Labyrinthe de Phase",
            storyText = "La géométrie même de la tour dérive. Enchaînez doubles et triples lignes pour percer la trame de la Tisseuse de Phase.",
            bossName = "Tisseuse de Phase"
        ),
        ChapterLore(
            chapter = 4,
            title = "Canopée Émeraude",
            subtitle = "Secteur IV • Racines Bioluminescentes",
            storyText = "Une flore cristalline envahit les conduits d'éther. Purifiez les strates corrompues et terrassez l'Hydre Végétale.",
            bossName = "Hydre Végétale"
        ),
        ChapterLore(
            chapter = 5,
            title = "Cœur Magmatique",
            subtitle = "Secteur V • Forge Souterraine",
            storyText = "La gravité s'intensifie près du noyau en fusion. Utilisez les bombes d'éther pour fissurer la carapace du Titan de Basalte.",
            bossName = "Titan de Basalte"
        ),
        ChapterLore(
            chapter = 6,
            title = "Faille Cryogénique",
            subtitle = "Secteur VI • Abysse de Givre",
            storyText = "Les blocs blindés figés par le froid bloquent la colonne centrale. Gardez votre sang-froid face au Glacier Absolu.",
            bossName = "Glacier Absolu"
        ),
        ChapterLore(
            chapter = 7,
            title = "Spectre Synthwave",
            subtitle = "Secteur VII • Horizon Laser",
            storyText = "Une anomalie rétro-électronique pirate les fréquences de l'Anneau. Surpassez la cadence du Fantôme Laser 86.",
            bossName = "Fantôme Laser 86"
        ),
        ChapterLore(
            chapter = 8,
            title = "Abysse Nébulaire",
            subtitle = "Secteur VIII • Mer d'Étoiles",
            storyText = "Les débris cosmiques remontent du néant à intervalles réguliers. Calmez la fureur du Léviathan Astral.",
            bossName = "Léviathan Astral"
        ),
        ChapterLore(
            chapter = 9,
            title = "Voile d'Aurore",
            subtitle = "Secteur IX • Ciel Boréal",
            storyText = "Les champs magnétiques accélèrent la chute des pièces. Maîtrisez la rotation rapide contre le Spectre Boréal.",
            bossName = "Spectre Boréal"
        ),
        ChapterLore(
            chapter = 10,
            title = "Forge d'Obsidienne",
            subtitle = "Secteur X • Bastion Blindé",
            storyText = "Seuls des Quads et des combos précis briseront les murs d'obsidienne du Colosse d'Or Noir.",
            bossName = "Colosse d'Or Noir"
        ),
        ChapterLore(
            chapter = 11,
            title = "Couronne Impériale",
            subtitle = "Secteur XI • Haute Citadelle",
            storyText = "À un pas du sanctuaire final, les défenses de l'Anneau déploient toute leur puissance sous l'égide de l'Archonte Doré.",
            bossName = "Archonte Doré"
        ),
        ChapterLore(
            chapter = 12,
            title = "Apothéose Astra",
            subtitle = "Secteur XII • Cœur du Néant",
            storyText = "L'affrontement ultime pour sauver l'Anneau d'Éther. Chaque ligne effacée réécrit le destin face au Cœur du Néant Infini.",
            bossName = "Cœur du Néant Infini"
        )
    )

    fun chapterFor(chapterNumber: Int): ChapterLore =
        chapters.firstOrNull { it.chapter == chapterNumber } ?: chapters.first()

    val allMetadata: List<LevelMetadata> = (1..120).map { number ->
        val chapter = ((number - 1) / 10) + 1
        val posInChapter = ((number - 1) % 10) + 1
        val lore = chapterFor(chapter)
        val isBoss = posInChapter == 10

        val targetLines = if (isBoss) {
            16 + chapter * 2
        } else {
            (7 + (chapter - 1) + (posInChapter / 2)).coerceAtMost(24)
        }

        // Fall interval drops smoothly from 0.82s in chapter 1 to 0.24s in chapter 12
        val baseFall = (0.84f - (chapter - 1) * 0.048f - posInChapter * 0.008f).coerceIn(0.22f, 0.85f)

        val stageName = when {
            isBoss -> "Boss : ${lore.bossName}"
            else -> stageTitleFor(chapter, posInChapter)
        }

        LevelMetadata(
            number = number,
            chapter = chapter,
            chapterTitle = lore.title,
            name = stageName,
            targetLines = targetLines,
            isBoss = isBoss,
            bossName = if (isBoss) lore.bossName else "",
            baseFallInterval = baseFall
        )
    }

    fun getLevel(levelNumber: Int): LevelDefinition {
        val safeNumber = levelNumber.coerceIn(1, 120)
        val meta = allMetadata[safeNumber - 1]
        val rnd = Random(safeNumber * 48271 + 193)
        val seeded = buildSeededFormation(safeNumber, meta.chapter, meta.isBoss, rnd)

        val bossHp = if (meta.isBoss) 140 + meta.chapter * 45 else 0
        val bossInterval = if (meta.isBoss) (17f - meta.chapter * 0.65f).coerceIn(8.5f, 17f) else 20f

        return LevelDefinition(
            meta = meta,
            seededCells = seeded,
            bossMaxHp = bossHp,
            bossAttackInterval = bossInterval
        )
    }

    fun generateEndlessWave(wave: Int, rnd: Random = Random(wave * 9973)): LevelDefinition {
        val safeWave = wave.coerceAtLeast(1)
        val isBoss = safeWave % 5 == 0
        val chapterSim = ((safeWave - 1) % 12) + 1
        val fallInterval = (0.78f - safeWave * 0.025f).coerceIn(0.18f, 0.78f)
        val seeded = if (safeWave == 1) {
            emptyList()
        } else {
            buildSeededFormation(safeWave * 7, chapterSim, isBoss, rnd, maxRows = if (isBoss) 5 else 4)
        }

        val bossName = if (isBoss) "Anomalie Vague $safeWave" else ""
        val meta = LevelMetadata(
            number = safeWave,
            chapter = chapterSim,
            chapterTitle = "Arcade Infini",
            name = if (isBoss) bossName else "Vague $safeWave",
            targetLines = 10,
            isBoss = isBoss,
            bossName = bossName,
            baseFallInterval = fallInterval
        )

        return LevelDefinition(
            meta = meta,
            seededCells = seeded,
            bossMaxHp = if (isBoss) 160 + safeWave * 18 else 0,
            bossAttackInterval = (15f - safeWave * 0.35f).coerceIn(7.5f, 15f)
        )
    }

    private fun buildSeededFormation(
        seedNumber: Int,
        chapter: Int,
        isBoss: Boolean,
        rnd: Random,
        maxRows: Int? = null
    ): List<SeededCell> {
        // Early tutorial levels 1..2 start clean with a gentle crystal hint
        if (seedNumber == 1) {
            return listOf(
                SeededCell(2, 19, CellKind.BONUS_CRYSTAL, 4),
                SeededCell(3, 19, CellKind.NORMAL, 0),
                SeededCell(4, 19, CellKind.NORMAL, 1),
                SeededCell(5, 19, CellKind.NORMAL, 2),
                SeededCell(6, 19, CellKind.NORMAL, 0),
                SeededCell(7, 19, CellKind.BONUS_CRYSTAL, 4)
            )
        }

        val rowsCount = maxRows ?: when {
            isBoss -> (5 + (chapter / 3)).coerceAtMost(8)
            else -> (2 + (chapter / 2) + (seedNumber % 2)).coerceAtMost(8)
        }
        val startRow = (GameConstants.VISIBLE_ROWS - rowsCount).coerceAtLeast(11)
        val patternKind = (seedNumber + chapter) % 6
        val cells = mutableListOf<SeededCell>()

        for (r in startRow until GameConstants.VISIBLE_ROWS) {
            val depthFromBottom = (GameConstants.VISIBLE_ROWS - 1) - r
            // Leave at least 2 gaps per row so seeded lines aren't immediately complete
            val gapCol1 = (r * 3 + seedNumber) % GameConstants.COLS
            val gapCol2 = (gapCol1 + 4 + (r % 3)) % GameConstants.COLS

            for (c in 0 until GameConstants.COLS) {
                if (c == gapCol1 || c == gapCol2) continue

                val include = when (patternKind) {
                    0 -> (c + r) % 2 == 0 || depthFromBottom == 0
                    1 -> c in 1..8 && (depthFromBottom % 2 == 0 || c == 1 || c == 8)
                    2 -> c <= depthFromBottom + 1 || c >= GameConstants.COLS - 2 - depthFromBottom
                    3 -> (c + depthFromBottom) % 3 != 0
                    4 -> c in (depthFromBottom % 3)..(GameConstants.COLS - 1 - (depthFromBottom % 3))
                    else -> rnd.nextFloat() < 0.62f
                }
                if (!include) continue

                val roll = rnd.nextFloat()
                val kind = when {
                    roll < 0.08f -> CellKind.BONUS_CRYSTAL
                    roll < 0.14f && chapter >= 2 -> CellKind.EXPLOSIVE
                    roll < 0.14f + chapter * 0.015f && chapter >= 3 -> CellKind.ARMOR
                    roll < 0.35f + chapter * 0.02f -> CellKind.CORRUPTED
                    else -> CellKind.NORMAL
                }
                val colorIdx = (c + r + chapter) % 5
                cells.add(SeededCell(col = c, visibleRow = r, kind = kind, colorIndex = colorIdx))
            }
        }
        return cells
    }

    private fun stageTitleFor(chapter: Int, pos: Int): String {
        val prefixes = listOf(
            "Flux", "Éclat", "Matrice", "Porte", "Prisme",
            "Trame", "Nexus", "Bastion", "Faille", "Cœur"
        )
        val suffixes = listOf(
            "d'Éther", "Alpha", "Stellaire", "Quantique", "Solaire",
            "Émeraude", "Volcanique", "Boréal", "Synthétique", "Astral",
            "Impérial", "Infini"
        )
        val p = prefixes[(pos - 1) % prefixes.size]
        val s = suffixes[(chapter - 1) % suffixes.size]
        return "$p $s"
    }
}
