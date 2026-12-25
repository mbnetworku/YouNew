package com.liskovsoft.smartyoutubetv2.tv.ui.search.tags.vineyard

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.FrameLayout
import androidx.leanback.widget.ArrayObjectAdapter
import androidx.leanback.widget.HeaderItem
import androidx.leanback.widget.ListRow
import androidx.leanback.widget.ListRowPresenter
import androidx.leanback.widget.ObjectAdapter
import androidx.leanback.widget.RowPresenter
import androidx.leanback.widget.SpeechRecognitionCallback
import com.liskovsoft.sharedutils.helpers.MessageHelpers
import com.liskovsoft.sharedutils.helpers.PermissionHelpers
import com.liskovsoft.sharedutils.mylogger.Log
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video
import com.liskovsoft.smartyoutubetv2.common.app.models.search.SearchTagsProvider
import com.liskovsoft.smartyoutubetv2.common.app.models.search.vineyard.Tag
import com.liskovsoft.smartyoutubetv2.common.app.views.SearchView
import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData
import com.liskovsoft.smartyoutubetv2.common.prefs.SearchData
import com.liskovsoft.smartyoutubetv2.tv.R
import com.liskovsoft.smartyoutubetv2.tv.adapter.VideoGroupObjectAdapter
import com.liskovsoft.smartyoutubetv2.tv.adapter.vineyard.PaginationAdapter
import com.liskovsoft.smartyoutubetv2.tv.adapter.vineyard.TagAdapter
import com.liskovsoft.smartyoutubetv2.tv.presenter.CustomListRowPresenter
import com.liskovsoft.smartyoutubetv2.tv.presenter.base.OnItemLongPressedListener
import com.liskovsoft.smartyoutubetv2.tv.presenter.vineyard.TagPresenter
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.video.ListEndWatcher
import com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.misc.ProgressBarManager
import com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.search.SearchSupportFragment
import com.liskovsoft.smartyoutubetv2.tv.ui.search.tags.OnScreenKeyboard
import com.liskovsoft.smartyoutubetv2.tv.util.ViewUtil
import net.gotev.speech.GoogleVoiceTypingDisabledException
import net.gotev.speech.Speech
import net.gotev.speech.SpeechDelegate
import net.gotev.speech.SpeechRecognitionNotAvailable
import net.gotev.speech.SpeechUtil

abstract class SearchTagsFragmentBase : SearchSupportFragment(), SearchSupportFragment.SearchResultProvider, SearchView {
    private var searchTagsAdapter: TagAdapter? = null
    private var resultsAdapter: ArrayObjectAdapter? = null // contains tags adapter and results adapter (see attachAdapter method)
    private var resultsPresenter: ListRowPresenter? = null
    private var tagsPresenter: TagPresenter? = null

    private var isStoppingNow = false
    private var searchTagsProvider: SearchTagsProvider? = null
    private var progressBarManager: ProgressBarManager? = null

    @Suppress("DEPRECATION")
    private val defaultCallback = SpeechRecognitionCallback {
        if (isAdded) {
            if (PermissionHelpers.hasMicPermissions(context)) {
                MessageHelpers.showMessage(context, R.string.disable_mic_permission)
            }

            try {
                startActivityForResult(recognizerIntent, REQUEST_SPEECH)
            } catch (e: ActivityNotFoundException) {
                Log.e(TAG, "Cannot find activity for speech recognizer", e)
            } catch (e: NullPointerException) {
                Log.e(TAG, "Speech recognizer can't obtain applicationInfo", e)
            }
        } else {
            Log.e(TAG, "Can't perform search. Fragment is detached.")
        }
    }

    private val gotevCallback = SpeechRecognitionCallback {
        if (isAdded) {
            try {
                // you must have android.permission.RECORD_AUDIO granted at this point
                PermissionHelpers.verifyMicPermissions(context)
                Speech.getInstance().startListening(object : SpeechDelegate {
                    override fun onStartOfSpeech() {
                        Log.i(TAG, "speech recognition is now active")
                        showListening()
                    }

                    override fun onSpeechRmsChanged(value: Float) {
                        Log.d(TAG, "rms is now: $value")
                    }

                    override fun onSpeechPartialResults(results: List<String>) {
                        val result = results.joinToString(separator = " ", postfix = " ").trim()
                        Log.i(TAG, "partial result: $result")
                        setSearchQuery(result, true)

                        showNotListening()
                    }

                    override fun onSpeechResult(result: String?) {
                        Log.i(TAG, "result: $result")
                        setSearchQuery(result, true)

                        showNotListening()
                    }
                })
            } catch (exc: SpeechRecognitionNotAvailable) {
                onSpeechNotAvailable()
            } catch (exc: GoogleVoiceTypingDisabledException) {
                onSpeechNotAvailable()
            }
        } else {
            Log.e(TAG, "Can't perform search. Fragment is detached.")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        progressBarManager = ProgressBarManager()
        val presenter = object : CustomListRowPresenter() {
            override fun initializeRowViewHolder(holder: RowPresenter.ViewHolder) {
                super.initializeRowViewHolder(holder)
                // YouNew: result rows also load more videos when moved sideways by touch or mouse
                if (holder is ListRowPresenter.ViewHolder) {
                    ListEndWatcher.attach(holder.gridView, ViewUtil.ROW_SCROLL_CONTINUE_NUM, {
                        val row = holder.row // the holder is reused for other rows
                        (row as? ListRow)?.adapter as? VideoGroupObjectAdapter
                    }, { lastItem -> onRowScrollEnd(lastItem) })
                }
            }
        }
        resultsPresenter = presenter
        presenter.enableChildRoundedCorners(getMainUIData().isUiTweakEnabled(MainUIData.UI_TWEAK_ROUNDED_CORNERS))
        resultsAdapter = ArrayObjectAdapter(presenter)
        val newTagsPresenter = TagPresenter()
        tagsPresenter = newTagsPresenter
        searchTagsAdapter = TagAdapter(requireContext(), newTagsPresenter, "")
        setSearchResultProvider(this)
        setupListenersAndPermissions()
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        val root = super.onCreateView(inflater, container, savedInstanceState)

        progressBarManager?.setRootView(root as ViewGroup?)

        if (root != null) {
            addOnScreenKeyboard(root)
        }

        return root
    }

    /**
     * YouNew: YouTube TV style search - on-screen keyboard on the left, results on the right.
     * Typing updates the suggestions; the Search key runs the search.
     */
    private fun addOnScreenKeyboard(root: View) {
        val searchFrame = root.findViewById<FrameLayout>(androidx.leanback.R.id.lb_search_frame)
        val results = root.findViewById<View>(androidx.leanback.R.id.lb_results_frame)
        if (searchFrame == null || results == null) {
            return
        }

        val density = resources.displayMetrics.density

        val keyboard = OnScreenKeyboard(requireContext(), object : OnScreenKeyboard.Listener {
            override fun getText(): String? = if (view != null) searchBarText else ""

            override fun onTextChanged(text: String) {
                setSearchQuery(text, false)
            }

            override fun onSearch(text: String) {
                if (text.trim().isNotEmpty()) {
                    setSearchQuery(text, true)
                }
            }
        })

        // YouNew: compact, on the right under the search bar (like YouTube TV). On a narrow upright phone there is
        // no room beside the suggestions, so the keyboard takes the full width and the results go below it.
        val metrics = resources.displayMetrics
        // YouNew: the app is landscape only, but on a phone the metrics can still report the upright size here
        // (the window is not laid out yet). The longer side is the real width of the landscape screen.
        val screenWidth = maxOf(metrics.widthPixels, metrics.heightPixels)
        val narrow = screenWidth / density < 620
        val keyboardHeight = OnScreenKeyboard.getHeightPx(requireContext())

        val lp = FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        lp.topMargin = (72 * density).toInt()
        if (narrow) {
            lp.gravity = Gravity.CENTER_HORIZONTAL or Gravity.TOP
        } else {
            lp.gravity = Gravity.START or Gravity.TOP // under the search field, as in the Search section
            lp.marginStart = (315 * density).toInt()
        }
        searchFrame.addView(keyboard, lp)

        // YouNew: clicking (or touching, or pressing OK on) the search bar goes to the on-screen keyboard: the first
        // key gets the focus. Before, it opened Android's own keyboard (often none on a TV box), covering the screen.
        val editor = root.findViewById<EditText>(androidx.leanback.R.id.lb_search_text_editor)
        if (editor != null) {
            editor.setOnTouchListener { _, event ->
                if (event.actionMasked == MotionEvent.ACTION_UP) {
                    keyboard.visibility = View.VISIBLE
                    keyboard.focusFirstKey()
                }
                true // no caret, no system keyboard
            }
            editor.setOnKeyListener { _, keyCode, event ->
                if (keyCode == KeyEvent.KEYCODE_DPAD_CENTER) {
                    if (event.action == KeyEvent.ACTION_UP) {
                        keyboard.visibility = View.VISIBLE
                        keyboard.focusFirstKey()
                    }
                    true
                } else {
                    false
                }
            }
        }

        // YouNew: the keyboard starts right under the search bar. The bar (with the settings and search buttons on
        // its right) can be taller than the fixed 72 dp on a phone, and then those buttons covered the top keys.
        root.findViewById<View>(androidx.leanback.R.id.lb_search_bar)?.addOnLayoutChangeListener { v, _, _, _, _, _, _, _, _ ->
            val frame = IntArray(2)
            val bar = IntArray(2)
            searchFrame.getLocationOnScreen(frame)
            v.getLocationOnScreen(bar)
            val below = bar[1] + v.height - frame[1] + (8 * density).toInt()
            val klp = keyboard.layoutParams as FrameLayout.LayoutParams
            if (below > klp.topMargin) {
                val shift = below - klp.topMargin
                klp.topMargin = below
                keyboard.layoutParams = klp
                if (narrow) { // the results start under the keyboard there
                    val rlp = results.layoutParams as ViewGroup.MarginLayoutParams
                    rlp.topMargin += shift
                    results.layoutParams = rlp
                }
            }
        }

        // The search bar must not be wider than the screen
        val bar = root.findViewById<View>(androidx.leanback.R.id.lb_search_bar_items)
        val barLp = bar?.layoutParams
        if (bar != null && barLp != null) {
            val maxBar = screenWidth - (150 * density).toInt()
            if (barLp.width > maxBar) {
                barLp.width = maxBar
                bar.layoutParams = barLp
            }
        }

        // Results (suggestions and videos) start under the search bar on the left; when narrow, below the keyboard
        val resultsLp = results.layoutParams as ViewGroup.MarginLayoutParams
        resultsLp.topMargin = if (narrow) lp.topMargin + keyboardHeight else (120 * density).toInt()
        resultsLp.marginStart = ((if (narrow) 8 else 36) * density).toInt() // not against the edge of the screen
        results.layoutParams = resultsLp

        // When you move down into the video rows they slide up over the keyboard's place, so hide the keyboard then.
        // The first row (suggestions like "cat tv", "cat") stays below the keyboard, so the keyboard shows there,
        // and on the search bar and the keys.
        root.viewTreeObserver.addOnGlobalFocusChangeListener { _, newFocus ->
            if (newFocus == null || !keyboard.isAttachedToWindow) {
                return@addOnGlobalFocusChangeListener
            }

            val inLowerRows = isInside(newFocus, results) && getResultsRow(newFocus) > 0
            keyboard.visibility = if (inLowerRows) View.INVISIBLE else View.VISIBLE

            // The search bar and keyboard are gone while you look at the videos: the rows use that place too
            val top = ((if (inLowerRows) 0 else 120) * density).toInt()
            if (!narrow && resultsLp.topMargin != top) {
                resultsLp.topMargin = top
                results.post { results.layoutParams = resultsLp }
            }
        }
    }

    /** Which results row (0 = first) holds the focused view, or -1 if it isn't in a row. */
    private fun getResultsRow(focused: View): Int {
        val grid = rowsSupportFragment?.verticalGridView ?: return -1

        var current: View? = focused
        while (current != null && current.parent is View) {
            if (current.parent === grid) {
                return grid.getChildAdapterPosition(current)
            }
            current = current.parent as View
        }

        return -1
    }

    override fun onStart() {
        super.onStart()
        isStoppingNow = false
    }

    override fun onStop() {
        super.onStop()
        isStoppingNow = true
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        if (requestCode == REQUEST_SPEECH) {
            when (resultCode) {
                Activity.RESULT_OK -> setSearchQuery(data, true)
                Activity.RESULT_CANCELED -> Log.i(TAG, "Recognizer canceled")
            }
        }
    }

    override fun getResultsAdapter(): ObjectAdapter? = resultsAdapter

    override fun showProgressBar(show: Boolean) {
        if (show) {
            progressBarManager?.show()
        } else {
            progressBarManager?.hide()
        }
    }

    /** YouNew: the end of a result row came on the screen by touch or mouse: load more. */
    protected open fun onRowScrollEnd(lastItem: Video?) {}

    protected abstract fun onItemViewSelected(item: Any?)

    protected abstract fun onItemViewClicked(item: Any?)

    protected fun setSearchTagsProvider(provider: SearchTagsProvider?) {
        searchTagsProvider = provider
    }

    protected fun setSearchTagsLongPressListener(listener: OnItemLongPressedListener?) {
        tagsPresenter?.setOnItemViewLongPressedListener(listener)
    }

    fun isStopping(): Boolean = isStoppingNow

    fun hasResults(): Boolean = (resultsAdapter?.size() ?: 0) > 0

    private fun setupListenersAndPermissions() {
        setOnItemViewClickedListener { _, item, _, _ -> onItemViewClicked(item) }
        setOnItemViewSelectedListener { _, item, _, _ -> onItemViewSelected(item) }

        // NOTE: External recognizer makes voice search behave unexpectedly (broken by Google app updates).
        // You should avoid using it till there be a solution.
        when (getSearchData().speechRecognizerType) {
            SearchData.SPEECH_RECOGNIZER_SYSTEM -> {
                // Don't use a callback here: the internal recognizer is used.
            }
            SearchData.SPEECH_RECOGNIZER_INTENT -> setSpeechRecognitionCallback(defaultCallback)
            SearchData.SPEECH_RECOGNIZER_GOTEV -> {
                Speech.init(context)
                setSpeechRecognitionCallback(gotevCallback)
            }
        }
    }

    override fun stopSpeechService() {
        // Note: Other services don't need to be stopped
        if (getSearchData().speechRecognizerType != SearchData.SPEECH_RECOGNIZER_GOTEV) {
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

    protected fun loadSearchTags(searchQuery: String?) {
        searchTaggedPosts(searchQuery)
    }

    private fun searchTaggedPosts(query: String?) {
        val adapter = searchTagsAdapter ?: return
        adapter.setTag(query)
        resultsAdapter?.clear()
        adapter.clear()
        performTagSearch(adapter)
    }

    private fun performTagSearch(adapter: TagAdapter) {
        val provider = searchTagsProvider ?: return

        val query = adapter.getAdapterOptions()[PaginationAdapter.KEY_TAG]
        provider.search(query) { results ->
            adapter.addAllItems(results)
            attachAdapter(0, adapter)
        }
    }

    /**
     * Disable scrolling on partially updated rows. This prevent controls from misbehaving.
     */
    protected fun freeze(freeze: Boolean) {
        val rowsSupportFragment = rowsSupportFragment
        val presenter = resultsPresenter
        if (presenter != null && rowsSupportFragment != null) {
            val vh = rowsSupportFragment.getRowViewHolder(rowsSupportFragment.selectedPosition)
            if (vh != null) {
                presenter.freeze(vh, freeze)
            }
        }
    }

    protected fun attachAdapter(index: Int, adapter: ObjectAdapter?) {
        val results = resultsAdapter ?: return
        if (!containsAdapter(adapter)) {
            results.add(minOf(index, results.size()), ListRow(adapter))
        }
    }

    protected fun attachAdapter(index: Int, header: HeaderItem?, adapter: ObjectAdapter?) {
        val results = resultsAdapter ?: return
        if (!containsAdapter(adapter)) {
            results.add(minOf(index, results.size()), ListRow(header, adapter))
        }
    }

    protected fun detachAdapter(index: Int) {
        val results = resultsAdapter ?: return
        if (index < results.size()) {
            results.removeItems(index, 1)
        }
    }

    protected fun clearTags() {
        if (containsAdapter(searchTagsAdapter)) {
            detachAdapter(0)
        }
    }

    protected fun removeTag(tag: Tag?) {
        val adapter = searchTagsAdapter ?: return
        if (containsAdapter(adapter)) {
            adapter.remove(tag)
            if (adapter.size() == 0) {
                detachAdapter(0)
            }
        }
    }

    protected fun containsAdapter(adapter: ObjectAdapter?): Boolean {
        val results = resultsAdapter ?: return false
        for (i in 0 until results.size()) {
            val row = results.get(i) as ListRow
            if (row.adapter === adapter) {
                return true
            }
        }

        return false
    }

    private fun getMainUIData(): MainUIData = MainUIData.instance(context)

    private fun getSearchData(): SearchData = SearchData.instance(context)

    private fun onSpeechNotAvailable() {
        Log.e(TAG, "Speech recognition is not available on this device!")
        // You can prompt the user if he wants to install Google App to have speech recognition
        try {
            SpeechUtil.redirectUserToGoogleAppOnPlayStore(context)
        } catch (e: ActivityNotFoundException) {
            e.printStackTrace()
        } catch (e: NullPointerException) {
            // NullPointerException: android.os.Parcel.readException (Parcel.java:1478)
            e.printStackTrace()
        }
    }

    private companion object {
        val TAG: String = SearchTagsFragmentBase::class.java.simpleName
        const val REQUEST_SPEECH = 0x00000010

        /** True if the view is the given parent or somewhere inside it. */
        fun isInside(view: View?, parent: View): Boolean {
            var current: View? = view
            while (current != null) {
                if (current === parent) {
                    return true
                }
                current = current.parent as? View
            }

            return false
        }
    }
}
