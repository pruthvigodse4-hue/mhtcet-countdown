package com.example.mhtcetcountdown

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Handler
import android.os.Looper
import android.service.wallpaper.WallpaperService
import android.view.SurfaceHolder
import java.util.Calendar
import kotlin.random.Random

class CountdownWallpaperService : WallpaperService() {

    companion object {
        private const val PARTICLE_COUNT = 90
        private const val FRAME_DELAY_MS = 33L // about 30 fps
    }

    override fun onCreateEngine(): Engine = CountdownEngine()

    private inner class CountdownEngine : Engine() {

        private val handler = Handler(Looper.getMainLooper())
        private var isVisibleOnScreen = false
        private var screenW = 0f
        private var screenH = 0f
        private val drawRunnable = Runnable { drawFrame() }

        private val particles = ArrayList<Particle>()
        private val particlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }

        private val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#1C1C1E") }
        private val seamPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK }
        private val notchPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK }

        private val digitPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#9E9E9E")
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.15f
        }
        private val cardRect = RectF()

        override fun onVisibilityChanged(visible: Boolean) {
            isVisibleOnScreen = visible
            if (visible) drawFrame() else handler.removeCallbacks(drawRunnable)
        }

        override fun onSurfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
            super.onSurfaceChanged(holder, format, width, height)
            screenW = width.toFloat()
            screenH = height.toFloat()
            particles.clear()
            repeat(PARTICLE_COUNT) {
                particles.add(Particle().apply { reset(screenW, screenH, anywhere = true) })
            }
            drawFrame()
        }

        override fun onSurfaceDestroyed(holder: SurfaceHolder) {
            super.onSurfaceDestroyed(holder)
            isVisibleOnScreen = false
            handler.removeCallbacks(drawRunnable)
        }

        override fun onDestroy() {
            super.onDestroy()
            handler.removeCallbacks(drawRunnable)
        }

        private fun drawFrame() {
            handler.removeCallbacks(drawRunnable)
            val canvas: Canvas? = try {
                surfaceHolder.lockCanvas()
            } catch (e: Exception) {
                null
            }
            if (canvas != null) {
                try {
                    render(canvas)
                } finally {
                    surfaceHolder.unlockCanvasAndPost(canvas)
                }
            }
            if (isVisibleOnScreen) handler.postDelayed(drawRunnable, FRAME_DELAY_MS)
        }

        private fun render(canvas: Canvas) {
            canvas.drawColor(Color.BLACK)
            drawRain(canvas)
            drawFlipClock(canvas)
        }

        private fun drawRain(canvas: Canvas) {
            for (p in particles) {
                p.y += p.speed
                p.x += p.drift
                if (p.y > screenH || p.x < 0f || p.x > screenW) {
                    p.reset(screenW, screenH, anywhere = false)
                }
                particlePaint.alpha = p.alpha
                canvas.drawCircle(p.x, p.y, p.size, particlePaint)
            }
        }

        private fun daysLeft(): Int {
            val today = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val exam = Calendar.getInstance().apply {
                set(2028, Calendar.APRIL, 10, 0, 0, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val diffMs = exam.timeInMillis - today.timeInMillis
            return Math.round(diffMs / 86_400_000.0).toInt().coerceAtLeast(0)
        }

        private fun drawFlipClock(canvas: Canvas) {
            val digits = String.format("%03d", daysLeft().coerceAtMost(999))

            val cardW = screenW * 0.25f
            val cardH = cardW * 1.35f
            val gap = cardW * 0.12f
            val totalW = cardW * 3 + gap * 2
            val startX = (screenW - totalW) / 2f
            val top = screenH * 0.45f - cardH / 2f
            val cx = screenW / 2f

            labelPaint.textSize = screenW * 0.045f
            canvas.drawText("MHT CET 2028", cx, top - screenW * 0.12f, labelPaint)

            for (i in digits.indices) {
                drawCard(canvas, startX + i * (cardW + gap), top, cardW, cardH, digits[i])
            }

            labelPaint.textSize = screenW * 0.05f
            canvas.drawText("DAYS LEFT", cx, top + cardH + screenW * 0.14f, labelPaint)
            labelPaint.textSize = screenW * 0.035f
            canvas.drawText("EXAM: 10 APR 2028", cx, top + cardH + screenW * 0.22f, labelPaint)
        }

        private fun drawCard(canvas: Canvas, left: Float, top: Float, w: Float, h: Float, digit: Char) {
            val radius = w * 0.08f
            val midY = top + h / 2f

            cardRect.set(left, top, left + w, top + h)
            canvas.drawRoundRect(cardRect, radius, radius, cardPaint)

            digitPaint.textSize = h * 0.78f
            val textY = midY - (digitPaint.descent() + digitPaint.ascent()) / 2f
            canvas.drawText(digit.toString(), left + w / 2f, textY, digitPaint)

            // Black seam through the middle, like a flip clock
            seamPaint.strokeWidth = h * 0.02f
            canvas.drawLine(left, midY, left + w, midY, seamPaint)

            // Side notches
            val notchR = w * 0.05f
            canvas.drawCircle(left, midY, notchR, notchPaint)
            canvas.drawCircle(left + w, midY, notchR, notchPaint)
        }
    }

    private class Particle {
        var x = 0f
        var y = 0f
        var speed = 0f
        var drift = 0f
        var size = 0f
        var alpha = 0

        fun reset(w: Float, h: Float, anywhere: Boolean) {
            x = Random.nextFloat() * w
            y = if (anywhere) Random.nextFloat() * h else -Random.nextFloat() * 60f
            speed = 3f + Random.nextFloat() * 7f
            drift = -0.4f + Random.nextFloat() * 0.6f
            size = 1f + Random.nextFloat() * 2f
            alpha = 80 + Random.nextInt(170)
        }
    }
}
