package io.github.aedev.flow

import android.content.Context
import io.github.aedev.flow.data.local.PlayerPreferences
import io.github.aedev.flow.data.local.PlaylistRepository
import io.github.aedev.flow.data.local.VideoHistoryEntry
import io.github.aedev.flow.data.local.ViewHistory
import io.github.aedev.flow.data.model.Video
import io.github.aedev.flow.data.profile.ActiveProfile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONArray

// v1 wrote canonical URLs, most recent first. No playback duration or wall time was stored.
internal object LegacyImport {
    private val mutex = Mutex()
    private val canonical = Regex("""https://m[.]youtube[.]com/(watch[?]v=|shorts/)([A-Za-z0-9_-]{11})""")

    fun parse(link: String, label: String): Video? {
        val match = canonical.matchEntire(link) ?: return null
        val id = match.groupValues[2]
        return Video(
            id = id, title = label.ifBlank { id }, channelName = "", channelId = "",
            thumbnailUrl = "https://i.ytimg.com/vi/$id/hqdefault.jpg",
            duration = 0, viewCount = 0L, uploadDate = "", isShort = match.groupValues[1] == "shorts/",
        )
    }

    suspend fun runOnce(context: Context) {
        if (!ActiveProfile.get(context).isDefault) return
        mutex.withLock {
            val prefs = context.getSharedPreferences("lumi", Context.MODE_PRIVATE)
            if (prefs.getBoolean("native_imported", false)) return@withLock
            fun rows(key: String): List<Video> {
                val array = JSONArray(prefs.getString(key, "[]") ?: "[]")
                return (0 until array.length()).mapNotNull { i ->
                    val item = array.optJSONArray(i) ?: return@mapNotNull null
                    parse(item.optString(0), item.optString(1))
                }.distinctBy { it.id }
            }
            try {
                if (!prefs.getBoolean("history", true)) PlayerPreferences(context).setWatchHistoryPaused(true)
                val now = System.currentTimeMillis()
                val saved = rows("saved")
                if (saved.isNotEmpty()) {
                    val playlists = PlaylistRepository(context)
                    saved.forEachIndexed { index, video -> playlists.addToWatchLater(video, now - index) }
                }
                val entries = rows("recent").mapIndexed { index, video ->
                    VideoHistoryEntry(video.id, 0L, 0L, now - index, video.title, video.thumbnailUrl, isShort = video.isShort)
                }
                if (entries.isNotEmpty()) ViewHistory.getInstance(context).bulkSaveHistoryEntries(entries)
                prefs.edit().remove("saved").remove("recent").putBoolean("native_imported", true).apply()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                android.util.Log.w("LumiTube", "Local import deferred until next launch", e)
            }
        }
    }
}
