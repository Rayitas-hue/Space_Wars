package com.game.spacewars.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.game.spacewars.Controller.PlayerController
import com.game.spacewars.Engine.GameEngine
import com.game.spacewars.Model.Player
import com.game.spacewars.ui.components.GameActionControls
import com.game.spacewars.ui.components.GameCanvasView
import com.game.spacewars.ui.components.GameHud
import com.game.spacewars.ui.components.GameStatusBanner
import kotlinx.coroutines.delay

@Composable
fun GameScreen() {
    val playerController = remember { PlayerController() }
    val gameEngine = remember { GameEngine() }
    var gameState by remember { mutableStateOf(gameEngine.createInitialState()) }

    fun buildPlayer(): Player = Player(
        x = gameState.playerX,
        y = gameState.playerY,
        lives = gameState.lives
    )

    fun restartMatch() {
        val (startX, startY) = playerController.initialPosition(
            screenWidth = gameState.screenWidth,
            screenHeight = gameState.screenHeight
        )
        gameState = gameEngine.restartGame(
            state = gameState,
            initialPlayerX = startX,
            initialPlayerY = startY
        )
    }

    // Disparo automático del jugador mientras la partida esté activa
    LaunchedEffect(gameState.gameStarted) {
        while (gameState.gameStarted) {
            val bullet = playerController.fireBullet(buildPlayer())
            gameState = gameEngine.addBullet(state = gameState, bullet = bullet)
            delay(350L)
        }
    }

    // Ciclo de avance de proyectiles
    LaunchedEffect(gameState.gameStarted) {
        while (gameState.gameStarted) {
            delay(16L)
            gameState = gameEngine.stepBullets(state = gameState)
        }
    }

    // Ciclo de movimiento horizontal y descenso de enemigos
    LaunchedEffect(gameState.gameStarted) {
        while (gameState.gameStarted) {
            delay(30L)
            gameState = gameEngine.stepEnemiesHorizontal(state = gameState)
        }
    }

    // Ciclo de colisiones, puntuación, vidas y fin de partida
    LaunchedEffect(gameState.gameStarted) {
        while (gameState.gameStarted) {
            gameState = gameEngine.stepCollisionsAndRules(state = gameState)
            delay(16L)
        }
    }

    // Ciclo de aparición de enemigos
    LaunchedEffect(gameState.gameStarted) {
        while (gameState.gameStarted) {
            delay(100L)
            gameState = gameEngine.spawnEnemyIfNeeded(state = gameState)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        GameHud(
            score = gameState.score,
            lives = gameState.lives
        )

        GameStatusBanner(
            gameStarted = gameState.gameStarted,
            gameOver = gameState.gameOver
        )

        GameCanvasView(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            playerX = gameState.playerX,
            playerY = gameState.playerY,
            enemies = gameState.enemies,
            bullets = gameState.bullets,
            onSizeChanged = { width, height ->
                val (startX, startY) = playerController.initialPosition(
                    screenWidth = width,
                    screenHeight = height
                )
                gameState = gameEngine.updateScreenSize(
                    state = gameState,
                    width = width,
                    height = height,
                    initialPlayerX = startX,
                    initialPlayerY = startY
                )
            },
            onDrag = { dragX, dragY ->
                val movedPlayer = playerController.movePlayer(
                    player = buildPlayer(),
                    dragX = dragX,
                    dragY = dragY,
                    screenWidth = gameState.screenWidth,
                    screenHeight = gameState.screenHeight,
                    canMove = gameState.gameStarted
                )
                gameState = gameEngine.updatePlayerPosition(
                    state = gameState,
                    newX = movedPlayer.x,
                    newY = movedPlayer.y
                )
            }
        )

        GameActionControls(
            gameStarted = gameState.gameStarted,
            gameOver = gameState.gameOver,
            onStart = { gameState = gameEngine.startGame(state = gameState) },
            onRestart = { restartMatch() }
        )
    }
}