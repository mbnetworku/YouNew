package com.liskovsoft.smartyoutubetv2.common.app.models.search.vineyard

import android.os.Parcel
import android.os.Parcelable

open class Tag : Comparable<Tag>, Parcelable {
    @JvmField var tagId: Long = 0
    @JvmField var tag: String? = null
    @JvmField var postCount: Long = 0

    constructor()

    constructor(tag: String?) {
        this.tag = tag
    }

    protected constructor(source: Parcel) {
        tagId = source.readLong()
        tag = source.readString()
        postCount = source.readLong()
    }

    override fun compareTo(other: Tag): Int = (postCount - other.postCount).toInt()

    override fun describeContents(): Int = 0

    override fun writeToParcel(dest: Parcel, flags: Int) {
        dest.writeLong(tagId)
        dest.writeString(tag)
        dest.writeLong(postCount)
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other == null || javaClass != other.javaClass) return false

        val tag1 = other as Tag

        if (tagId != tag1.tagId) return false
        if (postCount != tag1.postCount) return false
        return tag == tag1.tag
    }

    override fun hashCode(): Int {
        var result = (tagId xor (tagId ushr 32)).toInt()
        result = 31 * result + (tag?.hashCode() ?: 0)
        result = 31 * result + (postCount xor (postCount ushr 32)).toInt()
        return result
    }

    companion object {
        @JvmField
        val CREATOR: Parcelable.Creator<Tag> = object : Parcelable.Creator<Tag> {
            override fun createFromParcel(source: Parcel): Tag = Tag(source)

            override fun newArray(size: Int): Array<Tag?> = arrayOfNulls(size)
        }

        @JvmStatic
        fun from(tags: List<String>?): List<Tag>? {
            if (tags == null || tags.isEmpty()) {
                return null
            }

            val result: MutableList<Tag> = ArrayList()

            for (tag in tags) {
                result.add(Tag(tag))
            }

            return result
        }
    }
}
