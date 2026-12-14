package re.ekho.gaming.crowncheckers

import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import re.ekho.gaming.core.ui.theme.GameThemes
import re.ekho.gaming.core.ui.theme.SoundTimbre
import re.ekho.gaming.crowncheckers.data.BadgeCatalog
import re.ekho.gaming.crowncheckers.data.CrownCheckersProgress
import re.ekho.gaming.crowncheckers.data.CrownCheckersRepository
import re.ekho.gaming.crowncheckers.engine.BOARD_SIZE
import re.ekho.gaming.crowncheckers.engine.BoardPlacement
import re.ekho.gaming.crowncheckers.engine.BoardPos
import re.ekho.gaming.crowncheckers.engine.EndlessWaveArchetype
import re.ekho.gaming.crowncheckers.engine.GameEngine
import re.ekho.gaming.crowncheckers.engine.GameMode
import re.ekho.gaming.crowncheckers.engine.GameSoundEvent
import re.ekho.gaming.crowncheckers.engine.GameStatus
import re.ekho.gaming.crowncheckers.engine.LevelCatalog
import re.ekho.gaming.crowncheckers.engine.PieceSide
import re.ekho.gaming.crowncheckers.engine.PieceType

@RunWith(RobolectricTestRunner::class)
class CrownCheckersGameUnitTest {

    @Test
    fun levelCatalogBadgesAndMetaAreWellFormed() {
        val meta = CrownCheckersGameMeta.definition
        assertEquals("crowncheckers", meta.id)
        assertEquals("CrownCheckers", meta.title)
        assertEquals("Dames", meta.category)
        assertEquals(120, meta.levelCount)
        assertEquals(360, meta.maxStars)
        assertEquals(28, meta.badgeCount)
        assertFalse(meta.isNew)

        assertEquals(120, LevelCatalog.allMetadata.size)
        assertEquals(12, LevelCatalog.chapters.size)
        assertEquals(28, BadgeCatalog.all.size)

        val bosses = LevelCatalog.allMetadata.filter { it.isBoss }
        assertEquals(12, bosses.size)
        assertEquals((1..12).map { it * 10 }, bosses.map { it.number })
        assertTrue(bosses.all { it.bossHp in 6..14 && it.bossName.isNotBlank() })
        assertTrue(LevelCatalog.allMetadata.all { it.target3Stars > it.target2Stars && it.target2Stars > it.targetScore })

        // ImperialOnyx unlocked at 0 stars
        val defaultProgress = CrownCheckersProgress()
        assertEquals(GameThemes.ImperialOnyx.id, defaultProgress.selectedThemeId)
        assertTrue(defaultProgress.isThemeUnlocked(GameThemes.ImperialOnyx.id))
    }

    @Test
    fun mandatoryCaptureMultiCaptureAndKingPromotionWorkProperly() {
        val soundEvents = mutableListOf<GameSoundEvent>()
        val engine = GameEngine(onSoundEvent = { soundEvents.add(it) })
        engine.startCampaignLevel(1)

        // Setup double-jump rafle that ends on promotion row 0:
        // Player pawn at (5, 2), opponent pawns at (4, 3) and (2, 3), plus an extra opponent at (0, 7) so game stays PLAYING
        // Plus a quiet player pawn at (6, 5) to verify mandatory capture blocks selecting it!
        engine.setupCustomBoard(
            placements = listOf(
                BoardPlacement(5, 2, PieceSide.PLAYER, PieceType.PAWN),
                BoardPlacement(6, 5, PieceSide.PLAYER, PieceType.PAWN),
                BoardPlacement(4, 3, PieceSide.OPPONENT, PieceType.PAWN),
                BoardPlacement(2, 3, PieceSide.OPPONENT, PieceType.PAWN),
                BoardPlacement(0, 7, PieceSide.OPPONENT, PieceType.PAWN)
            ),
            startingTurn = PieceSide.PLAYER
        )

        val initSnap = engine.snapshot()
        assertTrue(initSnap.hasMandatoryCapture)
        assertEquals(setOf(BoardPos(5, 2)), initSnap.mandatoryCaptureSources)

        // Trying to select the non-capturing pawn (6,5) must be blocked
        assertFalse(engine.tapCell(6, 5))
        assertNull(engine.snapshot().selectedPos)

        // Select capturing pawn (5, 2) -> valid target is (3, 4)
        assertTrue(engine.tapCell(5, 2))
        assertEquals(listOf(BoardPos(3, 4)), engine.snapshot().validTargetsForSelected)

        // Execute first jump (5, 2) -> (3, 4) capturing (4, 3)
        assertTrue(engine.tapCell(3, 4))
        val midSnap = engine.snapshot()
        assertEquals(PieceSide.PLAYER, midSnap.activeTurn)
        assertEquals(BoardPos(3, 4), midSnap.chainCapturePos)
        assertNull(midSnap.grid[4][3])
        assertTrue(soundEvents.any { it is GameSoundEvent.CheckerCapture })

        // Execute second jump (3, 4) -> (1, 2) capturing (2, 3)
        assertTrue(engine.tapCell(1, 2))
        val afterChain = engine.snapshot()
        assertNull(afterChain.grid[2][3])
        assertNull(afterChain.chainCapturePos)
        assertEquals(PieceSide.OPPONENT, afterChain.activeTurn)
        assertEquals(2, afterChain.capturesRun)
        assertEquals(1, afterChain.multiCapturesRun)

        // Now test promotion to King at row 0 and 4-directional King capture
        soundEvents.clear()
        engine.setupCustomBoard(
            placements = listOf(
                BoardPlacement(1, 2, PieceSide.PLAYER, PieceType.PAWN),
                BoardPlacement(0, 7, PieceSide.OPPONENT, PieceType.PAWN)
            ),
            startingTurn = PieceSide.PLAYER
        )
        assertTrue(engine.tapCell(1, 2))
        assertTrue(engine.tapCell(0, 3))
        val promotedSnap = engine.snapshot()
        assertEquals(PieceType.KING, promotedSnap.grid[0][3]?.type)
        assertEquals(1, promotedSnap.kingsPromotedRun)
        assertTrue(soundEvents.contains(GameSoundEvent.BoardMove))
        assertTrue(soundEvents.contains(GameSoundEvent.KingPromoted))

        // Verify King can move and capture backwards (downward)
        engine.setupCustomBoard(
            placements = listOf(
                BoardPlacement(1, 2, PieceSide.PLAYER, PieceType.KING),
                BoardPlacement(2, 3, PieceSide.OPPONENT, PieceType.PAWN),
                BoardPlacement(6, 7, PieceSide.OPPONENT, PieceType.PAWN)
            ),
            startingTurn = PieceSide.PLAYER
        )
        assertTrue(engine.tapCell(1, 2))
        assertEquals(listOf(BoardPos(3, 4)), engine.snapshot().validTargetsForSelected)
        assertTrue(engine.tapCell(3, 4))
        assertNull(engine.snapshot().grid[2][3])
        assertEquals(PieceType.KING, engine.snapshot().grid[3][4]?.type)
    }

    @Test
    fun aiMinimaxChoosesWinningCaptureAndValidCounter() {
        val engine = GameEngine()
        engine.startCampaignLevel(levelNumber = 25) // depth 3+

        // Setup board where AI (OPPONENT) has a forced capture to win immediately
        engine.setupCustomBoard(
            placements = listOf(
                BoardPlacement(2, 3, PieceSide.OPPONENT, PieceType.PAWN),
                BoardPlacement(3, 4, PieceSide.PLAYER, PieceType.PAWN)
            ),
            startingTurn = PieceSide.OPPONENT
        )
        assertTrue(engine.performAiMove())
        val afterWin = engine.snapshot()
        assertEquals(GameStatus.GAME_OVER, afterWin.status)
        assertEquals(0, afterWin.playerPiecesCount)
        assertEquals(PieceSide.OPPONENT, afterWin.winnerSide)

        // Setup full opening and verify AI responds validly after player move
        engine.startCampaignLevel(levelNumber = 1)
        engine.setupCustomBoard(
            placements = LevelCatalog.standardBoardPlacements(),
            startingTurn = PieceSide.PLAYER
        )
        assertTrue(engine.tapCell(5, 0))
        assertTrue(engine.tapCell(4, 1))
        assertEquals(PieceSide.OPPONENT, engine.snapshot().activeTurn)
        assertTrue(engine.performAiMove())
        val afterCounter = engine.snapshot()
        assertEquals(GameStatus.PLAYING, afterCounter.status)
        assertEquals(PieceSide.PLAYER, afterCounter.activeTurn)
        assertNotNull(afterCounter.lastMoveFrom)
        assertNotNull(afterCounter.lastMoveTo)
    }

    @Test
    fun twoPlayerLocalModeAlternatesTurnsAndDetectsVictory() {
        val sounds = mutableListOf<GameSoundEvent>()
        val engine = GameEngine(onSoundEvent = { sounds.add(it) })
        engine.startTwoPlayerMatch()

        val initial = engine.snapshot()
        assertEquals(GameMode.TWO_PLAYER, initial.mode)
        assertTrue(initial.isTwoPlayerMode)
        assertEquals(12, initial.playerPiecesCount)
        assertEquals(12, initial.opponentPiecesCount)
        assertEquals(PieceSide.PLAYER, initial.activeTurn)

        // J1 plays (5, 0) -> (4, 1)
        assertTrue(engine.tapCell(5, 0))
        assertTrue(engine.tapCell(4, 1))
        assertTrue(sounds.contains(GameSoundEvent.BoardMove))
        assertEquals(PieceSide.OPPONENT, engine.snapshot().activeTurn)

        // J2 plays (2, 1) -> (3, 2)
        assertTrue(engine.tapCell(2, 1))
        assertTrue(engine.tapCell(3, 2))
        assertEquals(PieceSide.PLAYER, engine.snapshot().activeTurn)

        // J1 winning capture in 2P mode
        engine.setupCustomBoard(
            placements = listOf(
                BoardPlacement(4, 3, PieceSide.PLAYER, PieceType.PAWN),
                BoardPlacement(3, 4, PieceSide.OPPONENT, PieceType.PAWN)
            ),
            startingTurn = PieceSide.PLAYER,
            gameMode = GameMode.TWO_PLAYER
        )
        assertTrue(engine.tapCell(4, 3))
        assertTrue(engine.tapCell(2, 5))
        val winSnap = engine.snapshot()
        assertEquals(GameStatus.VICTORY, winSnap.status)
        assertEquals(PieceSide.PLAYER, winSnap.winnerSide)
        assertFalse(winSnap.isDraw)
    }

    @Test
    fun endlessWaveClearAndJsonSaveRestoreWorkCleanly() {
        val archetypes = (1..5).map { LevelCatalog.endlessWaveLevel(it).waveArchetype }
        assertEquals(EndlessWaveArchetype.CLASSIC_DUEL, archetypes[0])
        assertEquals(EndlessWaveArchetype.DOUBLE_CROWN, archetypes[1])
        assertEquals(EndlessWaveArchetype.AMBUSH_SKIRMISH, archetypes[2])
        assertEquals(EndlessWaveArchetype.ROYAL_ENDGAME, archetypes[3])
        assertEquals(EndlessWaveArchetype.BOSS_SOVEREIGN, archetypes[4])

        var waveClearedFired = false
        val engine = GameEngine(
            onEndlessWaveCleared = { completed, next, _, _ ->
                if (completed == 1 && next == 2) waveClearedFired = true
            }
        )
        engine.startEndlessRun(bestEndlessScore = 500)

        // Export while PLAYING and verify restore into GameStatus.PLAYING
        assertTrue(engine.tapCell(5, 0))
        assertTrue(engine.tapCell(4, 1))
        val midJson = engine.exportEndlessRunJson()!!
        val restoredMid = GameEngine()
        assertTrue(restoredMid.restoreEndlessRunJson(midJson, bestEndlessScore = 500))
        assertEquals(GameStatus.PLAYING, restoredMid.snapshot().status)
        assertEquals(PieceSide.OPPONENT, restoredMid.snapshot().activeTurn)
        assertEquals(1, restoredMid.snapshot().endlessWave)

        // Trigger WAVE_CLEAR by capturing last opponent piece on wave 1
        engine.setupCustomBoard(
            placements = listOf(
                BoardPlacement(4, 3, PieceSide.PLAYER, PieceType.PAWN),
                BoardPlacement(3, 4, PieceSide.OPPONENT, PieceType.PAWN)
            ),
            startingTurn = PieceSide.PLAYER,
            gameMode = GameMode.ENDLESS
        )
        assertTrue(engine.tapCell(4, 3))
        assertTrue(engine.tapCell(2, 5))

        val clearSnap = engine.snapshot()
        assertTrue(waveClearedFired)
        assertEquals(GameStatus.WAVE_CLEAR, clearSnap.status)
        assertNotNull(clearSnap.waveClearSummary)
        assertEquals(1, clearSnap.waveClearSummary!!.completedWave)
        assertEquals(2, clearSnap.waveClearSummary!!.nextWave)

        // Exporting while in WAVE_CLEAR persists Wave 2 cleanly and restores into PLAYING
        val waveClearJson = engine.exportEndlessRunJson()!!
        val resumedWave2 = GameEngine()
        assertTrue(resumedWave2.restoreEndlessRunJson(waveClearJson, bestEndlessScore = clearSnap.score))
        assertEquals(GameStatus.PLAYING, resumedWave2.snapshot().status)
        assertEquals(2, resumedWave2.snapshot().endlessWave)

        // Directly advancing endless wave moves engine to Wave 2 PLAYING
        assertTrue(engine.advanceEndlessWave())
        val wave2Snap = engine.snapshot()
        assertEquals(GameStatus.PLAYING, wave2Snap.status)
        assertEquals(2, wave2Snap.endlessWave)
        assertEquals(EndlessWaveArchetype.DOUBLE_CROWN, wave2Snap.levelMeta.waveArchetype)
    }

    @Test
    fun repositoryPersistenceCsvSemicolonAndLiveEndlessSyncWork() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val repo = CrownCheckersRepository(context)
        repo.eraseAllSavedData()

        repo.recordCampaignVictory(
            levelNumber = 1,
            starsEarned = 3,
            score = 2100,
            captures = 8,
            multiCaptures = 2,
            kingsPromoted = 1,
            moves = 16,
            isBoss = false
        )
        repo.recordCampaignVictory(
            levelNumber = 2,
            starsEarned = 2,
            score = 1850,
            captures = 6,
            multiCaptures = 1,
            kingsPromoted = 0,
            moves = 14,
            isBoss = false
        )

        val exported = repo.exportStateJson()
        assertEquals("1:3;2:2", exported.getString("levelStarsCsv"))
        assertEquals("1:2100;2:1850", exported.getString("levelBestScoresCsv"))

        // Live incremental stats sync Endless records
        repo.recordIncrementalStats(
            captures = 4,
            multiCaptures = 1,
            kingsPromoted = 1,
            moves = 9,
            bossesDefeated = 0,
            isEndless = true,
            endlessScore = 6400,
            endlessWave = 4,
            countGamePlayed = false
        )
        val summary = repo.summaryStatsFlow.first()
        assertEquals(6400, summary.endlessHighScore)
        assertEquals(4, summary.endlessBestWave)
        assertEquals(5, summary.totalStars)

        // Reset keeps tutorialSeen and soundPackOverride
        repo.markTutorialSeen()
        repo.setSoundPackOverride(SoundTimbre.ZEN_BAMBOO)
        repo.resetProgressKeepSettings()

        val afterReset = repo.progressFlow.first()
        assertEquals(0, afterReset.totalStars)
        assertEquals(1, afterReset.highestUnlockedLevel)
        assertEquals(0, afterReset.endlessHighScore)
        assertTrue(afterReset.tutorialSeen)
        assertEquals(SoundTimbre.ZEN_BAMBOO, afterReset.soundPackOverride)

        // Import round-trip restores full state
        repo.importStateJson(exported)
        val restored = repo.progressFlow.first()
        assertEquals(5, restored.totalStars)
        assertEquals(3, restored.highestUnlockedLevel)
        assertEquals(14, restored.totalCaptures)
    }
}
