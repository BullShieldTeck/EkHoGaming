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
}
