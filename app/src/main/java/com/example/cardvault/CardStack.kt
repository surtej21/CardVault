package com.example.cardvault

import android.content.Context
import android.view.ViewGroup

/** Later cards cover earlier ones. Android dispatches taps to the topmost card first. */
internal class CardStack(context: Context) : ViewGroup(context) {
    private var step = 0

    fun closeActions(except: InteractiveCard? = null): Boolean {
        var changed = false
        for (i in 0 until childCount) {
            val row = getChildAt(i) as InteractiveCard
            if (row !== except && row.closeActions()) changed = true
        }
        return changed
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val exactWidth = MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY)
        val naturalHeight = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)
        var height = 0
        for (i in 0 until childCount) {
            val card = getChildAt(i)
            card.measure(exactWidth, naturalHeight)
            height = card.measuredHeight
        }
        step = (height * if (childCount <= 3) 0.515f else 0.38f).toInt()
            .coerceAtLeast(VaultTheme.dp(context, 64))
        setMeasuredDimension(width, height + step * (childCount - 1).coerceAtLeast(0))
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        for (i in 0 until childCount) {
            val card = getChildAt(i)
            val y = i * step
            card.layout(0, y, card.measuredWidth, y + card.measuredHeight)
        }
    }
}
