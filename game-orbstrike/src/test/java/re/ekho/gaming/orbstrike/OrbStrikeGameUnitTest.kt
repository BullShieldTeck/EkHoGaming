package re.ekho.gaming.orbstrike

import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import re.ekho.gaming.core.ui.theme.GameThemes
import re.ekho.gaming.core.ui.theme.SoundTimbre
import re.ekho.gaming.orbstrike.data.BadgeCatalog
import re.ekho.gaming.orbstrike.data.OrbStrikeProgress
import re.ekho.gaming.orbstrike.data.OrbStrikeRepository
import re.ekho.gaming.orbstrike.engine.CannonOrb
import re.ekho.gaming.orbstrike.engine.EndlessWaveArchetype
import re.ekho.gaming.orbstrike.engine.GRID_COLS
import re.ekho.gaming.orbstrike.engine.GRID_ROWS
import re.ekho.gaming.orbstrike.engine.GameEngine
import re.ekho.gaming.orbstrike.engine.GameSoundEvent
import re.ekho.gaming.orbstrike.engine.GameStatus
import re.ekho.gaming.orbstrike.engine.LevelCatalog
import re.ekho.gaming.orbstrike.engine.OrbCell
import re.ekho.gaming.orbstrike.engine.OrbKind
import kotlin.math.PI

@RunWith(RobolectricTestRunner::class)
class OrbStrikeGameUnitTest {

    @Test
    fun levelCatalogBadgesAndMetaAreWellFormed() {
        assertEquals("orbstrike", OrbStrikeGameMeta.definition.id)
        assertEquals("OrbStrike", OrbStrikeGameMeta.definition.title)
        assertEquals(120, OrbStrikeGameMeta.definition.levelCount)
        assertEquals(360, OrbStrikeGameMeta.definition.maxStars)
        assertEquals(28, OrbStrikeGameMeta.definition.badgeCount)
        assertFalse(OrbStrikeGameMeta.definition.isNew)

        assertEquals(120, LevelCatalog.allMetadata.size)
        assertEquals(12, LevelCatalog.chapters.size)
        assertEquals(28, BadgeCatalog.all.size)
        assertEquals(28, BadgeCatalog.all.map { it.id }.distinct().size)

        val bosses = LevelCatalog.allMetadata.filter { it.isBoss }
        assertEquals(12, bosses.size)
        assertEquals((10..120 step 10).toList(), bosses.map { it.number })
        assertTrue(bosses.all { it.bossHp in 5..12 && it.bossName.isNotBlank() })
        assertTrue(LevelCatalog.allMetadata.all { it.target3Stars > it.target2Stars && it.target2Stars > it.targetScore })
    }

    @Test
    fun shootingMatchThreeTriggersPopAndCascadeDrop() {
        val events = mutableListOf<GameSoundEvent>()
        val engine = GameEngine(onSoundEvent = { events.add(it) })
        engine.startEndlessRun(bestEndlessScore = 0)
        engine.clearGridForTest()

        // Anchor a 2-orb cluster of color 1 at top center + a color 2 orb hanging only from (4,0) at (4,1),
        // leaving (3,1) directly above the cannon open so a straight shot matches (3,0)+(4,0)+(3,1) and cascades (4,1).
        engine.setCellForTest(3, 0, OrbCell(OrbKind.NORMAL, colorIndex = 1, hp = 1))
        engine.setCellForTest(4, 0, OrbCell(OrbKind.NORMAL, colorIndex = 1, hp = 1))
        engine.setCellForTest(4, 1, OrbCell(OrbKind.NORMAL, colorIndex = 2, hp = 1))
        // Keep another orb far left anchored at top so wave doesn't end immediately from empty board
        engine.setCellForTest(0, 0, OrbCell(OrbKind.NORMAL, colorIndex = 3, hp = 1))

        engine.setCannonOrbsForTest(
            current = CannonOrb(OrbKind.NORMAL, colorIndex = 1),
            next = CannonOrb(OrbKind.NORMAL, colorIndex = 3)
        )

        // Aim slightly right of center to land right next to (3,0)/(4,0) and pop color 1
        assertTrue(engine.fireOrb((-PI * 0.5).toFloat()))
        var steps = 0
        while (engine.snapshot().flyingOrb != null && steps < 120) {
            engine.stepVisuals(0.016f)
            steps++
        }

        val snap = engine.snapshot()
        assertEquals(null, snap.flyingOrb)
        assertTrue("Expected orbs popped >= 4 (3 match + 1 cascade), was ${snap.orbsPoppedRun}", snap.orbsPoppedRun >= 4)
        assertTrue("Expected cascade drop >= 1, was ${snap.cascadeDropsRun}", snap.cascadeDropsRun >= 1)
        assertTrue(snap.score > 0)
        assertTrue(events.any { it is GameSoundEvent.OrbShot })
        assertTrue(events.any { it is GameSoundEvent.OrbPop })
        assertTrue(events.any { it is GameSoundEvent.CascadeDrop })
    }

    @Test
    fun swapOrbAndSpecialOrbsWorkProperly() {
        val engine = GameEngine()
        engine.startCampaignLevel(levelNumber = 50, bestLevelScore = 0)

        // Swap current & next orb
        val beforeCur = engine.snapshot().currentOrb
        val beforeNext = engine.snapshot().nextOrb
        assertTrue(engine.swapCurrentAndNextOrb())
        assertEquals(beforeNext, engine.snapshot().currentOrb)
        assertEquals(beforeCur, engine.snapshot().nextOrb)

        // Equip & toggle Solar Bomb
        val startBombs = engine.snapshot().bombCharges
        assertTrue(startBombs >= 1)
        assertTrue(engine.activateSpecialOrb(OrbKind.SOLAR_BOMB))
        assertEquals(OrbKind.SOLAR_BOMB, engine.snapshot().currentOrb.kind)
        assertEquals(startBombs - 1, engine.snapshot().bombCharges)

        // Toggling off refunds the charge
        assertTrue(engine.activateSpecialOrb(OrbKind.SOLAR_BOMB))
        assertEquals(startBombs, engine.snapshot().bombCharges)
        assertEquals(OrbKind.NORMAL, engine.snapshot().currentOrb.kind)

        // Fire Solar Bomb into a stone orb cluster
        engine.clearGridForTest()
        engine.setCellForTest(3, 0, OrbCell(OrbKind.STONE, colorIndex = 0, hp = 2))
        engine.setCellForTest(4, 0, OrbCell(OrbKind.STONE, colorIndex = 0, hp = 2))
        engine.setCellForTest(0, 0, OrbCell(OrbKind.NORMAL, colorIndex = 0, hp = 1))
        assertTrue(engine.activateSpecialOrb(OrbKind.SOLAR_BOMB))
        assertTrue(engine.fireOrb((-PI * 0.5).toFloat()))
        repeat(120) {
            if (engine.snapshot().flyingOrb != null) engine.stepVisuals(0.016f)
        }
        val afterBomb = engine.snapshot()
        assertTrue(afterBomb.grid[0][3].isEmpty)
        assertTrue(afterBomb.grid[0][4].isEmpty)
        assertEquals(1, afterBomb.specialsUsedRun)
    }

    @Test
    fun endlessWavesWaveClearAndJsonSaveRestoreWork() {
        assertEquals(EndlessWaveArchetype.CORAL_DRIFT, LevelCatalog.endlessWaveLevel(1).waveArchetype)
        assertEquals(EndlessWaveArchetype.CASCADE_RUSH, LevelCatalog.endlessWaveLevel(2).waveArchetype)
        assertEquals(EndlessWaveArchetype.STONE_REEF, LevelCatalog.endlessWaveLevel(3).waveArchetype)
        assertEquals(EndlessWaveArchetype.SOLAR_TIDE, LevelCatalog.endlessWaveLevel(4).waveArchetype)
        assertEquals(EndlessWaveArchetype.TITAN_BOSS, LevelCatalog.endlessWaveLevel(5).waveArchetype)
        assertEquals(EndlessWaveArchetype.TITAN_BOSS, LevelCatalog.endlessWaveLevel(10).waveArchetype)

        var waveClearedFired = false
        val engine = GameEngine(
            onEndlessWaveCleared = { completed, next, _, _ ->
                if (completed == 1 && next == 2) waveClearedFired = true
            }
        )
        engine.startEndlessRun(bestEndlessScore = 100)
        assertEquals(GRID_ROWS, engine.snapshot().grid.size)
        assertEquals(GRID_COLS, engine.snapshot().grid[0].size)

        // Set up only 2 matching orbs at top center so 1 shot clears the entire board -> WAVE_CLEAR!
        engine.clearGridForTest()
        engine.setCellForTest(3, 0, OrbCell(OrbKind.NORMAL, colorIndex = 0, hp = 1))
        engine.setCellForTest(4, 0, OrbCell(OrbKind.NORMAL, colorIndex = 0, hp = 1))
        engine.setCannonOrbsForTest(
            current = CannonOrb(OrbKind.NORMAL, colorIndex = 0),
            next = CannonOrb(OrbKind.NORMAL, colorIndex = 0)
        )
        assertTrue(engine.fireOrb((-PI * 0.5).toFloat()))
        repeat(120) {
            if (engine.snapshot().flyingOrb != null) engine.stepVisuals(0.016f)
        }

        val waveClearSnap = engine.snapshot()
        assertEquals(GameStatus.WAVE_CLEAR, waveClearSnap.status)
        assertTrue(waveClearedFired)
        val summary = waveClearSnap.waveClearSummary
        assertNotNull(summary)
        assertEquals(1, summary!!.completedWave)
        assertEquals(2, summary.nextWave)
        assertTrue(summary.bonusScore > 0)

        // Exporting on WAVE_CLEAR saves schema=1 and next wave (wave 2), restoring directly in PLAYING
        val exportedOnWaveClear = engine.exportEndlessRunJson()
        assertNotNull(exportedOnWaveClear)
        assertTrue(exportedOnWaveClear!!.contains("\"schema\":1"))
        val restored = GameEngine()
        assertTrue(restored.restoreEndlessRunJson(exportedOnWaveClear, bestEndlessScore = waveClearSnap.score))
        assertEquals(GameStatus.PLAYING, restored.snapshot().status)
        assertEquals(2, restored.snapshot().endlessWave)
        assertEquals(waveClearSnap.score, restored.snapshot().score)

        // Advancing directly moves into wave 2 PLAYING
        assertTrue(engine.advanceEndlessWave())
        assertEquals(GameStatus.PLAYING, engine.snapshot().status)
        assertEquals(2, engine.snapshot().endlessWave)
    }

    @Test
    fun repositoryPersistenceCsvSemicolonAndLiveEndlessSyncWork() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val repo = OrbStrikeRepository(context)
        repo.eraseAllSavedData()

        // Default theme AuroraBorealis is unlocked at 0 stars
        val initial: OrbStrikeProgress = repo.progressFlow.first()
        assertEquals(GameThemes.AuroraBorealis.id, initial.selectedThemeId)
        assertTrue(initial.isThemeUnlocked(GameThemes.AuroraBorealis.id))

        repo.recordCampaignVictory(
            levelNumber = 1,
            starsEarned = 3,
            score = 3800,
            shotsFired = 12,
            orbsPopped = 30,
            cascadeDrops = 8,
            specialsUsed = 1,
            maxCombo = 4,
            isBoss = false
        )
        repo.recordCampaignVictory(
            levelNumber = 2,
            starsEarned = 2,
            score = 2700,
            shotsFired = 14,
            orbsPopped = 26,
            cascadeDrops = 5,
            specialsUsed = 0,
            maxCombo = 3,
            isBoss = false
        )

        val exported = repo.exportStateJson()
        assertEquals("1:3;2:2", exported.getString("levelStarsCsv"))
        assertEquals("1:3800;2:2700", exported.getString("levelBestScoresCsv"))

        // Live Endless stats flush updates summaryStatsFlow immediately
        repo.recordIncrementalStats(
            shotsFired = 10,
            orbsPopped = 35,
            cascadeDrops = 12,
            specialsUsed = 2,
            maxCombo = 5,
            bossesDefeated = 1,
            isEndless = true,
            endlessScore = 9200,
            endlessWave = 5,
            countGamePlayed = false
        )
        val summary = repo.summaryStatsFlow.first()
        assertEquals(9200, summary.endlessHighScore)
        assertEquals(5, summary.endlessBestWave)
        assertEquals(5, summary.totalStars)

        // resetProgressKeepSettings preserves tutorialSeen & soundPackOverride
        repo.markTutorialSeen()
        repo.setSoundPackOverride(SoundTimbre.CRYSTAL_GLASS)
        repo.resetProgressKeepSettings()

        val afterReset = repo.progressFlow.first()
        assertEquals(1, afterReset.highestUnlockedLevel)
        assertEquals(0, afterReset.totalStars)
        assertEquals(0, afterReset.endlessHighScore)
        assertTrue(afterReset.tutorialSeen)
        assertEquals(SoundTimbre.CRYSTAL_GLASS, afterReset.soundPackOverride)

        // importStateJson restores previously exported state
        repo.importStateJson(exported)
        val reimported = repo.progressFlow.first()
        assertEquals(3, reimported.highestUnlockedLevel)
        assertEquals(5, reimported.totalStars)
        assertEquals(3800, reimported.levelBestScores[1])
        assertEquals(2700, reimported.levelBestScores[2])
    }
}
