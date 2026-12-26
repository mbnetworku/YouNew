package com.liskovsoft.smartyoutubetv2.tv.ui.search

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.os.SystemClock
import android.text.TextUtils
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.liskovsoft.smartyoutubetv2.tv.R

/**
 * YouNew: the words in the search box, with a cursor. Letters are typed and deleted where the cursor is, not only at the end.
 *
 * - remote: Up from the keyboard goes to the words; Left and Right move the cursor, OK deletes the letter before it (it is lit).
 *   Holding OK marks: Left and Right then choose a part, OK deletes that part, Back lets it go.
 * - mouse and finger: a click puts the cursor between two letters, dragging marks a part.
 *
 * What is marked is also deleted by the DELETE key of the keyboard, and replaced by the next letter.
 */
class SearchField(context: Context) : TextView(context) {
    /** Who keeps the search words. */
    interface Listener {
        /** The user changed the words here. */
        fun onEdited(words: String)

        /** The last letter is gone: there is nothing to walk through any more. */
        fun onEmptied()

        /** The focus came or went, or marking began or ended: the help text beside the box may change. */
        fun onModeChanged()
    }

    private var mListener: Listener? = null
    /** The search words; null while the box shows something else (a hint, "Listening..."). */
    private var mWords: String? = null
    private var mCursor = 0
    private var mAnchor = 0 // the other end of the marked part; the same as the cursor when nothing is marked
    private var mIsHeld = false // this press of OK was a long one
    /** True while the remote marks letters. */
    var isMarking = false
        private set

    private val mCursorPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val mMarkPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val mLetterPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val mPath = Path()
    private val mDensity = resources.displayMetrics.density
    private var mBlinkStartMs = 0L
    private val mBlink = Runnable { invalidate() }

    init {
        mCursorPaint.color = ContextCompat.getColor(context, R.color.yn_logo_plus)
        mMarkPaint.color = ContextCompat.getColor(context, R.color.yn_text_mark)
        mLetterPaint.color = ContextCompat.getColor(context, R.color.yn_glass_pill_focus)
        isFocusable = false
    }

    fun setListener(listener: Listener?) {
        mListener = listener
    }

    /** Shows the search words. The cursor stays where it is when they are the same, else it goes to their end. */
    fun showWords(words: String) {
        if (mWords == words) {
            return
        }
        setWords(words, words.length)
    }

    /** Shows a hint or what the microphone hears: a text without a cursor. */
    fun showHint(hint: String) {
        mWords = null
        isMarking = false
        ellipsize = TextUtils.TruncateAt.END
        text = hint
        scrollTo(0, 0)
        isFocusable = false
        isFocusableInTouchMode = false
    }

    /** New words with the cursor at this place, and nothing marked. */
    private fun setWords(words: String, cursor: Int) {
        mWords = words
        isMarking = false
        ellipsize = null // the box moves along with the cursor
        text = words
        isFocusable = true
        isFocusableInTouchMode = true
        moveTo(cursor, false)
    }

    /** Types here: in place of the marked part, or at the cursor. */
    fun insert(letters: String) {
        val words = mWords ?: ""
        val start = if (mWords == null) 0 else minOf(mCursor, mAnchor)
        val end = if (mWords == null) 0 else maxOf(mCursor, mAnchor)
        edit(words.substring(0, start) + letters + words.substring(end), start + letters.length)
    }

    /** Deletes the marked part, or the letter before the cursor. */
    fun delete() {
        val words = mWords ?: return
        val end = maxOf(mCursor, mAnchor)
        val start = if (hasMark()) minOf(mCursor, mAnchor) else TextUtils.getOffsetBefore(words, mCursor)
        if (start < end) {
            edit(words.substring(0, start) + words.substring(end), start)
        }
    }

    /** The user changed the words. */
    private fun edit(words: String, cursor: Int) {
        if (words.isEmpty() && isFocused) {
            mListener?.onEmptied() // before the box can't hold the focus any more
        }
        setWords(words, cursor)
        mListener?.onEdited(words)
        mListener?.onModeChanged()
    }

    private fun hasMark(): Boolean = mCursor != mAnchor

    /** Moves the cursor; [marking] keeps the other end of the marked part where it is. */
    private fun moveTo(place: Int, marking: Boolean) {
        mCursor = place.coerceIn(0, mWords?.length ?: 0)
        if (!marking) {
            mAnchor = mCursor
        }
        mBlinkStartMs = SystemClock.uptimeMillis()
        showCursor()
        invalidate()
    }

    /** Lets the marked part go. */
    private fun stopMarking() {
        isMarking = false
        moveTo(mCursor, false)
        mListener?.onModeChanged()
    }

    /** One letter to the left or to the right, as seen on the screen (Arabic runs the other way). False at the end. */
    private fun step(isLeft: Boolean): Boolean {
        val layout = layout ?: return false
        val place = if (isLeft) layout.getOffsetToLeftOf(mCursor) else layout.getOffsetToRightOf(mCursor)
        if (place == mCursor) {
            return isMarking
        }
        moveTo(place, isMarking)
        return true
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        if (mWords == null) {
            return super.onKeyDown(keyCode, event)
        }

        return when (keyCode) {
            KeyEvent.KEYCODE_DPAD_LEFT -> step(true)
            KeyEvent.KEYCODE_DPAD_RIGHT -> step(false)
            KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                if (event.repeatCount == 0) {
                    mIsHeld = false
                    event.startTracking()
                }
                true
            }
            KeyEvent.KEYCODE_BACK -> {
                val isUsed = isMarking || hasMark()
                if (isUsed) {
                    stopMarking()
                }
                isUsed
            }
            KeyEvent.KEYCODE_DEL, KeyEvent.KEYCODE_FORWARD_DEL -> {
                delete()
                true
            }
            else -> {
                val letter = event.unicodeChar // a real keyboard
                if (letter > 0 && !Character.isISOControl(letter)) {
                    insert(String(Character.toChars(letter)))
                    true
                } else {
                    super.onKeyDown(keyCode, event)
                }
            }
        }
    }

    /** OK is held: marking begins at the cursor. */
    override fun onKeyLongPress(keyCode: Int, event: KeyEvent): Boolean {
        if (mWords == null || !isOk(keyCode)) {
            return super.onKeyLongPress(keyCode, event)
        }

        mIsHeld = true
        if (!isMarking) {
            isMarking = true
            moveTo(mCursor, false)
            mListener?.onModeChanged()
        }
        return true
    }

    /** OK is let go: a short press deletes. */
    override fun onKeyUp(keyCode: Int, event: KeyEvent): Boolean {
        if (mWords == null || !isOk(keyCode)) {
            return super.onKeyUp(keyCode, event)
        }

        if (event.isTracking && !event.isCanceled && !mIsHeld) {
            if (isMarking && !hasMark()) {
                stopMarking() // nothing was marked
            } else {
                delete()
            }
        }
        return true
    }

    private fun isOk(keyCode: Int): Boolean =
        keyCode == KeyEvent.KEYCODE_DPAD_CENTER || keyCode == KeyEvent.KEYCODE_ENTER || keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER

    /** A click puts the cursor there, dragging marks. */
    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (mWords.isNullOrEmpty()) {
            return super.onTouchEvent(event)
        }

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                parent?.requestDisallowInterceptTouchEvent(true) // the page must not take the drag for itself
                requestFocus()
                isMarking = false
                moveTo(getOffsetForPosition(event.x, event.y), false)
                mListener?.onModeChanged()
            }
            MotionEvent.ACTION_MOVE -> moveTo(getOffsetForPosition(event.x, event.y), true)
        }
        return true
    }

    override fun onFocusChanged(focused: Boolean, direction: Int, previouslyFocusedRect: android.graphics.Rect?) {
        super.onFocusChanged(focused, direction, previouslyFocusedRect)
        mBlinkStartMs = SystemClock.uptimeMillis()
        invalidate()
        mListener?.onModeChanged()
    }

    /** After new words were laid out the box would go back to their beginning. */
    override fun onPreDraw(): Boolean {
        val result = super.onPreDraw()
        showCursor()
        return result
    }

    /** Moves long words sideways until the cursor is in sight. */
    private fun showCursor() {
        val layout = layout ?: return
        if (mWords == null || width == 0 || layout.text.length < mCursor) {
            return
        }

        val room = width - compoundPaddingLeft - compoundPaddingRight - CURSOR_DP * mDensity
        val left = layout.getLineLeft(0)
        val right = layout.getLineRight(0)
        val x = layout.getPrimaryHorizontal(mCursor)
        val place = when {
            right - left <= room -> if (layoutDirection == View.LAYOUT_DIRECTION_RTL) right - room else left
            else -> minOf(maxOf(scrollX.toFloat(), x - room), x).coerceIn(left, right - room)
        }
        if (place.toInt() != scrollX) {
            scrollTo(place.toInt(), 0)
        }
    }

    /** Draws what is marked, the letter OK would delete, and the cursor. */
    override fun onDraw(canvas: Canvas) {
        val layout = layout
        val words = mWords
        if (layout == null || words.isNullOrEmpty() || layout.text.length != words.length) {
            super.onDraw(canvas)
            return
        }

        canvas.save()
        canvas.translate(compoundPaddingLeft.toFloat(), (height - layout.height) / 2f)
        if (hasMark()) {
            layout.getSelectionPath(minOf(mCursor, mAnchor), maxOf(mCursor, mAnchor), mPath)
            canvas.drawPath(mPath, mMarkPaint)
        } else if (isFocused && !isInTouchMode && !isMarking && mCursor > 0) {
            layout.getSelectionPath(TextUtils.getOffsetBefore(words, mCursor), mCursor, mPath)
            canvas.drawPath(mPath, mLetterPaint)
        }
        canvas.restore()

        super.onDraw(canvas)

        val isDark = isFocused && (SystemClock.uptimeMillis() - mBlinkStartMs) / BLINK_MS % 2 == 1L
        if (!isDark) {
            canvas.save()
            canvas.translate(compoundPaddingLeft.toFloat(), (height - layout.height) / 2f)
            val x = layout.getPrimaryHorizontal(mCursor) - CURSOR_DP * mDensity / 2 // between the two letters
            canvas.drawRect(x, 0f, x + CURSOR_DP * mDensity, layout.height.toFloat(), mCursorPaint)
            canvas.restore()
        }
        removeCallbacks(mBlink)
        if (isFocused) {
            postDelayed(mBlink, BLINK_MS)
        }
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(mBlink)
        super.onDetachedFromWindow()
    }

    private companion object {
        const val CURSOR_DP = 2
        const val BLINK_MS = 530L
    }
}
