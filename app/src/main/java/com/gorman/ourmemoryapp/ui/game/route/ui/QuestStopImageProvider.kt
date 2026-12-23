package com.gorman.ourmemoryapp.ui.game.route.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.createBitmap
import com.gorman.ourmemoryapp.ui.theme.MemoryPaper
import com.gorman.ourmemoryapp.ui.theme.MemoryRed
import com.yandex.runtime.image.ImageProvider

class QuestStopImageProvider(
    private val context: Context,
    private val number: Int,
    private val completed: Boolean,
    private val selected: Boolean
) : ImageProvider() {

    override fun getId() = "$ID_PREFIX${number}_${completed}_$selected"

    override fun getImage(): Bitmap {
        val density = context.resources.displayMetrics.density
        val radius = (if (selected) SELECTED_RADIUS_DP else RADIUS_DP) * density
        val strokeWidth = STROKE_DP * density
        val diameter = (radius * 2).toInt()
        val bitmap = createBitmap(diameter, diameter)
        val canvas = Canvas(bitmap)

        val fillColor = if (completed) COMPLETED_FILL_ARGB else MemoryRed.toArgb()
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fillColor }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = MemoryPaper.toArgb()
            style = Paint.Style.STROKE
            this.strokeWidth = strokeWidth
        }
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = MemoryPaper.toArgb()
            textSize = TEXT_SIZE_DP * density
            textAlign = Paint.Align.CENTER
            typeface = Typeface.DEFAULT_BOLD
        }

        canvas.drawCircle(radius, radius, radius - strokeWidth / 2, fillPaint)
        canvas.drawCircle(radius, radius, radius - strokeWidth / 2, strokePaint)
        val baseline = radius - (textPaint.descent() + textPaint.ascent()) / 2
        val label = if (completed) CHECK_LABEL else number.toString()
        canvas.drawText(label, radius, baseline, textPaint)
        return bitmap
    }

    companion object {
        private const val ID_PREFIX = "quest_stop_marker_"
        private const val COMPLETED_FILL_ARGB = 0xFF2E7D32.toInt()
        private const val CHECK_LABEL = "✓"
        private const val RADIUS_DP = 18f
        private const val SELECTED_RADIUS_DP = 22f
        private const val STROKE_DP = 2.5f
        private const val TEXT_SIZE_DP = 14f
    }
}
