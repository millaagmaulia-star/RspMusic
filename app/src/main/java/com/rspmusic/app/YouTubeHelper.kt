package com.rspmusic.app

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import org.schabi.newpipe.extractor.MediaFormat
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.downloader.Downloader
import org.schabi.newpipe.extractor.downloader.Request
import org.schabi.newpipe.extractor.downloader.Response
import org.schabi.newpipe.extractor.stream.StreamInfo
import org.schabi.newpipe.extractor.stream.StreamInfoItem
import java.util.concurrent.TimeUnit

data class VideoItem(
    val url: String,
    val title: String,
    val uploader: String,
    val thumbnailUrl: String,
    val duration: Long,
    val viewCount: Long = 0L
)

data class StreamResult(
    val videoOnlyUrl: String?,
    val audioUrl: String?,
    val fallbackMuxedUrl: String?
)

class OkHttpDownloader : Downloader() {
    private val client = OkHttpClient.Builder()
        .readTimeout(30, TimeUnit.SECONDS)
        .connectTimeout(30, TimeUnit.SECONDS)
        .build()

    override fun execute(request: Request): Response {
        val builder = okhttp3.Request.Builder().url(request.url())
        request.headers().forEach { (k, vals) -> vals.forEach { v -> builder.addHeader(k, v) } }
        builder.addHeader("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36")
        if (request.httpMethod() == "POST") builder.post((request.dataToSend() ?: ByteArray(0)).toRequestBody(null)) else builder.get()

        val res = client.newCall(builder.build()).execute()
        val resHeaders = mutableMapOf<String, List<String>>()
        res.headers.names().forEach { name -> resHeaders[name] = res.headers.values(name) }
        return Response(res.code, res.message, resHeaders, res.body?.string() ?: "", res.request.url.toString())
    }
}

object YouTubeHelper {
    private var initialized = false
    fun init() {
        if (!initialized) { NewPipe.init(OkHttpDownloader()); initialized = true }
    }

    suspend fun search(query: String): List<VideoItem> = withContext(Dispatchers.IO) {
        init()
        val extractor = ServiceList.YouTube.getSearchExtractor(query)
        extractor.fetchPage()
        val allItems = mutableListOf<StreamInfoItem>()
        allItems.addAll(extractor.initialPage.items.filterIsInstance<StreamInfoItem>())

        // Ambil halaman ke-2 agar hasil pencarian jauh lebih banyak (30-40 video)
        try {
            val nextPage = extractor.initialPage.nextPage
            if (nextPage != null) {
                val page2 = extractor.getPage(nextPage)
                allItems.addAll(page2.items.filterIsInstance<StreamInfoItem>())
            }
        } catch (e: Exception) { }

        allItems.distinctBy { it.url }.map { item ->
            VideoItem(
                url = item.url,
                title = item.name ?: "Tanpa Judul",
                uploader = item.uploaderName ?: "YouTube",
                thumbnailUrl = item.thumbnails.maxByOrNull { it.width }?.url ?: "",
                duration = item.duration,
                viewCount = item.viewCount
            )
        }
    }

    suspend fun getStreams(videoUrl: String): StreamResult = withContext(Dispatchers.IO) {
        init()
        val info = StreamInfo.getInfo(ServiceList.YouTube, videoUrl)
        val muxedMp4 = info.videoStreams.filter { it.format == MediaFormat.MPEG_4 }
            .maxByOrNull { it.resolution?.replace("p", "")?.toIntOrNull() ?: 0 }?.content
            ?: info.videoStreams.firstOrNull()?.content
        val safeVideoOnly = info.videoOnlyStreams.filter {
            val res = it.resolution?.replace("p", "")?.replace("60", "")?.toIntOrNull() ?: 9999
            it.format == MediaFormat.MPEG_4 && res <= 720
        }.maxByOrNull { it.resolution?.replace("p", "")?.replace("60", "")?.toIntOrNull() ?: 0 }?.content
        val bestAudio = info.audioStreams.filter { it.format == MediaFormat.M4A }
            .maxByOrNull { it.averageBitrate }?.content ?: info.audioStreams.maxByOrNull { it.averageBitrate }?.content

        StreamResult(
            videoOnlyUrl = if (muxedMp4 != null) null else safeVideoOnly,
            audioUrl = bestAudio ?: muxedMp4,
            fallbackMuxedUrl = muxedMp4
        )
    }
}
