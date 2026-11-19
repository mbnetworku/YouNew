package com.liskovsoft.smartyoutubetv2.common.misc

import android.content.Context
import com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup
import com.liskovsoft.smartyoutubetv2.common.misc.BrowseProcessor.OnItemReady
import java.util.ArrayList

open class BrowseProcessorManager(context: Context?, onItemReady: OnItemReady?) : BrowseProcessor {
    private val mProcessors = ArrayList<BrowseProcessor>()

    init {
        // YouNew: DeArrow (replacing titles and thumbnails) is removed
        mProcessors.add(UnlocalizedTitleProcessor(context, onItemReady))
    }

    override fun process(videoGroup: VideoGroup?) {
        for (processor in mProcessors) {
            processor.process(videoGroup)
        }
    }

    override fun dispose() {
        for (processor in mProcessors) {
            processor.dispose()
        }
    }
}
