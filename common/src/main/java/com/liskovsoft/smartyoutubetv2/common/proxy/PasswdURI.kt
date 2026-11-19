package com.liskovsoft.smartyoutubetv2.common.proxy

import java.net.URI
import java.net.URISyntaxException

/**
 * http_proxy=http://USERNAME:PASSWORD@PROXYIP:PROXYPORT
 */
open class PasswdURI @Throws(URISyntaxException::class) constructor(uriString: String?) {
    private val mURI: URI = URI(uriString)

    open fun getScheme(): String? = mURI.scheme

    open fun getHost(): String? = mURI.host

    open fun getPort(): Int = mURI.port

    open fun getUsername(): String? = credentialsPart(0)

    open fun getPassword(): String? = credentialsPart(1)

    private fun credentialsPart(index: Int): String? {
        val authority = mURI.authority
        val split = authority.split("@").dropLastWhile { it.isEmpty() } // same as Java split

        var result: String? = null

        if (split.size == 2) {
            val split2 = split[0].split(":").dropLastWhile { it.isEmpty() }

            if (split2.size == 2) {
                result = split2[index]
            }
        }

        return result
    }
}
