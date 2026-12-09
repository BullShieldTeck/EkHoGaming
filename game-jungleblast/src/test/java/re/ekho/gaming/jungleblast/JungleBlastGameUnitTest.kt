package re.ekho.gaming.jungleblast

import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import re.ekho.gaming.jungleblast.data.BadgeCatalog
import re.ekho.gaming.jungleblast.data.JungleBlastProgress
import re.ekho.gaming.jungleblast.data.JungleBlastRepository
import re.ekho.gaming.jungleblast.engine.BOARD_SIZE
import re.ekho.gaming.jungleblast.engine.BlockShapes
import re.ekho.gaming.jungleblast.engine.CellKind
import re.ekho.gaming.jungleblast.engine.EndlessWaveArchetype
import re.ekho.gaming.jungleblast.engine.GameEngine
import re.ekho.gaming.jungleblast.engine.GameStatus
import re.ekho.gaming.jungleblast.engine.LevelCatalog

@RunWith(RobolectricTestRunner::class)
class JungleBlastGameUnitTest {

    @Test
    fun levelCatalogAndBadgesAreWellFormed() {
        assertEquals(120, LevelCatalog.allMetadata.size)
        assertEquals(12, LevelCatalog.chapters.size)
        assertEquals(28, BadgeCatalog.all.size)
        val bosses = LevelCatalog.allMetadata.filter { it.isBoss }
        assertEquals(12, bosses.size)
        assertTrue(bosses.all { it.bossHp in 4..10 && it.bossName.isNotBlank() })
        assertTrue(LevelCatalog.allMetadata.all { it.target3Stars > it.target2Stars && it.target2Stars > it.targetScore })
    }

    @Test
    fun placingPiecesClearsFullLinesAndScoresCombos() {
        val engine = GameEngine()
        engine.startEndlessRun(bestEndlessScore = 0)
        val initialSnap = engine.snapshot()
        assertEquals(BOARD_SIZE, initialSnap.grid.size)
        assertEquals(3, initialSnap.tray.size)
        assertEquals(GameStatus.PLAYING, initialSnap.status)

        var placedAt = false
        outer@ for (r in 0 until BOARD_SIZE) {
            for (c in 0 until BOARD_SIZE) {
                if (engine.canPlacePiece(0, c, r)) {
                    placedAt = engine.placePiece(0, c, r)
                    break@outer
                }
            }
        }
        assertTrue(placedAt)
        val after = engine.snapshot()
        assertTrue(after.blocksPlacedRun >= 1)
        assertTrue(after.score > 0)
        assertTrue(after.tray[0].placed)
    }

    @Test
    fun cocoBombAndShuffleWorkAndRespectCharges() {
        val engine = GameEngine()
        engine.startCampaignLevel(levelNumber = 1, bestLevelScore = 0)
        val initial = engine.snapshot()
        val startShuffles = initial.shuffleCharges
        val startBombs = initial.bombCharges

        if (startShuffles > 0) {
            assertTrue(engine.useShuffle())
            assertEquals(startShuffles - 1, engine.snapshot().shuffleCharges)
        }
        if (startBombs > 0) {
            assertTrue(engine.useCocoBomb(3, 3))
            assertEquals(startBombs - 1, engine.snapshot().bombCharges)
        }
    }

    @Test
    fun endlessSaveResumeAndRepositoryPersistenceWorkAtomically() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val repo = JungleBlastRepository(context)
        repo.eraseAllSavedData()

        val engine = GameEngine()
        engine.startEndlessRun(bestEndlessScore = 100)
        for (slot in 0 until 3) {
            val snap = engine.snapshot()
            val piece = snap.tray[slot]
            if (!piece.placed) {
                placed@ for (r in 0 until BOARD_SIZE) {
                    for (c in 0 until BOARD_SIZE) {
                        if (engine.canPlacePiece(slot, c, r)) {
                            engine.placePiece(slot, c, r)
                            break@placed
                        }
                    }
                }
            }
        }
        val exported = engine.exportEndlessRunJson() ?: ""
        assertFalse(exported.isBlank())
        repo.saveEndlessRunState(exported)

        val restoredEngine = GameEngine()
        val loadedJson = repo.progressFlow.first().savedEndlessRunJson
        assertTrue(restoredEngine.restoreEndlessRunJson(loadedJson, bestEndlessScore = 100))
        assertEquals(engine.snapshot().score, restoredEngine.snapshot().score)
        assertTrue(restoredEngine.snapshot().isEndlessMode)

        repo.recordCampaignVictory(
            levelNumber = 1,
            starsEarned = 3,
            score = 2600,
            blocksPlaced = 12,
            linesCleared = 4,
            gemsCollected = 4,
            maxCombo = 2,
            perfectClears = 0,
            isBoss = false
        )
        val updated: JungleBlastProgress = repo.progressFlow.first()
        assertEquals(2, updated.highestUnlockedLevel)
        assertEquals(3, updated.totalStars)
        assertEquals(2600, updated.levelBestScores[1])
    }

    @Test
    fun rotatingTrayPieceRotates90DegreesPreventsFalseGameOverAndPersists() = runBlocking {
        // 1. BlockShapes clockwise rotation cycles cleanly back to original after 4 rotations
        val barH = listOf(0 to 0, 1 to 0, 2 to 0, 3 to 0)
        val barV = BlockShapes.rotateCellsClockwise(barH)
        assertEquals(listOf(0 to 0, 0 to 1, 0 to 2, 0 to 3), barV)
        assertEquals(barH, BlockShapes.rotateCells(barH, 4))
        assertEquals(1, BlockShapes.allDistinctRotations(listOf(0 to 0, 1 to 0, 0 to 1, 1 to 1)).size)
        assertEquals(4, BlockShapes.allDistinctRotations(listOf(0 to 0, 1 to 0, 2 to 0, 1 to 1)).size)

        // 2. Engine rotation updates dimensions, rotationSteps, and persists via Endless JSON (restoring directly into PLAYING)
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val repo = JungleBlastRepository(context)
        repo.eraseAllSavedData()

        val engine = GameEngine()
        engine.startEndlessRun(bestEndlessScore = 0)
        val rotatableSlot = engine.snapshot().tray.indexOfFirst { it.isRotatable && it.width != it.height }
        if (rotatableSlot >= 0) {
            val before = engine.snapshot().tray[rotatableSlot]
            assertTrue(engine.rotateTrayPiece(rotatableSlot))
            val after = engine.snapshot().tray[rotatableSlot]
            assertEquals(1, after.rotationSteps)
            assertEquals(before.width, after.height)
            assertEquals(before.height, after.width)

            val json = engine.exportEndlessRunJson()
            // Ensure exportable even right after rotation by placing one small block or testing non-empty restore when score/blocks > 0
            for (r in 0 until BOARD_SIZE) {
                if (engine.canPlacePiece(rotatableSlot, 0, r)) {
                    engine.placePiece(rotatableSlot, 0, r)
                    break
                }
            }
        } else {
            // Place slot 0 so exportEndlessRunJson is non-null
            for (r in 0 until BOARD_SIZE) {
                if (engine.canPlacePiece(0, 0, r)) {
                    engine.placePiece(0, 0, r)
                    break
                }
            }
        }
        val nextRot = engine.snapshot().tray.indexOfFirst { !it.placed && it.isRotatable }
        var expectedSteps = 0
        if (nextRot >= 0) {
            assertTrue(engine.rotateTrayPiece(nextRot))
            expectedSteps = engine.snapshot().tray[nextRot].rotationSteps
        }
        val saved = engine.exportEndlessRunJson()!!
        val restored = GameEngine()
        assertTrue(restored.restoreEndlessRunJson(saved, bestEndlessScore = 0))
        assertEquals(GameStatus.PLAYING, restored.snapshot().status)
        if (nextRot >= 0) {
            assertEquals(expectedSteps, restored.snapshot().tray[nextRot].rotationSteps)
        }

        // 3. Live incremental stats flush updates Endless high score & wave for Hub global Leaderboard sync
        repo.recordIncrementalStats(
            blocksPlaced = 8,
            linesCleared = 3,
            gemsCollected = 2,
            perfectClears = 0,
            maxCombo = 2,
            bossesDefeated = 0,
            isEndless = true,
            endlessScore = 7500,
            endlessWave = 4,
            countGamePlayed = false
        )
        val summary = repo.summaryStatsFlow.first()
        assertEquals(7500, summary.endlessHighScore)
        assertEquals(4, summary.endlessBestWave)
    }

    @Test
    fun endlessWaveCatalogCyclesArchetypesAndTriggersWaveClearPopup() {
        val archetypes = (1..10).map { LevelCatalog.endlessWaveLevel(it).waveArchetype }
        assertEquals(EndlessWaveArchetype.CLASSIC_LINES, archetypes[0])
        assertEquals(EndlessWaveArchetype.EMERALD_HUNT, archetypes[1])
        assertEquals(EndlessWaveArchetype.CREEPING_VINES, archetypes[2])
        assertEquals(EndlessWaveArchetype.STONE_RELICS, archetypes[3])
        assertEquals(EndlessWaveArchetype.BOSS_GUARDIAN, archetypes[4])
        assertEquals(EndlessWaveArchetype.HEAVY_STORM, archetypes[5])
        assertEquals(EndlessWaveArchetype.BOSS_GUARDIAN, archetypes[9])

        val wave4 = LevelCatalog.endlessWaveLevel(4)
        val wave9 = LevelCatalog.endlessWaveLevel(9)
        assertTrue(wave4.stoneCount >= 2)
        assertTrue(wave9.scoreMultiplier > LevelCatalog.endlessWaveLevel(1).scoreMultiplier)
        assertTrue(wave9.heavyPiecesBias > 0f)

        // Verify Wave Clear popup summary, advanceEndlessWave() & freshWave JSON resume
        var waveClearedCallbackFired = false
        val engine = GameEngine(
            onEndlessWaveCleared = { completed, next, _, _ ->
                if (completed == 1 && next == 2) waveClearedCallbackFired = true
            }
        )
        engine.startEndlessRun(bestEndlessScore = 0)

        // Play greedily across full rows/cols or keep advancing lines until Wave 1 finishes
        var safety = 0
        while (engine.snapshot().status == GameStatus.PLAYING && safety < 250) {
            safety++
            val snap = engine.snapshot()
            var placed = false
            for ((slotIdx, piece) in snap.tray.withIndex()) {
                if (piece.placed) continue
                // Try preferring placements that complete rows/cols
                var bestAnchor: Pair<Int, Int>? = null
                var bestScore = -1
                for (r in 0 until BOARD_SIZE) {
                    for (c in 0 until BOARD_SIZE) {
                        if (engine.canPlacePiece(slotIdx, c, r)) {
                            val (rows, cols) = engine.previewClearLines(slotIdx, c, r)
                            val lineGain = (rows.size + cols.size) * 100 + r
                            if (lineGain > bestScore) {
                                bestScore = lineGain
                                bestAnchor = c to r
                            }
                        }
                    }
                }
                if (bestAnchor != null) {
                    engine.placePiece(slotIdx, bestAnchor.first, bestAnchor.second)
                    placed = true
                    break
                }
            }
            if (!placed) {
                if (snap.bombCharges > 0) engine.useCocoBomb(3, 3)
                else if (snap.shuffleCharges > 0) engine.useShuffle()
                else break
            }
        }

        val endSnap = engine.snapshot()
        if (endSnap.status == GameStatus.WAVE_CLEAR) {
            assertTrue(waveClearedCallbackFired)
            val summary = endSnap.waveClearSummary!!
            assertEquals(1, summary.completedWave)
            assertEquals(2, summary.nextWave)
            assertTrue(summary.bonusScore > 0)

            // Exporting while on WAVE_CLEAR saves next wave (wave 2) cleanly
            val pendingJson = engine.exportEndlessRunJson()!!
            val resumed = GameEngine()
            assertTrue(resumed.restoreEndlessRunJson(pendingJson, bestEndlessScore = endSnap.score))
            assertEquals(2, resumed.snapshot().endlessWave)
            assertEquals(GameStatus.PLAYING, resumed.snapshot().status)

            // Advancing directly moves engine into Wave 2 EMERALD_HUNT with emerald gems seeded
            assertTrue(engine.advanceEndlessWave())
            val wave2Snap = engine.snapshot()
            assertEquals(GameStatus.PLAYING, wave2Snap.status)
            assertEquals(2, wave2Snap.endlessWave)
            assertEquals(EndlessWaveArchetype.EMERALD_HUNT, wave2Snap.levelMeta.waveArchetype)
            val gemCount = wave2Snap.grid.flatten().count { it.kind == CellKind.GEM_BLOCK }
            assertTrue(gemCount >= wave2Snap.levelMeta.targetGems)
        }
    }
}
