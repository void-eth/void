package com.voidtoolkit.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke

/** Lightweight hand-drawn icons so the app needs no icon-font dependency. */

@Composable
fun MenuIcon(modifier: Modifier = Modifier, color: Color = Color.White) {
    Canvas(modifier) {
        val w = size.width
        val stroke = size.minDimension * 0.09f
        val x0 = w * 0.18f
        val x1 = w * 0.82f
        listOf(0.30f, 0.5f, 0.70f).forEach { fy ->
            val y = size.height * fy
            drawLine(color, Offset(x0, y), Offset(x1, y), stroke, StrokeCap.Round)
        }
    }
}

@Composable
fun SearchIcon(modifier: Modifier = Modifier, color: Color = Color.White) {
    Canvas(modifier) {
        val stroke = size.minDimension * 0.09f
        val r = size.minDimension * 0.30f
        val c = Offset(size.width * 0.42f, size.height * 0.42f)
        drawCircle(color, radius = r, center = c, style = Stroke(stroke))
        val start = Offset(c.x + r * 0.72f, c.y + r * 0.72f)
        val end = Offset(size.width * 0.82f, size.height * 0.82f)
        drawLine(color, start, end, stroke, StrokeCap.Round)
    }
}

@Composable
fun CloseIcon(modifier: Modifier = Modifier, color: Color = Color.White) {
    Canvas(modifier) {
        val stroke = size.minDimension * 0.10f
        val a = size.minDimension * 0.30f
        val c = Offset(size.width / 2f, size.height / 2f)
        drawLine(color, Offset(c.x - a, c.y - a), Offset(c.x + a, c.y + a), stroke, StrokeCap.Round)
        drawLine(color, Offset(c.x - a, c.y + a), Offset(c.x + a, c.y - a), stroke, StrokeCap.Round)
    }
}

@Composable
fun BackIcon(modifier: Modifier = Modifier, color: Color = Color.White) {
    Canvas(modifier) {
        val stroke = size.minDimension * 0.10f
        val w = size.width
        val h = size.height
        drawLine(color, Offset(w * 0.62f, h * 0.18f), Offset(w * 0.30f, h * 0.5f), stroke, StrokeCap.Round)
        drawLine(color, Offset(w * 0.30f, h * 0.5f), Offset(w * 0.62f, h * 0.82f), stroke, StrokeCap.Round)
    }
}

@Composable
fun CheckIcon(modifier: Modifier = Modifier, color: Color = Color.White) {
    Canvas(modifier) {
        val stroke = size.minDimension * 0.12f
        val w = size.width
        val h = size.height
        drawLine(color, Offset(w * 0.22f, h * 0.52f), Offset(w * 0.42f, h * 0.72f), stroke, StrokeCap.Round)
        drawLine(color, Offset(w * 0.42f, h * 0.72f), Offset(w * 0.80f, h * 0.30f), stroke, StrokeCap.Round)
    }
}
