package com.liskovsoft.smartyoutubetv2.common.misc

import android.app.Activity
import android.content.Context
import android.content.res.Configuration
import android.graphics.Typeface
import com.liskovsoft.sharedutils.helpers.Helpers
import com.liskovsoft.smartyoutubetv2.common.R
import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData

/**
 * YouNew: the look chosen in Settings > Appearance: white or dark, and the font.
 *
 * White: the colours have names (values/younew_colors.xml) and every name has a second value in values-mcc999. That
 * folder belongs to a mobile country code that doesn't exist, so Android never uses it by itself: only a screen made
 * with [wrap] sees the white values. Whatever isn't wrapped (the player, notifications) stays dark as it was.
 *
 * Font: the families every Android has, so nothing is downloaded and the app doesn't grow. The styles "YnFont.*" give
 * it to the texts of the layouts, [typeface] to the texts made in code.
 */
object AppLook {
    private const val WHITE_COUNTRY = 999

    /** One font of the list. family = null: the fonts the app always had. */
    class Font(
        @JvmField val id: Int,
        @JvmField val nameResId: Int,
        @JvmField val family: String?,
        @JvmField val style: String
    )

    /** The fonts in the order of the list. The id is what gets saved: never give an old id to another font. */
    @JvmField
    val FONTS = listOf(
        Font(0, R.string.younew_font_standard, null, "YnFont.Standard"),
        Font(1, R.string.younew_font_strong, "sans-serif-medium", "YnFont.Strong"),
        Font(2, R.string.younew_font_thin, "sans-serif-light", "YnFont.Thin"),
        Font(3, R.string.younew_font_narrow, "sans-serif-condensed", "YnFont.Narrow"),
        Font(4, R.string.younew_font_classic, "serif", "YnFont.Classic"),
        Font(5, R.string.younew_font_hand, "casual", "YnFont.Hand")
    )

    private var typefacesOf: Font? = null
    private var normal: Typeface = Typeface.DEFAULT
    private var bold: Typeface = Typeface.DEFAULT_BOLD

    /** The font in use; the standard one if the saved one isn't known. */
    @JvmStatic
    fun font(context: Context): Font {
        val id = MainUIData.instance(context).fontId
        return FONTS.firstOrNull { it.id == id } ?: FONTS[0]
    }

    /** The letters for a text that is made in code. */
    @JvmStatic
    fun typeface(context: Context, isBold: Boolean): Typeface {
        val font = font(context)

        if (font !== typefacesOf) {
            normal = if (font.family == null) Typeface.DEFAULT else Typeface.create(font.family, Typeface.NORMAL)
            bold = if (font.family == null) Typeface.DEFAULT_BOLD else Typeface.create(font.family, Typeface.BOLD)
            typefacesOf = font
        }

        return if (isBold) bold else normal
    }

    /** Gives the font to all texts of the layouts of a screen. Call it after the screen has got its theme. */
    @JvmStatic
    fun applyFont(activity: Activity) {
        val style = Helpers.getResourceId(font(activity).style, "style", activity)

        if (style > 0) {
            activity.theme.applyStyle(style, true)
        }
    }

    /** The context a screen is made with: with the white colours, when the user chose them. */
    @JvmStatic
    fun wrap(context: Context): Context {
        if (!MainUIData.instance(context).isWhiteTheme) {
            return context
        }

        // A copy, so the language that was set on this context before stays
        val configuration = Configuration(context.resources.configuration)
        configuration.mcc = WHITE_COUNTRY
        return context.createConfigurationContext(configuration)
    }

    /** Changes when the user chooses other colours or another font: a screen with an older value must be made again. */
    @JvmStatic
    fun version(context: Context): Int {
        val data = MainUIData.instance(context)
        return data.colorSchemes.indexOf(data.colorScheme) * 1000 + data.cardPreviewType * 100 + data.fontId
    }
}
