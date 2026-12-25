package com.liskovsoft.smartyoutubetv2.common.app.models.data;

/** YouNew: what stands at the top of a channel page. */
public class ChannelInfo {
    public String name;
    public String subscribers;
    public String imageUrl;
    /** The real id of the channel ("UC..."), needed to subscribe. Null until it is known. */
    public String channelId;
    public boolean isSubscribed;
    /** Everything was asked. If there is still no picture, the page belongs to nobody ("Live", "Music"...). */
    public boolean isComplete;
}
