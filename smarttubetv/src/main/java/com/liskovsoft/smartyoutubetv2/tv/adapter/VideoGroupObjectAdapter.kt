package com.liskovsoft.smartyoutubetv2.tv.adapter

import androidx.leanback.widget.ObjectAdapter
import androidx.leanback.widget.Presenter
import androidx.leanback.widget.PresenterSelector
import com.liskovsoft.sharedutils.helpers.Helpers
import com.liskovsoft.sharedutils.misc.WeakHashSet
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video
import com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup
import java.util.concurrent.CopyOnWriteArrayList

open class VideoGroupObjectAdapter : ObjectAdapter {
    private val videoItems: MutableList<Video> = ArrayList()

    // CopyOnWriteArrayList to fix Fatal Exception: java.lang.ArrayIndexOutOfBoundsException: length=10; index=-1
    private val videoGroups: MutableList<VideoGroup> = CopyOnWriteArrayList() // keep groups from being garbage collected

    constructor(videoGroup: VideoGroup?, presenter: Presenter?) : super(presenter) {
        initData(videoGroup)
    }

    constructor(videoGroup: VideoGroup?, presenter: PresenterSelector?) : super(presenter) {
        initData(videoGroup)
    }

    constructor(presenter: Presenter?) : this(null, presenter)

    constructor(presenter: PresenterSelector?) : this(null, presenter)

    private fun initData(videoGroup: VideoGroup?) {
        adapterRegistry.add(this)

        if (videoGroup != null) {
            add(videoGroup)
        }
    }

    override fun size(): Int = videoItems.size

    override fun get(index: Int): Any? {
        if (index < 0 || index >= videoItems.size) {
            return null
        }

        return videoItems[index]
    }

    fun getAll(): List<Video> = videoItems

    fun getAllGroups(): List<VideoGroup> = videoGroups

    open fun add(group: VideoGroup?) {
        if (group == null || group.videos == null) {
            return
        }

        if (group.action == VideoGroup.ACTION_PREPEND) {
            prepend(group) // add at the begin of the existing group
        } else {
            append(group) // add at the end of the the existing group
        }

        notifyOtherAdapters(group, TYPE_ADD)
    }

    open fun add(videos: List<Video>?) {
        if (videos == null || videos.isEmpty()) {
            return
        }

        add(VideoGroup.from(videos))
    }

    private fun prepend(group: VideoGroup) {
        val begin = videoItems.size
        val videos = group.videos

        if (videoGroups.contains(group)) {
            videoItems.addAll(0, videos.subList(begin, videos.size))
        } else {
            videoItems.addAll(0, videos)
            videoGroups.add(0, group)
        }

        // Fix double item blinking by specifying exact range
        notifyItemRangeInserted(0, videoItems.size - begin)
    }

    private fun append(group: VideoGroup) {
        val begin = videoItems.size
        val videos = group.videos

        if (videoGroups.contains(group)) {
            // YouNew: only the videos that are not here yet. Counting was wrong as soon as the row was made of two
            // groups (the saved Home row and the fresh one): it left out some of the new videos.
            val known = java.util.Collections.newSetFromMap(java.util.IdentityHashMap<Video, Boolean>())
            known.addAll(videoItems)
            videoItems.addAll(videos.filter { it !in known })
        } else {
            videoItems.addAll(videos)
            videoGroups.add(group)
        }

        // Fix double item blinking by specifying exact range
        notifyItemRangeInserted(begin, videoItems.size - begin)
    }

    /**
     * Compare by reference. Because there may be multiple same videos.
     */
    open fun indexOf(item: Video?): Int = videoItems.indexOfFirst { it === item }

    /**
     * Regular compare. Use with caution!<br/>
     * UI may consists of multiple rows with same video or even multiple videos in the same row.
     */
    open fun indexOfAlt(item: Video?): Int = videoItems.indexOfFirst { it == item }

    /**
     * Clear takes some time. Do not call it immediately before the add or you'll get an exception!
     * IndexOutOfBoundsException: Invalid item position... GridLayoutManager.getViewForPosition
     */
    open fun clear() {
        val itemCount = videoItems.size
        videoItems.clear()
        videoGroups.clear()
        if (itemCount != 0) {
            // NOTE: Crashes RecycleView IndexOutOfBoundsException when doing add immediately after clear
            notifyItemRangeRemoved(0, itemCount)
        }
    }

    open fun remove(group: VideoGroup) {
        for (video in group.videos) {
            while (true) { // remove all occurrences of the same element (if present)
                val index = videoItems.indexOf(video)
                if (index != -1) {
                    videoItems.remove(video)
                    notifyItemRangeRemoved(index, 1)
                    removeFromGroup(video)
                } else {
                    break
                }
            }
        }

        notifyOtherAdapters(group, TYPE_REMOVE)
    }

    open fun removeAuthor(group: VideoGroup) {
        val author = group.videos[0].getAuthor() // assume same author
        val result = Helpers.filter(videoItems) { video -> Helpers.equals(author, video.getAuthor()) }
        if (result != null) {
            remove(VideoGroup.from(result))
        }
    }

    open fun sync(group: VideoGroup) {
        for (video in group.videos) {
            // Search for multiple occurrences (e.g. History section)
            for (i in videoItems.indices) {
                val origin = videoItems[i]
                if (origin == video) {
                    origin.sync(video)
                    notifyItemRangeChanged(i, 1)
                }
            }
        }

        notifyOtherAdapters(group, TYPE_SYNC)
    }

    open fun isEmpty(): Boolean = size() == 0

    private fun removeFromGroup(video: Video?) {
        video?.group?.remove(video)
    }

    private fun notifyOtherAdapters(group: VideoGroup, type: Int) {
        adapterRegistry.forEach { adapter ->
            if (adapter === this || adapter.isEmpty()) {
                return@forEach
            }

            val groups = adapter.getAllGroups()

            if (groups.isEmpty()) {
                return@forEach
            }

            val lastGroup = groups[groups.size - 1]
            val adapterFound = lastGroup.id == group.id

            if (adapterFound) {
                when (type) {
                    TYPE_ADD -> adapter.add(group)
                    TYPE_REMOVE -> adapter.remove(group)
                    TYPE_SYNC -> adapter.sync(group)
                }
                adapterRegistry.stopForEach()
            }
        }
    }

    private companion object {
        val adapterRegistry = WeakHashSet<VideoGroupObjectAdapter>()
        const val TYPE_ADD = 0
        const val TYPE_REMOVE = 1
        const val TYPE_SYNC = 2
    }
}
