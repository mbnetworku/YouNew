package com.liskovsoft.smartyoutubetv2.common.exoplayer.selector

import android.text.TextUtils
import com.google.android.exoplayer2.Format
import com.google.android.exoplayer2.util.MimeTypes
import com.liskovsoft.sharedutils.helpers.Helpers
import com.liskovsoft.smartyoutubetv2.common.exoplayer.selector.FormatItem.TYPE_AUDIO
import com.liskovsoft.smartyoutubetv2.common.exoplayer.selector.FormatItem.TYPE_SUBTITLE
import com.liskovsoft.smartyoutubetv2.common.exoplayer.selector.FormatItem.TYPE_VIDEO
import com.liskovsoft.smartyoutubetv2.common.exoplayer.selector.track.MediaTrack
import com.liskovsoft.smartyoutubetv2.common.exoplayer.selector.track.SubtitleTrack
import java.util.ArrayList

open class ExoFormatItem : FormatItem {
    private var mType = 0
    private var mId = 0
    private var mTitle: CharSequence? = null
    private var mTrack: MediaTrack? = null
    private var mIsSelected = false
    private var mIsDefault = false
    private var mFrameRate = 0f
    private var mWidth = 0
    private var mHeight = 0
    private var mCodecs: String? = null
    private var mLanguage: String? = null
    private var mFormatId: String? = null
    private var mIsPreset = false
    private var mIsDrc = false

    override fun toString(): String {
        var rendererIndex = -1
        var codecs: String? = ""
        var width = -1
        var height = -1
        var frameRate = -1f
        var language: String? = ""
        var id: String? = ""
        var isPreset = false
        var bitrate = -1
        var isDrc = false

        val track = mTrack
        if (track != null) {
            rendererIndex = track.rendererIndex
            isPreset = track.isPreset
            val format = track.format
            if (format != null) {
                id = format.id
                codecs = format.codecs
                width = format.width
                height = format.height
                frameRate = format.frameRate
                language = format.language
                bitrate = format.bitrate
                isDrc = format.isDrc
            }
        }

        return String.format("%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s", mType, rendererIndex, id, codecs, width, height, frameRate, language, isPreset, bitrate, isDrc)
    }

    override fun equals(other: Any?): Boolean {
        if (other is ExoFormatItem) {
            when (mType) {
                TYPE_VIDEO, TYPE_AUDIO -> {
                    // NOTE: Don't compare subs by formatId (it's non-constant)
                    if (mFormatId != null && other.mFormatId != null) {
                        return mType == other.mType
                                && mIsDrc == other.mIsDrc                           // drc audio
                                && Helpers.contains(SubtitleTrack.trim(mLanguage),  // dubbed audio
                                    SubtitleTrack.trim(other.mLanguage))
                                && Helpers.equals(mFormatId, other.mFormatId)       // instead of compare by bitrate
                    }
                    return mIsPreset == other.mIsPreset
                            && mType == other.mType
                            && mIsDrc == other.mIsDrc
                            && mFrameRate == other.mFrameRate
                            && mWidth == other.mWidth
                            && mHeight == other.mHeight
                            && Helpers.equals(mCodecs, other.mCodecs)
                            && Helpers.contains(SubtitleTrack.trim(mLanguage), SubtitleTrack.trim(other.mLanguage))
                }
                TYPE_SUBTITLE -> return mType == other.mType &&
                        Helpers.contains(SubtitleTrack.trim(mLanguage), SubtitleTrack.trim(other.mLanguage))
            }
        }

        return super.equals(other)
    }

    override fun hashCode(): Int {
        return super.hashCode()
    }

    override fun getId(): Int {
        return mId
    }

    override fun getFormatId(): String? {
        return mFormatId
    }

    override fun getTitle(): CharSequence? {
        return mTitle
    }

    override fun isSelected(): Boolean {
        return mIsSelected
    }

    override fun isDefault(): Boolean {
        return mIsDefault
    }

    override fun getFrameRate(): Float {
        return mFrameRate
    }

    override fun getLanguage(): String? {
        return mLanguage
    }

    override fun getWidth(): Int {
        return mWidth
    }

    override fun getHeight(): Int {
        return mHeight
    }

    override fun getType(): Int {
        return mType
    }

    override fun isPreset(): Boolean {
        return mIsPreset
    }

    override fun getTrack(): MediaTrack? {
        return mTrack
    }

    companion object {
        const val RESOLUTION_FHD = 3
        const val RESOLUTION_HD = 2
        const val RESOLUTION_SD = 1
        const val RESOLUTION_LD = 0
        const val FORMAT_AVC = 0
        const val FORMAT_VP9 = 1
        const val FORMAT_MP4A = 2
        const val FPS_30 = 0

        @JvmStatic
        fun from(mediaTracks: Set<MediaTrack>?): List<FormatItem>? {
            if (mediaTracks == null) {
                return null
            }

            val formats: MutableList<FormatItem> = ArrayList()

            for (track in mediaTracks) {
                formats.add(from(track)!!)
            }

            return formats
        }

        @JvmStatic
        fun from(track: MediaTrack?, isPreset: Boolean): ExoFormatItem? {
            if (track == null) {
                return null
            }

            track.isPreset = isPreset
            return from(track)
        }

        @JvmStatic
        fun from(track: MediaTrack?): ExoFormatItem? {
            if (track == null) {
                return null
            }

            val videoFormatItem = from(track.format)

            videoFormatItem.mType = track.rendererIndex
            videoFormatItem.mIsSelected = track.isSelected
            videoFormatItem.mTrack = track
            videoFormatItem.mIsPreset = track.isPreset

            return videoFormatItem
        }

        @JvmStatic
        fun from(format: Format?): ExoFormatItem {
            val formatItem = ExoFormatItem()

            if (format != null) {
                formatItem.mTitle = TrackSelectorUtil.buildTrackNameShort(format)
                // Workaround with LIVE streams. Where no fps info present.
                formatItem.mFrameRate = if (format.frameRate == -1f) 30f else format.frameRate
                formatItem.mWidth = format.width
                formatItem.mHeight = format.height
                formatItem.mCodecs = format.codecs
                formatItem.mLanguage = format.language
                formatItem.mType = getType(format)

                val id = format.id
                if (id != null) {
                    formatItem.mId = id.hashCode()
                    formatItem.mFormatId = id
                    formatItem.mIsDrc = format.isDrc
                }
            } else {
                formatItem.mIsDefault = true // fake auto track
            }

            return formatItem
        }

        private fun getType(format: Format): Int {
            val sampleMimeType = format.sampleMimeType

            return if (MimeTypes.isVideo(sampleMimeType)) TYPE_VIDEO else if (MimeTypes.isAudio(sampleMimeType)) TYPE_AUDIO else TYPE_SUBTITLE
        }

        @JvmStatic
        fun from(type: Int, rendererIndex: Int, id: String?, codecs: String?,
                 width: Int, height: Int, frameRate: Float, language: String?,
                 isPreset: Boolean, bitrate: Int, isDrc: Boolean): ExoFormatItem? {
            val mediaTrack = MediaTrack.forRendererIndex(rendererIndex) ?: return null

            mediaTrack.isPreset = isPreset

            // audio/video disabled
            if (TextUtils.isEmpty(id) && TextUtils.isEmpty(codecs)) {
                return from(mediaTrack)
            }

            // NOTE: Create fake format. It's used in app internal comparison routine.
            when (type) {
                TYPE_VIDEO -> mediaTrack.format = Format.createVideoSampleFormat(
                        id, null, codecs, -1, -1, width, height,
                        frameRate, null, null)
                TYPE_AUDIO -> mediaTrack.format = Format.createAudioSampleFormat(
                        id, null, codecs, bitrate, -1, 0, 0,
                        null, null, 0, language, isDrc)
                TYPE_SUBTITLE -> mediaTrack.format = Format.createTextSampleFormat(
                        id, null, -1, language)
            }

            return from(mediaTrack)
        }

        @JvmStatic
        fun from(spec: String?): ExoFormatItem? {
            if (spec == null) {
                return null
            }

            var split = spec.split(",").dropLastWhile { it.isEmpty() }.toTypedArray()

            if (split.size == 9) {
                split = Helpers.appendArray(split, arrayOf("-1"))
            } else if (split.size == 10) {
                split = Helpers.appendArray(split, arrayOf("false"))
            }

            if (split.size != 11) {
                return null
            }

            val type = Helpers.parseInt(split[0])
            val rendererIndex = Helpers.parseInt(split[1])
            val id = Helpers.parseStr(split[2])
            val codecs = Helpers.parseStr(split[3])
            val width = Helpers.parseInt(split[4])
            val height = Helpers.parseInt(split[5])
            val frameRate = Helpers.parseFloat(split[6])
            val language = Helpers.parseStr(split[7])
            val isPreset = Helpers.parseBoolean(split[8])
            val bitrate = Helpers.parseInt(split[9])
            val isDrc = Helpers.parseBoolean(split[10])

            return from(type, rendererIndex, id, codecs, width, height, frameRate, language, isPreset, bitrate, isDrc)
        }

        /**
         * "2560,1440,30,vp9"
         */
        @JvmStatic
        fun fromVideoSpec(spec: String?, isPreset: Boolean): ExoFormatItem? {
            if (spec == null) {
                return null
            }

            val split = spec.split(",").dropLastWhile { it.isEmpty() }

            if (split.size != 4) {
                return null
            }

            val width = Helpers.parseInt(split[0])
            val height = Helpers.parseInt(split[1])
            val frameRate = Helpers.parseFloat(split[2])
            val codec = split[3]

            return from(TYPE_VIDEO, TrackSelectorManager.RENDERER_INDEX_VIDEO, null, codec, width, height, frameRate, null, isPreset, -1, false)
        }

        @JvmStatic
        fun fromVideoParams(resolution: Int, format: Int, frameRate: Int): FormatItem {
            val formatItem = ExoFormatItem()
            val mediaTrack = MediaTrack.forRendererIndex(TrackSelectorManager.RENDERER_INDEX_VIDEO)!!
            formatItem.mTrack = mediaTrack
            formatItem.mType = TYPE_VIDEO

            var width = Int.MAX_VALUE
            var height = Int.MAX_VALUE
            var codec: String? = null
            var fps = 30

            when (resolution) {
                RESOLUTION_FHD -> {
                    width = 1920
                    height = 1080
                }
                RESOLUTION_HD -> {
                    width = 1280
                    height = 720
                }
                RESOLUTION_SD -> {
                    width = 640
                    height = 360
                }
                RESOLUTION_LD -> {
                    width = 426
                    height = 240
                }
            }

            when (format) {
                FORMAT_AVC -> codec = "avc"
            }

            when (frameRate) {
                FPS_30 -> fps = 30
            }

            // Fake format. It's used in app internal comparison routine.
            mediaTrack.format = Format.createVideoSampleFormat(
                    null, null, codec, -1, -1, width, height, fps.toFloat(), null, null)

            return formatItem
        }

        @JvmStatic
        fun fromAudioData(format: Int): ExoFormatItem {
            val formatItem = ExoFormatItem()
            val mediaTrack = MediaTrack.forRendererIndex(TrackSelectorManager.RENDERER_INDEX_AUDIO)!!
            formatItem.mTrack = mediaTrack
            formatItem.mType = TYPE_AUDIO

            val codec: String = when (format) {
                FORMAT_MP4A -> "mp4a"
                else -> "mp4a"
            }

            // Fake format. It's used in app internal comparison routine.
            mediaTrack.format = Format.createAudioSampleFormat(
                    null, null, codec, -1, -1, 0, 0, null, null, 0, null)

            return formatItem
        }

        /**
         * Codec and language (lower case) delimited by comma
         * @param spec codec, language
         */
        @JvmStatic
        fun fromAudioSpecs(spec: String?): ExoFormatItem? {
            if (spec == null) {
                return null
            }

            val split = spec.split(",").dropLastWhile { it.isEmpty() }

            if (split.size != 2) {
                return null
            }

            val codec = Helpers.parseStr(split[0])
            val language = Helpers.parseStr(split[1])

            return from(TYPE_AUDIO, TrackSelectorManager.RENDERER_INDEX_AUDIO, null, codec, 0, 0, 0f, language, false, -1, false)
        }

        @JvmStatic
        fun fromSubtitleParams(langCode: String?): FormatItem {
            // Only first part or lang code is accepted.
            // E.g.: en, ru...
            val lang = langCode?.split("_")?.get(0)

            val formatItem = ExoFormatItem()
            val mediaTrack = MediaTrack.forRendererIndex(TrackSelectorManager.RENDERER_INDEX_SUBTITLE)!!
            formatItem.mTrack = mediaTrack
            formatItem.mType = TYPE_SUBTITLE
            formatItem.mLanguage = lang
            formatItem.mIsDefault = lang == null

            mediaTrack.format = Format.createTextSampleFormat(null, null, -1, lang)

            return formatItem
        }
    }
}
