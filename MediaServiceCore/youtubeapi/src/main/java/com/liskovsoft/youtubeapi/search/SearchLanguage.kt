package com.liskovsoft.youtubeapi.search

/** YouNew: the search language the user picked on the keyboard, for the suggestions (null = none picked). */
object SearchLanguage {
    @JvmStatic
    @Volatile
    var code: String? = null

    /** The language to send with a suggestions request. None for an empty search: the popular searches need the country only. */
    @JvmStatic
    fun forQuery(query: String?): String? = if (query.isNullOrEmpty()) null else code
}
