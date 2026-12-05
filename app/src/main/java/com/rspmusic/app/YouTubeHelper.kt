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
    val duration: Long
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
        val httpMethod = request.httpMethod()
        val url = request.url()
        val headers = request.headers()
        val dataToSend = request.dataToSend()

        val requestBuilder = okhttp3.Request.Builder().url(url)
        headers.forEach { (key, values) ->
            values.forEach { value -> requestBuilder.addHeader(key, value) }
        }
        requestBuilder.addHeader(
            "User-Agent",
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36"
        )

        if (httpMethod == "POST") {
            val body = (dataToSend ?: ByteArray(0)).toRequestBody(null)
            requestBuilder.post(body)
        } else {
            requestBuilder.get()
        }

        val response = client.newCall(requestBuilder.build()).execute()
        val responseBody = response.body?.string() ?: ""
        val responseHeaders = mutableMapOf<String, List<String>>()
        response.headers.names().forEach { name ->
            responseHeaders[name] = response.headers.values(name)
        }

        return Response(
            response.code,
            response.message,
            responseHeaders,
            responseBody,
            response.request.url.toString()
        )
    }
}

object YouTubeHelper {
    private var initialized = false

    fun init() {
        if (!initialized) {
            NewPipe.init(OkHttpDownloader())
            initialized = true
        }
    }

    suspend fun search(query: String): List<VideoItem> = withContext(Dispatchers.IO) {
        init()
        val youtube = ServiceList.YouTube
        val extractor = youtube.getSearchExtractor(query)
        extractor.fetchPage()
        extractor.initialPage.items
            .filterIsInstance<StreamInfoItem>()
            .map { item ->
                VideoItem(
                    url = item.url,
                    title = item.name ?: "Tanpa Judul",
                    uploader = item.uploaderName ?: "YouTube",
                    thumbnailUrl = item.thumbnails.maxByOrNull { it.width }?.url ?: "",
                    duration = item.duration
                )
            }
    }

    suspend fun getStreams(videoUrl: String): StreamResult = withContext(Dispatchers.IO) {
        init()
        val info = StreamInfo.getInfo(ServiceList.YouTube, videoUrl)

        // 1. Prioritaskan stream MP4 standar (H.264) yang pasti didukung hardware decoder HP
        val muxedMp4 = info.videoStreams
            .filter { it.format == MediaFormat.MPEG_4 }
            .maxByOrNull { it.resolution?.replace("p", "")?.toIntOrNull() ?: 0 }?.content
            ?: info.videoStreams.firstOrNull()?.content

        // 2. Cadangan video-only MP4 maksimal 720p (menghindari codec AV1 1080p60/4K penyebab DECODER_INIT_FAILED)
        val safeVideoOnly = info.videoOnlyStreams
            .filter {
                val res = it.resolution?.replace("p", "")?.replace("60", "")?.toIntOrNull() ?: 9999
                it.format == MediaFormat.MPEG_4 && res <= 720
            }
            .maxByOrNull { it.resolution?.replace("p", "")?.replace("60", "")?.toIntOrNull() ?: 0 }?.content

        // 3. Audio M4A terbaik untuk mode Audio-Only
        val bestAudio = info.audioStreams
            .filter { it.format == MediaFormat.M4A }
            .maxByOrNull { it.averageBitrate }?.content
            ?: info.audioStreams.maxByOrNull { it.averageBitrate }?.content

        StreamResult(
            videoOnlyUrl = if (muxedMp4 != null) null else safeVideoOnly,
            audioUrl = bestAudio ?: muxedMp4,
            fallbackMuxedUrl = muxedMp4
        )
    }
}
