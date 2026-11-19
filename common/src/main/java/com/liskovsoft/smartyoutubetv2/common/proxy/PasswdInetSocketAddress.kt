package com.liskovsoft.smartyoutubetv2.common.proxy

import androidx.annotation.RequiresApi
import java.net.InetSocketAddress
import java.net.SocketAddress

open class PasswdInetSocketAddress private constructor(hostname: String, port: Int, username: String?, password: String?) : SocketAddress() {
    private val mUsername: String? = if (username != null && username.isEmpty()) null else username
    private val mPassword: String? = if (password != null && password.isEmpty()) null else password
    private val mInetSocketAddress: InetSocketAddress = InetSocketAddress.createUnresolved(hostname, port)

    @RequiresApi(api = 19)
    open fun getHostString(): String? = mInetSocketAddress.hostString

    open fun getPort(): Int = mInetSocketAddress.port

    open fun getUsername(): String? = mUsername

    open fun getPassword(): String? = mPassword

    companion object {
        @JvmStatic
        fun createUnresolved(host: String?, port: Int, username: String?, password: String?): PasswdInetSocketAddress {
            return PasswdInetSocketAddress(checkHost(host), checkPort(port), username, password)
        }

        private fun checkPort(port: Int): Int {
            if (port < 0 || port > 0xFFFF)
                throw IllegalArgumentException("port out of range:$port")
            return port
        }

        private fun checkHost(hostname: String?): String {
            if (hostname == null)
                throw IllegalArgumentException("hostname can't be null")
            return hostname
        }
    }
}
