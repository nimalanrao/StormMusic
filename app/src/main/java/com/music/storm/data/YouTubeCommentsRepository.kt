package com.music.storm.data

import com.music.storm.data.innertube.StreamResolver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.schabi.newpipe.extractor.Page
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.comments.CommentsInfoItem

data class YouTubeComment(
    val id: String,
    val author: String,
    val avatarUrl: String?,
    val text: String,
    val publishedTime: String,
    val likeCount: String,
    val replyCount: Int,
    val isPinned: Boolean,
    val isHearted: Boolean,
)

data class YouTubeCommentsPage(
    val comments: List<YouTubeComment>,
    val nextPage: Page?,
    val commentsDisabled: Boolean = false,
)

/**
 * Fetches YouTube comments for any playing track via bundled NewPipeExtractor
 * (supports YouTube's modern EUVM comment payloads and continuation pagination).
 */
object YouTubeCommentsRepository {

    suspend fun fetchInitial(videoId: String): YouTubeCommentsPage = withContext(Dispatchers.IO) {
        StreamResolver.ensureNewPipeInitialized()
        val url = "https://www.youtube.com/watch?v=$videoId"
        val extractor = ServiceList.YouTube.getCommentsExtractor(url)
        extractor.fetchPage()
        if (extractor.isCommentsDisabled) {
            return@withContext YouTubeCommentsPage(
                comments = emptyList(),
                nextPage = null,
                commentsDisabled = true,
            )
        }
        val page = extractor.initialPage
        YouTubeCommentsPage(
            comments = page.items.map(::toComment),
            nextPage = page.nextPage,
            commentsDisabled = false,
        )
    }

    suspend fun fetchMore(videoId: String, nextPage: Page): YouTubeCommentsPage = withContext(Dispatchers.IO) {
        StreamResolver.ensureNewPipeInitialized()
        val url = "https://www.youtube.com/watch?v=$videoId"
        val extractor = ServiceList.YouTube.getCommentsExtractor(url)
        val page = extractor.getPage(nextPage)
        YouTubeCommentsPage(
            comments = page.items.map(::toComment),
            nextPage = page.nextPage,
            commentsDisabled = false,
        )
    }

    private fun toComment(item: CommentsInfoItem): YouTubeComment {
        val rawText = runCatching { item.commentText?.content }.getOrNull().orEmpty().trim()
        val avatar = runCatching { item.uploaderAvatars.firstOrNull()?.url }.getOrNull()
        val likes = runCatching { item.textualLikeCount }.getOrNull()
            ?.takeIf { it.isNotBlank() && it != "0" }
            ?: item.likeCount.takeIf { it > 0 }?.toString().orEmpty()
        return YouTubeComment(
            id = item.commentId?.takeIf { it.isNotBlank() } ?: "${item.uploaderName}_${rawText.hashCode()}",
            author = item.uploaderName?.takeIf { it.isNotBlank() } ?: "YouTube User",
            avatarUrl = avatar,
            text = rawText,
            publishedTime = item.textualUploadDate.orEmpty(),
            likeCount = likes,
            replyCount = item.replyCount.coerceAtLeast(0),
            isPinned = item.isPinned,
            isHearted = item.isHeartedByUploader,
        )
    }
}
