package com.liskovsoft.smartyoutubetv2.common.misc

import com.liskovsoft.mediaserviceinterfaces.ContentService
import com.liskovsoft.mediaserviceinterfaces.MediaItemService
import com.liskovsoft.mediaserviceinterfaces.data.MediaGroup
import com.liskovsoft.mediaserviceinterfaces.data.MediaItem
import com.liskovsoft.mediaserviceinterfaces.data.MediaItemMetadata
import com.liskovsoft.mediaserviceinterfaces.data.SearchOptions
import com.liskovsoft.smartyoutubetv2.common.app.models.data.BrowseSection
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video
import com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup
import io.reactivex.Observable
import java.util.WeakHashMap

/**
 * YouNew: rows without an end. YouTube gives most rows one page of videos and then nothing more, and a row that was
 * saved on the device doesn't know its next page at all. When that happens, the row goes on with videos that belong
 * to its last ones, so pressing Right always brings something new.
 */
object EndlessRows {
    private const val MAX_TRIES = 3

    /** The videos whose related videos were already used, for each row. */
    private val mUsed = WeakHashMap<VideoGroup, MutableSet<String>>()

    /** Only suggestion rows are endless. Playlists, history, channels and the kids' page end where they really end. */
    @JvmStatic
    fun isEndless(section: BrowseSection?): Boolean = section != null && section.type == BrowseSection.TYPE_ROW &&
        when (section.id) {
            MediaGroup.TYPE_HOME, MediaGroup.TYPE_MUSIC, MediaGroup.TYPE_NEWS, MediaGroup.TYPE_GAMING,
            MediaGroup.TYPE_TRENDING, MediaGroup.TYPE_SPORTS, MediaGroup.TYPE_LIVE -> true
            else -> false
        }

    /** The next videos of a row: its own next page, or else videos that fit to it. Empty only if nothing was found. */
    @JvmStatic
    fun next(row: VideoGroup, section: BrowseSection, content: ContentService, items: MediaItemService): Observable<MediaGroup> {
        val ownPage: Observable<MediaGroup> = if (row.nextPageKey != null) {
            content.continueGroupObserve(row.mediaGroup).onErrorResumeNext(Observable.empty<MediaGroup>())
        } else {
            Observable.empty()
        }

        return ownPage
            .filter { hasNew(it, row) }
            .switchIfEmpty(Observable.defer { more(row, section, content, items) })
    }

    /**
     * A page with a topic stays with its topic: the videos next to a song soon had nothing to do with music any more.
     * There the row goes on with a search for the row's own first videos plus this word.
     */
    private fun topicOf(section: BrowseSection): String? = when (section.id) {
        MediaGroup.TYPE_MUSIC -> "song"
        MediaGroup.TYPE_GAMING -> "gaming"
        MediaGroup.TYPE_NEWS -> "news"
        MediaGroup.TYPE_SPORTS -> "sports"
        else -> null
    }

    /** Videos that fit to the videos of the row. */
    private fun more(row: VideoGroup, section: BrowseSection, content: ContentService, items: MediaItemService): Observable<MediaGroup> {
        if (row.isShorts) {
            return content.shortsObserve.onErrorResumeNext(Observable.empty<MediaGroup>())
                .filter { hasNew(it, row) }.take(1)
        }

        val used = mUsed.getOrPut(row) { HashSet() }
        val topic = topicOf(section)
        val isLive = section.id == MediaGroup.TYPE_LIVE
        val seeds = (if (topic != null) row.videos else row.videos.asReversed()).filter { it.videoId != null && it.videoId !in used }.take(MAX_TRIES)

        return Observable.fromIterable(seeds)
            .concatMap { seed ->
                used.add(seed.videoId)
                val found = when {
                    isLive -> search(seed.title, SearchOptions.FEATURE_LIVE, content, row)
                    topic != null -> search(seed.title?.let { "$it $topic" }, SearchOptions.TYPE_VIDEO, content, row)
                    else -> related(seed, items, row)
                }
                found.onErrorResumeNext(Observable.empty<MediaGroup>())
            }
            .take(1)
    }

    /** What a search finds, for example only what is live now. */
    private fun search(text: String?, options: Int, content: ContentService, row: VideoGroup): Observable<MediaGroup> {
        if (text == null) {
            return Observable.empty()
        }
        return content.getSearchObserve(text, options)
            .flatMap { groups -> toObservable(best(groups, row)) }
            .take(1)
    }

    /** What YouTube shows next to this video. */
    private fun related(seed: Video, items: MediaItemService, row: VideoGroup): Observable<MediaGroup> =
        items.getMetadataObserve(seed.videoId)
            .flatMap { metadata: MediaItemMetadata -> toObservable(best(metadata.suggestions, row)) }
            .take(1)

    /** The list with the most videos that the row doesn't have yet. */
    private fun best(groups: List<MediaGroup?>?, row: VideoGroup): MediaGroup? =
        groups.orEmpty().filterNotNull().maxByOrNull { newItems(it, row).size }?.takeIf { hasNew(it, row) }

    private fun toObservable(group: MediaGroup?): Observable<MediaGroup> =
        if (group != null) Observable.just(group) else Observable.empty()

    private fun hasNew(group: MediaGroup?, row: VideoGroup): Boolean = group != null && newItems(group, row).isNotEmpty()

    /** The videos of the list that are not in the row. */
    private fun newItems(group: MediaGroup, row: VideoGroup): List<MediaItem> {
        val known = row.videos.mapNotNullTo(HashSet()) { it.videoId }
        return group.mediaItems.orEmpty().filter { it != null && it.videoId != null && it.videoId !in known }
    }
}
