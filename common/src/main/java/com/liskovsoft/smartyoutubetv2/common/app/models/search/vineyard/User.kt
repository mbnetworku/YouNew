package com.liskovsoft.smartyoutubetv2.common.app.models.search.vineyard

import android.os.Parcel
import android.os.Parcelable

open class User : Parcelable {
    @JvmField var username: String? = null
    @JvmField var following = 0
    @JvmField var followerCount = 0
    @JvmField var verified = 0
    @JvmField var description: String? = null
    @JvmField var avatarUrl: String? = null
    @JvmField var twitterId = 0
    @JvmField var userId: String? = null
    @JvmField var twitterConnected = 0
    @JvmField var likeCount = 0
    @JvmField var facebookConnected = 0
    @JvmField var postCount = 0
    @JvmField var phoneNumber: String? = null
    @JvmField var location: String? = null
    @JvmField var followingCount = 0
    @JvmField var email: String? = null
    @JvmField var error: String? = null

    constructor()

    protected constructor(source: Parcel) {
        username = source.readString()
        following = source.readInt()
        followerCount = source.readInt()
        verified = source.readInt()
        description = source.readString()
        avatarUrl = source.readString()
        twitterId = source.readInt()
        userId = source.readString()
        twitterConnected = source.readInt()
        likeCount = source.readInt()
        facebookConnected = source.readInt()
        postCount = source.readInt()
        phoneNumber = source.readString()
        location = source.readString()
        followingCount = source.readInt()
        email = source.readString()
        error = source.readString()
    }

    override fun describeContents(): Int = 0

    override fun writeToParcel(dest: Parcel, flags: Int) {
        dest.writeString(username)
        dest.writeInt(following)
        dest.writeInt(followerCount)
        dest.writeInt(verified)
        dest.writeString(description)
        dest.writeString(avatarUrl)
        dest.writeInt(twitterId)
        dest.writeString(userId)
        dest.writeInt(twitterConnected)
        dest.writeInt(likeCount)
        dest.writeInt(facebookConnected)
        dest.writeInt(postCount)
        dest.writeString(phoneNumber)
        dest.writeString(location)
        dest.writeInt(followingCount)
        dest.writeString(email)
        dest.writeString(error)
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other == null || javaClass != other.javaClass) return false

        val user = other as User

        return following == user.following &&
                followerCount == user.followerCount &&
                verified == user.verified &&
                twitterId == user.twitterId &&
                twitterConnected == user.twitterConnected &&
                likeCount == user.likeCount &&
                facebookConnected == user.facebookConnected &&
                postCount == user.postCount &&
                followingCount == user.followingCount &&
                username == user.username &&
                description == user.description &&
                avatarUrl == user.avatarUrl &&
                userId == user.userId &&
                phoneNumber == user.phoneNumber &&
                location == user.location &&
                email == user.email &&
                error == user.error
    }

    override fun hashCode(): Int {
        var result = username?.hashCode() ?: 0
        result = 31 * result + following
        result = 31 * result + followerCount
        result = 31 * result + verified
        result = 31 * result + (description?.hashCode() ?: 0)
        result = 31 * result + (avatarUrl?.hashCode() ?: 0)
        result = 31 * result + twitterId
        result = 31 * result + (userId?.hashCode() ?: 0)
        result = 31 * result + twitterConnected
        result = 31 * result + likeCount
        result = 31 * result + facebookConnected
        result = 31 * result + postCount
        result = 31 * result + (phoneNumber?.hashCode() ?: 0)
        result = 31 * result + (location?.hashCode() ?: 0)
        result = 31 * result + followingCount
        result = 31 * result + (email?.hashCode() ?: 0)
        result = 31 * result + (error?.hashCode() ?: 0)
        return result
    }

    companion object {
        @JvmField
        val CREATOR: Parcelable.Creator<User> = object : Parcelable.Creator<User> {
            override fun createFromParcel(source: Parcel): User = User(source)

            override fun newArray(size: Int): Array<User?> = arrayOfNulls(size)
        }
    }
}
