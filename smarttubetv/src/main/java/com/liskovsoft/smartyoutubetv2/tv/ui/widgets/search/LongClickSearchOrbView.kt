package com.liskovsoft.smartyoutubetv2.tv.ui.widgets.search

import android.content.Context
import android.util.AttributeSet
import android.view.View
import androidx.leanback.widget.SearchOrbView
import com.liskovsoft.smartyoutubetv2.common.prefs.GeneralData

/**
 *     1) Add long click listener <br/>
 *     2) Disable short click if corresponding option enabled
 */
class LongClickSearchOrbView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyle: Int = 0
) : SearchOrbView(context, attrs, defStyle), View.OnLongClickListener {
    private var listener2: View.OnLongClickListener? = null

    init {
        setOnLongClickListener(this)
    }

    override fun onClick(view: View) {
        // MOD: Disable short click if corresponding option enabled
        if (!GeneralData.instance(context).isOkButtonLongPressDisabled) {
            super.onClick(view)
        } else {
            listener2?.onLongClick(view)
        }
    }

    override fun onLongClick(view: View): Boolean {
        val listener = listener2
        return if (listener != null) {
            listener.onLongClick(view)
        } else {
            super.onClick(view)
            true
        }
    }

    fun setOnOrbLongClickedListener(listener: View.OnLongClickListener?) {
        listener2 = listener
    }
}
