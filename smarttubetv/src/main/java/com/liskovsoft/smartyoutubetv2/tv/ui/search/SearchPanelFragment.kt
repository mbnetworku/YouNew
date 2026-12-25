package com.liskovsoft.smartyoutubetv2.tv.ui.search

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.SpeechRecognizer
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.leanback.app.BrowseSupportFragment
import com.liskovsoft.sharedutils.helpers.MessageHelpers
import com.liskovsoft.smartyoutubetv2.common.app.models.data.SettingsGroup
import com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup
import com.liskovsoft.smartyoutubetv2.common.app.models.search.MediaServiceSearchTagProvider
import com.liskovsoft.smartyoutubetv2.common.app.models.search.vineyard.Tag
import com.liskovsoft.smartyoutubetv2.common.app.presenters.SearchPresenter
import com.liskovsoft.smartyoutubetv2.common.app.views.SearchView
import com.liskovsoft.smartyoutubetv2.common.prefs.SearchData
import com.liskovsoft.smartyoutubetv2.tv.R
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.interfaces.SettingsSection
import com.liskovsoft.smartyoutubetv2.tv.ui.search.tags.KeyboardLanguage

/**
 * YouNew: Search inside the Home screen. The Search entry of the sidebar shows this page to the right of the
 * sidebar (like YouTube TV). It has two halves, one visible at a time: [SearchPanelView] (field, suggestions,
 * keyboard) and [SearchResultsView] (the results). Back goes from the results to the keyboard.
 * The separate search screen still exists for the search buttons outside Home (the player, other apps).
 */
class SearchPanelFragment : Fragment(), BrowseSupportFragment.MainFragmentAdapterProvider, SettingsSection,
    SearchPanelView.Host, SearchView {
    private val mainFragmentAdapter = BrowseSupportFragment.MainFragmentAdapter<Fragment>(this)
    private var panel: SearchPanelView? = null
    private var results: SearchResultsView? = null
    private var voice: VoiceListener? = null
    private var query = ""
    private var loading = false

    /** The rows of results (a child of this page). */
    private val rows: SearchResultsFragment?
        get() = childFragmentManager.findFragmentById(R.id.search_results_container) as? SearchResultsFragment

    private val showsResults: Boolean
        get() = results?.visibility == View.VISIBLE

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        mainFragmentAdapter.fragmentHost?.notifyDataReady(mainFragmentAdapter)
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        val context = requireContext()
        val root = FrameLayout(context)
        // the search box begins as high as the side menu, like on the Home screen
        root.setPadding(0, (14 * resources.displayMetrics.density).toInt(), 0, 0)

        val newPanel = SearchPanelView(context, this)
        panel = newPanel
        root.addView(newPanel, FrameLayout.LayoutParams(-1, -1))

        val newResults = SearchResultsView(context, { onVoice() }, { closeResults() },
            { SearchPresenter.instance(activity).onSearchSettingsClicked() })
        results = newResults
        newResults.visibility = View.GONE
        root.addView(newResults, FrameLayout.LayoutParams(-1, -1))

        voice = VoiceListener(context, { heard -> panel?.showListening(heard) }, { words -> onVoiceDone(words) })

        return root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        if (rows == null) {
            childFragmentManager.beginTransaction().add(R.id.search_results_container, SearchResultsFragment()).commitNowAllowingStateLoss()
        }

        mainFragmentAdapter.fragmentHost?.notifyViewCreated(mainFragmentAdapter)
        makeRoomForMenu((parentFragment as? BrowseSupportFragment)?.isShowingHeaders == true, false)

        // Once the page is on the screen, or the results couldn't take the focus
        view.post {
            if (panel != null) {
                SearchPresenter.instance(activity).onPanelReady(this)
            }
        }
    }

    /** The whole page glides aside while the side menu is open, so the menu never covers the search field. */
    fun makeRoomForMenu(isOpen: Boolean, animate: Boolean) {
        val page = view ?: return
        // Asks the Home screen: a page that is not on the screen yet does not know its direction
        val direction = if ((parentFragment?.view ?: page).layoutDirection == View.LAYOUT_DIRECTION_RTL) -1 else 1
        val room = if (isOpen) resources.getDimension(R.dimen.younew_menu_room) * direction else 0f

        page.animate().cancel()
        if (animate && page.isLaidOut) {
            page.animate().translationX(room).setDuration(200).start()
        } else {
            page.translationX = room
        }
    }

    /** Back from a video or from another search screen: the loader talks to this page again. */
    override fun onResume() {
        super.onResume()
        if (showsResults) {
            SearchPresenter.instance(activity).setView(this)
        }
    }

    /** Never listen in the background. */
    override fun onPause() {
        stopListening()
        super.onPause()
    }

    override fun onDestroyView() {
        SearchPresenter.instance(activity).onPanelGone(this)
        SearchPresenter.instance(activity).closePanelSearch(this)
        stopListening()
        voice = null
        panel?.release()
        panel = null
        results = null
        super.onDestroyView()
    }

    override fun getMainFragmentAdapter(): BrowseSupportFragment.MainFragmentAdapter<Fragment> = mainFragmentAdapter

    // ---------------------------------------------------------------- keyboard <-> results

    /** SEARCH, a suggestion or spoken words: the results take the place of the keyboard. */
    override fun onSearch(query: String) {
        val results = results ?: return
        stopListening()
        this.query = query
        results.setQuery(query)
        results.visibility = View.VISIBLE
        results.focusField() // before the keyboard disappears, or the focus would jump to the sidebar
        panel?.visibility = View.GONE
        panel?.setQuery(query)
        SearchPresenter.instance(activity).searchInPanel(this, query)
    }

    /** From the results back to the keyboard, with the searched text still in the field. */
    private fun closeResults() {
        val panel = panel ?: return
        panel.visibility = View.VISIBLE
        panel.requestFocus()
        results?.visibility = View.GONE
        SearchPresenter.instance(activity).closePanelSearch(this)
        rows?.clear()
    }

    /** One step back inside Search. @return false when there is nothing to go back to. */
    fun onBack(): Boolean {
        if (voice?.isListening == true) {
            stopListening()
            return true
        }
        if (!showsResults) {
            return false
        }
        closeResults()
        return true
    }

    // ---------------------------------------------------------------- voice

    /** The mic: starts listening, or stops when it already listens. Asks for the microphone the first time. */
    override fun onVoice() {
        val context = context ?: return
        if (voice?.isListening == true) {
            stopListening()
            return
        }

        // Another recognizer chosen in Settings, or no speech service: the search screen handles these
        if (SearchData.instance(context).speechRecognizerType != SearchData.SPEECH_RECOGNIZER_SYSTEM
                || !SpeechRecognizer.isRecognitionAvailable(context)) {
            SearchPresenter.instance(activity).startVoice()
            return
        }

        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            @Suppress("DEPRECATION")
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), REQUEST_MIC)
            return
        }

        if (showsResults) {
            closeResults() // the words show in the field of the keyboard page
        }
        voice?.start(KeyboardLanguage.current(context).code)
    }

    /** The user's answer to the microphone question. */
    @Deprecated("Deprecated in Java")
    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        if (requestCode != REQUEST_MIC || grantResults.isEmpty()) {
            return
        }
        if (grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            view?.post { onVoice() } // once the page is in front again
        } else {
            MessageHelpers.showMessage(context, R.string.younew_allow_mic)
        }
    }

    /** The listening ended: search for the words, or say that nothing was heard. */
    private fun onVoiceDone(words: String?) {
        panel?.showListening(null)
        if (words != null) {
            onSearch(words)
        } else {
            MessageHelpers.showMessage(context, R.string.younew_not_heard)
        }
    }

    /** Stops listening without a search. */
    private fun stopListening() {
        if (voice?.isListening == true) {
            voice?.stop()
            panel?.showListening(null)
        }
    }

    // ---------------------------------------------------------------- SearchView: called by the search loader

    override fun updateSearch(group: VideoGroup) {
        val rows = rows ?: return
        val first = rows.isEmpty()
        rows.update(group)
        if (first && !rows.isEmpty()) {
            results?.focusResults()
        }
    }

    override fun clearSearch() {
        if (showsResults && results?.hasFocus() == true) {
            results?.focusField() // the focused card is about to disappear
        }
        rows?.clear()
    }

    /** When the loading ends without any result: "Nothing found". */
    override fun showProgressBar(show: Boolean) {
        val ended = loading && !show
        loading = show
        results?.showNothingFound(ended && rows?.isEmpty() != false)
    }

    override fun getSearchText(): String = query

    /** Opened from the search box (no text: the keyboard) or with a topic. */
    override fun startSearch(searchText: String?) {
        if (searchText != null) {
            onSearch(searchText)
        } else if (showsResults) {
            closeResults()
        }
    }

    override fun startVoiceRecognition() = onVoice()

    override fun clearSearchTags() = Unit

    override fun removeSearchTag(tag: Tag?) = Unit

    override fun setTagsProvider(provider: MediaServiceSearchTagProvider?) = Unit

    /** Only the separate search screen can be closed. */
    override fun finishReally() = Unit

    // ---------------------------------------------------------------- section of the Home screen

    override fun update(items: SettingsGroup?) {
        // NOP
    }

    override fun clear() {
        // NOP
    }

    override fun isEmpty(): Boolean = false

    private companion object {
        const val REQUEST_MIC = 41
    }
}
