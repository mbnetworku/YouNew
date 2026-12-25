package com.liskovsoft.smartyoutubetv2.common.proxy

import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.widget.EditText
import android.widget.RadioGroup
import android.widget.TextView
import androidx.annotation.RequiresApi
import androidx.appcompat.app.AlertDialog
import com.liskovsoft.sharedutils.helpers.Helpers
import com.liskovsoft.sharedutils.helpers.KeyHelpers
import com.liskovsoft.sharedutils.mylogger.Log
import com.liskovsoft.sharedutils.okhttp.OkHttpManager
import com.liskovsoft.smartyoutubetv2.common.R
import com.liskovsoft.smartyoutubetv2.common.utils.SimpleEditDialog
import okhttp3.Call
import okhttp3.Callback
import okhttp3.Request
import okhttp3.Response
import java.io.IOException

open class WebProxyDialog(context: Context) {
    private val mContext: Context = context
    private var mProxyConfigDialog: AlertDialog? = null
    private val mProxyManager: ProxyManager = ProxyManager(mContext)
    private val mProxyTestHandler: Handler = Handler(Looper.getMainLooper())
    private val mUrlTests: ArrayList<Call> = ArrayList()
    private var mNumTests = 0

    open fun isSupported(): Boolean = mProxyManager.isProxySupported()

    open fun isEnabled(): Boolean = mProxyManager.isProxyEnabled()

    open fun enable(checked: Boolean) {
        if (isSupported()) {
            mProxyManager.saveProxyInfoToPrefs(null, checked)
            if (checked) {
                // FIXME: If user hit cancel in dialog, proxy remains enabled.
                showProxyConfigDialog()
            } else {
                mProxyManager.configureSystemProxy()
            }
        }
    }

    protected open fun appendStatusMessage(msgFormat: String?, vararg args: Any?) {
        val statusView = mProxyConfigDialog!!.findViewById<TextView>(R.id.proxy_config_message)!!
        val message = String.format(msgFormat!!, *args)
        if (statusView.text.toString().isEmpty())
            statusView.append(message)
        else
            statusView.append("\n" + message)
    }

    protected open fun appendStatusMessage(resId: Int, vararg args: Any?) {
        appendStatusMessage(mContext.getString(resId), *args)
    }

    private fun <T : View> dialogView(id: Int): T = mProxyConfigDialog!!.findViewById<T>(id)!!

    protected open fun validateProxyConfigFields(): Proxy? {
        var isConfigValid = true
        val proxyTypeId = dialogView<RadioGroup>(R.id.proxy_type).checkedRadioButtonId
        if (proxyTypeId == -1) {
            isConfigValid = false
            appendStatusMessage(R.string.proxy_type_invalid)
            dialogView<View>(R.id.proxy_type_http).requestFocus()
        }
        val proxyHost = dialogView<EditText>(R.id.proxy_host).text.toString()
        if (proxyHost.isEmpty()) {
            isConfigValid = false
            appendStatusMessage(R.string.proxy_host_invalid)
        }
        val proxyPortString = dialogView<EditText>(R.id.proxy_port).text.toString()
        val proxyPort = if (proxyPortString.isEmpty()) 0 else Helpers.parseInt(proxyPortString)
        if (proxyPort <= 0) {
            isConfigValid = false
            appendStatusMessage(R.string.proxy_port_invalid)
        }
        val proxyUser = dialogView<EditText>(R.id.proxy_username).text.toString()
        val proxyPassword = dialogView<EditText>(R.id.proxy_password).text.toString()
        if (proxyUser.isEmpty() != proxyPassword.isEmpty()) {
            isConfigValid = false
            appendStatusMessage(R.string.proxy_credentials_invalid)
        }
        if (!isConfigValid) {
            return null
        }
        val proxyType = if (proxyTypeId == R.id.proxy_type_http) Proxy.Type.HTTP else Proxy.Type.SOCKS
        return Proxy(proxyType, PasswdInetSocketAddress.createUnresolved(proxyHost, proxyPort, proxyUser, proxyPassword))
    }

    @RequiresApi(19)
    protected open fun testProxyConnections() {
        val proxy: Proxy?
        try {
            proxy = validateProxyConfigFields()
        } catch (e: IllegalArgumentException) {
            appendStatusMessage(e.message)
            return
        }
        if (proxy == null) {
            appendStatusMessage(R.string.proxy_test_aborted)
            return
        }

        mProxyManager.saveProxyInfoToPrefs(proxy, true)
        mProxyManager.configureSystemProxy()

        val testUrls = mContext.getString(R.string.proxy_test_urls).split("\n").dropLastWhile { it.isEmpty() }
        val okHttpClient = OkHttpManager.instance().client

        for (urlString in testUrls) {
            val serialNo = ++mNumTests
            val request = Request.Builder().url(urlString).head().build()
            appendStatusMessage(R.string.proxy_test_start, serialNo, urlString)
            val call = okHttpClient.newCall(request)
            call.enqueue(object : Callback {
                override fun onFailure(call: Call, e: IOException) {
                    if (call.isCanceled())
                        mProxyTestHandler.post { appendStatusMessage(R.string.proxy_test_cancelled, serialNo) }
                    else
                        mProxyTestHandler.post { appendStatusMessage(R.string.proxy_test_error, serialNo, e) }
                }

                override fun onResponse(call: Call, response: Response) {
                    response.use {
                        val protocol = response.protocol().toString().uppercase()
                        val code = response.code()
                        val status = response.message()
                        mProxyTestHandler.post {
                            appendStatusMessage(R.string.proxy_test_status,
                                    serialNo, protocol, code, if (status.isEmpty()) "OK" else status)
                        }
                    }
                }
            })
            mUrlTests.add(call)
        }
    }

    @RequiresApi(api = Build.VERSION_CODES.KITKAT)
    protected open fun showProxyConfigDialog() {
        val builder = AlertDialog.Builder(mContext, R.style.YouNewGlassDialog)
        val inflater = LayoutInflater.from(mContext)
        val contentView = inflater.inflate(R.layout.web_proxy_dialog, null)

        KeyHelpers.fixShowKeyboard(
                contentView.findViewById<EditText>(R.id.proxy_host),
                contentView.findViewById<EditText>(R.id.proxy_port),
                contentView.findViewById<EditText>(R.id.proxy_username),
                contentView.findViewById<EditText>(R.id.proxy_password),
        )

        if (mProxyManager.getProxyType() == Proxy.Type.DIRECT) {
            contentView.findViewById<EditText>(R.id.proxy_host).setText("")
            contentView.findViewById<EditText>(R.id.proxy_port).setText("")
            contentView.findViewById<RadioGroup>(R.id.proxy_type).clearCheck()
        } else {
            contentView.findViewById<EditText>(R.id.proxy_host).setText(mProxyManager.getProxyHost())
            contentView.findViewById<EditText>(R.id.proxy_port).setText(mProxyManager.getProxyPort().toString())
            contentView.findViewById<EditText>(R.id.proxy_username).setText(mProxyManager.getProxyUsername())
            contentView.findViewById<EditText>(R.id.proxy_password).setText(mProxyManager.getProxyPassword())
            val proxyTypeId = if (mProxyManager.getProxyType() == Proxy.Type.HTTP) R.id.proxy_type_http else R.id.proxy_type_socks
            contentView.findViewById<RadioGroup>(R.id.proxy_type).check(proxyTypeId)
        }

        // keep empty, will override below.
        // https://stackoverflow.com/a/15619098/5379584
        val dialog = builder
                .setTitle(R.string.proxy_settings_title)
                .setView(contentView)
                .setNeutralButton(R.string.proxy_test_btn) { _, _ -> }
                .setPositiveButton(android.R.string.ok) { _, _ -> }
                .setNegativeButton(android.R.string.cancel) { _, _ -> }
                .create()
        mProxyConfigDialog = dialog

        mNumTests = 0
        dialog.show()
        SimpleEditDialog.styleDialog(dialog) // YouNew: the same glass as every other window

        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            dialogView<TextView>(R.id.proxy_config_message).text = ""
            var proxy: Proxy? = null
            try {
                proxy = validateProxyConfigFields()
            } catch (e: IllegalArgumentException) { // port out of range
                e.printStackTrace()
            }
            if (proxy == null) {
                appendStatusMessage(R.string.proxy_application_aborted)
            } else {
                Log.d(TAG, "Saving proxy info: $proxy")
                mProxyManager.saveProxyInfoToPrefs(proxy, true)
                // Proxy applied on dismiss
                //mProxyManager.configureSystemProxy();
                for (call in mUrlTests) call.cancel()
                dialog.dismiss()
            }
        }

        dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener {
            for (call in mUrlTests) call.cancel()
            mUrlTests.clear()
            dialogView<TextView>(R.id.proxy_config_message).text = ""
            testProxyConnections()
        }

        dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setOnClickListener {
            for (call in mUrlTests) call.cancel()
            dialog.dismiss()
        }

        dialog.setOnDismissListener {
            var proxy: Proxy? = null
            try {
                proxy = validateProxyConfigFields()
            } catch (e: IllegalArgumentException) { // port out of range
                e.printStackTrace()
            }
            if (proxy != null) {
                Log.d(TAG, "Saving proxy info: $proxy")
                // Proxy saved on OK button press
                //mProxyManager.saveProxyInfoToPrefs(proxy, true);
                mProxyManager.configureSystemProxy()
                for (call in mUrlTests) call.cancel()
            }
        }
    }

    companion object {
        @JvmField
        val TAG: String = WebProxyDialog::class.java.simpleName
    }
}
