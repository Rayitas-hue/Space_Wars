package com.game.spacewars.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import com.game.spacewars.Model.Bullet
import com.game.spacewars.Model.Enemy

@Composable
fun GameCanvasView(
    playerX: Float,
    playerY: Float,
    enemies: List<Enemy>,
    bullets: List<Bullet>,
    onSizeChanged: (width: Float, height: Float) -> Unit,
    onDrag: (dragX: Float, dragY: Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { size ->
                onSizeChanged(size.width.toFloat(), size.height.toFloat())
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDrag = { change, dragAmount ->
                        change.consume()
                        onDrag(dragAmount.x, dragAmount.y)
                    }
                )
            }
    ) {
        drawRect(color = Color.Black)
        drawPlayerShip(playerX = playerX, playerY = playerY)
        drawTieEnemies(enemies = enemies)
        drawBullets(bullets = bullets)
    }
}

private fun DrawScope.drawPlayerShip(
    playerX: Float,
    playerY: Float
) {
    val shipWith = 80f
    val shipHeight = 80f
    val left = playerX - shipWith / 2
    val top = playerY - shipHeight / 2
    val right = playerX + shipWith / 2
    val bottom = playerY + shipHeight / 2

    val hullLight = Color(0xFFE2E6EA)
    val hullMid = Color(0xFFB8C0C8)
    val hullDark = Color(0xFF7B848E)
    val hullBorder = Color(0xFF2A3138)
    val panelLine = Color(0xFF4F5861).copy(alpha = 0.85f)
    val cockpitGlass = Color(0xFF1A222A)
    val thrusterGlow = Color(0xFF38BDF8)

    val thrusterWidth = 36f
    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(
                thrusterGlow.copy(alpha = 0.35f),
                thrusterGlow,
                Color(0xFFE0F2FE),
                thrusterGlow,
                thrusterGlow.copy(alpha = 0.35f)
            ),
            startX = playerX - thrusterWidth / 2,
            endX = playerX + thrusterWidth / 2
        ),
        topLeft = Offset(playerX - thrusterWidth / 2, bottom - 2f),
        size = Size(thrusterWidth, 4f)
    )

    val falconPath = Path().apply {
        moveTo(playerX - 18f, top + 2f)
        lineTo(playerX - 11f, top + 2f)
        lineTo(playerX - 11f, top + 26f)

        lineTo(playerX - 5f, top + 20f)
        lineTo(playerX + 5f, top + 20f)
        lineTo(playerX + 11f, top + 26f)

        lineTo(playerX + 11f, top + 2f)
        lineTo(playerX + 18f, top + 2f)
        lineTo(playerX + 19f, top + 28f)

        lineTo(right - 4f, top + 20f)
        lineTo(right, playerY - 6f)
        lineTo(right, playerY + 12f)
        lineTo(right - 10f, bottom - 6f)
        lineTo(playerX + 20f, bottom - 2f)
        lineTo(playerX - 20f, bottom - 2f)
        lineTo(left + 10f, bottom - 6f)

        lineTo(left, playerY + 12f)
        lineTo(left, playerY - 6f)
        lineTo(left + 4f, top + 20f)
        lineTo(playerX - 19f, top + 28f)
        close()
    }

    drawPath(
        path = falconPath,
        brush = Brush.linearGradient(
            colors = listOf(hullLight, hullMid, hullDark),
            start = Offset(playerX, top),
            end = Offset(playerX, bottom)
        )
    )
    drawPath(
        path = falconPath,
        color = hullBorder,
        style = Stroke(width = 2f)
    )

    val podCenterX = right + 3f
    val podCenterY = playerY + 6f
    drawLine(
        color = hullDark,
        start = Offset(playerX + 16f, playerY + 2f),
        end = Offset(podCenterX, podCenterY),
        strokeWidth = 5f
    )
    drawLine(
        color = hullBorder,
        start = Offset(playerX + 16f, playerY + 2f),
        end = Offset(podCenterX, podCenterY),
        strokeWidth = 1.5f
    )

    val podPath = Path().apply {
        moveTo(podCenterX - 4f, podCenterY - 6f)
        lineTo(podCenterX + 4f, podCenterY - 6f)
        lineTo(podCenterX + 7f, podCenterY)
        lineTo(podCenterX + 4f, podCenterY + 6f)
        lineTo(podCenterX - 4f, podCenterY + 6f)
        lineTo(podCenterX - 7f, podCenterY)
        close()
    }
    drawPath(path = podPath, color = hullMid)
    drawPath(
        path = podPath,
        color = hullBorder,
        style = Stroke(width = 1.5f)
    )
    drawRect(
        color = cockpitGlass,
        topLeft = Offset(podCenterX - 1f, podCenterY - 4.5f),
        size = Size(4.5f, 2.5f)
    )

    val domePath = Path().apply {
        moveTo(playerX - 5f, playerY - 1f)
        lineTo(playerX + 5f, playerY - 1f)
        lineTo(playerX + 8f, playerY + 4f)
        lineTo(playerX + 5f, playerY + 9f)
        lineTo(playerX - 5f, playerY + 9f)
        lineTo(playerX - 8f, playerY + 4f)
        close()
    }
    drawPath(path = domePath, color = hullLight.copy(alpha = 0.85f))
    drawPath(
        path = domePath,
        color = panelLine,
        style = Stroke(width = 1.2f)
    )

    val dishPath = Path().apply {
        moveTo(playerX - 16f, playerY - 6f)
        lineTo(playerX - 11f, playerY - 6f)
        lineTo(playerX - 10f, playerY - 3f)
        lineTo(playerX - 11f, playerY)
        lineTo(playerX - 16f, playerY)
        lineTo(playerX - 17f, playerY - 3f)
        close()
    }
    drawPath(path = dishPath, color = hullDark)
    drawPath(
        path = dishPath,
        color = hullBorder,
        style = Stroke(width = 1.1f)
    )

    drawLine(
        color = panelLine,
        start = Offset(playerX - 14.5f, top + 3f),
        end = Offset(playerX - 14.5f, top + 27f),
        strokeWidth = 1.1f
    )
    drawLine(
        color = panelLine,
        start = Offset(playerX + 14.5f, top + 3f),
        end = Offset(playerX + 14.5f, top + 27f),
        strokeWidth = 1.1f
    )
    drawLine(
        color = panelLine,
        start = Offset(left + 6f, playerY + 4f),
        end = Offset(playerX - 8f, playerY + 4f),
        strokeWidth = 1.1f
    )
    drawLine(
        color = panelLine,
        start = Offset(playerX + 8f, playerY + 4f),
        end = Offset(right - 6f, playerY + 4f),
        strokeWidth = 1.1f
    )
}

private fun DrawScope.drawTieEnemies(enemies: List<Enemy>) {
    enemies.forEach { enemy ->
        val enemyWidth = 60f
        val enemyHeight = 40f

        val left = enemy.x - enemyWidth / 2
        val right = enemy.x + enemyWidth / 2
        val top = enemy.y - enemyHeight / 2
        val bottom = enemy.y + enemyHeight / 2

        val wingWidth = enemyWidth * 0.22f
        val strutY = enemy.y

        val panelColor = Color(0xFF3A434E)
        val panelBorder = Color(0xFF9AA5B1)
        val strutColor = Color(0xFF7B8794)
        val hullColor = Color(0xFFB0BAC5)
        val viewportColor = Color(0xFF1E293B)
        val viewportGlint = Color(0xFFE2E8F0)

        drawLine(
            color = strutColor,
            start = Offset(left + wingWidth, strutY),
            end = Offset(right - wingWidth, strutY),
            strokeWidth = enemyHeight * 0.14f
        )

        val leftWingPath = Path().apply {
            val inset = wingWidth * 0.22f
            moveTo(left + inset, top)
            lineTo(left + wingWidth, top + inset * 0.5f)
            lineTo(left + wingWidth, bottom - inset * 0.5f)
            lineTo(left + inset, bottom)
            lineTo(left, bottom - inset)
            lineTo(left, top + inset)
            close()
        }
        drawPath(path = leftWingPath, color = panelColor)
        drawPath(
            path = leftWingPath,
            color = panelBorder,
            style = Stroke(width = 1.5f)
        )

        val rightWingPath = Path().apply {
            val inset = wingWidth * 0.22f
            moveTo(right - wingWidth, top + inset * 0.5f)
            lineTo(right - inset, top)
            lineTo(right, top + inset)
            lineTo(right, bottom - inset)
            lineTo(right - inset, bottom)
            lineTo(right - wingWidth, bottom - inset * 0.5f)
            close()
        }
        drawPath(path = rightWingPath, color = panelColor)
        drawPath(
            path = rightWingPath,
            color = panelBorder,
            style = Stroke(width = 1.5f)
        )

        val midWingOffset = wingWidth * 0.52f
        drawLine(
            color = panelBorder.copy(alpha = 0.65f),
            start = Offset(left + midWingOffset, top + 4f),
            end = Offset(left + midWingOffset, bottom - 4f),
            strokeWidth = 1f
        )
        drawLine(
            color = panelBorder.copy(alpha = 0.65f),
            start = Offset(right - midWingOffset, top + 4f),
            end = Offset(right - midWingOffset, bottom - 4f),
            strokeWidth = 1f
        )

        val podRadius = minOf(enemyWidth, enemyHeight) * 0.27f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFE2E8F0), hullColor, Color(0xFF52606D)),
                center = Offset(enemy.x - podRadius * 0.3f, enemy.y - podRadius * 0.3f),
                radius = podRadius * 1.3f
            ),
            radius = podRadius,
            center = Offset(enemy.x, enemy.y)
        )

        val cockpitRadius = podRadius * 0.52f
        drawCircle(
            color = viewportColor,
            radius = cockpitRadius,
            center = Offset(enemy.x, enemy.y)
        )

        drawCircle(
            color = viewportGlint.copy(alpha = 0.85f),
            radius = cockpitRadius * 0.28f,
            center = Offset(enemy.x - cockpitRadius * 0.3f, enemy.y - cockpitRadius * 0.3f)
        )
    }
}

private fun DrawScope.drawBullets(bullets: List<Bullet>) {
    bullets.forEach { bullet ->
        drawRect(
            color = Color.Yellow,
            topLeft = Offset(bullet.x - 4f, bullet.y - 15f),
            size = Size(8f, 20f)
        )
    }
}