package com.example.cardvault

import android.content.Context
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Shader
import android.graphics.Outline
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import android.text.TextPaint
import android.text.TextUtils
import android.view.View
import android.view.ViewOutlineProvider
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin

object CardVisuals {

    enum class CardBrand(
        val displayName: String,
        internal val stock: Int,
        internal val background: Int
    ) {
        VISA("VISA", 2, 0xffd8d2c0.toInt()),
        MASTERCARD("Mastercard", 1, 0xff88422f.toInt()),
        AMEX("AMEX", 0, 0xff233949.toInt()),
        DISCOVER("Discover", 1, 0xff663f29.toInt()),
        RUPAY("RuPay", 0, 0xff164d47.toInt()),
        VAULT("Card", 0, 0xff393b3c.toInt())
    }

    /**
     * A local estimate, never a validity check. Some ranges are shared or co-badged.
     * Prefer specific prefixes over broad ones and leave unresolved overlaps unbranded.
     */
    fun detectBrand(cardNumber: String): CardBrand {
        val digits = cardNumber.filterNot { it == '-' || it.isWhitespace() }
        if (digits.length !in 6..19 || digits.any { it !in '0'..'9' }) return CardBrand.VAULT
        val prefix = digits.take(6).toInt()
        return when {
            prefix in 400000..499999 -> CardBrand.VISA
            prefix in 510000..559999 || prefix in 222100..272099 -> CardBrand.MASTERCARD
            prefix in 340000..349999 || prefix in 370000..379999 -> CardBrand.AMEX
            prefix in 601100..601199 || prefix in 644000..649999 -> CardBrand.DISCOVER
            prefix in 508000..508999 || prefix in 600000..609999 ||
                prefix in 652100..652299 || prefix in 810000..829999 -> CardBrand.RUPAY
            // Other 65 and 622 prefixes cannot reliably identify a single network offline.
            else -> CardBrand.VAULT
        }
    }

    fun mark(context: Context, index: Int): View = object : View(context) {
        private val stock = Math.floorMod(index, 3)
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        override fun onDraw(canvas: Canvas) {
            val scale = minOf(width, height) / 43f
            canvas.save()
            canvas.translate(width / 2f, height / 2f)
            canvas.scale(scale, scale)
            paint.color = paper(stock)
            canvas.drawCircle(0f, 0f, 21.5f, paint)
            canvas.translate(-12f, -12f)
            paint.color = ink(stock)
            canvas.drawPath(symbols[stock], paint)
            canvas.restore()
        }
    }

    private fun paper(stock: Int) = when (stock) {
        0 -> CardBrand.AMEX.background
        1 -> CardBrand.MASTERCARD.background
        else -> CardBrand.VISA.background
    }

    private fun ink(stock: Int) = if (stock == 2) 0xff26261f.toInt() else 0xfff5f3ee.toInt()

    // Decorative marks identify card artwork, independent of the payment network.
    private val symbols by lazy {
        listOf(
            Path().apply {
                moveTo(1f, 20f); lineTo(1f, 5f); lineTo(8f, 12f); lineTo(8f, 20f); close()
                moveTo(10f, 20f); lineTo(10f, 10f); lineTo(17f, 3f); lineTo(17f, 20f); close()
                moveTo(19f, 3f); lineTo(23f, 7f); lineTo(23f, 20f); lineTo(19f, 20f); close()
            },
            Path().apply {
                moveTo(22f, 6f)
                cubicTo(15f, -3f, 2f, 1f, 2f, 12f)
                cubicTo(2f, 23f, 15f, 27f, 22f, 18f)
                lineTo(14f, 18f)
                cubicTo(6f, 18f, 6f, 6f, 14f, 6f); close()
                moveTo(12f, 12f); lineTo(22f, 8f); lineTo(22f, 16f); close()
            },
            Path().apply {
                moveTo(0f, 20f); lineTo(10f, 3f); lineTo(13f, 8f); lineTo(6f, 20f); close()
                moveTo(8f, 20f); lineTo(15f, 8f); lineTo(23f, 20f); lineTo(17f, 20f)
                lineTo(15f, 16f); lineTo(13f, 20f); close()
            }
        )
    }

    // The artwork is shared across the stack. All coordinates use the 344 × 216 design grid.
    private val mountains by lazy {
        List(59) { layer ->
            Path().apply {
                val decay = exp(-layer * 0.018)
                for (x in 0..344 step 2) {
                    val ridge = maxOf(0.0, 123 - abs(x - 251) * 1.04, 84 - abs(x - 191) * 0.89,
                        98 - abs(x - 322) * 0.86, 28 - abs(x - 110) * 0.42)
                    val texture = 5 * sin(x * 0.18 + layer * 0.04) + 2 * sin(x * 0.59) +
                        1.6 * sin(x * 1.9 + layer * 0.3)
                    val y = (165 + layer * 0.86 - (ridge + texture) * decay).toFloat()
                    if (x == 0) moveTo(0f, y) else lineTo(x.toFloat(), y)
                }
            }
        }
    }

    private val stripes by lazy {
        List(2) { stock ->
            Path().apply {
                repeat(46) { n ->
                    if (stock == 0) {
                        moveTo(95f + n * 3, -20f)
                        lineTo(245f + n * 3, 200f)
                    } else {
                        moveTo(60f, 200f)
                        quadTo(125f + n * 4, -10f, 320f + n * 3, -18f)
                    }
                }
            }
        }
    }

    private val contacts by lazy {
        Path().apply {
            for (edge in listOf(0f, 44f)) {
                val a = if (edge == 0f) 12f else 32f
                val b = if (edge == 0f) 18f else 26f
                moveTo(edge, 10f); lineTo(a, 10f); lineTo(b, 5f); lineTo(b, 0f)
                moveTo(edge, 22f); lineTo(a, 22f); lineTo(b, 28f); lineTo(b, 33f)
                moveTo(edge, 16f); lineTo(a, 16f)
                moveTo(a, 10f); lineTo(a, 22f)
            }
            moveTo(18f, 5f); lineTo(26f, 5f)
            moveTo(18f, 28f); lineTo(26f, 28f)
        }
    }

    internal class CardFace(context: Context, entry: VaultStore.Entry) : View(context) {
        var back = false
        private val shine = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(-120f, 0f, 110f, 80f,
                intArrayOf(0x00ffffff, 0x48ffffff, 0x00ffffff), null, Shader.TileMode.CLAMP)
        }

        private fun reflection(canvas: Canvas) {
            val intensity = (abs(rotationY) / 12f + abs(rotationX) / 10f).coerceAtMost(1f)
            if (intensity < 0.001f) return
            shine.alpha = (intensity * 255).roundToInt()
            val offset = 172f + rotationY.coerceIn(-12f, 12f) * 18f + rotationX * 6f
            canvas.save()
            canvas.translate(offset, 0f)
            canvas.drawRect(-offset, 0f, 344f - offset, 216f, shine)
            canvas.restore()
        }

        private fun drawReverse(canvas: Canvas) {
            paint.style = Paint.Style.FILL
            paint.color = 0xff161614.toInt()
            canvas.drawRect(0f, 22f, 344f, 66f, paint)
            paint.color = 0xffedeae0.toInt()
            canvas.drawRoundRect(20f, 82f, 324f, 118f, 3f, 3f, paint)
            paint.color = 0x246c6758
            repeat(6) { canvas.drawRect(22f, 85f + 6f * it, 258f, 87f + 6f * it, paint) }
            paint.color = 0xff252522.toInt()
            paint.textSize = 17f
            canvas.drawText("•••", 280f, 106f, paint)
            canvas.drawText(title, 21f, 185f, issuer)
            canvas.drawText(suffix, 322f, 185f, number)
        }

        private val brand = detectBrand(entry.cardNumber)
        private val stock = brand.stock
        private val alert = cardAlert(entry.expiry)?.label
        private val alertPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (stock == 2) 0xff772e15.toInt() else 0xffffefbd.toInt()
            textSize = 13f
            typeface = VaultTheme.typeface(context, 650)
        }
        private val suffix = visibleSuffix(entry.cardNumber).let {
            if (it.isNotEmpty()) "••  $it" else "••••"
        }
        private val issuer = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ink(stock)
            textSize = if (stock == 2) 22f else 18f
            typeface = if (stock == 2) Typeface.SERIF else VaultTheme.typeface(context, 600)
            letterSpacing = -0.04f
        }
        private val number = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ink(stock)
            textSize = 14f
            textAlign = Paint.Align.RIGHT
            typeface = VaultTheme.typeface(context, 500)
        }
        private val name = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ink(stock)
            textSize = 12f
            letterSpacing = 0.14f
            typeface = VaultTheme.typeface(context, 550)
        }
        private val network = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ink(stock)
            textSize = if (brand == CardBrand.VISA) 24f else 17f
            typeface = Typeface.create("sans-serif", Typeface.BOLD_ITALIC)
            textAlign = Paint.Align.RIGHT
            letterSpacing = -0.04f
        }
        private val title = TextUtils.ellipsize(entry.title, issuer, 189f, TextUtils.TruncateAt.END).toString()
        private val holder = TextUtils.ellipsize(entry.cardholderName.uppercase(), name, 205f, TextUtils.TruncateAt.END).toString()
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        init {
            contentDescription = listOfNotNull(entry.title, "${brand.displayName} $suffix", alert).joinToString(", ")
            outlineProvider = object : ViewOutlineProvider() {
                override fun getOutline(view: View, outline: Outline) {
                    outline.setRoundRect(0, 0, view.width, view.height, view.width * 15f / 344f)
                }
            }
            clipToOutline = true
        }

        override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
            val w = MeasureSpec.getSize(widthMeasureSpec)
            setMeasuredDimension(w, resolveSize((w / 1.59f).roundToInt(), heightMeasureSpec))
        }

        override fun onDraw(canvas: Canvas) {
            canvas.save()
            canvas.scale(width / 344f, height / 216f)
            canvas.drawColor(brand.background)
            if (back) {
                drawReverse(canvas)
                reflection(canvas)
                canvas.restore()
                return
            }
            paint.style = Paint.Style.STROKE
            paint.color = ink(stock)
            paint.strokeWidth = 0.65f
            if (stock == 2) {
                mountains.forEachIndexed { i, path ->
                    paint.alpha = (168 * (1 - i / 59f)).roundToInt()
                    canvas.drawPath(path, paint)
                }
            } else {
                paint.alpha = 48
                canvas.drawPath(stripes[stock], paint)
            }
            paint.color = 0x36ffffff
            paint.strokeWidth = 1f
            canvas.drawRoundRect(0.5f, 0.5f, 343.5f, 215.5f, 14.5f, 14.5f, paint)
            paint.style = Paint.Style.FILL
            paint.color = ink(stock)
            canvas.save()
            canvas.translate(21f, 20f)
            canvas.drawPath(symbols[stock], paint)
            canvas.restore()
            canvas.drawText(title, 52f, 39f, issuer)
            canvas.drawText(suffix, 323f, 37f, number)
            alert?.let { canvas.drawText(it, 21f, 65f, alertPaint) }
            drawChip(canvas)
            canvas.drawText(holder, 21f, 187f, name)
            if (brand == CardBrand.MASTERCARD) {
                paint.color = 0xffea4830.toInt()
                canvas.drawCircle(292f, 181f, 14f, paint)
                paint.color = 0xddffa72c.toInt()
                canvas.drawCircle(309f, 181f, 14f, paint)
            } else if (brand != CardBrand.VAULT) {
                canvas.drawText(brand.displayName, 323f, 191f, network)
            }
            reflection(canvas)
            canvas.restore()
        }

        private fun drawChip(canvas: Canvas) {
            canvas.save()
            canvas.translate(21f, 87f)
            paint.color = 0xffccba91.toInt()
            canvas.drawRoundRect(0f, 0f, 44f, 33f, 6f, 6f, paint)
            paint.style = Paint.Style.STROKE
            paint.color = 0xff756d59.toInt()
            paint.strokeWidth = 0.85f
            canvas.drawRoundRect(0f, 0f, 44f, 33f, 6f, 6f, paint)
            canvas.drawPath(contacts, paint)
            paint.color = ink(stock)
            paint.strokeWidth = 1.5f
            repeat(4) { i ->
                val radius = 5f + 4f * i
                canvas.drawArc(49f - radius, 16f - radius, 49f + radius, 16f + radius, -34f, 68f, false, paint)
            }
            paint.style = Paint.Style.FILL
            canvas.restore()
        }
    }
}
