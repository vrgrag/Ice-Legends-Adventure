package com.icelegendsadventure.icelegendsgame.rime.face

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.view.MotionEvent
import android.view.View

internal class RimeLoadFace(context: Context) : View(context) {
    var progress: Float = 0.04f
        set(value) {
            field = value.coerceIn(0f, 1f)
            postInvalidateOnAnimation()
        }

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var port: Bitmap? = null
    private var land: Bitmap? = null
    private var started = System.currentTimeMillis()

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (port == null) port = decodeAsset("Vertical_Loading_Screen.webp")
        if (land == null) land = decodeAsset("Horizontal_Loading_Screen.webp")
    }

    override fun onDraw(c: Canvas) {
        val bmp = if (width > height) land else port
        if (bmp != null) drawCropped(c, bmp)
        else c.drawColor(ABYSS)

        val barTop = height * 0.808f
        val barBot = height * 0.872f
        paint.color = Color.argb(190, 7, 21, 38)
        c.drawRoundRect(width * 0.11f, barTop, width * 0.89f, barBot, 18f, 18f, paint)
        paint.color = ICE
        c.drawRoundRect(
            width * 0.12f,
            barTop + (barBot - barTop) * 0.18f,
            width * 0.12f + width * 0.76f * progress,
            barBot - (barBot - barTop) * 0.18f,
            14f,
            14f,
            paint,
        )
        paint.color = Color.WHITE
        paint.textAlign = Paint.Align.CENTER
        paint.textSize = minOf(width, height) * 0.044f
        paint.typeface = Typeface.DEFAULT_BOLD
        val dots = ((System.currentTimeMillis() - started) / 400 % 3 + 1).toInt()
        c.drawText("Loading" + ".".repeat(dots), width / 2f, height * 0.782f, paint)
        if (progress < 1f) postInvalidateDelayed(130)
    }
}

internal class RimeStillFace(
    context: Context,
    private val onRetry: () -> Unit,
) : View(context) {
    var busy: Boolean = false
        set(value) {
            field = value
            invalidate()
        }

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var port: Bitmap? = null
    private var land: Bitmap? = null
    private var retryRect = RectF()

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (port == null) port = decodeAsset("Vertical_Nowifi_Screen.webp")
        if (land == null) land = decodeAsset("Horizontal_Nowifi_Screen.webp")
    }

    override fun onDraw(c: Canvas) {
        val bmp = if (width > height) land else port
        if (bmp != null) drawCropped(c, bmp)
        else c.drawColor(ABYSS)
        val wide = width > height
        val bw = if (wide) width * 0.34f else width * 0.62f
        val bh = if (wide) height * 0.12f else height * 0.068f
        val top = if (wide) height * 0.845f else height * 0.845f
        retryRect.set((width - bw) / 2f, top, (width + bw) / 2f, top + bh)
        drawPill(c, retryRect, if (busy) "..." else "Retry", filled = true)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action == MotionEvent.ACTION_UP && retryRect.contains(event.x, event.y) && !busy) {
            onRetry()
            return true
        }
        return event.action == MotionEvent.ACTION_DOWN && retryRect.contains(event.x, event.y)
    }
}

internal class RimeAskFace(
    context: Context,
    private val onAccept: () -> Unit,
    private val onSkip: () -> Unit,
) : View(context) {
    private var port: Bitmap? = null
    private var land: Bitmap? = null
    private var acceptRect = RectF()
    private var skipRect = RectF()

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (port == null) port = decodeAsset("Vertical_Notifications_Screen.webp")
        if (land == null) land = decodeAsset("Horizontal_Notifications_Screen.webp")
    }

    override fun onDraw(c: Canvas) {
        val bmp = if (width > height) land else port
        if (bmp != null) drawCropped(c, bmp)
        else c.drawColor(ABYSS)
        val wide = width > height
        if (wide) {
            val bw = width * 0.22f
            val bh = height * 0.12f
            val gap = width * 0.028f
            val top = height * 0.845f
            val left = (width - bw * 2f - gap) / 2f
            acceptRect.set(left, top, left + bw, top + bh)
            skipRect.set(left + bw + gap, top, left + bw + gap + bw, top + bh)
        } else {
            val bw = width * 0.62f
            val bh = height * 0.064f
            val gap = height * 0.014f
            val acceptTop = height * 0.825f
            acceptRect.set((width - bw) / 2f, acceptTop, (width + bw) / 2f, acceptTop + bh)
            skipRect.set((width - bw) / 2f, acceptRect.bottom + gap, (width + bw) / 2f, acceptRect.bottom + gap + bh)
        }
        drawPill(c, acceptRect, "Accept", filled = true)
        drawPill(c, skipRect, "Skip", filled = false)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action != MotionEvent.ACTION_UP) {
            return acceptRect.contains(event.x, event.y) || skipRect.contains(event.x, event.y)
        }
        when {
            acceptRect.contains(event.x, event.y) -> onAccept()
            skipRect.contains(event.x, event.y) -> onSkip()
            else -> return false
        }
        return true
    }
}

private const val ABYSS = 0xFF071526.toInt()
private const val ICE = 0xFF7FE7FF.toInt()
private const val GOLD = 0xFFE8C36A.toInt()

private fun View.decodeAsset(path: String): Bitmap? = runCatching {
    context.assets.open(path).use { BitmapFactory.decodeStream(it) }
}.getOrNull()

private fun View.drawCropped(c: Canvas, bmp: Bitmap) {
    val scale = maxOf(width / bmp.width.toFloat(), height / bmp.height.toFloat())
    val dw = bmp.width * scale
    val dh = bmp.height * scale
    c.drawBitmap(
        bmp,
        null,
        RectF((width - dw) / 2f, (height - dh) / 2f, (width + dw) / 2f, (height + dh) / 2f),
        null,
    )
}

private fun View.drawPill(c: Canvas, rect: RectF, label: String, filled: Boolean) {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    val radius = rect.height() / 2f
    if (filled) {
        paint.color = GOLD
        c.drawRoundRect(rect, radius, radius, paint)
        paint.color = ABYSS
    } else {
        paint.color = Color.argb(160, 7, 21, 38)
        c.drawRoundRect(rect, radius, radius, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2.6f
        paint.color = Color.WHITE
        c.drawRoundRect(rect, radius, radius, paint)
        paint.style = Paint.Style.FILL
        paint.color = Color.WHITE
    }
    paint.textAlign = Paint.Align.CENTER
    paint.textSize = rect.height() * 0.38f
    paint.typeface = Typeface.DEFAULT_BOLD
    val y = rect.centerY() - (paint.descent() + paint.ascent()) / 2f
    c.drawText(label, rect.centerX(), y, paint)
}
