package re.ekho.gaming.gridduel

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
import re.ekho.gaming.gridduel.data.BadgeCatalog
import re.ekho.gaming.gridduel.data.GridDuelProgress
import re.ekho.gaming.gridduel.data.GridDuelRepository
import re.ekho.gaming.gridduel.engine.CellOwner
import re.ekho.gaming.gridduel.engine.EndlessWaveArchetype
import re.ekho.gaming.gridduel.engine.GameEngine
import re.ekho.gaming.gridduel.engine.GameMode
import re.ekho.gaming.gridduel.engine.GameStatus
import re.ekho.gaming.gridduel.engine.LevelCatalog

@RunWith(RobolectricTestRunner::class)
class GridDuelGameUnitTest {

    @Test
    fun levelCatalogAndBadgesAreWellFormed() {
        assertEquals(120, LevelCatalog.allMetadata.size)
        assertEquals(12, LevelCatalog.chapters.size)
        assertEquals(28, BadgeCatalog.all.size)
        val bosses = LevelCatalog.allMetadata.filter { it.isBoss }
        assertEquals(12, bosses.size)
        assertTrue(bosses.all { it.bossHp == 2 && it.bossName.isNotBlank() })
        assertTrue(LevelCatalog.allMetadata.all { it.target3Stars > it.target2Stars && it.target2Stars > it.targetScore })

        // Every advanced 3x3 campaign level (Ch 4..12) must be winnable by optimal X even against full Minimax
        val engine = GameEngine()
        for (meta in LevelCatalog.allMetadata.filter { it.gridSize == 3 && it.chapter >= 4 }) {
            engine.startCampaignLevel(meta.number)
            var safety = 0
            while (engine.snapshot().status == GameStatus.PLAYING && safety < 10) {
                safety++
                val bestX = engine.computeBestMoveFor(CellOwner.PLAYER_X)
                assertNotNull("Expected optimal move for X on level ${meta.number}", bestX)
                engine.placeMove(bestX!!.first, bestX.second)
            }
            assertEquals(
                "Level ${meta.number} (3x3 full Minimax) must be winnable for optimal X",
                GameStatus.VICTORY,
                engine.snapshot().status
            )
        }
    }

    @Test
    fun minimaxTakesImmediateWinBlocksThreatAndIsUnbeatableOn3x3() {
        // 1. AI takes immediate 1-move win
        val winBoard = arrayOf(
            arrayOf(CellOwner.PLAYER_O, CellOwner.PLAYER_O, CellOwner.EMPTY),
            arrayOf(CellOwner.PLAYER_X, CellOwner.PLAYER_X, CellOwner.EMPTY),
            arrayOf(CellOwner.EMPTY, CellOwner.EMPTY, CellOwner.EMPTY)
        )
        val winMove = GameEngine.findBestMove(winBoard, size = 3, winLen = 3, aiOwner = CellOwner.PLAYER_O, maxDepth = 9)
        assertEquals(2 to 0, winMove)

        // 2. AI blocks immediate opponent 1-move winning threat
        val blockBoard = arrayOf(
            arrayOf(CellOwner.PLAYER_X, CellOwner.PLAYER_X, CellOwner.EMPTY),
            arrayOf(CellOwner.EMPTY, CellOwner.PLAYER_O, CellOwner.EMPTY),
            arrayOf(CellOwner.EMPTY, CellOwner.EMPTY, CellOwner.EMPTY)
        )
        val blockMove = GameEngine.findBestMove(blockBoard, size = 3, winLen = 3, aiOwner = CellOwner.PLAYER_O, maxDepth = 9)
        assertEquals(2 to 0, blockMove)

        // 3. Full Minimax on 3x3 is 100% unbeatable across every possible X opening & continuation
        fun verifyUnbeatable(board: Array<Array<CellOwner>>, isXTurn: Boolean) {
            val res = GameEngine.findWinningLine(board, 3, 3)
            if (res != null) {
                assertFalse("Minimax AI must never lose on 3x3 from empty board!", res.first == CellOwner.PLAYER_X)
                return
            }
            val empties = mutableListOf<Pair<Int, Int>>()
            for (r in 0..2) for (c in 0..2) if (board[r][c] == CellOwner.EMPTY) empties.add(c to r)
            if (empties.isEmpty()) return

            if (isXTurn) {
                for ((c, r) in empties) {
                    board[r][c] = CellOwner.PLAYER_X
                    verifyUnbeatable(board, false)
                    board[r][c] = CellOwner.EMPTY
                }
            } else {
                val aiMove = GameEngine.findBestMove(board, 3, 3, CellOwner.PLAYER_O, 9)!!
                board[aiMove.second][aiMove.first] = CellOwner.PLAYER_O
                verifyUnbeatable(board, true)
                board[aiMove.second][aiMove.first] = CellOwner.EMPTY
            }
        }
        val empty3x3 = Array(3) { Array(3) { CellOwner.EMPTY } }
        verifyUnbeatable(empty3x3, true)

        // 4. 4x4 Alpha-Beta with blocked cells takes immediate win & blocks immediate threat
        val board4 = arrayOf(
            arrayOf(CellOwner.BLOCKED, CellOwner.PLAYER_X, CellOwner.PLAYER_X, CellOwner.EMPTY),
            arrayOf(CellOwner.EMPTY, CellOwner.PLAYER_O, CellOwner.EMPTY, CellOwner.EMPTY),
            arrayOf(CellOwner.EMPTY, CellOwner.EMPTY, CellOwner.EMPTY, CellOwner.EMPTY),
            arrayOf(CellOwner.EMPTY, CellOwner.EMPTY, CellOwner.EMPTY, CellOwner.BLOCKED)
        )
        val block4 = GameEngine.findBestMove(board4, size = 4, winLen = 3, aiOwner = CellOwner.PLAYER_O, maxDepth = 5)
        assertEquals(3 to 0, block4)
    }

    @Test
    fun local2PModeTracksScoresAndSwitchesGridSizes() {
        val engine = GameEngine()
        engine.startLocal2P(gridSize = 3)
        val startSnap = engine.snapshot()
        assertEquals(GameMode.LOCAL_2P, startSnap.mode)
        assertEquals(3, startSnap.gridSize)
        assertEquals(CellOwner.PLAYER_X, startSnap.currentTurn)

        // Round 1: J1 (X) wins top row
        assertTrue(engine.placeMove(0, 0)) // X
        assertTrue(engine.placeMove(0, 1)) // O
        assertTrue(engine.placeMove(1, 0)) // X
        assertTrue(engine.placeMove(1, 1)) // O
        assertTrue(engine.placeMove(2, 0)) // X wins!

        val afterP1Win = engine.snapshot()
        assertTrue(afterP1Win.local2P.roundFinished)
        assertEquals(CellOwner.PLAYER_X, afterP1Win.local2P.lastRoundWinner)
        assertEquals(1, afterP1Win.local2P.p1Wins)
        assertEquals(0, afterP1Win.local2P.p2Wins)
        assertEquals(3, afterP1Win.winningLine.size)

        // Replay -> J2 starts Round 2
        engine.restartLocal2PRound()
        val round2 = engine.snapshot()
        assertFalse(round2.local2P.roundFinished)
        assertEquals(2, round2.local2P.roundNumber)
        assertEquals(CellOwner.PLAYER_O, round2.currentTurn)

        // Round 2: J2 (O) wins middle row
        assertTrue(engine.placeMove(0, 1)) // O
        assertTrue(engine.placeMove(0, 0)) // X
        assertTrue(engine.placeMove(1, 1)) // O
        assertTrue(engine.placeMove(1, 0)) // X
        assertTrue(engine.placeMove(2, 1)) // O wins!

        val afterP2Win = engine.snapshot()
        assertEquals(1, afterP2Win.local2P.p1Wins)
        assertEquals(1, afterP2Win.local2P.p2Wins)

        // Switch to 4x4 grid while preserving 2P scoreboard
        engine.setLocal2PGridSize(4)
        val snap4x4 = engine.snapshot()
        assertEquals(4, snap4x4.gridSize)
        assertEquals(4, snap4x4.winLength)
        assertEquals(1, snap4x4.local2P.p1Wins)
        assertEquals(1, snap4x4.local2P.p2Wins)
    }

    @Test
    fun endlessWaveClearAndJsonSaveRestoreWork() {
        val archetypes = (1..5).map { LevelCatalog.endlessWaveLevel(it).waveArchetype }
        assertEquals(EndlessWaveArchetype.CLASSIC_3X3, archetypes[0])
        assertEquals(EndlessWaveArchetype.RAPID_3X3, archetypes[1])
        assertEquals(EndlessWaveArchetype.TACTICAL_4X4, archetypes[2])
        assertEquals(EndlessWaveArchetype.BLOCKED_4X4, archetypes[3])
        assertEquals(EndlessWaveArchetype.BOSS_MASTER, archetypes[4])

        var waveCallbackWave = 0
        val engine = GameEngine(
            onEndlessWaveCleared = { completed, _, _, _ -> waveCallbackWave = completed }
        )
        engine.startEndlessRun(bestEndlessScore = 500)
        assertEquals(GameStatus.PLAYING, engine.snapshot().status)

        // Play Wave 1 (3x3 Classique) cleanly with Minimax for X -> at minimum Draw -> WAVE_CLEAR
        var safety = 0
        while (engine.snapshot().status == GameStatus.PLAYING && safety < 10) {
            safety++
            val move = engine.computeBestMoveFor(CellOwner.PLAYER_X)!!
            engine.placeMove(move.first, move.second)
        }
        val clearedSnap = engine.snapshot()
        assertEquals(GameStatus.WAVE_CLEAR, clearedSnap.status)
        assertEquals(1, waveCallbackWave)
        assertNotNull(clearedSnap.waveClearSummary)
        assertEquals(2, clearedSnap.waveClearSummary!!.nextWave)

        // Export while on WAVE_CLEAR -> saves Wave 2 cleanly and restores in GameStatus.PLAYING
        val json = engine.exportEndlessRunJson()!!
        assertTrue(json.contains("\"schema\":1"))

        val restored = GameEngine()
        assertTrue(restored.restoreEndlessRunJson(json, bestEndlessScore = 500))
        val restoredSnap = restored.snapshot()
        assertEquals(GameStatus.PLAYING, restoredSnap.status)
        assertEquals(2, restoredSnap.endlessWave)
        assertEquals(EndlessWaveArchetype.RAPID_3X3, restoredSnap.levelMeta.waveArchetype)

        // Direct advanceEndlessWave() on original engine also transitions to Wave 2 PLAYING
        assertTrue(engine.advanceEndlessWave())
        assertEquals(GameStatus.PLAYING, engine.snapshot().status)
        assertEquals(2, engine.snapshot().endlessWave)
    }

    @Test
    fun repositoryPersistenceAndSemicolonDelimiterAndLiveSyncWork() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val repo = GridDuelRepository(context)
        repo.eraseAllSavedData()

        val initial: GridDuelProgress = repo.progressFlow.first()
        assertEquals(GameThemes.ObsidianGlass.id, initial.selectedThemeId)
        assertTrue(initial.isThemeUnlocked(GameThemes.ObsidianGlass.id))

        repo.recordCampaignVictory(
            levelNumber = 1,
            starsEarned = 3,
            score = 980,
            movesPlaced = 4,
            threeInRowWins = 1,
            fourInRowWins = 0,
            perfectBlocks = 1,
            isBoss = false
        )
        repo.recordCampaignVictory(
            levelNumber = 2,
            starsEarned = 2,
            score = 720,
            movesPlaced = 5,
            threeInRowWins = 1,
            fourInRowWins = 0,
            perfectBlocks = 0,
            isBoss = false
        )

        val exported = repo.exportStateJson()
        val starsCsv = exported.getString("levelStarsCsv")
        val scoresCsv = exported.getString("levelBestScoresCsv")
        assertTrue("Expected ';' delimiter in levelStarsCsv: $starsCsv", starsCsv.contains(";"))
        assertTrue("Expected ';' delimiter in levelBestScoresCsv: $scoresCsv", scoresCsv.contains(";"))
        assertEquals("1:3;2:2", starsCsv)
        assertEquals("1:980;2:720", scoresCsv)

        // Live incremental stats flush updates Endless High Score & Best Wave
        repo.recordIncrementalStats(
            duelsPlayed = 3,
            wins = 3,
            movesPlaced = 12,
            threeInRowWins = 2,
            fourInRowWins = 1,
            perfectBlocks = 2,
            bossesDefeated = 0,
            maxStreak = 3,
            isEndless = true,
            endlessScore = 4250,
            endlessWave = 5,
            countGamePlayed = false
        )
        val summary = repo.summaryStatsFlow.first()
        assertEquals(4250, summary.endlessHighScore)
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
    }
}
