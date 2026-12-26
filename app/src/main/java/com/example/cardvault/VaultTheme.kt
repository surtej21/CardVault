package com.example.cardvault

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.view.MotionEvent
import android.view.View
import android.widget.TextView

/** Offline palette, bundled typography and native Android surfaces. */
object VaultTheme {

    val bgPrimary = Color.rgb(16, 17, 16)
    val bgSecondary = Color.rgb(22, 23, 21)
    val surface = Color.rgb(25, 26, 24)
    val surfaceElevated = Color.rgb(32, 33, 31)
    val surfaceInput = Color.rgb(20, 21, 19)

    val accent = Color.rgb(245, 243, 238)
    val accentDeep = Color.rgb(188, 185, 173)
    val accentBright = Color.rgb(245, 243, 238)

    val accentBlue = Color.rgb(212, 210, 201)
    val accentMint = Color.rgb(172, 197, 178)
    val accentRose = Color.rgb(204, 198, 187)
    val accentAmber = Color.rgb(249, 194, 127)  // warning
    val accentSand = Color.rgb(175, 166, 148)   // muted plate

    val textPrimary = Color.rgb(245, 243, 238)
    val textSecondary = Color.rgb(216, 216, 211)
    val textMuted = Color.rgb(165, 166, 160)
    val textFaint = Color.rgb(153, 154, 149)

    val border = Color.argb(28, 255, 255, 255)
    val borderStrong = Color.argb(48, 255, 255, 255)
    val borderFaint = Color.argb(15, 255, 255, 255)

    val brassLine = Color.argb(96, 245, 243, 238)
    val brassFaint = Color.argb(40, 245, 243, 238)
    val brassWash = Color.argb(18, 245, 243, 238)

    val buttonFace = Color.rgb(245, 243, 238)
    val buttonFaceDeep = Color.rgb(186, 187, 180)
    val buttonInk = Color.rgb(16, 17, 16)

    // Functional colors -------------------------------------------------------
    val positive = Color.rgb(161, 199, 174)
    val warning = Color.rgb(249, 194, 127)
    val danger = Color.rgb(236, 153, 145)
    val info = Color.rgb(216, 216, 211)

    // Typography --------------------------------------------------------------
    private data class FontKey(val path: String, val weight: Int)
    private val fontCache = mutableMapOf<FontKey, Typeface>()

    fun typeface(context: Context, weight: Int = 500, heading: Boolean = false): Typeface {
        val path = if (heading) "fonts/Manrope.ttf" else "fonts/Inter.ttf"
        val key = FontKey(path, weight)
        return fontCache.getOrPut(key) {
            runCatching {
                Typeface.Builder(context.applicationContext.assets, path)
                    .setFontVariationSettings("'wght' $weight")
                    .build()
            }.getOrElse {
                val style = when {
                    weight >= 700 -> Typeface.BOLD
                    weight >= 500 -> Typeface.NORMAL
                    else -> Typeface.NORMAL
                }
                Typeface.create("sans-serif", style)
            }
        }
    }

    fun mono(context: Context): Typeface =
        Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)

    fun styleText(
        view: TextView,
        color: Int = textPrimary,
        sizeSp: Float = 14f,
        weight: Int = 400,
        heading: Boolean = false,
        letterSpacingEm: Float = 0f,
        includeFontPadding: Boolean = false
    ): TextView {
        view.setTextColor(color)
        view.textSize = sizeSp
        view.typeface = typeface(view.context, weight, heading)
        view.letterSpacing = letterSpacingEm
        view.includeFontPadding = includeFontPadding
        return view
    }

    // Dimensions --------------------------------------------------------------
    fun dp(context: Context, n: Int): Int = (n * context.resources.displayMetrics.density).toInt()
    fun dp(context: Context, n: Float): Int = (n * context.resources.displayMetrics.density).toInt()

    // Drawables ---------------------------------------------------------------
    fun cardShape(
        context: Context,
        radiusDp: Int = 14,
        bg: Int = surface,
        borderColor: Int = border
    ): GradientDrawable = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        setColor(bg)
        cornerRadius = dp(context, radiusDp.coerceAtMost(14)).toFloat()
        if (borderColor != Color.TRANSPARENT) setStroke(dp(context, 1), borderColor)
    }

    /** Flat raised surface with a hairline — no glass gradient. */
    fun glassShape(
        context: Context,
        radiusDp: Int = 14,
        strong: Boolean = false,
        borderColor: Int = if (strong) borderStrong else border
    ): GradientDrawable = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        setColor(if (strong) surfaceElevated else surface)
        cornerRadius = dp(context, radiusDp.coerceAtMost(14)).toFloat()
        setStroke(dp(context, 1), borderColor)
    }

    fun plateShape(context: Context, radiusDp: Int = 18) =
        cardShape(context, radiusDp, surface)

    fun accentButtonDrawable(context: Context, radiusDp: Int = 12) =
        cardShape(context, radiusDp, buttonFace, Color.TRANSPARENT)

    fun secondaryButtonDrawable(context: Context, radiusDp: Int = 12): GradientDrawable =
        glassShape(context, radiusDp, strong = true, borderColor = borderStrong)

    fun iconButtonDrawable(context: Context, radiusDp: Int = 10, tinted: Boolean = false): GradientDrawable =
        GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(context, radiusDp.coerceAtMost(14)).toFloat()
            setColor(if (tinted) brassWash else Color.argb(12, 255, 255, 255))
            setStroke(dp(context, 1), if (tinted) brassFaint else border)
        }

    /** Chips: solid surface steps, never a gradient wash. */
    fun pillDrawable(context: Context, selected: Boolean): GradientDrawable =
        GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(context, 99).toFloat()
            setColor(if (selected) surfaceElevated else Color.argb(10, 255, 255, 255))
            setStroke(dp(context, 1), if (selected) brassLine else border)
        }

    /** Hairline rule that fades at both ends — an engraving, not a divider. */
    fun brassRuleDrawable(context: Context): GradientDrawable =
        GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT,
            intArrayOf(Color.TRANSPARENT, brassLine, Color.TRANSPARENT)
        )

    /** Press feedback for flat ledger rows. */
    fun rowRipple(context: Context): Drawable =
        RippleDrawable(
            ColorStateList.valueOf(Color.argb(26, 245, 243, 238)),
            null,
            null
        )

    fun tint(context: Context, drawableRes: Int, color: Int): Drawable? =
        context.getDrawable(drawableRes)?.mutate()?.apply {
            setTint(color)
            setTintList(ColorStateList.valueOf(color))
        }

    // Tactile motion — a tiny press, nothing springy.
    fun applySpringTouch(view: View) {
        view.setOnTouchListener { v, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> v.animate()
                    .scaleX(0.985f).scaleY(0.985f)
                    .setDuration(60).start()
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> v.animate()
                    .scaleX(1f).scaleY(1f)
                    .setDuration(90).start()
            }
            false
        }
    }

}
