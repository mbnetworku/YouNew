package com.liskovsoft.smartyoutubetv2.common.exoplayer.selector

import com.liskovsoft.smartyoutubetv2.common.exoplayer.selector.track.MediaTrack

interface FormatItem {
    val id: Int
    val formatId: String?
    val title: CharSequence?
    val isDefault: Boolean
    val isSelected: Boolean
    val isPreset: Boolean
    val frameRate: Float
    val language: String?
    val width: Int
    val height: Int
    val type: Int
    val track: MediaTrack?

    class VideoPreset(presetName: String?, presetSpec: String?) {
        @JvmField val name: String? = presetName
        // "2560,1440,30,vp9"
        @JvmField val format: FormatItem? = ExoFormatItem.fromVideoSpec(presetSpec, true)

        fun isVP9Preset(): Boolean = name != null && name.contains("vp9")

        fun isAV1Preset(): Boolean = name != null && name.contains("av01")

        fun getWidth(): Int = format?.width ?: -1

        fun getHeight(): Int = format?.height ?: -1
    }

    companion object {
        @JvmField val NO_VIDEO: FormatItem? = ExoFormatItem.from(MediaTrack.forRendererIndex(TrackSelectorManager.RENDERER_INDEX_VIDEO))
        @JvmField val NO_AUDIO: FormatItem? = ExoFormatItem.from(MediaTrack.forRendererIndex(TrackSelectorManager.RENDERER_INDEX_AUDIO))
        @JvmField val VIDEO_AUTO: FormatItem? = ExoFormatItem.fromVideoParams(-1, -1, -1)
        @JvmField val VIDEO_SUB_SD_AVC_30: FormatItem? = ExoFormatItem.fromVideoSpec("426,240,30,avc", false)
        @JvmField val VIDEO_SD_AVC_30: FormatItem? = ExoFormatItem.fromVideoSpec("640,360,30,avc", false)
        @JvmField val VIDEO_HD_AVC_30: FormatItem? = ExoFormatItem.fromVideoSpec("1280,720,30,avc", false)
        @JvmField val VIDEO_FHD_AVC_30: FormatItem? = ExoFormatItem.fromVideoSpec("1920,1080,30,avc", false)
        @JvmField val VIDEO_FHD_AVC_60: FormatItem? = ExoFormatItem.fromVideoSpec("1920,1080,60,avc", false)
        @JvmField val VIDEO_FHD_VP9_60: FormatItem? = ExoFormatItem.fromVideoSpec("1920,1080,60,vp9", false)
        @JvmField val VIDEO_4K_VP9_60: FormatItem? = ExoFormatItem.fromVideoSpec("3840,2160,60,vp9", false)
        @JvmField val SUBTITLE_NONE: FormatItem? = ExoFormatItem.fromSubtitleParams(null)
        @JvmField val AUDIO_HQ_MP4A: FormatItem? = ExoFormatItem.fromAudioSpecs(String.format("%s,null", "mp4a")) // Note, 5.1 mp4a doesn't work in 5.1 mode
        @JvmField val AUDIO_51_EC3: FormatItem? = ExoFormatItem.fromAudioSpecs(String.format("%s,null", "ec-3")) // Note, 5.1 mp4a doesn't work in 5.1 mode
        @JvmField val AUDIO_51_AC3: FormatItem? = ExoFormatItem.fromAudioSpecs(String.format("%s,null", "ac-3")) // Note, 5.1 mp4a doesn't work in 5.1 mode
        const val TYPE_VIDEO = 0
        const val TYPE_AUDIO = 1
        const val TYPE_SUBTITLE = 2

        @JvmStatic
        fun checkFormat(format: FormatItem?, type: Int): FormatItem? = if (format != null && format.type == type) format else null

        @JvmStatic
        fun fromLanguage(langCode: String?): FormatItem = ExoFormatItem.fromSubtitleParams(langCode)

        @JvmStatic
        fun toMediaTrack(item: FormatItem?): MediaTrack? = item?.track
    }
}
