package com.liskovsoft.smartyoutubetv2.tv.ui.widgets.vineyard.videoview

import android.content.Context
import android.util.AttributeSet
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import com.liskovsoft.smartyoutubetv2.tv.R

class PreviewCardView : FrameLayout {
    private lateinit var mainContainer: FrameLayout
    private lateinit var videoView: LoopingVideoView
    private lateinit var overlayView: View
    private lateinit var progressCard: View
    lateinit var imageView: ImageView
        private set
    private var videoUrl: String? = null

    constructor(context: Context) : super(context)
    constructor(context: Context, attrs: AttributeSet?) : super(context, attrs)
    constructor(context: Context, attrs: AttributeSet?, defStyleAttr: Int) : super(context, attrs, defStyleAttr)

    init {
        val view = inflate(context, R.layout.widget_preview_card, this)
        mainContainer = view.findViewById(R.id.main_container)
        videoView = view.findViewById(R.id.main_video)
        imageView = view.findViewById(R.id.main_image)
        overlayView = view.findViewById(R.id.view_overlay)
        progressCard = view.findViewById(R.id.progress_card)
    }

    fun setVideoUrl(videoUrl: String?) {
        this.videoUrl = videoUrl
    }

    fun setLoading() {
        overlayView.visibility = View.VISIBLE
        progressCard.visibility = View.VISIBLE
        videoView.visibility = View.VISIBLE
        videoView.setupMediaPlayer(videoUrl) {
            overlayView.visibility = View.INVISIBLE
            progressCard.visibility = View.INVISIBLE
            imageView.visibility = View.INVISIBLE
        }
    }

    fun setFinished() {
        videoView.visibility = View.INVISIBLE
        videoView.stopMediaPlayer()
        imageView.visibility = View.VISIBLE
        overlayView.visibility = View.INVISIBLE
        progressCard.visibility = View.INVISIBLE
    }
}
