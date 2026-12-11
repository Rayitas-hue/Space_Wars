package com.game.spacewars.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import com.game.spacewars.Model.Bullet
import com.game.spacewars.Model.Enemy

@Composable
fun GameCanvasView(
    modifier: Modifier = Modifier,
    playerX: Float,
    playerY: Float,
    enemies: List<Enemy>,
    bullets: List<Bullet>,
    onSizeChanged: (Float, Float) -> Unit,
    onDrag: (Float, Float) -> Unit
) {
    Canvas(
        modifier = modifier
            .onSizeChanged { size ->
                onSizeChanged(size.width.toFloat(), size.height.toFloat())
            }
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    onDrag(dragAmount.x, dragAmount.y)
                }
            }
    ) {
        // Campo de estrellas estático y limpio para ambientar el espacio
        drawSpaceStars()

        // Proyectiles láser disparados desde el Halcón Milenario
        bullets.forEach { bullet ->
            drawLaserBolt(
                x = bullet.x,
                y = bullet.y
            )
        }

        // Enemigos: Cazas TIE
        enemies.forEach { enemy ->
            drawTieFighter(
                x = enemy.x,
                y = enemy.y
            )
        }

        // Jugador: Halcón Milenario
        drawMillenniumFalcon(
            x = playerX,
            y = playerY
        )
    }
}

private fun DrawScope.drawSpaceStars() {
    if (size.width <= 0f || size.height <= 0f) return
    val starFractions = listOf(
        Offset(0.08f, 0.06f) to 1.8f,
        Offset(0.24f, 0.14f) to 1.3f,
        Offset(0.41f, 0.09f) to 2.0f,
        Offset(0.63f, 0.18f) to 1.4f,
        Offset(0.82f, 0.07f) to 1.9f,
        Offset(0.91f, 0.23f) to 1.2f,
        Offset(0.15f, 0.34f) to 1.5f,
        Offset(0.35f, 0.42f) to 1.2f,
        Offset(0.57f, 0.31f) to 1.7f,
        Offset(0.76f, 0.45f) to 1.4f,
        Offset(0.19f, 0.61f) to 1.3f,
        Offset(0.48f, 0.68f) to 1.8f,
        Offset(0.71f, 0.59f) to 1.2f,
        Offset(0.88f, 0.74f) to 1.6f,
        Offset(0.11f, 0.83f) to 1.4f,
        Offset(0.39f, 0.89f) to 1.5f,
        Offset(0.66f, 0.85f) to 1.2f,
        Offset(0.85f, 0.92f) to 1.7f
    )
    starFractions.forEach { (fraction, radius) ->
        drawCircle(
            color = Color.White.copy(alpha = 0.65f),
            radius = radius,
            center = Offset(
                x = size.width * fraction.x,
                y = size.height * fraction.y
            )
        )
    }
}

private fun DrawScope.drawMillenniumFalcon(
    x: Float,
    y: Float
) {
    val hullColor = Color(0xFFD5DCE4)
    val hullDarkColor = Color(0xFF8C97A4)
    val outlineColor = Color(0xFF3A434E)
    val cockpitColor = Color(0xFF4FC3F7)
    val engineGlowColor = Color(0xFF29B6F6)

    // Resplandor de propulsión trasero
    drawRoundRect(
        color = engineGlowColor.copy(alpha = 0.45f),
        topLeft = Offset(x = x - 20f, y = y + 24f),
        size = Size(width = 40f, height = 8f),
        cornerRadius = CornerRadius(4f, 4f)
    )
    drawLine(
        color = Color(0xFFB3E5FC),
        start = Offset(x = x - 16f, y = y + 26f),
        end = Offset(x = x + 16f, y = y + 26f),
        strokeWidth = 3.5f,
        cap = StrokeCap.Round
    )

    // Mandíbulas frontales características del Halcón Milenario
    val leftMandible = Path().apply {
        moveTo(x - 16f, y - 4f)
        lineTo(x - 18f, y - 30f)
        lineTo(x - 8f, y - 30f)
        lineTo(x - 6f, y - 6f)
        close()
    }
    val rightMandible = Path().apply {
        moveTo(x + 6f, y - 6f)
        lineTo(x + 8f, y - 30f)
        lineTo(x + 18f, y - 30f)
        lineTo(x + 16f, y - 4f)
        close()
    }
    drawPath(path = leftMandible, color = hullColor)
    drawPath(path = leftMandible, color = outlineColor, style = Stroke(width = 1.6f))
    drawPath(path = rightMandible, color = hullColor)
    drawPath(path = rightMandible, color = outlineColor, style = Stroke(width = 1.6f))

    // Fuselaje circular/ovalado principal
    drawOval(
        color = hullColor,
        topLeft = Offset(x = x - 26f, y = y - 16f),
        size = Size(width = 52f, height = 42f)
    )
    drawOval(
        color = hullDarkColor.copy(alpha = 0.45f),
        topLeft = Offset(x = x - 22f, y = y - 10f),
        size = Size(width = 44f, height = 32f)
    )
    drawOval(
        color = outlineColor,
        topLeft = Offset(x = x - 26f, y = y - 16f),
        size = Size(width = 52f, height = 42f),
        style = Stroke(width = 2f)
    )

    // Cabina lateral derecha (característica asimétrica)
    val cockpitPath = Path().apply {
        moveTo(x + 14f, y - 6f)
        lineTo(x + 28f, y - 12f)
        lineTo(x + 31f, y - 6f)
        lineTo(x + 18f, y + 2f)
        close()
    }
    drawPath(path = cockpitPath, color = hullColor)
    drawPath(path = cockpitPath, color = outlineColor, style = Stroke(width = 1.5f))
    drawCircle(
        color = cockpitColor,
        radius = 2.6f,
        center = Offset(x = x + 28f, y = y - 9f)
    )

    // Detalle central y torreta superior
    drawCircle(
        color = hullDarkColor,
        radius = 6.5f,
        center = Offset(x = x, y = y + 3f)
    )
    drawCircle(
        color = outlineColor,
        radius = 6.5f,
        center = Offset(x = x, y = y + 3f),
        style = Stroke(width = 1.4f)
    )
}

private fun DrawScope.drawTieFighter(
    x: Float,
    y: Float
) {
    val panelColor = Color(0xFF374151)
    val panelBorderColor = Color(0xFF9CA3AF)
    val strutColor = Color(0xFF6B7280)
    val podColor = Color(0xFF4B5563)
    val viewportColor = Color(0xFFFF5252)

    // Ala izquierda hexagonal/panelada de caza TIE
    val leftWing = Path().apply {
        moveTo(x - 30f, y - 20f)
        lineTo(x - 18f, y - 24f)
        lineTo(x - 18f, y + 24f)
        lineTo(x - 30f, y + 20f)
        close()
    }
    // Ala derecha hexagonal/panelada de caza TIE
    val rightWing = Path().apply {
        moveTo(x + 18f, y - 24f)
        lineTo(x + 30f, y - 20f)
        lineTo(x + 30f, y + 20f)
        lineTo(x + 18f, y + 24f)
        close()
    }

    drawPath(path = leftWing, color = panelColor)
    drawPath(path = leftWing, color = panelBorderColor, style = Stroke(width = 1.8f))
    drawPath(path = rightWing, color = panelColor)
    drawPath(path = rightWing, color = panelBorderColor, style = Stroke(width = 1.8f))

    // Nervaduras internas de las alas
    listOf(-10f, 0f, 10f).forEach { offsetY ->
        drawLine(
            color = panelBorderColor.copy(alpha = 0.55f),
            start = Offset(x = x - 29f, y = y + offsetY),
            end = Offset(x = x - 18f, y = y + offsetY),
            strokeWidth = 1.2f
        )
        drawLine(
            color = panelBorderColor.copy(alpha = 0.55f),
            start = Offset(x = x + 18f, y = y + offsetY),
            end = Offset(x = x + 29f, y = y + offsetY),
            strokeWidth = 1.2f
        )
    }

    // Pilares horizontales que unen las alas a la cápsula central
    drawLine(
        color = strutColor,
        start = Offset(x = x - 18f, y = y),
        end = Offset(x = x + 18f, y = y),
        strokeWidth = 4.5f
    )

    // Cápsula esférica central y visor frontal
    drawCircle(
        color = podColor,
        radius = 10f,
        center = Offset(x = x, y = y)
    )
    drawCircle(
        color = panelBorderColor,
        radius = 10f,
        center = Offset(x = x, y = y),
        style = Stroke(width = 1.8f)
    )
    drawCircle(
        color = viewportColor,
        radius = 4f,
        center = Offset(x = x, y = y + 2f)
    )
}

private fun DrawScope.drawLaserBolt(
    x: Float,
    y: Float
) {
    val boltColor = Color(0xFFFF5252)
    val coreColor = Color(0xFFFFCDD2)

    drawRoundRect(
        color = boltColor,
        topLeft = Offset(x = x - 2.5f, y = y - 12f),
        size = Size(width = 5f, height = 22f),
        cornerRadius = CornerRadius(2.5f, 2.5f)
    )
    drawLine(
        color = coreColor,
        start = Offset(x = x, y = y - 10f),
        end = Offset(x = x, y = y + 7f),
        strokeWidth = 1.8f,
        cap = StrokeCap.Round
    )
}