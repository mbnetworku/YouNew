package com.liskovsoft.smartyoutubetv2.common.exoplayer

import android.net.Uri
import com.google.android.exoplayer2.C
import com.google.android.exoplayer2.Format
import com.google.android.exoplayer2.source.dash.DashSegmentIndex
import com.google.android.exoplayer2.source.dash.manifest.AdaptationSet
import com.google.android.exoplayer2.source.dash.manifest.DashManifest
import com.google.android.exoplayer2.source.dash.manifest.DashManifestParser
import com.google.android.exoplayer2.source.dash.manifest.Descriptor
import com.google.android.exoplayer2.source.dash.manifest.RangedUri
import com.google.android.exoplayer2.source.dash.manifest.Representation
import com.google.android.exoplayer2.source.dash.manifest.Representation.MultiSegmentRepresentation
import com.google.android.exoplayer2.source.dash.manifest.SegmentBase.MultiSegmentBase
import com.google.android.exoplayer2.source.dash.manifest.SegmentBase.SegmentList
import com.google.android.exoplayer2.source.dash.manifest.SegmentBase.SegmentTimelineElement
import com.liskovsoft.sharedutils.helpers.Helpers
import com.liskovsoft.sharedutils.mylogger.Log
import com.liskovsoft.sharedutils.querystringparser.UrlQueryStringFactory
import java.io.IOException
import java.io.InputStream

/**
 * Supported ExoPlayer versions: 2.10.6
 */
@Suppress("UNCHECKED_CAST")
open class LiveDashManifestParser : DashManifestParser() {
    private var mOldManifest: DashManifest? = null
    private var mOldSegmentNum: Long = 0

    @Throws(IOException::class)
    override fun parse(uri: Uri?, inputStream: InputStream?): DashManifest? {
        val manifest = super.parse(uri, inputStream)

        //Log.d(TAG, "Parse start: " + System.currentTimeMillis());

        appendManifest(manifest)

        //Log.d(TAG, "Parse end: " + System.currentTimeMillis());

        return mOldManifest
    }

    private fun appendManifest(newManifest: DashManifest?) {
        if (newManifest == null) {
            return
        }

        // Optimize ram usage on short streams (< 2 hours)
        if (getFirstSegmentNum(newManifest) == 0L) { // Short stream. No need to do something special.
            mOldManifest = newManifest
            // Below line will be needed later (> 2 hours), when the stream no longer starts from 0 segment
            mOldSegmentNum = getLastSegmentNum(newManifest)
            return
        }

        // Even 4+ hours streams could have different length.
        // So, we should take into account last segment num instead of first one.
        val newSegmentNum = getLastSegmentNum(newManifest)

        val oldManifest = mOldManifest

        if (oldManifest == null) {
            //recreateMissingSegments(newManifest);

            //newManifest.availabilityStartTimeMs = -1;
            val newPeriod = newManifest.getPeriod(0)
            // TODO: modified
            //newPeriod.startMs = 0;
            Helpers.setField(newPeriod, "startMs", 0)
            mOldSegmentNum = newSegmentNum

            for (i in 0 until newPeriod.adaptationSets.size) {
                for (j in 0 until newPeriod.adaptationSets[i].representations.size) {
                    val representation = newPeriod.adaptationSets[i].representations[j] as MultiSegmentRepresentation
                    //representation.presentationTimeOffsetUs = 0;

                    // TODO: modified
                    //SegmentList newSegmentList = (SegmentList) representation.segmentBase;
                    val newSegmentList = Helpers.getField(representation, "segmentBase") as SegmentList?
                    // TODO: modified
                    //newSegmentList.presentationTimeOffset = 0;
                    Helpers.setField(newSegmentList, "presentationTimeOffset", 0)
                    // TODO: modified
                    //newSegmentList.startNumber = 0;
                    Helpers.setField(newSegmentList, "startNumber", 0)
                }
            }

            mOldManifest = newManifest

            return
        }

        //long oldSegmentNum = getFirstSegmentNum(mManifest);

        val oldPeriod = oldManifest.getPeriod(0)
        val newPeriod = newManifest.getPeriod(0)

        for (i in 0 until oldPeriod.adaptationSets.size) {
            for (j in 0 until oldPeriod.adaptationSets[i].representations.size) {
                appendRepresentation(
                    oldPeriod.adaptationSets[i].representations[j],
                    newPeriod.adaptationSets[i].representations[j],
                    newSegmentNum - mOldSegmentNum
                )
            }
        }

        mOldSegmentNum = newSegmentNum

        //mManifest.timeShiftBufferDepthMs += (newSegmentNum - oldSegmentNum) * 5_000;
    }

    private class MultiSegmentRepresentationWrapper(
        revisionId: Long,
        format: Format?,
        baseUrl: String?,
        segmentBase: MultiSegmentBase?,
        inbandEventStreams: List<Descriptor>?
    ) : MultiSegmentRepresentation(revisionId, format, baseUrl, segmentBase, inbandEventStreams) {
        private var mSegmentCount: Long = 0
        private var mMinUpdatePeriodMs: Long = 0
        private var mInitDone = false

        constructor(origin: MultiSegmentRepresentation, segmentCount: Long, minUpdatePeriodMs: Long) :
                this(origin.revisionId, origin.format, origin.baseUrl, Helpers.getField(origin, "segmentBase") as SegmentList?, origin.inbandEventStreams) {
            mSegmentCount = segmentCount
            mMinUpdatePeriodMs = minUpdatePeriodMs
        }

        // DashSegmentIndex implementation.

        override fun getSegmentUrl(segmentIndex: Long): RangedUri? {
            init()
            return super.getSegmentUrl(segmentIndex)
        }

        override fun getSegmentNum(timeUs: Long, periodDurationUs: Long): Long {
            init()
            return super.getSegmentNum(timeUs, periodDurationUs)
        }

        override fun getTimeUs(segmentIndex: Long): Long {
            init()
            return super.getTimeUs(segmentIndex)
        }

        override fun getDurationUs(segmentIndex: Long, periodDurationUs: Long): Long {
            init()
            return super.getDurationUs(segmentIndex, periodDurationUs)
        }

        override fun getFirstSegmentNum(): Long {
            init()
            return super.getFirstSegmentNum()
        }

        override fun getSegmentCount(periodDurationUs: Long): Int {
            init()
            return super.getSegmentCount(periodDurationUs)
        }

        override fun isExplicit(): Boolean {
            init()
            return super.isExplicit()
        }

        private fun init() {
            if (mInitDone) {
                return
            }

            recreateRepresentation(this, mSegmentCount, mMinUpdatePeriodMs)

            mInitDone = true
        }
    }

    companion object {
        private val TAG = LiveDashManifestParser::class.java.simpleName
        // Should be close to zero but not zero to increase buffer size to 30 sec (Radio Record).
        // Higher values may produce 'url not working' error.
        private const val MAX_LIVE_STREAM_LENGTH_MS = 30L * 1_000
        // Usually gaming streams. 10 hrs max.
        private const val MAX_PAST_STREAM_LENGTH_MS = 12L * 60 * 60 * 1_000
        private const val MAX_NEW_STREAM_LENGTH_MS = 30L * 1_000

        private fun appendRepresentation(oldRepresentation: Representation, newRepresentation: Representation, segmentNumShift: Long) {
            if (segmentNumShift <= 0) {
                return
            }

            val oldMultiRepresentation = oldRepresentation as MultiSegmentRepresentation
            val newMultiRepresentation = newRepresentation as MultiSegmentRepresentation

            // TODO: modified
            //SegmentList oldSegmentList = (SegmentList) oldRepresentation.segmentBase;
            val oldSegmentList = Helpers.getField(oldMultiRepresentation, "segmentBase") as SegmentList?
            // TODO: modified
            //SegmentList newSegmentList = (SegmentList) newRepresentation.segmentBase;
            val newSegmentList = Helpers.getField(newMultiRepresentation, "segmentBase") as SegmentList?

            // TODO: modified
            //List<RangedUri> oldMediaSegments = oldSegmentList.mediaSegments;
            val oldMediaSegments = Helpers.getField(oldSegmentList, "mediaSegments") as MutableList<RangedUri>
            // TODO: modified
            //List<RangedUri> newMediaSegments = newSegmentList.mediaSegments;
            val newMediaSegments = Helpers.getField(newSegmentList, "mediaSegments") as MutableList<RangedUri>

            oldMediaSegments.addAll(
                newMediaSegments.subList(newMediaSegments.size - segmentNumShift.toInt(), newMediaSegments.size))

            // TODO: modified
            //List<SegmentTimelineElement> oldSegmentTimeline = oldSegmentList.segmentTimeline;
            val oldSegmentTimeline = Helpers.getField(oldSegmentList, "segmentTimeline") as MutableList<SegmentTimelineElement>

            // segmentTimeline is the same for all segments
            if (oldMediaSegments.size != oldSegmentTimeline.size) {
                val lastTimeline = oldSegmentTimeline[oldSegmentTimeline.size - 1]
                // TODO: modified
                //long lastTimelineDuration = lastTimeline.duration;
                val lastTimelineDuration = Helpers.getField(lastTimeline, "duration") as Long
                // TODO: modified
                //long lastTimelineStartTime = lastTimeline.startTime;
                val lastTimelineStartTime = Helpers.getField(lastTimeline, "startTime") as Long

                for (i in 1..segmentNumShift) {
                    oldSegmentTimeline.add(SegmentTimelineElement(lastTimelineStartTime + lastTimelineDuration * i, lastTimelineDuration))
                }

                //oldSegmentTimeline.addAll(
                //        newSegmentList.segmentTimeline.subList(newSegmentList.segmentTimeline.size() - (int) segmentNumShift - 1, newSegmentList.segmentTimeline.size()));
            }
        }

        @Suppress("unused")
        private fun recreateMissingSegments(manifest: DashManifest?) {
            if (manifest == null) {
                return
            }

            var minUpdatePeriodMs = Helpers.getField(manifest, "minUpdatePeriodMs") as Long
            val timeShiftBufferDepthMs = Helpers.getField(manifest, "timeShiftBufferDepthMs") as Long // active live stream
            val durationMs = Helpers.getField(manifest, "durationMs") as Long // past live stream
            val firstSegmentNum = getFirstSegmentNum(manifest)
            val firstSegmentDurationMs = getFirstSegmentDurationMs(manifest)
            val currentSegmentCount = getSegmentCount(manifest)
            if (minUpdatePeriodMs <= 0) { // past live stream
                // May has different length 5_000 (4hrs) or 2_000 (2hrs)
                minUpdatePeriodMs = durationMs / (currentSegmentCount - 1) / 10 * 10 // Round ending digits
            }

            if (minUpdatePeriodMs != firstSegmentDurationMs) { // variable segment timeline (unpredictable)
                return
            }

            val isNewStream = firstSegmentNum < 10_000 && currentSegmentCount > 3
            val isPastStream = durationMs > 0 && currentSegmentCount > 3
            val maxSegmentsCount = (if (isPastStream) MAX_PAST_STREAM_LENGTH_MS else
                if (isNewStream) MAX_NEW_STREAM_LENGTH_MS else MAX_LIVE_STREAM_LENGTH_MS) / minUpdatePeriodMs
            val recreateSegmentCount = Math.min(firstSegmentNum, maxSegmentsCount - currentSegmentCount)

            if (recreateSegmentCount <= 0) {
                return
            }

            // 2_000 Ms streams has variable limit values in url (that is unpredictable)
            if (minUpdatePeriodMs <= 2_000) {
                return  // url won't work on small (2_000Ms) segments
            }

            // Skip past streams that are truncated (truncated streams have a problems)
            if ((isNewStream || isPastStream) && firstSegmentNum > recreateSegmentCount) {
                return
            }

            if (timeShiftBufferDepthMs > 0) { // active live stream
                Helpers.setField(manifest, "timeShiftBufferDepthMs", timeShiftBufferDepthMs + recreateSegmentCount * minUpdatePeriodMs)
            } else { // past live stream
                Helpers.setField(manifest, "durationMs", durationMs + recreateSegmentCount * minUpdatePeriodMs)
            }

            val oldPeriod = manifest.getPeriod(0)

            for (i in 0 until oldPeriod.adaptationSets.size) {
                val adaptationSet = oldPeriod.adaptationSets[i]
                lazyRecreateRepresentations(adaptationSet, recreateSegmentCount, minUpdatePeriodMs)
                //List<Representation> representations = adaptationSet.representations;
                //for (int j = 0; j < representations.size(); j++) {
                //    Representation oldRepresentation = representations.get(j);
                //    recreateRepresentation(oldRepresentation, recreateSegmentCount, minUpdatePeriodMs);
                //}
            }
        }

        private fun recreateRepresentation(oldRepresentation: Representation, segmentCount: Long, minUpdatePeriodMs: Long) {
            val oldMultiRepresentation = oldRepresentation as MultiSegmentRepresentation

            val oldSegmentList = Helpers.getField(oldMultiRepresentation, "segmentBase") as SegmentList?

            val oldMediaSegments = Helpers.getField(oldSegmentList, "mediaSegments") as MutableList<RangedUri>

            val firstSegment = oldMediaSegments[0]
            val secondSegment = oldMediaSegments[1]
            val start = firstSegment.start
            val length = firstSegment.length
            val firstSegmentUri = Helpers.getField(firstSegment, "referenceUri") as String?
            val secondSegmentUri = Helpers.getField(secondSegment, "referenceUri") as String?

            val firstSegmentQuery = UrlQueryStringFactory.parse("/$firstSegmentUri")
            val secondSegmentQuery = UrlQueryStringFactory.parse("/$secondSegmentUri")
            val firstSegmentNum = Helpers.parseLong(firstSegmentQuery.get("sq"))
            val firstSegmentLimit = Helpers.parseLong(firstSegmentQuery.get("lmt"))
            val secondSegmentLimit = Helpers.parseLong(secondSegmentQuery.get("lmt"))
            val limitDiff = secondSegmentLimit - firstSegmentLimit

            // Skip variable segment limit (huge limit diff values)
            if (firstSegmentNum <= 0 || limitDiff > 100) {
                return
            }

            val presentationTimeOffsetUs = oldRepresentation.presentationTimeOffsetUs
            Helpers.setField(oldRepresentation, "presentationTimeOffsetUs", presentationTimeOffsetUs - segmentCount * minUpdatePeriodMs * 1_000)

            var currentSegmentNum = firstSegmentNum - 1
            var currentSegmentLimit = firstSegmentLimit - limitDiff

            for (i in 1..segmentCount) {
                oldMediaSegments.add(0, RangedUri(String.format("sq/%s/lmt/%s", currentSegmentNum, currentSegmentLimit), start, length))
                currentSegmentNum--
                currentSegmentLimit -= limitDiff
            }

            val oldSegmentTimeline = Helpers.getField(oldSegmentList, "segmentTimeline") as MutableList<SegmentTimelineElement>

            // segmentTimeline is the same for all segments
            if (oldMediaSegments.size != oldSegmentTimeline.size) {
                val lastTimeline = oldSegmentTimeline[oldSegmentTimeline.size - 1]
                val lastTimelineDuration = Helpers.getField(lastTimeline, "duration") as Long
                val lastTimelineStartTime = Helpers.getField(lastTimeline, "startTime") as Long

                for (i in 1..segmentCount) {
                    oldSegmentTimeline.add(SegmentTimelineElement(lastTimelineStartTime + lastTimelineDuration * i, lastTimelineDuration))
                }
            }

            Log.d(TAG, "Recreate representation: done")
        }

        private fun lazyRecreateRepresentations(adaptationSet: AdaptationSet, segmentCount: Long, minUpdatePeriodMs: Long) {
            val representations = adaptationSet.representations
            val newRepresentations: MutableList<Representation> = ArrayList()
            for (j in representations.indices) {
                val oldRepresentation = representations[j]
                newRepresentations.add(MultiSegmentRepresentationWrapper(oldRepresentation as MultiSegmentRepresentation, segmentCount, minUpdatePeriodMs))
            }

            Helpers.setField(adaptationSet, "representations", newRepresentations)
        }

        private fun getFirstSegmentNum(manifest: DashManifest): Long {
            val dashSegmentIndex = manifest.getPeriod(0).adaptationSets[0].representations[0].index!!
            return dashSegmentIndex.firstSegmentNum
        }

        private fun getLastSegmentNum(manifest: DashManifest): Long {
            val dashSegmentIndex = manifest.getPeriod(0).adaptationSets[0].representations[0].index!!
            return dashSegmentIndex.firstSegmentNum + dashSegmentIndex.getSegmentCount(DashSegmentIndex.INDEX_UNBOUNDED.toLong()) - 1
        }

        private fun getSegmentCount(manifest: DashManifest): Long {
            return manifest.getPeriod(0).adaptationSets[0].representations[0].index!!.getSegmentCount(C.TIME_UNSET).toLong()
        }

        private fun getFirstSegmentDurationMs(manifest: DashManifest): Long {
            val dashSegmentIndex = manifest.getPeriod(0).adaptationSets[0].representations[0].index!!
            return dashSegmentIndex.getDurationUs(getFirstSegmentNum(manifest), C.TIME_UNSET) / 1_000
        }
    }
}
