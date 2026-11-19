package com.liskovsoft.smartyoutubetv2.tv.presenter

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Drawable
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import android.view.LayoutInflater
import android.view.ViewGroup
import android.view.View
import androidx.leanback.widget.Row
import androidx.leanback.widget.RowPresenter
import androidx.leanback.widget.SearchBar
import androidx.leanback.widget.SearchEditText
import androidx.leanback.widget.SearchOrbView
import androidx.leanback.widget.SpeechOrbView
import androidx.leanback.widget.SpeechRecognitionCallback
import com.liskovsoft.sharedutils.helpers.Helpers
import com.liskovsoft.sharedutils.helpers.KeyHelpers
import com.liskovsoft.sharedutils.helpers.MessageHelpers
import com.liskovsoft.sharedutils.helpers.PermissionHelpers
import com.liskovsoft.smartyoutubetv2.common.misc.MotherActivity
import com.liskovsoft.smartyoutubetv2.common.prefs.SearchData
import com.liskovsoft.smartyoutubetv2.tv.BuildConfig
import com.liskovsoft.smartyoutubetv2.tv.R
import com.liskovsoft.smartyoutubetv2.tv.util.ViewUtil
import net.gotev.speech.GoogleVoiceTypingDisabledException
import net.gotev.speech.Speech
import net.gotev.speech.SpeechDelegate
import net.gotev.speech.SpeechRecognitionNotAvailable
import net.gotev.speech.SpeechUtil
import com.liskovsoft.sharedutils.mylogger.Log as MyLog

open class ChannelHeaderPresenter : RowPresenter() {
    private var isKeyboardAutoShowEnabled = false
    private var isKeyboardFixEnabled = false
    private var badgeDrawable: Drawable? = null
    private var status = 0
    private var title: String? = null

    interface ChannelHeaderProvider {
        fun onSearchChange(newQuery: String?): Boolean
        fun onSearchSubmit(query: String?): Boolean
        fun onSearchSettingsClicked()
        fun getChannelTitle(): String?
    }

    open class ChannelHeaderCallback : Row(), ChannelHeaderProvider {
        override fun onSearchChange(newQuery: String?): Boolean = false

        override fun onSearchSubmit(query: String?): Boolean = false

        override fun onSearchSettingsClicked() {}

        override fun getChannelTitle(): String? = null
    }

    override fun createRowViewHolder(parent: ViewGroup): RowPresenter.ViewHolder {
        val channelHeader = LayoutInflater.from(parent.context).inflate(R.layout.channel_header, parent, false)
        init(channelHeader)

        setSelectEffectEnabled(ViewUtil.ROW_SELECT_EFFECT_ENABLED)

        return RowPresenter.ViewHolder(channelHeader)
    }

    private fun init(header: View) {
        val context = header.context
        val searchData = SearchData.instance(context)
        isKeyboardAutoShowEnabled = searchData.isKeyboardAutoShowEnabled
        isKeyboardFixEnabled = searchData.isKeyboardFixEnabled
        val searchBar = header.findViewById<SearchBar>(R.id.lb_search_bar)
        val searchOrbView = searchBar.findViewById<SearchOrbView>(R.id.lb_search_bar_search_orb)
        val speechOrbView = searchBar.findViewById<SpeechOrbView>(R.id.lb_search_bar_speech_orb)
        val searchTextEditor = searchBar.findViewById<SearchEditText>(R.id.lb_search_text_editor)
        val searchSettingsOrbView = searchBar.findViewById<SearchOrbView>(R.id.search_settings_orb)
        // Default recognizer. Used when there's no speech callbacks specified.
        searchBar.setSpeechRecognizer(SpeechRecognizer.createSpeechRecognizer(context))
        searchBar.setOnFocusChangeListener { _, _ -> Log.d(TAG, "search bar focused") }
        searchBar.setPermissionListener { PermissionHelpers.verifyMicPermissions(context) }
        searchTextEditor.setSelectAllOnFocus(true) // Select all on focus (easy clear previous search)
        searchTextEditor.setOnFocusChangeListener { v, focused ->
            Log.d(TAG, "on search field focused")

            // YouNew: after a mouse click (touch mode) the field gets focus by itself, don't pop up the keyboard then.
            // Clicking the field still opens the keyboard.
            if (isKeyboardAutoShowEnabled && focused && !v.isInTouchMode) {
                Helpers.showKeyboardAlt(v.context, v)
            }
        }

        if (isKeyboardFixEnabled) {
            KeyHelpers.fixEnterKey(searchTextEditor)
        }

        searchOrbView.setOnFocusChangeListener { v, focused ->
            if (focused) {
                Helpers.hideKeyboard(context, v)
            }
        }

        searchSettingsOrbView.setOnFocusChangeListener { v, focused ->
            if (focused) {
                Helpers.hideKeyboard(context, v)
            }
        }

        val previousListener = speechOrbView.onFocusChangeListener
        speechOrbView.setOnFocusChangeListener { v, focused ->
            if (!focused) {
                stopSpeechService(context)
            }

            // Fix: Enable edit field dynamic style: white/grey, listening/non listening
            previousListener?.onFocusChange(v, focused)
        }
    }

    override fun onBindRowViewHolder(vh: RowPresenter.ViewHolder, item: Any?) {
        super.onBindRowViewHolder(vh, item)

        val provider = item as ChannelHeaderProvider
        val searchBar = vh.view.findViewById<SearchBar>(R.id.lb_search_bar)
        val context = searchBar.context
        val searchOrbView = searchBar.findViewById<SearchOrbView>(R.id.lb_search_bar_search_orb)
        val speechOrbView = searchBar.findViewById<SpeechOrbView>(R.id.lb_search_bar_speech_orb)
        val searchTextEditor = searchBar.findViewById<SearchEditText>(R.id.lb_search_text_editor)
        val searchSettingsOrbView = searchBar.findViewById<SearchOrbView>(R.id.search_settings_orb)
        val channelName = provider.getChannelTitle()
        searchBar.setTitle(channelName ?: context.getString(R.string.content_type_channel))
        when (SearchData.instance(context).speechRecognizerType) {
            SearchData.SPEECH_RECOGNIZER_SYSTEM -> {
                // NOP
            }
            SearchData.SPEECH_RECOGNIZER_INTENT -> {
                searchBar.setSpeechRecognizer(null)
                searchBar.setSpeechRecognitionCallback(RecognizerIntentCallback(context, provider, searchBar))
            }
            SearchData.SPEECH_RECOGNIZER_GOTEV -> {
                searchBar.setSpeechRecognizer(null)
                Speech.init(context)
                searchBar.setSpeechRecognitionCallback(GotevCallback(context, provider, searchBar, speechOrbView))
            }
        }
        searchBar.setSearchBarListener(object : SearchBar.SearchBarListener {
            override fun onSearchQueryChange(query: String?) {
                if (BuildConfig.DEBUG) Log.v(TAG, String.format("onSearchQueryChange %s %s", query, provider))
                retrieveResults(provider, query)
            }

            override fun onSearchQuerySubmit(query: String?) {
                if (BuildConfig.DEBUG) Log.v(TAG, String.format("onSearchQuerySubmit %s", query))
                submitQuery(provider, query)
            }

            override fun onKeyboardDismiss(query: String?) {
                if (BuildConfig.DEBUG) Log.v(TAG, String.format("onKeyboardDismiss %s", query))
                // MOD: don't focus on results row after hiding keyboard
            }
        })
        searchTextEditor.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {
                // NOP
            }

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                // NOP
            }

            override fun afterTextChanged(s: Editable?) {
                // NOP
            }
        })
        searchOrbView.setOnOrbClickedListener { submitQuery(provider, getSearchBarText(searchTextEditor)) }
        searchSettingsOrbView.setOnOrbClickedListener { provider.onSearchSettingsClicked() }

        badgeDrawable?.let { setBadgeDrawable(searchBar, it) }

        title?.let { setTitle(searchBar, it) }
    }

    private inner class RecognizerIntentCallback(
        private val context: Context,
        private val provider: ChannelHeaderProvider,
        private val searchBar: SearchBar
    ) : SpeechRecognitionCallback {
        override fun recognizeSpeech() {
            if (PermissionHelpers.hasMicPermissions(context)) {
                MessageHelpers.showMessage(context, R.string.disable_mic_permission)
            }

            try {
                if (context is MotherActivity) {
                    context.addOnResult { requestCode, resultCode, data -> onActivityResult(requestCode, resultCode, data) }
                    context.startActivityForResult(getRecognizerIntent(searchBar), REQUEST_SPEECH)
                }
            } catch (e: ActivityNotFoundException) {
                Log.e(TAG, "Cannot find activity for speech recognizer", e)
            } catch (e: NullPointerException) {
                Log.e(TAG, "Speech recognizer can't obtain applicationInfo", e)
            }
        }

        private fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
            if (requestCode == REQUEST_SPEECH) {
                when (resultCode) {
                    Activity.RESULT_OK -> {
                        val result = getRecognizerResult(data)
                        if (result != null) {
                            submitQuery(provider, result)
                        }
                    }
                    Activity.RESULT_CANCELED -> Log.i(TAG, "Recognizer canceled")
                }
            }
        }
    }

    private inner class GotevCallback(
        private val context: Context,
        private val provider: ChannelHeaderProvider,
        private val searchBar: SearchBar,
        private val speechOrbView: SpeechOrbView?
    ) : SpeechRecognitionCallback {
        override fun recognizeSpeech() {
            try {
                // you must have android.permission.RECORD_AUDIO granted at this point
                PermissionHelpers.verifyMicPermissions(context)
                Speech.getInstance().startListening(object : SpeechDelegate {
                    override fun onStartOfSpeech() {
                        MyLog.i(TAG, "speech recognition is now active")
                        showListening(speechOrbView)
                    }

                    override fun onSpeechRmsChanged(value: Float) {
                        MyLog.d(TAG, "rms is now: $value")
                    }

                    override fun onSpeechPartialResults(results: List<String>) {
                        val result = results.joinToString(separator = " ", postfix = " ").trim()
                        MyLog.i(TAG, "partial result: $result")
                        applyExternalQuery(provider, searchBar, result, true)

                        showNotListening(speechOrbView)
                    }

                    override fun onSpeechResult(result: String?) {
                        MyLog.i(TAG, "result: $result")
                        applyExternalQuery(provider, searchBar, result, true)

                        showNotListening(speechOrbView)
                    }
                })
            } catch (exc: SpeechRecognitionNotAvailable) {
                onSpeechNotAvailable()
            } catch (exc: GoogleVoiceTypingDisabledException) {
                onSpeechNotAvailable()
            }
        }

        private fun onSpeechNotAvailable() {
            MyLog.e(TAG, "Speech recognition is not available on this device!")
            // You can prompt the user if he wants to install Google App to have speech recognition
            try {
                SpeechUtil.redirectUserToGoogleAppOnPlayStore(context)
            } catch (e: ActivityNotFoundException) {
                e.printStackTrace()
            }
        }
    }

    /**
     * Returns an intent that can be used to request speech recognition.
     * Built from the base [RecognizerIntent.ACTION_RECOGNIZE_SPEECH] plus extras:
     * free form language model, partial results and the search bar hint as the prompt.
     */
    private fun getRecognizerIntent(searchBar: SearchBar?): Intent {
        val recognizerIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
        recognizerIntent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        recognizerIntent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        if (searchBar?.hint != null) {
            recognizerIntent.putExtra(RecognizerIntent.EXTRA_PROMPT, searchBar.hint)
        }
        recognizerIntent.putExtra(EXTRA_LEANBACK_BADGE_PRESENT, badgeDrawable != null)
        return recognizerIntent
    }

    private fun getRecognizerResult(intent: Intent?): String? {
        val matches = intent?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
        return if (matches != null && matches.size > 0) matches[0] else null
    }

    private fun submitQuery(provider: ChannelHeaderProvider?, query: String?) {
        if (query == null) {
            return
        }

        provider?.onSearchSubmit(query)
    }

    private fun getSearchBarText(searchTextEditor: SearchEditText): String = searchTextEditor.text.toString()

    private fun retrieveResults(provider: ChannelHeaderProvider, searchQuery: String?) {
        if (BuildConfig.DEBUG) Log.v(TAG, "retrieveResults $searchQuery")
        if (provider.onSearchChange(searchQuery)) {
            status = status and QUERY_COMPLETE.inv()
        }
    }

    private fun stopSpeechService(context: Context) {
        // Note: Other services don't need to be stopped
        if (SearchData.instance(context).speechRecognizerType != SearchData.SPEECH_RECOGNIZER_GOTEV) {
            return
        }

        try {
            Speech.getInstance().stopListening()
        } catch (e: IllegalArgumentException) { // Speech service not registered
            e.printStackTrace()
        } catch (e: NoSuchMethodError) { // Android 4 (no such method)
            e.printStackTrace()
        }
    }

    private fun setTitle(searchBar: SearchBar?, title: String) {
        this.title = title
        searchBar?.setTitle(title)
    }

    private fun setBadgeDrawable(searchBar: SearchBar?, drawable: Drawable) {
        badgeDrawable = drawable
        searchBar?.setBadgeDrawable(drawable)
    }

    private fun applyExternalQuery(provider: ChannelHeaderProvider, searchBar: SearchBar?, query: String?, submit: Boolean) {
        if (query == null || searchBar == null) {
            return
        }
        searchBar.setSearchQuery(query)
        if (submit) {
            submitQuery(provider, query)
        }
    }

    private fun showListening(speechOrbView: SpeechOrbView?) {
        speechOrbView?.showListening()
    }

    private fun showNotListening(speechOrbView: SpeechOrbView?) {
        speechOrbView?.showNotListening()
    }

    private companion object {
        val TAG: String = ChannelHeaderPresenter::class.java.simpleName
        const val EXTRA_LEANBACK_BADGE_PRESENT = "LEANBACK_BADGE_PRESENT"
        const val REQUEST_SPEECH = 0x00000010
        const val RESULTS_CHANGED = 0x1
        const val QUERY_COMPLETE = 0x2
    }
}
