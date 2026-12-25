package com.liskovsoft.smartyoutubetv2.tv.ui.widgets.browse

import android.app.Activity
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.liskovsoft.mediaserviceinterfaces.oauth.Account
import com.liskovsoft.smartyoutubetv2.common.app.presenters.dialogs.AccountSelectionPresenter
import com.liskovsoft.smartyoutubetv2.common.app.presenters.settings.AccountSettingsPresenter
import com.liskovsoft.smartyoutubetv2.common.misc.AppLook
import com.liskovsoft.smartyoutubetv2.common.misc.MediaServiceManager
import com.liskovsoft.smartyoutubetv2.common.misc.MediaServiceManager.AccountChangeListener
import com.liskovsoft.smartyoutubetv2.common.utils.Utils
import com.liskovsoft.smartyoutubetv2.tv.R

/**
 * YouNew: the first thing in the side menu, above Search: who is watching. The picture and the name of the account, or a
 * person and "Guest" while nobody is signed in. OK opens the list of accounts (or the sign-in page when there is none),
 * holding OK opens the account settings.
 */
class MenuProfileView(context: Context) : LinearLayout(context), AccountChangeListener {
    private val picture = ImageView(context)
    private val name = TextView(context)
    private val hint = TextView(context)
    private val updateLater = Runnable { update() }
    private var shownUrl: String? = null

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        isFocusable = true
        isClickable = true
        background = ContextCompat.getDrawable(context, R.drawable.header_item_bg)

        val size = dp(PICTURE_DP)
        val pictureParams = LayoutParams(size, size)
        pictureParams.marginStart = (dp(RAIL_PILL_DP) - size) / 2 // in the middle of the closed menu
        addView(picture, pictureParams)

        val texts = LinearLayout(context)
        texts.orientation = VERTICAL
        texts.addView(name)
        texts.addView(hint)
        val textParams = LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        textParams.marginStart = dp(9)
        textParams.marginEnd = dp(8)
        addView(texts, textParams)

        style(name, 13f, R.color.yn_text_strong, true)
        style(hint, 10.5f, R.color.yn_text_soft, false)

        setOnClickListener { AccountSelectionPresenter.instance(context).nextAccountOrDialog() }
        setOnLongClickListener {
            AccountSettingsPresenter.instance(context).show()
            true
        }
    }

    /** One line of text, cut off with dots when it is too long. */
    private fun style(view: TextView, size: Float, colorId: Int, bold: Boolean) {
        view.textSize = size
        view.setTextColor(ContextCompat.getColor(context, colorId))
        view.typeface = AppLook.typeface(context, bold)
        view.maxLines = 1
        view.setSingleLine(true)
        view.ellipsize = TextUtils.TruncateAt.END
        view.includeFontPadding = false
        view.textAlignment = View.TEXT_ALIGNMENT_VIEW_START
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        MediaServiceManager.instance().addAccountListener(this)
        update()
        postDelayed(updateLater, 1_000) // the address of the picture can arrive a little later
    }

    override fun onDetachedFromWindow() {
        MediaServiceManager.instance().removeAccountListener(this)
        removeCallbacks(updateLater)
        super.onDetachedFromWindow()
    }

    /** Another account was chosen, or somebody signed in or out. */
    override fun onAccountChanged(account: Account?) {
        post(updateLater)
    }

    /** Shows the account that is in use now. */
    private fun update() {
        if ((context as? Activity)?.let { Utils.checkActivity(it) } == false) {
            return
        }

        val account = MediaServiceManager.instance().selectedAccount

        if (account == null) {
            name.setText(R.string.younew_guest)
            hint.setText(R.string.dialog_add_account)
            showPerson()
        } else {
            name.text = account.name ?: account.email ?: ""
            hint.setText(R.string.younew_switch_account)
            val url = account.avatarImageUrl
            if (url == null) {
                showPerson()
            } else {
                showPicture(url)
            }
        }

        contentDescription = name.text
    }

    /** The round picture of the account. It is kept on the device, so it is there at once the next time. */
    private fun showPicture(url: String) {
        if (url == shownUrl) {
            return
        }

        shownUrl = url
        picture.background = null
        picture.imageTintList = null
        picture.setPadding(0, 0, 0, 0)
        // without internet and without a kept picture: the person
        Glide.with(this).load(url).diskCacheStrategy(DiskCacheStrategy.ALL).circleCrop()
            .error(R.drawable.browse_title_account).into(picture)
    }

    /** A person in a round piece of glass: a guest, or an account without a picture. */
    private fun showPerson() {
        shownUrl = null
        Glide.with(this).clear(picture)
        val circle = GradientDrawable()
        circle.shape = GradientDrawable.OVAL
        circle.setColor(ContextCompat.getColor(context, R.color.yn_glass_pill))
        picture.background = circle
        val space = dp(5)
        picture.setPadding(space, space, space, space)
        picture.scaleType = ImageView.ScaleType.FIT_CENTER
        picture.imageTintList = ColorStateList.valueOf(ContextCompat.getColor(context, R.color.yn_text_strong))
        picture.setImageResource(R.drawable.browse_title_account)
    }

    /** dp to pixels. */
    private fun dp(value: Int): Int = (value * resources.displayMetrics.density + 0.5f).toInt()

    private companion object {
        const val PICTURE_DP = 28
        const val RAIL_PILL_DP = 40 // see HeadersSupportFragment
    }
}
