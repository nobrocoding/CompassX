package com.example.ui.components

import android.graphics.BlurMaskFilter
import android.graphics.Paint
import android.graphics.RectF
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb

/**
 * Draws a true Gaussian-blurred optical glow line behind a crisp core line.
 * Works smoothly across Dark, AMOLED, and Light surfaces.
 */
fun DrawScope.drawGlowingLine(
    color: Color,
    start: Offset,
    end: Offset,
    coreWidthPx: Float,
    glowWidthPx: Float,
    glowBlurPx: Float,
    glowAlpha: Float,
    cap: StrokeCap = StrokeCap.Round,
) {
    val paintCap = when (cap) {
        StrokeCap.Butt -> Paint.Cap.BUTT
        StrokeCap.Square -> Paint.Cap.SQUARE
        else -> Paint.Cap.ROUND
    }
    // Real soft optical halo
    val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = glowWidthPx
        strokeCap = paintCap
        this.color = color.copy(alpha = glowAlpha).toArgb()
        maskFilter = BlurMaskFilter(glowBlurPx.coerceAtLeast(1f), BlurMaskFilter.Blur.NORMAL)
    }
    // Tight secondary bloom for luminous core
    val innerGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = coreWidthPx * 2.2f
        strokeCap = paintCap
        this.color = color.copy(alpha = (glowAlpha * 0.85f).coerceAtMost(0.75f)).toArgb()
        maskFilter = BlurMaskFilter((glowBlurPx * 0.35f).coerceAtLeast(1f), BlurMaskFilter.Blur.NORMAL)
    }
    val nc = drawContext.canvas.nativeCanvas
    nc.drawLine(start.x, start.y, end.x, end.y, glowPaint)
    nc.drawLine(start.x, start.y, end.x, end.y, innerGlowPaint)

    // Crisp bright core line
    drawLine(
        color = color,
        start = start,
        end = end,
        strokeWidth = coreWidthPx,
        cap = cap,
    )
}

/**
 * Draws a true Gaussian-blurred optical glow arc behind a crisp core arc.
 */
fun DrawScope.drawGlowingArc(
    color: Color,
    topLeft: Offset,
    size: Size,
    startAngle: Float,
    sweepAngle: Float,
    coreWidthPx: Float,
    glowWidthPx: Float,
    glowBlurPx: Float,
    glowAlpha: Float,
) {
    val rect = RectF(topLeft.x, topLeft.y, topLeft.x + size.width, topLeft.y + size.height)
    val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = glowWidthPx
        strokeCap = Paint.Cap.ROUND
        this.color = color.copy(alpha = glowAlpha).toArgb()
        maskFilter = BlurMaskFilter(glowBlurPx.coerceAtLeast(1f), BlurMaskFilter.Blur.NORMAL)
    }
    val innerGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = coreWidthPx * 2.4f
        strokeCap = Paint.Cap.ROUND
        this.color = color.copy(alpha = (glowAlpha * 0.9f).coerceAtMost(0.75f)).toArgb()
        maskFilter = BlurMaskFilter((glowBlurPx * 0.38f).coerceAtLeast(1f), BlurMaskFilter.Blur.NORMAL)
    }
    val nc = drawContext.canvas.nativeCanvas
    nc.drawArc(rect, startAngle, sweepAngle, false, glowPaint)
    nc.drawArc(rect, startAngle, sweepAngle, false, innerGlowPaint)

    drawArc(
        color = color,
        startAngle = startAngle,
        sweepAngle = sweepAngle,
        useCenter = false,
        topLeft = topLeft,
        size = size,
        style = androidx.compose.ui.graphics.drawscope.Stroke(width = coreWidthPx, cap = StrokeCap.Round),
    )
}

/**
 * Draws a true Gaussian-blurred glowing ring (stroke) with a crisp core and subtle white highlight.
 */
fun DrawScope.drawGlowingRing(
    color: Color,
    center: Offset,
    radius: Float,
    coreWidthPx: Float,
    glowWidthPx: Float,
    glowBlurPx: Float,
    glowAlpha: Float,
    drawHighlight: Boolean = false,
) {
    val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = glowWidthPx
        this.color = color.copy(alpha = glowAlpha).toArgb()
        maskFilter = BlurMaskFilter(glowBlurPx.coerceAtLeast(1f), BlurMaskFilter.Blur.NORMAL)
    }
    val innerGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = coreWidthPx * 2.2f
        this.color = color.copy(alpha = (glowAlpha * 0.9f).coerceAtMost(0.75f)).toArgb()
        maskFilter = BlurMaskFilter((glowBlurPx * 0.35f).coerceAtLeast(1f), BlurMaskFilter.Blur.NORMAL)
    }
    val nc = drawContext.canvas.nativeCanvas
    nc.drawCircle(center.x, center.y, radius, glowPaint)
    nc.drawCircle(center.x, center.y, radius, innerGlowPaint)

    drawCircle(
        color = color,
        radius = radius,
        center = center,
        style = androidx.compose.ui.graphics.drawscope.Stroke(width = coreWidthPx),
    )
    if (drawHighlight) {
        drawCircle(
            color = Color.White.copy(alpha = 0.58f),
            radius = radius,
            center = center,
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = (coreWidthPx * 0.28f).coerceAtLeast(0.8f)),
        )
    }
}

/**
 * Draws a true Gaussian-blurred luminous filled circle (for spirit bubbles / indicator dots).
 */
fun DrawScope.drawGlowingDot(
    color: Color,
    center: Offset,
    radius: Float,
    glowBlurPx: Float,
    glowAlpha: Float,
    strokeHighlight: Boolean = true,
) {
    val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        this.color = color.copy(alpha = glowAlpha).toArgb()
        maskFilter = BlurMaskFilter(glowBlurPx.coerceAtLeast(1f), BlurMaskFilter.Blur.NORMAL)
    }
    drawContext.canvas.nativeCanvas.drawCircle(center.x, center.y, radius * 1.25f, glowPaint)

    drawCircle(
        color = color,
        radius = radius,
        center = center,
    )
    if (strokeHighlight) {
        drawCircle(
            color = Color.White.copy(alpha = 0.72f),
            radius = radius,
            center = center,
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.2f),
        )
    }
}
