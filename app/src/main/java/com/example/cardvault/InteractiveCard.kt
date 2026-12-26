package com.example.cardvault

import android.animation.ValueAnimator
import android.content.Context
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.View
import android.view.ViewConfiguration
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.animation.OvershootInterpolator
import android.widget.FrameLayout
import android.widget.LinearLayout
import kotlin.math.abs

/** Touch coordinates stay in this stationary frame as the physical face moves. */
internal class InteractiveCard(
    context: Context,
    entry: VaultStore.Entry,
    private val details: Boolean,
    private val onOpen: () -> Unit,
    onCopy: () -> Unit,
    onEdit: () -> Unit
) : FrameLayout(context) {
    private val density = resources.displayMetrics.density
    private fun dp(n: Int) = VaultTheme.dp(context, n)
    private val face = CardVisuals.CardFace(context, entry)
    private val tray = LinearLayout(context)
    private val slop = ViewConfiguration.get(context).scaledTouchSlop
    private var tracker: VelocityTracker? = null
    private var downX = 0f
    private var downY = 0f
    private var start = 0f
    private var gesture = CardGesture.PENDING
    private var held = false
    private var flipping = false
    private var animation: ValueAnimator? = null
    private var opened = false
    private val hold = Runnable {
        if (gesture == CardGesture.PENDING && tracker != null) {
            held = true
            performLongClick()
        }
    }

    init {
        face.cameraDistance = 1450f * density
        face.importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        contentDescription = face.contentDescription
        isFocusable = true
        tray.gravity = Gravity.CENTER
        tray.visibility = INVISIBLE
        tray.layoutDirection = LAYOUT_DIRECTION_LTR
        fun action(label: String, icon: Int, description: String, run: () -> Unit) {
            val button = VaultUi.text(context, label, 11f, VaultTheme.textPrimary, 550, gravity = Gravity.CENTER).apply {
                contentDescription = description
                isFocusable = true
                background = VaultTheme.rowRipple(context)
                val glyph = VaultTheme.tint(context, icon, VaultTheme.textPrimary)
                glyph?.setBounds(0, 0, dp(21), dp(21))
                setCompoundDrawables(null, glyph, null, null)
                compoundDrawablePadding = dp(5)
                setPadding(0, dp(9), 0, dp(9))
                setOnClickListener {
                    if (!opened || !isAttachedToWindow) return@setOnClickListener
                    performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    settle(false, immediate = true)
                    run()
                }
            }
            tray.addView(button, LinearLayout.LayoutParams(0, -1, 1f))
        }
        if (details) action("Flip", R.drawable.ic_card, "Flip card") { flip() }
        else action("View", R.drawable.ic_eye, "View card details", onOpen)
        action("Copy", R.drawable.ic_copy, "Copy card number", onCopy)
        action("Edit", R.drawable.ic_edit, "Edit card", onEdit)
        addView(tray, LayoutParams(dp(192), dp(64), Gravity.RIGHT or Gravity.TOP))
        addView(face, LayoutParams(-1, -2))
        setOnClickListener {
            when {
                opened -> settle(false)
                details -> flip()
                else -> onOpen()
            }
        }
        setOnLongClickListener {
            if (!flipping) {
                closeSiblings()
                settle(!opened)
            }
            true
        }
    }

    private fun closeSiblings() {
        (parent as? CardStack)?.closeActions(except = this)
    }

    fun closeActions(): Boolean {
        if (!opened) return false
        settle(false)
        return true
    }

    private fun shift(fraction: Float) {
        val reveal = fraction.coerceIn(0f, 1f)
        face.translationX = -tray.width * reveal
        tray.translationX = tray.width * (1f - reveal)
        tray.alpha = reveal
        tray.visibility = if (reveal > 0f) VISIBLE else INVISIBLE
        // Cover the card underneath while the action strip is exposed.
        setBackgroundColor(if (reveal > 0f) VaultTheme.surfaceElevated else android.graphics.Color.TRANSPARENT)
    }

    private fun animateMotion(duration: Long, spring: Boolean, update: (Float) -> Unit) {
        animation?.cancel()
        if (!ValueAnimator.areAnimatorsEnabled()) {
            update(1f)
            return
        }
        animation = ValueAnimator.ofFloat(0f, 1f).apply {
            this.duration = duration
            interpolator = if (spring) OvershootInterpolator(1.1f) else AccelerateDecelerateInterpolator()
            addUpdateListener { update(it.animatedValue as Float) }
            start()
        }
    }

    private fun settle(open: Boolean, immediate: Boolean = false) {
        val from = -face.translationX / tray.width.coerceAtLeast(1)
        val to = if (open) 1f else 0f
        val x = face.rotationX
        val y = face.rotationY
        val z = face.translationZ
        val scale = face.scaleX
        opened = open
        stateDescription = if (open) "Quick actions open" else if (details) "Tap to flip" else "Hold for quick actions"
        tray.importantForAccessibility = if (open) IMPORTANT_FOR_ACCESSIBILITY_AUTO else IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        val frame: (Float) -> Unit = { t ->
            shift(from + (to - from) * t)
            face.rotationX = x * (1 - t)
            face.rotationY = y * (1 - t)
            face.translationZ = (z * (1 - t)).coerceAtLeast(0f)
            face.scaleX = 1f + (scale - 1) * (1 - t)
            face.scaleY = face.scaleX
            face.invalidate()
        }
        if (immediate) {
            animation?.cancel()
            frame(1f)
        } else animateMotion(330, true, frame)
    }

    private fun flip() {
        if (flipping) return
        settle(false, immediate = true)
        flipping = true
        val wasBack = face.back
        performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        animateMotion(420, false) { t ->
            // Swap surfaces only while edge-on, keeping the lettering readable.
            face.back = if (t < 0.5f) wasBack else !wasBack
            face.rotationY = if (t < 0.5f) 180f * t else 180f * (t - 1f)
            face.scaleX = 1f - 0.07f * (1f - abs(2f * t - 1f))
            face.scaleY = face.scaleX
            face.invalidate()
            if (t >= 1f) {
                flipping = false
                stateDescription = if (face.back) "Back of card" else "Front of card"
            }
        }
    }

    private fun tilt(x: Float, y: Float) {
        if (!ValueAnimator.areAnimatorsEnabled()) return
        face.rotationY = CardMotion.tilt(x, width) * 10f
        face.rotationX = -CardMotion.tilt(y, height) * 8f
        face.scaleX = 0.975f
        face.scaleY = face.scaleX
        face.translationZ = dp(6).toFloat()
        face.invalidate()
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (flipping) return true
        if (event.actionMasked == MotionEvent.ACTION_DOWN) {
            closeSiblings()
            animation?.cancel()
            gesture = CardGesture.PENDING
            held = false
            downX = event.x
            downY = event.y
            start = -face.translationX
            tracker?.recycle()
            tracker = VelocityTracker.obtain()
            postDelayed(hold, ViewConfiguration.getLongPressTimeout().toLong())
            if (!opened) tilt(event.x, event.y)
        }
        val velocity = tracker ?: return true
        velocity.addMovement(event)
        when (event.actionMasked) {
            MotionEvent.ACTION_MOVE -> if (!held) {
                val dx = event.x - downX
                if (gesture == CardGesture.PENDING) {
                    gesture = CardMotion.gesture(dx, event.y - downY, slop)
                    if (gesture != CardGesture.PENDING) removeCallbacks(hold)
                    if (gesture == CardGesture.SWIPE) parent.requestDisallowInterceptTouchEvent(true)
                }
                if (gesture == CardGesture.SWIPE) {
                    shift((start - dx) / tray.width.coerceAtLeast(1))
                    tilt(event.x, event.y)
                }
            }
            MotionEvent.ACTION_UP -> {
                velocity.computeCurrentVelocity(1000)
                val speed = velocity.xVelocity / density
                endTouch()
                if (!held) when (gesture) {
                    CardGesture.SWIPE -> {
                        val reveal = -face.translationX / tray.width.coerceAtLeast(1)
                        val target = CardMotion.shouldOpen(opened, reveal, speed)
                        if (target != opened) performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        settle(target)
                    }
                    CardGesture.PENDING -> {
                        if (!opened) settle(false)
                        performClick()
                    }
                    CardGesture.SCROLL -> settle(opened)
                }
            }
            MotionEvent.ACTION_POINTER_DOWN, MotionEvent.ACTION_CANCEL -> {
                endTouch()
                settle(opened)
            }
        }
        return true
    }

    private fun endTouch() {
        removeCallbacks(hold)
        tracker?.recycle()
        tracker = null
        parent?.requestDisallowInterceptTouchEvent(false)
    }

    override fun onDetachedFromWindow() {
        endTouch()
        animation?.cancel()
        super.onDetachedFromWindow()
    }
}
