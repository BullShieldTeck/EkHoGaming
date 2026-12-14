package re.ekho.gaming.viperflux.engine

object LevelCatalog {
    const val GRID_COLS = 15
    const val GRID_ROWS = 17
    const val TOTAL_LEVELS = 120
    const val CHAPTER_COUNT = 12

    val SPAWN_HEAD = GridPoint(7, 8)
    val INITIAL_SNAKE = listOf(
        GridPoint(7, 8),
        GridPoint(6, 8),
        GridPoint(5, 8)
    )

    val chapters: List<ChapterInfo> = listOf(
        ChapterInfo(1, "Réseau Hélios", "Circuits d'amorçage de la Cité Solaire", "Pare-Feu Sentinelle"),
        ChapterInfo(2, "Bus Photons", "Artères rapides à double flux", "Pare-Feu Prisme"),
        ChapterInfo(3, "Relais Quantiques", "Premiers portails de téléportation", "Pare-Feu Phase"),
        ChapterInfo(4, "Matrice Ambrée", "Piliers thermiques et couloirs croisés", "Pare-Feu Magma"),
        ChapterInfo(5, "Anneau Orbital", "Boucles fermées et sauts de données", "Pare-Feu Vortex"),
        ChapterInfo(6, "Nexus Cryo", "Dédales symétriques à haute précision", "Pare-Feu Cryon"),
        ChapterInfo(7, "Trame Solaire", "Passerelles fracturées et portails doubles", "Pare-Feu Corona"),
        ChapterInfo(8, "Cœur Synaptique", "Impulsions rapides et surcharges", "Pare-Feu Synapse"),
        ChapterInfo(9, "Bastion Obsidienne", "Forteresses de circuits blindés", "Pare-Feu Bastion"),
        ChapterInfo(10, "Faille Spectrale", "Tunnels inversés et haute cadence", "Pare-Feu Éclipse"),
        ChapterInfo(11, "Citadelle Zénith", "Labyrinthes d'élite de la tour centrale", "Pare-Feu Zénith"),
        ChapterInfo(12, "Noyau Apothéose", "Ultime réseau souverain de la Cité Solaire", "Pare-Feu Apothéose")
    )

    private val stageNames = listOf(
        "Amorçage",
        "Flux Direct",
        "Dérivation",
        "Impulsion",
        "Passerelle",
        "Tension",
        "Convergence",
        "Résonance",
        "Surtension",
        "Pare-Feu"
    )

    val allMetadata: List<LevelMetadata> = (1..TOTAL_LEVELS).map { number ->
        val chapterIndex = (number - 1) / 10
        val chapter = chapterIndex + 1
        val stageInChapter = (number - 1) % 10
        val isBoss = number % 10 == 0
        val chapterInfo = chapters[chapterIndex]
        val targetCores = if (isBoss) {
            8 + chapter
        } else {
            8 + (chapterIndex / 2) + (stageInChapter / 2)
        }
        val bossHp = if (isBoss) (4 + chapterIndex / 2).coerceAtMost(9) else 0
        val baseInterval = (0.205f - chapterIndex * 0.0065f - stageInChapter * 0.0018f)
            .coerceIn(0.105f, 0.205f)
        val portalCount = when {
            chapter <= 1 && !isBoss -> 0
            chapter <= 2 -> if (stageInChapter >= 5 || isBoss) 1 else 0
            chapter <= 6 -> if (stageInChapter % 2 == 0 || isBoss) 1 else 2
            else -> if (isBoss || stageInChapter >= 3) 2 else 1
        }
        val baseScoreEstimate = targetCores * 120 + bossHp * 220
        LevelMetadata(
            number = number,
            chapter = chapter,
            title = if (isBoss) chapterInfo.bossTitle else "${stageNames[stageInChapter]} ${chapter}.${stageInChapter + 1}",
            isBoss = isBoss,
            bossName = if (isBoss) chapterInfo.bossTitle else "",
            targetCores = targetCores,
            bossHp = bossHp,
            baseStepInterval = baseInterval,
            twoStarScore = (baseScoreEstimate * 1.15f).toInt(),
            threeStarScore = (baseScoreEstimate * 1.45f).toInt(),
            wallPatternIndex = (chapterIndex * 3 + stageInChapter) % 12,
            portalCount = portalCount
        )
    }

    fun metadataFor(levelNumber: Int): LevelMetadata =
        allMetadata[(levelNumber - 1).coerceIn(0, allMetadata.lastIndex)]

    fun isSafeSpawnZone(p: GridPoint): Boolean =
        p.row in 6..10 && p.col in 3..11

    fun wallsForPattern(patternIndex: Int): Set<GridPoint> {
        val walls = mutableSetOf<GridPoint>()
        fun addSafe(col: Int, row: Int) {
            if (col in 1 until (GRID_COLS - 1) && row in 1 until (GRID_ROWS - 1)) {
                val p = GridPoint(col, row)
                if (!isSafeSpawnZone(p)) walls.add(p)
            }
        }

        when (patternIndex.mod(12)) {
            0 -> {
                // Open circuit with 4 corner pylons
                addSafe(3, 3); addSafe(11, 3)
                addSafe(3, 13); addSafe(11, 13)
            }
            1 -> {
                // Horizontal twin bars top and bottom
                for (c in 4..10) {
                    if (c != 7) {
                        addSafe(c, 3)
                        addSafe(c, 13)
                    }
                }
            }
            2 -> {
                // Vertical side rails
                for (r in 3..6) { addSafe(3, r); addSafe(11, r) }
                for (r in 10..13) { addSafe(3, r); addSafe(11, r) }
            }
            3 -> {
                // Corner brackets
                for (i in 0..2) {
                    addSafe(2 + i, 2); addSafe(2, 2 + i)
                    addSafe(12 - i, 2); addSafe(12, 2 + i)
                    addSafe(2 + i, 14); addSafe(2, 14 - i)
                    addSafe(12 - i, 14); addSafe(12, 14 - i)
                }
            }
            4 -> {
                // Diamond pillars
                addSafe(7, 2); addSafe(6, 3); addSafe(8, 3)
                addSafe(7, 14); addSafe(6, 13); addSafe(8, 13)
                addSafe(2, 8); addSafe(12, 8)
            }
            5 -> {
                // Staggered data gates
                for (c in 2..5) addSafe(c, 4)
                for (c in 9..12) addSafe(c, 4)
                for (c in 2..5) addSafe(c, 12)
                for (c in 9..12) addSafe(c, 12)
            }
            6 -> {
                // Crossed hubs
                for (r in 2..4) addSafe(7, r)
                for (r in 12..14) addSafe(7, r)
                addSafe(2, 5); addSafe(12, 5)
                addSafe(2, 11); addSafe(12, 11)
            }
            7 -> {
                // Twin chambers
                for (c in 3..5) { addSafe(c, 3); addSafe(c, 13) }
                for (c in 9..11) { addSafe(c, 3); addSafe(c, 13) }
                addSafe(3, 4); addSafe(11, 4)
                addSafe(3, 12); addSafe(11, 12)
            }
            8 -> {
                // Orbital notches
                for (c in 5..9) { addSafe(c, 2); addSafe(c, 14) }
                for (r in 5..11) {
                    if (r != 8) {
                        addSafe(1, r)
                        addSafe(13, r)
                    }
                }
            }
            9 -> {
                // Zig-zag relay blocks
                addSafe(3, 3); addSafe(4, 3); addSafe(10, 4); addSafe(11, 4)
                addSafe(3, 12); addSafe(4, 12); addSafe(10, 13); addSafe(11, 13)
                addSafe(7, 4); addSafe(7, 12)
            }
            10 -> {
                // Citadel columns
                for (r in 2..5) { addSafe(4, r); addSafe(10, r) }
                for (r in 11..14) { addSafe(4, r); addSafe(10, r) }
                addSafe(2, 8); addSafe(12, 8)
            }
            else -> {
                // Apotheosis symmetrical fortress
                for (c in 3..5) { addSafe(c, 2); addSafe(c, 14) }
                for (c in 9..11) { addSafe(c, 2); addSafe(c, 14) }
                addSafe(2, 5); addSafe(2, 11)
                addSafe(12, 5); addSafe(12, 11)
                addSafe(7, 3); addSafe(7, 13)
            }
        }
        return walls
    }

    fun portalsForLayout(portalCount: Int, walls: Set<GridPoint>): List<PortalPair> {
        if (portalCount <= 0) return emptyList()
        val candidates = listOf(
            PortalPair(GridPoint(1, 2), GridPoint(13, 14), colorIndex = 0),
            PortalPair(GridPoint(13, 2), GridPoint(1, 14), colorIndex = 1)
        )
        return candidates.take(portalCount.coerceAtMost(2)).filter { pair ->
            pair.a !in walls && pair.b !in walls && !isSafeSpawnZone(pair.a) && !isSafeSpawnZone(pair.b)
        }
    }

    fun endlessArchetypeForWave(wave: Int): EndlessWaveArchetype {
        val w = wave.coerceAtLeast(1)
        val isBossWave = w % 5 == 0
        if (isBossWave) {
            val tier = (w / 5).coerceAtLeast(1)
            return EndlessWaveArchetype(
                id = "endless_boss_$tier",
                title = "Pare-Feu Infini #$tier",
                ruleText = "Absorbez les noyaux de charge orange pour détruire le Pare-Feu !",
                targetCores = 8 + (tier * 2).coerceAtMost(10),
                isBossWave = true,
                bossHp = (4 + tier).coerceAtMost(10),
                speedMultiplier = (1.0f + tier * 0.04f).coerceAtMost(1.38f),
                wallPatternIndex = (w * 2) % 12,
                portalCount = if (tier >= 2) 2 else 1
            )
        }
        return when ((w - 1) % 4) {
            0 -> EndlessWaveArchetype(
                id = "flux_libre",
                title = "Flux Libre",
                ruleText = "Absorbez ${8 + w.coerceAtMost(14)} noyaux d'énergie pour valider la vague.",
                targetCores = 8 + w.coerceAtMost(14),
                isBossWave = false,
                bossHp = 0,
                speedMultiplier = (1.0f + (w - 1) * 0.025f).coerceAtMost(1.45f),
                wallPatternIndex = (w - 1) % 12,
                portalCount = if (w >= 3) 1 else 0
            )
            1 -> EndlessWaveArchetype(
                id = "circuit_croise",
                title = "Circuit Croisé",
                ruleText = "Évitez les pylônes de données et enchaînez les combos !",
                targetCores = 9 + w.coerceAtMost(14),
                isBossWave = false,
                bossHp = 0,
                speedMultiplier = (1.04f + (w - 1) * 0.025f).coerceAtMost(1.48f),
                wallPatternIndex = (w + 3) % 12,
                portalCount = 1
            )
            2 -> EndlessWaveArchetype(
                id = "sauts_quantiques",
                title = "Sauts Quantiques",
                ruleText = "Double paire de portails active : traversez la grille en un éclair !",
                targetCores = 10 + w.coerceAtMost(14),
                isBossWave = false,
                bossHp = 0,
                speedMultiplier = (1.06f + (w - 1) * 0.025f).coerceAtMost(1.50f),
                wallPatternIndex = (w + 6) % 12,
                portalCount = 2
            )
            else -> EndlessWaveArchetype(
                id = "surcharge_solaire",
                title = "Haute Tension",
                ruleText = "Vitesse accrue et bonus fréquents : restez maître de vos virages !",
                targetCores = 10 + w.coerceAtMost(16),
                isBossWave = false,
                bossHp = 0,
                speedMultiplier = (1.10f + (w - 1) * 0.025f).coerceAtMost(1.54f),
                wallPatternIndex = (w + 8) % 12,
                portalCount = 2
            )
        }
    }
}
