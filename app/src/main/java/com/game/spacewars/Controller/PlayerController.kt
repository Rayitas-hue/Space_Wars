package com.game.spacewars.Controller

import com.game.spacewars.Model.Bullet
import com.game.spacewars.Model.Player

// Controlador encargado del movimiento, disparo y posicionamiento inicial del jugador
class PlayerController(
    private val shipWidth: Float = 80f,
    private val shipHeight: Float = 80f,
    private val muzzleOffsetY: Float = 40f,
    private val bottomOffsetY: Float = 80f
) {
    // Calcula la posición inicial del jugador centrada en la parte inferior
    fun initialPosition(screenWidth: Float, screenHeight: Float): Pair<Float, Float> {
        val startX = screenWidth / 2f
        val startY = screenHeight - bottomOffsetY
        return startX to startY
    }

    // Actualiza la posición del jugador aplicando límites de pantalla durante la partida
    fun movePlayer(
        player: Player,
        dragX: Float,
        dragY: Float,
        screenWidth: Float,
        screenHeight: Float,
        canMove: Boolean
    ): Player {
        if (!canMove || screenWidth <= 0f || screenHeight <= 0f) {
            return player
        }
        val halfWidth = shipWidth / 2f
        val halfHeight = shipHeight / 2f
        val maxX = (screenWidth - halfWidth).coerceAtLeast(halfWidth)
        val maxY = (screenHeight - halfHeight).coerceAtLeast(halfHeight)

        val nextX = (player.x + dragX).coerceIn(halfWidth, maxX)
        val nextY = (player.y + dragY).coerceIn(halfHeight, maxY)
        return player.copy(x = nextX, y = nextY)
    }

    // Genera un nuevo proyectil en la parte frontal de la nave
    fun fireBullet(player: Player): Bullet {
        return Bullet(
            x = player.x,
            y = player.y - muzzleOffsetY
        )
    }

}