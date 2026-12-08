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
}
