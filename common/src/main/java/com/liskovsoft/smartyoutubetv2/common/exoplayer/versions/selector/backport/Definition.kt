package com.liskovsoft.smartyoutubetv2.common.exoplayer.versions.selector.backport

import com.google.android.exoplayer2.C
import com.google.android.exoplayer2.source.TrackGroup

// Backport from Exo 2.10 to 2.9

/** Contains of a subset of selected tracks belonging to a [TrackGroup]. */
class Definition(
    /** The [TrackGroup] which tracks belong to. */
    @JvmField val group: TrackGroup?,
    /** The indices of the selected tracks in [group]. */
    @JvmField val tracks: IntArray,
    /** The track selection reason. One of the [C] SELECTION_REASON_ constants. */
    @JvmField val reason: Int,
    /** Optional data associated with this selection of tracks. */
    @JvmField val data: Any?
) {
    constructor(group: TrackGroup?, vararg tracks: Int) : this(group, tracks, C.SELECTION_REASON_UNKNOWN, /* data= */ null)
}
