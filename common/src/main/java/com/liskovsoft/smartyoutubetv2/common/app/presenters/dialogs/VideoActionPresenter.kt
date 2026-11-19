package com.liskovsoft.smartyoutubetv2.common.app.presenters.dialogs

import android.content.Context
import com.liskovsoft.sharedutils.helpers.MessageHelpers
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video
import com.liskovsoft.smartyoutubetv2.common.app.presenters.ChannelUploadsPresenter
import com.liskovsoft.smartyoutubetv2.common.app.presenters.PlaybackPresenter
import com.liskovsoft.smartyoutubetv2.common.app.presenters.SearchPresenter
import com.liskovsoft.smartyoutubetv2.common.app.presenters.base.BasePresenter
import com.liskovsoft.smartyoutubetv2.common.misc.MediaServiceManager
import com.liskovsoft.smartyoutubetv2.common.utils.LoadingManager

open class VideoActionPresenter private constructor(context: Context?) : BasePresenter<Void>(context) {
    open fun apply(item: Video?) {
        if (item == null) {
            return
        }

        // Show playlist contents in channel instead of instant playback
        if (item.hasVideo() && !item.isBadgePlaylistInChannel) {
            PlaybackPresenter.instance(getContext()).openVideo(item)
        } else if (item.hasChannel() || (item.belongsToChannelUploads() && item.hasNestedItems())) {
            MediaServiceManager.chooseChannelPresenter(getContext(), item)
        } else if (item.hasPlaylist() || item.hasNestedItems()) {
            if (item.belongsToMusic()) {
                startFistPlaylistItem(item)
            } else {
                ChannelUploadsPresenter.instance(getContext()).openChannel(item)
            }
        } else if (item.isChapter) {
            PlaybackPresenter.instance(getContext()).setPosition(item.startTimeMs)
        } else if (item.searchQuery != null) {
            SearchPresenter.instance(getContext()).onSearch(item.searchQuery)
        } else {
            MessageHelpers.showMessage(getContext(), "Video item doesn't contain needed data!")
        }
    }

    private fun startFistPlaylistItem(item: Video) {
        LoadingManager.showLoading(getContext(), true)

        ChannelUploadsPresenter.instance(getContext()).obtainGroup(item, { mediaGroup ->
            LoadingManager.showLoading(getContext(), false)

            if (!mediaGroup.isEmpty) {
                PlaybackPresenter.instance(getContext()).openVideo(Video.from(mediaGroup.mediaItems!![0]))
            }
        },
        { LoadingManager.showLoading(getContext(), false) },
        { LoadingManager.showLoading(getContext(), false) })
    }

    companion object {
        private val TAG = VideoActionPresenter::class.java.simpleName

        @JvmStatic
        fun instance(context: Context?): VideoActionPresenter {
            return VideoActionPresenter(context)
        }
    }
}
