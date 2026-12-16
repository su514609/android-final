package com.cuotiben.app.ui.confirm

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View

/** 图片裁剪选区：在图片上按下拖动绘制矩形框，用于裁剪后重新识别 */
class CropOverlayView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    var cropRect: RectF? = null
        private set

    var onCropChanged: ((RectF?) -> Unit)? = null

    private fun notifyChanged() {
        onCropChanged?.invoke(cropRect)
    }

    private val density = resources.displayMetrics.density
    private val minSizePx = 40 * density
    private val borderPaint = Paint().apply {
        style = Paint.Style.STROKE
        strokeWidth = 2 * density
        color = Color.WHITE
        pathEffect = DashPathEffect(floatArrayOf(8 * density, 6 * density), 0f)
        isAntiAlias = true
    }
    private val dimPaint = Paint().apply { color = 0x66000000 }

    private var startX = 0f
    private var startY = 0f
    private var dragging = false

    fun reset() {
        cropRect = null
        invalidate()
        notifyChanged()
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                dragging = true
                startX = event.x.coerceIn(0f, width.toFloat())
                startY = event.y.coerceIn(0f, height.toFloat())
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                if (dragging) {
                    val x = event.x.coerceIn(0f, width.toFloat())
                    val y = event.y.coerceIn(0f, height.toFloat())
                    cropRect = RectF(
                        minOf(startX, x), minOf(startY, y),
                        maxOf(startX, x), maxOf(startY, y)
                    )
                    invalidate()
                }
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                dragging = false
                val rect = cropRect
                if (rect != null && (rect.width() < minSizePx || rect.height() < minSizePx)) {
                    cropRect = null
                    invalidate()
                }
                notifyChanged()
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val rect = cropRect ?: return
        canvas.drawRect(0f, 0f, width.toFloat(), rect.top, dimPaint)
        canvas.drawRect(0f, rect.bottom, width.toFloat(), height.toFloat(), dimPaint)
        canvas.drawRect(0f, rect.top, rect.left, rect.bottom, dimPaint)
        canvas.drawRect(rect.right, rect.top, width.toFloat(), rect.bottom, dimPaint)
        canvas.drawRect(rect, borderPaint)
    }
}
