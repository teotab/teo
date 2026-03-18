package com.teo.vocal.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import com.teo.vocal.model.Harmonic
import kotlin.math.max
import kotlin.math.min

/**
 * Draws a bar chart of harmonics 1–8, each bar scaled to the harmonic's
 * amplitude relative to the fundamental (which is always shown at full height).
 */
class HarmonicBarView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyle: Int = 0
) : View(context, attrs, defStyle) {

    private var harmonics: List<Harmonic> = emptyList()

    private val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFBB86FC.toInt()
    }
    private val inactivePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF333333.toInt()
    }
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFAAAAAA.toInt()
        textAlign = Paint.Align.CENTER
    }
    private val notePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFBB86FC.toInt()
        textAlign = Paint.Align.CENTER
    }
    private val rect = RectF()

    fun setHarmonics(newHarmonics: List<Harmonic>) {
        harmonics = newHarmonics
        invalidate()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        val textSize = min(w / 8f / 3f, 14f * resources.displayMetrics.scaledDensity)
        labelPaint.textSize = textSize
        notePaint.textSize = textSize * 0.9f
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val numBars = 8
        val w = width.toFloat()
        val h = height.toFloat()
        val dp = resources.displayMetrics.density

        val labelHeight = labelPaint.textSize + 4 * dp
        val noteHeight = notePaint.textSize + 2 * dp
        val footerHeight = labelHeight + noteHeight
        val barAreaHeight = h - footerHeight - 8 * dp
        val gap = 6 * dp
        val barWidth = (w - gap * (numBars + 1)) / numBars
        val cornerRadius = 4 * dp

        // dB range to display: 0 dB (fundamental) down to -40 dB
        val dbMin = -40f
        val dbMax = 0f

        for (i in 0 until numBars) {
            val harmonic = harmonics.getOrNull(i)
            val x = gap + i * (barWidth + gap)

            // Compute bar height
            val barHeight: Float
            val active: Boolean
            if (harmonic != null && harmonic.amplitudeDb > dbMin) {
                val normalized = (harmonic.amplitudeDb.coerceIn(dbMin, dbMax) - dbMin) / (dbMax - dbMin)
                barHeight = max(4 * dp, normalized * barAreaHeight)
                active = true
            } else {
                barHeight = 4 * dp
                active = false
            }

            // Draw bar (bottom-aligned)
            val top = 8 * dp + barAreaHeight - barHeight
            val bottom = 8 * dp + barAreaHeight
            rect.set(x, top, x + barWidth, bottom)
            canvas.drawRoundRect(rect, cornerRadius, cornerRadius, if (active) barPaint else inactivePaint)

            // Harmonic number label below bars
            val labelY = bottom + labelHeight
            canvas.drawText("H${i + 1}", x + barWidth / 2f, labelY, labelPaint)

            // Note name below that
            val noteName = harmonic?.noteName ?: "—"
            canvas.drawText(noteName, x + barWidth / 2f, labelY + noteHeight, notePaint)
        }
    }
}
