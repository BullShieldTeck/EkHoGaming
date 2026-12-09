package re.ekho.gaming.core

import android.content.Context
import android.net.ConnectivityManager
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import re.ekho.gaming.core.audio.AudioTrackItem
import re.ekho.gaming.core.audio.MusicPackManager
import re.ekho.gaming.core.audio.MusicPackUiState
import re.ekho.gaming.core.audio.MusicSource
import re.ekho.gaming.core.audio.ShufflePlaylistController
import re.ekho.gaming.core.audio.SoundEngine
import re.ekho.gaming.core.audio.formatTrackTitle
import re.ekho.gaming.core.hub.GameAssetPackManager
import re.ekho.gaming.core.leaderboard.LeaderboardClient
import re.ekho.gaming.core.leaderboard.LeaderboardLoadState
import re.ekho.gaming.core.leaderboard.LeaderboardLocalCache
import re.ekho.gaming.core.leaderboard.LeaderboardMode
import re.ekho.gaming.core.leaderboard.LeaderboardValidator
import re.ekho.gaming.core.leaderboard.LoginActionResult
import re.ekho.gaming.core.leaderboard.PasswordChangeResult
import re.ekho.gaming.core.leaderboard.PseudoActionResult
import re.ekho.gaming.core.ui.theme.GameThemes
import re.ekho.gaming.core.update.UpdateCheckUiState
import re.ekho.gaming.core.update.UpdateChecker
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CoreUnitTest {

    @Test
    fun `updateChecker compares versions, detects offline, parses github releases and points to EkHoGaming`() {
        assertEquals("https://github.com/BullShieldTeck/EkHoGaming/releases", UpdateChecker.RELEASES_PAGE_URL)
        assertEquals(0, UpdateChecker.compareVersions("1.0.0", "v1.0.0"))
        assertTrue(UpdateChecker.isNewerVersion("1.0.0", "v1.2.0"))
        assertFalse(UpdateChecker.isNewerVersion("1.2.0", "v1.0.0"))

        val json = """
            {
              "tag_name": "v1.1.0",
              "name": "EkHo Gaming v1.1.0",
              "body": "- **Nouveau jeu** ajouté au catalogue\n- Mise à jour partagée",
              "html_url": "https://github.com/BullShieldTeck/EkHoGaming/releases/tag/v1.1.0",
              "assets": [
                {
                  "name": "EkHoGaming-1.1.0.apk",
                  "browser_download_url": "https://github.com/BullShieldTeck/EkHoGaming/releases/download/v1.1.0/EkHoGaming-1.1.0.apk"
                }
              ]
            }
        """.trimIndent()
        val parsed = UpdateChecker.parseReleaseJson(json, "1.0.0") as UpdateCheckUiState.UpdateAvailable
        assertEquals("1.1.0", parsed.latestVersion)
        assertEquals(
            "https://github.com/BullShieldTeck/EkHoGaming/releases/download/v1.1.0/EkHoGaming-1.1.0.apk",
            parsed.downloadUrl
        )
        assertEquals(listOf("Nouveau jeu ajouté au catalogue", "Mise à jour partagée"), parsed.highlights)

        val context = ApplicationProvider.getApplicationContext<Context>()
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val shadowCm = Shadows.shadowOf(cm)
        @Suppress("DEPRECATION")
        shadowCm.setActiveNetworkInfo(null)
        cm.activeNetwork?.let { shadowCm.setNetworkCapabilities(it, null) }
        assertEquals(UpdateCheckUiState.NoInternet, runBlocking { UpdateChecker.checkForUpdate(context, "1.0.0") })
    }

    @Test
    fun `material you resolves and default sfx volume is 85 percent`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dark = GameThemes.resolveForContext(GameThemes.MaterialYou, context, isSystemDark = true)
        val light = GameThemes.resolveForContext(GameThemes.MaterialYou, context, isSystemDark = false)
        assertFalse(dark.isLight)
        assertTrue(light.isLight)
        assertEquals(5, dark.brickPalette.size)
        assertEquals(5, light.brickPalette.size)

        val sfx = SoundEngine()
        assertEquals(0.85f, sfx.masterVolume, 0.001f)
    }

    @Test
    fun `shuffle playlist and track titles behave cleanly`() {
        assertEquals("2 AM Debug Loop", formatTrackTitle("2-am-debug-loop.ogg"))
        val bundled = (1..15).map { AudioTrackItem("b:$it", "b-$it.ogg", "B $it", MusicSource.BUNDLED) }
        val pack = (1..30).map { AudioTrackItem("p:$it", "p-$it.ogg", "P $it", MusicSource.PACK) }
        val playlist = ShufflePlaylistController(Random(42))
        val first = playlist.updateCatalog(bundled)
        assertNotNull(first)
        assertEquals(15, playlist.totalTrackCount())

        val afterAdd = playlist.updateCatalog(bundled + pack)
        assertEquals(first!!.id, afterAdd?.id)
        assertEquals(45, playlist.totalTrackCount())

        while (playlist.currentTrack()?.source != MusicSource.PACK) {
            playlist.next()
        }
        val reverted = playlist.updateCatalog(bundled)
        assertNotEquals(MusicSource.PACK, reverted?.source)
        assertEquals(15, playlist.totalTrackCount())
    }

    @Test
    fun `music pack and game asset pack managers prevent zip slip and clean cleanly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        MusicPackManager.deletePack(context, bundledCount = 15)
        GameAssetPackManager.deleteAssetPack(context, "demo_game")

        val tempZip = File.createTempFile("test-assets", ".zip", context.cacheDir)
        val escapedOgg = File(context.noBackupFilesDir ?: context.filesDir, "escape.ogg").apply { delete() }
        val escapedBin = File(context.noBackupFilesDir ?: context.filesDir, "escape.bin").apply { delete() }
        try {
            val payload = ByteArray(2048) { (it % 251).toByte() }
            ZipOutputStream(FileOutputStream(tempZip)).use { zos ->
                zos.putNextEntry(ZipEntry("track.ogg"))
                zos.write(payload)
                zos.closeEntry()
                zos.putNextEntry(ZipEntry("sprites/hero.png"))
                zos.write(payload)
                zos.closeEntry()
                zos.putNextEntry(ZipEntry("../escape.ogg"))
                zos.write(payload)
                zos.closeEntry()
                zos.putNextEntry(ZipEntry("../escape.bin"))
                zos.write(payload)
                zos.closeEntry()
            }

            assertEquals(1, MusicPackManager.extractOggZip(tempZip, MusicPackManager.getPackDirectory(context)))
            assertFalse(escapedOgg.exists())
            assertTrue(MusicPackManager.inspectState(context, 15) is MusicPackUiState.Installed)
            assertTrue(MusicPackManager.deletePack(context, 15) is MusicPackUiState.NotInstalled)

            assertEquals(2, GameAssetPackManager.extractZipSafely(tempZip, GameAssetPackManager.getPackDirectory(context, "demo_game")))
            assertFalse(escapedBin.exists())
            assertTrue(GameAssetPackManager.isPackInstalled(context, "demo_game"))
            assertTrue(GameAssetPackManager.deleteAssetPack(context, "demo_game"))
            assertFalse(GameAssetPackManager.isPackInstalled(context, "demo_game"))
        } finally {
            tempZip.delete()
            escapedOgg.delete()
            escapedBin.delete()
            MusicPackManager.deletePack(context, 15)
            GameAssetPackManager.deleteAssetPack(context, "demo_game")
        }
    }

    @Test
    fun `leaderboard validator, hmac signing and json parsing behave properly`() {
        assertFalse(LeaderboardValidator.isValidPseudo("ab"))
        assertTrue(LeaderboardValidator.isValidPseudo("Élodie_974"))
        assertEquals("EkHoAdmin", LeaderboardValidator.sanitizePseudo("=+-@EkHoAdmin<>!"))
        assertEquals(16, LeaderboardValidator.sanitizePseudo("12345678901234567890").length)

        assertEquals(
            "f7bc83f430538424b13298e6aa6fb143ef4d59a14946175997479dbc2d1a3cd8",
            LeaderboardClient.hmacSha256Hex("The quick brown fox jumps over the lazy dog", "key")
        )

        assertEquals("global", LeaderboardClient.GLOBAL_GAME_ID)
        val boardJson = """
            {
              "ok": true,
              "gameId": "global",
              "mode": "campaign",
              "totalPlayers": 12,
              "entries": [
                {
                  "rank": 1,
                  "pseudo": "EkHo",
                  "primaryScore": 360,
                  "secondaryScore": 450000,
                  "badges": 28,
                  "highestLevel": 120,
                  "gamesCount": 2,
                  "updatedAt": "2026-12-09T10:00:00Z",
                  "isMe": true
                }
              ],
              "myEntry": {
                "rank": 1,
                "pseudo": "EkHo",
                "primaryScore": 360,
                "secondaryScore": 450000,
                "badges": 28,
                "highestLevel": 120,
                "updatedAt": "2026-12-09T10:00:00Z",
                "isMe": true
              }
            }
        """.trimIndent()
        val loaded = LeaderboardClient.parseLeaderboardJson(
            boardJson,
            LeaderboardClient.GLOBAL_GAME_ID,
            LeaderboardMode.CAMPAIGN
        ) as LeaderboardLoadState.Loaded
        assertEquals(12, loaded.data.totalPlayers)
        assertEquals(1, loaded.data.entries.size)
        assertEquals(2, loaded.data.entries[0].gamesCount)
        assertEquals(1, loaded.data.myEntry?.gamesCount)
        assertEquals("EkHo", loaded.data.myEntry?.pseudo)
        assertTrue(loaded.data.entries[0].isMe)

        val taken = LeaderboardClient.parsePseudoResponseJson(
            """{"ok":false,"code":"PSEUDO_TAKEN","error":"Déjà pris"}""",
            "EkHo"
        )
        assertTrue(taken is PseudoActionResult.PseudoTaken)
        val success = LeaderboardClient.parsePseudoResponseJson(
            """{"ok":true,"pseudo":"EkHo"}""",
            "EkHo"
        )
        assertEquals(PseudoActionResult.Success("EkHo"), success)

        val context = ApplicationProvider.getApplicationContext<Context>()
        LeaderboardLocalCache.clearAll(context)
        val fixedBoard = loaded.data.copy(fetchedAtMs = 123456789L)
        LeaderboardLocalCache.save(context, fixedBoard)
        val restored = LeaderboardLocalCache.load(context, LeaderboardClient.GLOBAL_GAME_ID, LeaderboardMode.CAMPAIGN)
        assertNotNull(restored)
        assertEquals(12, restored?.totalPlayers)
        assertEquals(123456789L, restored?.fetchedAtMs)
        assertEquals("EkHo", restored?.myEntry?.pseudo)
        assertEquals(2, restored?.entries?.firstOrNull()?.gamesCount)
        assertTrue(restored?.entries?.firstOrNull()?.isMe == true)
        LeaderboardLocalCache.clearAll(context)
        assertEquals(null, LeaderboardLocalCache.load(context, LeaderboardClient.GLOBAL_GAME_ID, LeaderboardMode.CAMPAIGN))
    }

    @Test
    fun `password validation, sha256 proof and login response parsing work properly`() {
        assertFalse(LeaderboardValidator.isValidPassword(""))
        assertFalse(LeaderboardValidator.isValidPassword("12345"))
        assertFalse(LeaderboardValidator.isValidPassword("      "))
        assertFalse(LeaderboardValidator.isValidPassword("a".repeat(65)))
        assertTrue(LeaderboardValidator.isValidPassword("secret1"))

        assertEquals(
            "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
            LeaderboardClient.sha256Hex("abc")
        )
        val proof1 = LeaderboardClient.passwordProofHex("secret1")
        val proof2 = LeaderboardClient.passwordProofHex("secret1")
        assertEquals(64, proof1.length)
        assertEquals(proof1, proof2)
        assertNotEquals(LeaderboardClient.sha256Hex("secret1"), proof1)

        val missingPw = LeaderboardClient.parsePseudoResponseJson(
            """{"ok":false,"code":"PASSWORD_REQUIRED","error":"Mot de passe requis"}""",
            "EkHo"
        )
        assertTrue(missingPw is PseudoActionResult.InvalidPassword)

        val loginSuccess = LeaderboardClient.parseLoginResponseJson(
            """{"ok":true,"playerId":"pid-12345678","pseudo":"EkHo","saveJson":"{\"schemaVersion\":1}"}"""
        ) as LoginActionResult.Success
        assertEquals("pid-12345678", loginSuccess.playerId)
        assertEquals("EkHo", loginSuccess.pseudo)
        assertEquals("""{"schemaVersion":1}""", loginSuccess.saveJson)

        assertTrue(
            LeaderboardClient.parseLoginResponseJson("""{"ok":false,"code":"WRONG_PASSWORD","error":"Incorrect"}""")
                is LoginActionResult.WrongPassword
        )
        assertTrue(
            LeaderboardClient.parseLoginResponseJson("""{"ok":false,"code":"ACCOUNT_NOT_FOUND","error":"Inconnu"}""")
                is LoginActionResult.AccountNotFound
        )
        assertTrue(
            LeaderboardClient.parseLoginResponseJson("""{"ok":false,"code":"ACCOUNT_BANNED","error":"Banni"}""")
                is LoginActionResult.AccountBanned
        )
        assertTrue(
            LeaderboardClient.parseLoginResponseJson("""{"ok":false,"code":"INVALID_PASSWORD","error":"Invalide"}""")
                is LoginActionResult.InvalidInput
        )

        assertTrue(
            LeaderboardClient.parsePasswordChangeResponseJson("""{"ok":true}""")
                is PasswordChangeResult.Success
        )
        assertTrue(
            LeaderboardClient.parsePasswordChangeResponseJson("""{"ok":false,"code":"WRONG_PASSWORD","error":"Incorrect"}""")
                is PasswordChangeResult.WrongPassword
        )
        assertTrue(
            LeaderboardClient.parsePasswordChangeResponseJson("""{"ok":false,"code":"INVALID_PASSWORD","error":"Trop court"}""")
                is PasswordChangeResult.InvalidPassword
        )
        assertTrue(
            LeaderboardClient.parsePasswordChangeResponseJson("""{"ok":false,"code":"ACCOUNT_BANNED","error":"Suspendu"}""")
                is PasswordChangeResult.AccountBanned
        )
    }
}
