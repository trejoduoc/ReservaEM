package com.sebatrejo.resem.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.geometry.CornerRadius

@Composable
fun CourtIllustration(name: String, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.clip(RoundedCornerShape(18.dp))) {
        val width = size.width
        val height = size.height
        val inset = 12.dp.toPx()
        val lineWidth = 2.dp.toPx()
        val label = name.lowercase()
        val fieldColor = when {
            "piscina" in label -> Color(0xFF258FA5)
            "tenis" in label -> Color(0xFFC97749)
            "musculación" in label || "boxeo" in label -> Color(0xFF455A64)
            "gimnasio" in label || "handball" in label || "vóleibol" in label -> Color(0xFFB88C53)
            "trote" in label || "calistenia" in label -> Color(0xFF65945B)
            else -> Color(0xFF38845B)
        }
        val marking = Color.White.copy(alpha = 0.88f)

        drawRect(fieldColor)
        drawRoundRect(
            color = marking,
            topLeft = Offset(inset, inset),
            size = Size(width - inset * 2, height - inset * 2),
            cornerRadius = CornerRadius(8.dp.toPx()),
            style = Stroke(lineWidth)
        )

        when {
            "piscina" in label -> {
                for (lane in 1..5) {
                    val x = inset + (width - inset * 2) * lane / 6
                    drawLine(marking, Offset(x, inset), Offset(x, height - inset), lineWidth)
                    for (marker in 1..5) {
                        val y = inset + (height - inset * 2) * marker / 6
                        drawCircle(marking.copy(alpha = 0.55f), 3.dp.toPx(), Offset(x, y))
                    }
                }
            }
            "tenis" in label -> {
                drawRect(
                    marking,
                    Offset(inset + width * 0.12f, inset + height * 0.16f),
                    Size(width * 0.76f, height * 0.68f),
                    style = Stroke(lineWidth)
                )
                drawLine(marking, Offset(width / 2, inset), Offset(width / 2, height - inset), lineWidth)
                drawLine(marking, Offset(inset, height / 2), Offset(width - inset, height / 2), lineWidth)
            }
            "fútbol" in label -> {
                drawLine(marking, Offset(width / 2, inset), Offset(width / 2, height - inset), lineWidth)
                drawCircle(marking, height * 0.18f, Offset(width / 2, height / 2), style = Stroke(lineWidth))
                drawRect(marking, Offset(inset, height * 0.28f), Size(width * 0.16f, height * 0.44f), style = Stroke(lineWidth))
                drawRect(marking, Offset(width - inset - width * 0.16f, height * 0.28f), Size(width * 0.16f, height * 0.44f), style = Stroke(lineWidth))
            }
            "gimnasio" in label || "handball" in label || "vóleibol" in label -> {
                drawLine(marking, Offset(width / 2, inset), Offset(width / 2, height - inset), lineWidth)
                drawCircle(marking, height * 0.16f, Offset(width / 2, height / 2), style = Stroke(lineWidth))
                drawLine(marking, Offset(width * 0.2f, inset), Offset(width * 0.2f, height - inset), lineWidth)
                drawLine(marking, Offset(width * 0.8f, inset), Offset(width * 0.8f, height - inset), lineWidth)
            }
            "trote" in label -> {
                drawRoundRect(
                    marking,
                    Offset(width * 0.2f, height * 0.25f),
                    Size(width * 0.6f, height * 0.5f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(height * 0.2f),
                    style = Stroke(lineWidth)
                )
                drawRoundRect(
                    marking.copy(alpha = 0.55f),
                    Offset(width * 0.29f, height * 0.34f),
                    Size(width * 0.42f, height * 0.32f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(height * 0.14f),
                    style = Stroke(lineWidth)
                )
            }
            "boxeo" in label -> {
                drawRect(marking, Offset(width * 0.3f, height * 0.2f), Size(width * 0.4f, height * 0.6f), style = Stroke(lineWidth))
                for (rope in 1..3) {
                    val y = height * (0.28f + rope * 0.16f)
                    drawLine(marking, Offset(width * 0.3f, y), Offset(width * 0.7f, y), lineWidth)
                }
            }
            "yoga" in label || "pilates" in label -> {
                for (mat in 1..3) {
                    val x = width * (0.24f + mat * 0.17f)
                    drawRoundRect(
                        marking,
                        Offset(x, height * 0.26f),
                        Size(width * 0.1f, height * 0.48f),
                        cornerRadius = CornerRadius(8.dp.toPx()),
                        style = Stroke(lineWidth)
                    )
                }
            }
            "calistenia" in label || "musculación" in label -> {
                for (station in 1..3) {
                    val x = width * (0.2f + station * 0.2f)
                    drawLine(marking, Offset(x, height * 0.3f), Offset(x, height * 0.7f), lineWidth)
                    drawLine(marking, Offset(x - width * 0.06f, height * 0.3f), Offset(x + width * 0.06f, height * 0.3f), lineWidth)
                    drawLine(marking, Offset(x - width * 0.06f, height * 0.7f), Offset(x + width * 0.06f, height * 0.7f), lineWidth)
                }
            }
            else -> {
                drawLine(marking, Offset(width / 2, inset), Offset(width / 2, height - inset), lineWidth)
                drawCircle(marking, height * 0.16f, Offset(width / 2, height / 2), style = Stroke(lineWidth))
            }
        }
    }
}