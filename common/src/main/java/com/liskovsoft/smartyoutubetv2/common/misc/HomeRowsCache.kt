package com.liskovsoft.smartyoutubetv2.common.misc

import android.content.Context
import com.liskovsoft.sharedutils.rx.RxHelper
import com.liskovsoft.smartyoutubetv2.common.app.models.data.BrowseSection
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video
import com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup
import java.io.File

/**
 * YouNew: remembers the first rows of Home, so the next start shows videos at once instead of waiting for the server.
 * BrowsePresenter adds the fresh videos to these rows and below them as soon as they arrive.
 * Kept in the app's cache folder ("Clear cache" removes them). Each account has its own rows, so nobody sees the
 * suggestions of somebody else.
 */
object HomeRowsCache {
    private const val FILE_NAME = "younew_home_rows"
    private const val MAX_ROWS = 4
    private const val MAX_VIDEOS = 8
    private const val MAX_AGE_MS = 24L * 60 * 60 * 1000 // older suggestions are not worth showing
    private const val LINE = "\u001E"
    private const val ROW = "\u001D"
    private var mIsLoaded = false

    /** Remembers the first rows (in the background). */
    @JvmStatic
    fun save(context: Context, account: String?, groups: List<VideoGroup>) {
        val text = StringBuilder(header(account))
        for (group in groups.take(MAX_ROWS)) {
            text.append(ROW).append(group.title ?: "")
            for (video in group.videos.orEmpty().take(MAX_VIDEOS)) {
                text.append(LINE).append(video.toString())
            }
        }
        val file = File(context.cacheDir, FILE_NAME)
        val content = text.toString()
        RxHelper.runAsync {
            try { // first a second file, so a switched-off TV never leaves half a list
                val temp = File(file.path + ".tmp")
                temp.writeText(content)
                temp.renameTo(file)
            } catch (e: Exception) {
                file.delete()
            }
        }
    }

    /**
     * The remembered rows, ready to be shown. Only for the first Home after the app starts: later on the list on the
     * screen is newer than the saved one.
     * @return an empty list if there is nothing (of this account) to show
     */
    @JvmStatic
    fun loadOnce(context: Context, account: String?, section: BrowseSection): List<VideoGroup> {
        if (mIsLoaded) {
            return emptyList()
        }
        mIsLoaded = true

        return try {
            val file = File(context.cacheDir, FILE_NAME)
            val age = System.currentTimeMillis() - file.lastModified()
            if (!file.exists() || age < 0 || age > MAX_AGE_MS) {
                return emptyList()
            }
            val rows = file.readText().split(ROW)
            if (rows[0] != header(account)) {
                return emptyList()
            }
            rows.drop(1).mapIndexedNotNull { index, row -> toGroup(row, section, index) }
        } catch (e: Exception) {
            emptyList()
        }
    }

    /** Turns one saved row back into a list of videos. */
    private fun toGroup(row: String, section: BrowseSection, index: Int): VideoGroup? {
        val lines = row.split(LINE)
        val videos = lines.drop(1).mapNotNull { Video.fromString(it) }
        if (videos.isEmpty()) {
            return null
        }
        val group = VideoGroup.from(ArrayList(videos), section, index)
        group.title = lines[0]
        group.id = group.hashCode() // rows are told apart by this number
        return group
    }

    /** First part of the file: whose rows these are (a number made from the name, never the name itself). */
    private fun header(account: String?): String = "1:" + (account ?: "").hashCode()
}
