package com.liskovsoft.smartyoutubetv2.tv.adapter

import android.text.TextUtils
import androidx.leanback.widget.Presenter
import androidx.leanback.widget.PresenterSelector
import com.liskovsoft.sharedutils.helpers.Helpers
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video
import com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup

open class HeaderVideoGroupObjectAdapter : VideoGroupObjectAdapter {
    private var header: Any? = null
    private var allItems: List<Video>? = null
    private var allGroups: List<VideoGroup>? = null // keep away from garbage collector

    constructor(videoGroup: VideoGroup?, presenter: Presenter?) : super(videoGroup, presenter)

    constructor(videoGroup: VideoGroup?, presenter: PresenterSelector?) : super(videoGroup, presenter)

    constructor(presenter: Presenter?) : super(presenter)

    constructor(presenter: PresenterSelector?) : super(presenter)

    override fun size(): Int = super.size() + if (header != null) 1 else 0

    override fun get(index: Int): Any? {
        val header = header

        if (index == 0 && header != null) {
            return header
        }

        return super.get(if (header != null) index - 1 else index)
    }

    override fun indexOf(item: Video?): Int {
        val index = super.indexOf(item)
        return if (header != null && index != -1) index + 1 else index
    }

    override fun indexOfAlt(item: Video?): Int {
        val index = super.indexOfAlt(item)
        return if (header != null && index != -1) index + 1 else index
    }

    override fun clear() {
        super.clear()

        allItems = null
        allGroups = null
    }

    fun setHeader(header: Any?) {
        if (header == null && this.header != null) {
            notifyItemRangeRemoved(0, 1)
        }

        this.header = header
    }

    fun getHeader(): Any? = header

    fun filter(text: String?) {
        val items = allItems ?: ArrayList(getAll()).also {
            allItems = it
            allGroups = ArrayList(getAllGroups())
        }

        super.clear()

        if (text == null || TextUtils.isEmpty(text)) {
            add(items)
            return
        }

        val result: MutableList<Video>? = Helpers.filter(items) { video ->
            if (text.length > 1 || Helpers.isNumeric(text)) {
                Helpers.contains(video.getTitle(), text)
            } else {
                Helpers.startsWith(video.getTitle(), text)
            }
        }

        // Move 'started with text' channels to the top
        if (result != null && (text.length > 1 || Helpers.isNumeric(text))) {
            result.sortWith { o1, o2 ->
                val title1 = o1.getTitle()
                val title2 = o2.getTitle()
                val starts1 = Helpers.startsWith(title1, text)
                val starts2 = Helpers.startsWith(title2, text)

                if (starts1 == starts2) title1.compareTo(title2) else if (starts1) -1 else 1
            }
        }

        add(result)
    }

    override fun notifyItemRangeChanged(positionStart: Int, itemCount: Int) {
        super.notifyItemRangeChanged(if (header != null) positionStart + 1 else positionStart, itemCount)
    }

    override fun notifyItemRangeInserted(positionStart: Int, itemCount: Int) {
        super.notifyItemRangeInserted(if (header != null) positionStart + 1 else positionStart, itemCount)
    }

    override fun notifyItemRangeRemoved(positionStart: Int, itemCount: Int) {
        super.notifyItemRangeRemoved(if (header != null) positionStart + 1 else positionStart, itemCount)
    }
}
