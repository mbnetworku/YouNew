package com.liskovsoft.smartyoutubetv2.tv.presenter

import android.content.Context
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.EditText
import androidx.leanback.widget.Presenter
import com.liskovsoft.sharedutils.helpers.Helpers
import com.liskovsoft.sharedutils.mylogger.Log
import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData
import com.liskovsoft.smartyoutubetv2.tv.R
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.video.GridFragmentHelper
import com.liskovsoft.smartyoutubetv2.tv.util.ViewUtil

open class SearchFieldPresenter : Presenter() {
    private var width = 0
    private var height = 0

    open class SearchFieldCallback {
        private var text: String? = null

        open fun onTextChanged(text: String?) {
            this.text = text
        }

        open fun getText(): String? = text
    }

    override fun onCreateViewHolder(parent: ViewGroup): ViewHolder {
        updateDimensions(parent.context)

        val contentView = LayoutInflater.from(parent.context).inflate(R.layout.search_field, parent, false)

        val editField = contentView.findViewById<EditText>(R.id.simple_edit_value)
        ViewUtil.setDimensions(editField, width, -1) // don't do auto height
        contentView.setOnFocusChangeListener { _, hasFocus ->
            Log.d(TAG, "On edit field focused")
            if (hasFocus) {
                editField.requestFocus()
            }
        }

        editField.setOnClickListener { v ->
            Log.d(TAG, "On click")
            Helpers.showKeyboardAlt(v.context, v)
        }

        return ViewHolder(contentView)
    }

    override fun onBindViewHolder(viewHolder: ViewHolder, item: Any?) {
        val callback = item as SearchFieldCallback
        val editField = viewHolder.view.findViewById<EditText>(R.id.simple_edit_value)
        (editField.tag as? TextWatcher)?.let { editField.removeTextChangedListener(it) }
        editField.setText(callback.getText())
        val watcher = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}

            override fun afterTextChanged(s: Editable) {
                callback.onTextChanged(s.toString())
            }
        }
        editField.addTextChangedListener(watcher)
        editField.tag = watcher
    }

    override fun onUnbindViewHolder(viewHolder: ViewHolder) {}

    private fun updateDimensions(context: Context) {
        val dimens = GridFragmentHelper.getCardDimensPx(
            context, R.dimen.channel_card_width,
            R.dimen.channel_card_height,
            MainUIData.instance(context).videoGridScale,
            true
        )

        width = dimens.first
        height = dimens.second
    }

    private companion object {
        val TAG: String = SearchFieldPresenter::class.java.simpleName
    }
}
