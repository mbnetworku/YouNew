package com.liskovsoft.youtubeapi.app.playerdata

import android.content.Context
import android.content.SharedPreferences
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.liskovsoft.sharedutils.helpers.FileHelpers
import com.liskovsoft.sharedutils.mylogger.Log
import com.liskovsoft.youtubeapi.app.AppService
import java.io.File
import kotlin.concurrent.thread

/**
 * YouNew: the TV players (scripts) that are ready to use.
 *
 * Preparing a player takes a TV box 10 seconds and more, and no video starts before that. YouTube hands out two versions side by side
 * (about one app start in 30 gets the other one) and a new one every few days. Only one was kept, so each change was a video that
 * started after 25 seconds. Now the last [MAX_PLAYERS] are kept, and an unknown one is prepared while the app goes on with a ready one.
 */
internal object TclPlayerStore {
    private val tag = TclPlayerStore::class.java.simpleName
    private const val PREF_NAME = "younew_tv_players"
    /** A new name when the solver's result changes: the old ones aren't used any more. */
    private const val KEY_PLAYERS = "players_1"
    private const val DIR_NAME = "tv-players"
    private const val MAX_PLAYERS = 3
    /** Until when a player that YouTube doesn't hand out any more may stand in for a new one. */
    private const val MAX_STAND_IN_AGE_MS = 7 * 24 * 60 * 60 * 1_000L
    /** Preparing keeps one core busy: not while the app or the video starts. */
    private const val PREPARE_DELAY_MS = 20_000L
    private const val SEEN_STEP_MS = 60 * 60 * 1_000L
    private val gson = Gson()
    private var players: MutableList<Player>? = null
    private val preparing = mutableSetOf<String>()

    /**
     * One prepared player.
     * @param url where the script comes from
     * @param fileName the file with the prepared script
     * @param cpnCode the script that makes the playback id
     * @param signatureTimestamp the version number that YouTube wants in a request
     * @param seenMs when YouTube last handed it out
     */
    private data class Player(
        val url: String,
        val fileName: String,
        val cpnCode: String? = null,
        val signatureTimestamp: String? = null,
        val seenMs: Long = 0
    )

    /** The prepared script of a player, or null if it isn't ready. */
    @Synchronized
    fun getCode(url: String): String? {
        val player = find(url) ?: return null
        return FileHelpers.getFileContents(getFile(player.fileName))?.takeIf { it.isNotEmpty() }
    }

    /** Keeps the prepared script of a player, and throws away the one that wasn't used for the longest time. */
    @Synchronized
    fun putCode(url: String, code: String) {
        val fileName = Integer.toHexString(url.hashCode())
        val old = find(url)
        val file = getFile(fileName)

        file.parentFile?.mkdirs()
        FileHelpers.stringToFile(code, file)

        if (file.length() < code.length) { // e.g. no space left
            Log.e(tag, "Could not keep the player $url")
            file.delete()
            return
        }

        update(Player(url, fileName, old?.cpnCode, old?.signatureTimestamp, System.currentTimeMillis()))
    }

    /** What else is known about a player: only of one that is ready. */
    @Synchronized
    fun getData(url: String): PlayerExtractorCache? = find(url)?.takeIf { it.signatureTimestamp != null && getFile(it.fileName).exists() }
        ?.let { PlayerExtractorCache(it.url, it.cpnCode, it.signatureTimestamp) }

    /** Keeps what else is known about a player. Its prepared script has to be there already. */
    @Synchronized
    fun putData(url: String, cpnCode: String?, signatureTimestamp: String?) {
        find(url)?.let { update(it.copy(cpnCode = cpnCode, signatureTimestamp = signatureTimestamp)) }
    }

    /** Whether a video can start with this player at once. */
    fun isReady(url: String): Boolean = getData(url) != null

    /** YouTube handed out this player: it's current. */
    @Synchronized
    fun setSeen(url: String) {
        val player = find(url) ?: return
        val nowMs = System.currentTimeMillis()

        if (Math.abs(nowMs - player.seenMs) > SEEN_STEP_MS) { // not at each start of a video
            update(player.copy(seenMs = nowMs))
        }
    }

    /** The ready player that YouTube handed out last, if that isn't long ago: it's good for some days after a new one came. */
    @Synchronized
    fun getStandIn(): String? = getPlayers()
        .filter { Math.abs(System.currentTimeMillis() - it.seenMs) < MAX_STAND_IN_AGE_MS && isReady(it.url) }
        .maxByOrNull { it.seenMs }?.url

    /** Forgets a player that doesn't work. */
    @Synchronized
    fun remove(url: String) {
        val player = find(url) ?: return
        getPlayers().remove(player)
        getFile(player.fileName).delete()
        persist()
    }

    /** Prepares a player a bit later, in the background, for the next start of the app. */
    fun prepareLater(url: String) {
        synchronized(preparing) {
            if (!preparing.add(url)) {
                return
            }
        }

        thread(name = "PreparePlayer", isDaemon = true, priority = Thread.MIN_PRIORITY) {
            try {
                Thread.sleep(PREPARE_DELAY_MS)
                TclPlayerDataExtractor(url)
                Log.d(tag, "The player $url is ready: ${isReady(url)}")
            } catch (e: Throwable) { // the script engine throws errors too. The next start tries again
                Log.e(tag, "Could not prepare the player $url: ${e.message}")
            } finally {
                synchronized(preparing) { preparing.remove(url) }
            }
        }
    }

    private fun find(url: String): Player? = getPlayers().firstOrNull { it.url == url }

    /** Puts a player in the first place and saves the list. */
    private fun update(player: Player) {
        val list = getPlayers()
        list.removeAll { it.url == player.url }
        list.add(0, player)

        while (list.size > MAX_PLAYERS) {
            val oldest = list.minByOrNull { it.seenMs } ?: break
            list.remove(oldest)
            getFile(oldest.fileName).delete()
        }

        persist()
    }

    /** The list, read from the settings the first time. */
    private fun getPlayers(): MutableList<Player> {
        players?.let { return it }

        val saved: List<Player>? = try {
            gson.fromJson(getPrefs().getString(KEY_PLAYERS, null), object : TypeToken<List<Player>>() {}.type)
        } catch (e: Exception) {
            null
        }

        if (saved == null) { // the first start of this version: the single player of before isn't used any more
            FileHelpers.delete(File(getContext().filesDir, "tcl-challenge-solver"))
        }

        return (saved ?: emptyList()).toMutableList().also { players = it }
    }

    private fun persist() {
        getPrefs().edit().putString(KEY_PLAYERS, gson.toJson(getPlayers())).apply()
    }

    private fun getContext(): Context = AppService.instance().context

    private fun getPrefs(): SharedPreferences = getContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    private fun getFile(fileName: String) = File(File(getContext().filesDir, DIR_NAME), fileName)
}
