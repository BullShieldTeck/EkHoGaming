package re.ekho.gaming.starvanguard.engine

object LevelCatalog {

    val chapters: List<ChapterMetadata> = listOf(
        ChapterMetadata(1, "Périmètre EkHo", "Avant-poste orbital de la Nébuleuse d'Émeraude", "Dreadnought Manta-I"),
        ChapterMetadata(2, "Ceinture d'Émeraude", "Astéroïdes cristallins & drones éclaireurs", "Porte-Drones Jade"),
        ChapterMetadata(3, "Voile d'Ion", "Orages magnétiques et formations en V", "Cuirassé Pulsar"),
        ChapterMetadata(4, "Chantier du Vide", "Usines automatisées des Drones du Vide", "Forge Stellaire IV"),
        ChapterMetadata(5, "Anneau Saphir", "Escadrilles rapides et plongeurs d'élite", "Valkyrie Spectrale"),
        ChapterMetadata(6, "Faille Plasma", "Barrages énergétiques et tirs croisés", "Léviathan Plasma"),
        ChapterMetadata(7, "Citadelle d'Obsidienne", "Phalanges blindées haute résistance", "Bastion d'Obsidienne"),
        ChapterMetadata(8, "Maelström Astral", "Courants stellaires et embuscades en pince", "Tempête du Vide"),
        ChapterMetadata(9, "Sanctuaire Solaire", "Flotte dorée des gardiens mécaniques", "Archonte Hélios"),
        ChapterMetadata(10, "Abysse Ultraviolet", "Essaims denses aux confins de la nébuleuse", "Hydre Nébuleuse"),
        ChapterMetadata(11, "Couronne de Nova", "Assaut final de la garde impériale du Vide", "Souverain Nova"),
        ChapterMetadata(12, "Cœur du Vide", "Siège suprême du Vaisseau-Mère Oméga", "Vaisseau-Mère Oméga")
    )

    private val missionTitles = listOf(
        "Patrouille Avancée",
        "Alerte Radar",
        "Escadrille Éclair",
        "Mur de Drones",
        "Piquée Orbitale",
        "Barrage Croisé",
        "Pince Stellaire",
        "Assaut Blindé",
        "Brèche Finale",
        "Vaisseau-Mère"
    )

    val allMetadata: List<LevelMetadata> = (1..120).map { level ->
        val chapter = ((level - 1) / 10) + 1
        val indexInChapter = (level - 1) % 10
        val isBoss = level % 10 == 0
        val chapterInfo = chapters[chapter - 1]
        val difficulty = (level - 1) / 119f

        val formation = when {
            isBoss -> FormationKind.FORTRESS
            else -> FormationKind.entries[(level - 1) % FormationKind.entries.size]
        }

        val rows = when {
            isBoss -> 2
            level <= 5 -> 2
            level <= 20 -> 3
            level <= 50 -> 4
            level <= 85 -> 4 + if (indexInChapter >= 5) 1 else 0
            else -> 5
        }
        val cols = when {
            isBoss -> 5
            level <= 15 -> 5
            level <= 60 -> 6
            else -> 7
        }

        val armoredRatio = (0.06f + difficulty * 0.40f).coerceIn(0.06f, 0.48f)
        val diverRatio = if (level <= 6) 0f else (0.06f + difficulty * 0.24f).coerceIn(0.06f, 0.30f)
        val interceptorRatio = if (level >= 10) (0.08f + difficulty * 0.20f).coerceIn(0.08f, 0.28f) else 0f

        val enemySpeed = (0.055f + difficulty * 0.115f + (indexInChapter * 0.002f)).coerceIn(0.055f, 0.18f)
        val enemyFireInterval = (2.20f - difficulty * 1.15f).coerceIn(0.85f, 2.20f)

        val baseEnemyScore = rows * cols * 120
        val bossBonus = if (isBoss) 1800 + chapter * 350 else 0
        val targetScore = baseEnemyScore + bossBonus
        val target2Stars = (targetScore * 1.28f).toInt()
        val target3Stars = (targetScore * 1.58f).toInt()

        val bossHp = if (isBoss) (18 + chapter * 5).coerceIn(22, 82) else 0

        LevelMetadata(
            number = level,
            chapter = chapter,
            title = if (isBoss) chapterInfo.bossTitle else missionTitles[indexInChapter],
            formation = formation,
            rows = rows,
            cols = cols,
            armoredRatio = armoredRatio,
            diverRatio = diverRatio,
            interceptorRatio = interceptorRatio,
            enemySpeed = enemySpeed,
            enemyFireInterval = enemyFireInterval,
            targetScore = targetScore,
            target2Stars = target2Stars,
            target3Stars = target3Stars,
            isBoss = isBoss,
            bossName = if (isBoss) chapterInfo.bossTitle else "",
            bossHp = bossHp
        )
    }

    fun getLevel(number: Int): LevelMetadata {
        return allMetadata[(number - 1).coerceIn(0, allMetadata.lastIndex)]
    }

    fun endlessWaveLevel(wave: Int): LevelMetadata {
        val safeWave = wave.coerceAtLeast(1)
        val isBoss = safeWave % 5 == 0
        val archetype = when {
            isBoss -> EndlessWaveArchetype.BOSS_MOTHERSHIP
            else -> when ((safeWave - 1) % 5) {
                0 -> EndlessWaveArchetype.SCOUT_SWARM
                1 -> EndlessWaveArchetype.ARMORED_PHALANX
                2 -> EndlessWaveArchetype.DIVER_AMBUSH
                else -> EndlessWaveArchetype.PLASMA_STORM
            }
        }
        val tier = (safeWave - 1) / 5
        val scale = (safeWave - 1).coerceAtMost(40) / 40f
        val bossIndex = ((safeWave / 5 - 1).coerceAtLeast(0)) % chapters.size
        val bossTitle = if (isBoss) "${chapters[bossIndex].bossTitle} MK-${tier + 1}" else ""

        val formation = when (archetype) {
            EndlessWaveArchetype.SCOUT_SWARM -> FormationKind.V_WING
            EndlessWaveArchetype.ARMORED_PHALANX -> FormationKind.PHALANX
            EndlessWaveArchetype.DIVER_AMBUSH -> FormationKind.PINCER
            EndlessWaveArchetype.PLASMA_STORM -> FormationKind.DIAMOND
            EndlessWaveArchetype.BOSS_MOTHERSHIP -> FormationKind.FORTRESS
        }

        val rows = if (isBoss) 2 else if (safeWave == 1) 2 else (3 + (tier / 2)).coerceIn(3, 5)
        val cols = if (isBoss) 5 else (5 + (tier % 3)).coerceIn(5, 7)

        val armoredRatio = when (archetype) {
            EndlessWaveArchetype.ARMORED_PHALANX -> (0.40f + scale * 0.25f).coerceAtMost(0.70f)
            EndlessWaveArchetype.BOSS_MOTHERSHIP -> 0.35f
            else -> (0.10f + scale * 0.25f).coerceAtMost(0.45f)
        }
        val diverRatio = when {
            safeWave == 1 -> 0f
            archetype == EndlessWaveArchetype.DIVER_AMBUSH -> (0.36f + scale * 0.20f).coerceAtMost(0.58f)
            else -> (0.08f + scale * 0.16f).coerceAtMost(0.26f)
        }
        val interceptorRatio = when {
            safeWave <= 2 -> 0f
            archetype == EndlessWaveArchetype.PLASMA_STORM -> (0.30f + scale * 0.22f).coerceAtMost(0.52f)
            else -> (0.10f + scale * 0.14f).coerceAtMost(0.26f)
        }

        val enemySpeed = (0.062f + scale * 0.12f + if (archetype == EndlessWaveArchetype.SCOUT_SWARM) 0.015f else 0f)
            .coerceIn(0.062f, 0.20f)
        val enemyFireInterval = (
            1.95f - scale * 0.95f - if (archetype == EndlessWaveArchetype.PLASMA_STORM) 0.14f else 0f
            ).coerceIn(0.75f, 1.95f)
        val bossHp = if (isBoss) (24 + tier * 10).coerceIn(24, 110) else 0
        val scoreMult = 1f + tier * 0.18f

        return LevelMetadata(
            number = safeWave,
            chapter = (bossIndex + 1),
            title = "Vague $safeWave • ${archetype.title}",
            formation = formation,
            rows = rows,
            cols = cols,
            armoredRatio = armoredRatio,
            diverRatio = diverRatio,
            interceptorRatio = interceptorRatio,
            enemySpeed = enemySpeed,
            enemyFireInterval = enemyFireInterval,
            targetScore = (1600 * scoreMult).toInt(),
            target2Stars = (2400 * scoreMult).toInt(),
            target3Stars = (3200 * scoreMult).toInt(),
            isBoss = isBoss,
            bossName = bossTitle,
            bossHp = bossHp,
            waveArchetype = archetype,
            waveRuleText = archetype.ruleSummary,
            scoreMultiplier = scoreMult
        )
    }
}
