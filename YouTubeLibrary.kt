package io.github.aedev.flow.lumi

import android.content.Context
import io.github.aedev.flow.data.local.ChannelSubscription
import io.github.aedev.flow.data.local.LikedVideoInfo
import io.github.aedev.flow.data.local.LikedVideosRepository
import io.github.aedev.flow.data.local.PlaylistRepository
import io.github.aedev.flow.data.local.SubscriptionRepository
import io.github.aedev.flow.data.model.Video
import io.github.aedev.flow.data.profile.ActiveProfile
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.IOException
import java.time.Instant
import java.util.concurrent.TimeUnit

internal const val READ_ONLY = "https://www.googleapis.com/auth/youtube.readonly"
internal class LibraryError(val detail:String): IOException(detail)
internal fun accountStore(context:Context) =
    context.getSharedPreferences("lumi_account_" + ActiveProfile.get(context).id, Context.MODE_PRIVATE)

internal object YouTubeLibrary {
    private val mutex = Mutex()
    private val http by lazy {
        OkHttpClient.Builder().followRedirects(false).callTimeout(30, TimeUnit.SECONDS).build()
    }
    private fun JSONObject.snippet() = getJSONObject("snippet")
    private fun JSONObject.image():String {
        val images = optJSONObject("thumbnails") ?: return ""
        return listOf("high", "medium", "default").firstNotNullOfOrNull {
            images.optJSONObject(it)?.optString("url")?.takeIf { url -> url.startsWith("https://") }
        }.orEmpty()
    }

    // Tokens stay in memory for this transaction only. Never log request headers or response bodies.
    private suspend fun read(token:String, endpoint:String, vararg query:Pair<String,String>):List<JSONObject> {
        val entries = mutableListOf<JSONObject>()
        val seen = mutableSetOf<String>()
        var next = ""
        do {
            currentCoroutineContext().ensureActive()
            val url = "https://www.googleapis.com/youtube/v3/".toHttpUrl().newBuilder()
                .addPathSegment(endpoint).addQueryParameter("maxResults","50")
            query.forEach { (k,v) -> url.addQueryParameter(k,v) }
            if(next.isNotBlank()) url.addQueryParameter("pageToken",next)
            val request = Request.Builder().url(url.build()).header("Authorization","Bearer $token").build()
            val data = http.newCall(request).execute().use { response ->
                when(response.code) {
                    401 -> throw LibraryError("Izin akun kedaluwarsa. Masuk lagi.")
                    403,429 -> throw LibraryError("Akses YouTube ditolak. Periksa izin, aktivasi API atau kuota.")
                    404 -> throw LibraryError("Daftar di YouTube tidak tersedia.")
                }
                if(!response.isSuccessful) throw LibraryError("YouTube tidak merespons. Coba lagi nanti.")
                JSONObject(response.body.string())
            }
            val items=data.getJSONArray("items")
            for(i in 0 until items.length()) entries.add(items.getJSONObject(i))
            next=data.optString("nextPageToken")
            if(next.isNotBlank() && !seen.add(next)) throw LibraryError("Halaman YouTube berulang. Coba lagi.")
        } while(next.isNotBlank())
        return entries
    }

    private suspend fun videos(token:String,listId:String):List<Video> =
        read(token,"playlistItems","part" to "snippet","playlistId" to listId,
            "fields" to "nextPageToken,items(snippet(title,videoOwnerChannelTitle,videoOwnerChannelId,resourceId/videoId,thumbnails,publishedAt))")
            .mapNotNull { item ->
                val s=item.snippet()
                val id=s.optJSONObject("resourceId")?.optString("videoId").orEmpty()
                if(!id.matches(Regex("[A-Za-z0-9_-]{11}")) || s.optString("title") in setOf("Deleted video","Private video","")) return@mapNotNull null
                Video(id=id,title=s.getString("title"),channelName=s.optString("videoOwnerChannelTitle"),
                    channelId=s.optString("videoOwnerChannelId"),thumbnailUrl=s.image(),duration=0,
                    viewCount=0L,uploadDate="",addedAtInPlaylist=runCatching { Instant.parse(s.optString("publishedAt")).toEpochMilli() }.getOrNull())
            }.distinctBy { it.id }

    suspend fun pull(context:Context,token:String,progress:(String)->Unit):String {
        if(!mutex.tryLock()) throw LibraryError("Sinkronisasi lain masih berlangsung.")
        try {
            val prefs=accountStore(context)
            val profile=read(token,"channels","mine" to "true","part" to "snippet,contentDetails").firstOrNull()
                ?: throw LibraryError("Channel YouTube tidak ditemukan untuk akun ini.")
            val owner=profile.getString("id")
            if(prefs.getString("owner",owner)!=owner) throw LibraryError("Gunakan profil LumiTube lain untuk akun berbeda.")
            val name=profile.snippet().getString("title")
            prefs.edit().putString("owner",owner).putString("title",name).apply()
            progress("Mengambil langganan…")
            val subscriptions=SubscriptionRepository.getInstance(context)
            val known=subscriptions.getAllSubscriptionIds()
            val channels=read(token,"subscriptions","mine" to "true","part" to "snippet",
                "fields" to "nextPageToken,items(snippet(title,resourceId/channelId,thumbnails))")
                .map { item ->
                    val s=item.snippet()
                    ChannelSubscription(s.getJSONObject("resourceId").getString("channelId"),s.getString("title"),s.image())
                }.distinctBy { it.channelId }
            subscriptions.subscribeAll(channels.filterNot { it.channelId in known })
            progress("Mengambil video yang disukai…")
            val liked=profile.getJSONObject("contentDetails").getJSONObject("relatedPlaylists").optString("likes")
            val likes=if(liked.isBlank()) emptyList() else videos(token,liked)
            LikedVideosRepository.getInstance(context).importLikes(likes.map { v ->
                LikedVideoInfo(v.id,v.title,v.thumbnailUrl,v.channelName,likedAt=v.addedAtInPlaylist?:System.currentTimeMillis(),channelId=v.channelId)
            })
            val playlists=read(token,"playlists","mine" to "true","part" to "snippet",
                "fields" to "nextPageToken,items(id,snippet(title,description))")
            val library=PlaylistRepository(context)
            var saved=0
            for((index,item) in playlists.withIndex()) {
                progress("Playlist ${index+1} dari ${playlists.size}")
                val id=item.getString("id")
                val s=item.snippet()
                val list=videos(token,id)
                val key="list_$id"
                val local=prefs.getString(key,null)
                if(local==null || library.getPlaylistEntity(local)==null) {
                    var time=System.currentTimeMillis()
                    while(library.getPlaylistEntity(time.toString())!=null) time++
                    val created=library.importPlaylist(s.getString("title"),s.optString("description"),list,createdAt=time)
                    prefs.edit().putString(key,created).apply()
                } else {
                    val ids=library.getPlaylistVideoIds(local).toSet()
                    library.addVideosToPlaylist(local,list.filterNot { it.id in ids })
                }
                saved++
            }
            val summary="${channels.size} langganan · $saved playlist · ${likes.size} video disukai"
            prefs.edit().putString("summary",summary).putLong("last",System.currentTimeMillis()).apply()
            return summary
        } finally { mutex.unlock() }
    }
}
