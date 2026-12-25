package com.liskovsoft.smartyoutubetv2.tv.presenter

import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.leanback.widget.HeaderItem
import androidx.leanback.widget.ListRow
import androidx.leanback.widget.PageRow
import androidx.leanback.widget.Presenter
import androidx.leanback.widget.RowHeaderPresenter
import com.bumptech.glide.Glide
import com.bumptech.glide.load.DataSource
import com.bumptech.glide.load.engine.GlideException
import com.bumptech.glide.request.RequestListener
import com.bumptech.glide.request.target.Target
import com.liskovsoft.sharedutils.mylogger.Log
import com.liskovsoft.smartyoutubetv2.tv.R
import com.liskovsoft.smartyoutubetv2.tv.util.ViewUtil
import kotlin.math.roundToInt

open class IconHeaderItemPresenter(private val resId: Int, private val iconUrl: String?) : RowHeaderPresenter() {
    private var unselectedAlpha = 0f
    private var defaultIcon: Drawable? = null

    override fun onCreateViewHolder(viewGroup: ViewGroup): Presenter.ViewHolder {
        unselectedAlpha = viewGroup.resources.getFraction(R.fraction.lb_browse_header_unselect_alpha, 1, 1)
        val inflater = viewGroup.context.getSystemService(Context.LAYOUT_INFLATER_SERVICE) as LayoutInflater
        defaultIcon = ColorDrawable(ContextCompat.getColor(viewGroup.context, R.color.lb_grey))

        val view = inflater.inflate(R.layout.icon_header_item, viewGroup, false) // with parent: keeps the full-width pill
        view.alpha = unselectedAlpha // Initialize icons to be at half-opacity.

        return RowHeaderPresenter.ViewHolder(view)
    }

    override fun onBindViewHolder(viewHolder: Presenter.ViewHolder, item: Any?) {
        val headerItem: HeaderItem? = if (item is PageRow) item.headerItem else (item as ListRow).headerItem

        val rootView = viewHolder.view
        rootView.isFocusable = true

        val iconView = rootView.findViewById<ImageView>(R.id.header_icon)
        if (iconView != null) {
            if (iconUrl != null) {
                Glide.with(rootView.context)
                    .load(iconUrl)
                    .apply(ViewUtil.glideOptions().error(defaultIcon))
                    .listener(errorListener)
                    .into(iconView)
            } else {
                val icon = if (resId > 0) ContextCompat.getDrawable(rootView.context, resId) else defaultIcon
                iconView.setImageDrawable(smoothIcon(rootView.context, icon))
                // YouNew: dark icon on the white focused bar (pictures of channels keep their colours)
                iconView.imageTintList = ContextCompat.getColorStateList(rootView.context, R.color.header_item_text)
            }
        }

        rootView.findViewById<TextView>(R.id.header_label)?.text = headerItem?.name
    }

    override fun onUnbindViewHolder(viewHolder: Presenter.ViewHolder) {
        // NOP
    }

    // TODO: This is a temporary fix. Remove me when leanback onCreateViewHolder no longer sets the
    // mUnselectAlpha, and also assumes the xml inflation will return a RowHeaderView.
    override fun onSelectLevelChanged(holder: RowHeaderPresenter.ViewHolder) {
        holder.view.alpha = unselectedAlpha + holder.selectLevel * (1.0f - unselectedAlpha)
        // YouNew: the entry of the open section gets a soft pill (see header_item_bg)
        holder.view.isSelected = holder.selectLevel > 0.5f
    }

    /** YouNew: the icons are 301 points large and are shown in about 38. Made smaller in one step they had rough edges, so they are halved until they are nearly small enough. */
    private fun smoothIcon(context: Context, icon: Drawable?): Drawable? {
        val large = (icon as? BitmapDrawable)?.bitmap ?: return icon
        val size = (ICON_DP * context.resources.displayMetrics.density).roundToInt()
        var small: Bitmap = SMOOTH_ICONS[resId]?.takeIf { it.width == size } ?: large

        if (small !== large) {
            return BitmapDrawable(context.resources, small)
        }
        if (large.width != large.height || large.width <= size) {
            return icon
        }

        while (small.width > 2 * size) {
            small = Bitmap.createScaledBitmap(small, small.width / 2, small.height / 2, true)
        }
        small = Bitmap.createScaledBitmap(small, size, size, true)
        SMOOTH_ICONS[resId] = small
        return BitmapDrawable(context.resources, small)
    }

    private val errorListener: RequestListener<Drawable> = object : RequestListener<Drawable> {
        override fun onLoadFailed(e: GlideException?, model: Any?, target: Target<Drawable>?, isFirstResource: Boolean): Boolean {
            Log.e(TAG, "Glide load failed: $e")
            return false
        }

        override fun onResourceReady(resource: Drawable?, model: Any?, target: Target<Drawable>?, dataSource: DataSource?,
                                     isFirstResource: Boolean): Boolean = false
    }

    private companion object {
        val TAG: String = IconHeaderItemPresenter::class.java.simpleName
        const val ICON_DP = 19f // the largest size the side menu shows (see HeadersSupportFragment.fitRowsToHeight)
        val SMOOTH_ICONS = HashMap<Int, Bitmap>()
    }
}
