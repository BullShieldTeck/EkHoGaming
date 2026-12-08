package re.ekho.gaming.core.hub

import android.content.Context
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.zip.ZipInputStream

sealed interface GameAssetPackState {
    data object NotRequired : GameAssetPackState
    data class NotInstalled(val expectedSizeMb: Float) : GameAssetPackState
    data class Downloading(val progressFraction: Float?, val bytesRead: Long, val totalBytes: Long) : GameAssetPackState
    data class Installed(val diskSizeBytes: Long) : GameAssetPackState
    data class Error(val message: String) : GameAssetPackState
}

/**
 * Manages optional downloadable heavy assets (images, media packs, extra levels)
 * per gameId in noBackupFilesDir/ekho_game_packs/<gameId>, keeping player progress
 * DataStores completely independent and intact when assets are removed.
 */
object GameAssetPackManager {
    private const val PACKS_ROOT_DIR = "ekho_game_packs"
    private const val CONNECT_TIMEOUT_MS = 15_000
    private const val READ_TIMEOUT_MS = 30_000

    fun getPackDirectory(context: Context, gameId: String): File {
        val safeId = sanitizeId(gameId)
        val baseDir = context.noBackupFilesDir ?: context.filesDir
        return File(File(baseDir, PACKS_ROOT_DIR), safeId)
    }

    fun getInstalledSizeBytes(context: Context, gameId: String): Long {
        val dir = getPackDirectory(context, gameId)
        if (!dir.exists()) return 0L
        return dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }

    fun isPackInstalled(context: Context, gameId: String): Boolean {
        val dir = getPackDirectory(context, gameId)
        return dir.exists() && dir.walkTopDown().any { it.isFile && it.length() > 0L }
    }

    fun inspectState(context: Context, def: EkHoGameDefinition): GameAssetPackState {
        if (def.optionalAssetPackUrl.isNullOrBlank()) return GameAssetPackState.NotRequired
        val bytes = getInstalledSizeBytes(context, def.id)
        return if (bytes > 0L) {
            GameAssetPackState.Installed(bytes)
        } else {
            GameAssetPackState.NotInstalled(def.optionalAssetPackSizeMb)
        }
    }

    fun deleteAssetPack(context: Context, gameId: String): Boolean {
        val dir = getPackDirectory(context, gameId)
        return if (dir.exists()) dir.deleteRecursively() else true
    }

    suspend fun downloadAndExtractPack(
        context: Context,
        gameId: String,
        packUrl: String,
        onProgress: (GameAssetPackState.Downloading) -> Unit
    ): Result<Long> = withContext(Dispatchers.IO) {
        val tempZip = File(context.cacheDir, "ekho_pack_${sanitizeId(gameId)}.zip")
        tempZip.delete()
        var connection: HttpURLConnection? = null
        try {
            var currentUrl = packUrl
            var redirects = 0
            while (true) {
                currentCoroutineContext().ensureActive()
                val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    instanceFollowRedirects = false
                    connectTimeout = CONNECT_TIMEOUT_MS
                    readTimeout = READ_TIMEOUT_MS
                    setRequestProperty("User-Agent", "EkHoGaming-Android")
                }
                connection = conn
                val code = conn.responseCode
                if (code in 300..399) {
                    val loc = conn.getHeaderField("Location")
                    conn.disconnect()
                    if (loc.isNullOrBlank() || redirects >= 5) {
                        return@withContext Result.failure(IllegalStateException("Redirection invalide ($code)."))
                    }
                    currentUrl = URL(URL(currentUrl), loc).toString()
                    redirects++
                    continue
                }
                if (code != HttpURLConnection.HTTP_OK) {
                    return@withContext Result.failure(IllegalStateException("Erreur serveur HTTP $code."))
                }

                val totalBytes = conn.contentLengthLong
                onProgress(GameAssetPackState.Downloading(null, 0L, totalBytes))

                var bytesRead = 0L
                val buffer = ByteArray(16 * 1024)
                BufferedInputStream(conn.inputStream).use { input ->
                    FileOutputStream(tempZip).use { output ->
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val n = input.read(buffer)
                            if (n <= 0) break
                            output.write(buffer, 0, n)
                            bytesRead += n
                            val frac = if (totalBytes > 0L) (bytesRead.toFloat() / totalBytes).coerceIn(0f, 1f) else null
                            onProgress(GameAssetPackState.Downloading(frac, bytesRead, totalBytes))
                        }
                    }
                }
                break
            }

            val packDir = getPackDirectory(context, gameId)
            val extracted = extractZipSafely(tempZip, packDir)
            if (extracted <= 0) {
                return@withContext Result.failure(IllegalStateException("Archive de jeu vide ou invalide."))
            }
            Result.success(getInstalledSizeBytes(context, gameId))
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            connection?.disconnect()
            tempZip.delete()
        }
    }

    fun extractZipSafely(zipFile: File, targetDir: File): Int {
        if (!targetDir.exists()) targetDir.mkdirs()
        val canonicalTarget = targetDir.canonicalPath + File.separator
        var count = 0
        val buffer = ByteArray(16 * 1024)
        ZipInputStream(BufferedInputStream(FileInputStream(zipFile))).use { zis ->
            while (true) {
                val entry = zis.nextEntry ?: break
                try {
                    if (entry.isDirectory) continue
                    val rawName = entry.name.replace('\\', '/')
                    if (rawName.contains("..")) continue
                    val outFile = File(targetDir, rawName)
                    if (!outFile.canonicalPath.startsWith(canonicalTarget)) continue
                    outFile.parentFile?.mkdirs()
                    FileOutputStream(outFile).use { fos ->
                        while (true) {
                            val n = zis.read(buffer)
                            if (n <= 0) break
                            fos.write(buffer, 0, n)
                        }
                    }
                    count++
                } finally {
                    zis.closeEntry()
                }
            }
        }
        return count
    }

    private fun sanitizeId(id: String): String =
        id.lowercase().replace(Regex("[^a-z0-9_-]"), "_").ifBlank { "default" }
}
