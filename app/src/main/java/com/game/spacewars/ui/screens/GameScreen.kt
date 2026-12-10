package com.game.spacewars.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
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
import com.game.spacewars.Game.createEnemyFormation
import com.game.spacewars.Game.generateEnemy
import com.game.spacewars.Game.removeBottomEnemies
import com.game.spacewars.Game.resolveBulletEnemyCollisions
import com.game.spacewars.Game.resolvePlayerEnemyCollisions
import com.game.spacewars.Game.updateBullets
import com.game.spacewars.Game.updateEnemiesHorizontal
import com.game.spacewars.Model.Bullet
import com.game.spacewars.Model.Player
import com.game.spacewars.ui.components.GameActionControls
import com.game.spacewars.ui.components.GameCanvasView
import com.game.spacewars.ui.components.GameHud
import com.game.spacewars.ui.components.GameStatusBanner
import kotlinx.coroutines.delay

@Composable
fun GameScreen() {
    val playerController = remember { PlayerController() }

    var gameStarted by remember { mutableStateOf(false) }
    var playerX by remember { mutableStateOf(0f) }
    var playerY by remember { mutableStateOf(0f) }
    var playerInitialized by remember { mutableStateOf(false) }
    var screenWidth by remember { mutableStateOf(0f) }
    var screenHeight by remember { mutableStateOf(0f) }
    var score by remember { mutableStateOf(0) }
    var lives by remember { mutableStateOf(3) }
    var gameOver by remember { mutableStateOf(false) }

    var enemies by remember { mutableStateOf(createEnemyFormation()) }
    var enemyDirection by remember { mutableStateOf(1f) }
    var bullets by remember { mutableStateOf(listOf<Bullet>()) }

    LaunchedEffect(gameStarted) {
        while (gameStarted) {
            bullets = bullets + playerController.fireBullet(
                Player(x = playerX, y = playerY, lives = lives)
            )
            delay(350L)
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            delay(16L)
            if (gameStarted) {
                bullets = updateBullets(bullets = bullets)
            }
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            delay(30L)
            if (gameStarted && screenWidth > 0f && enemies.isNotEmpty()) {
                val (updatedEnemies, nextDirection) = updateEnemiesHorizontal(
                    enemies = enemies,
                    currentDirection = enemyDirection,
                    screenWidth = screenWidth
                )
                enemies = updatedEnemies
                enemyDirection = nextDirection
            }
        }
    }

    LaunchedEffect(gameStarted) {
        while (gameStarted) {
            val (remainingBullets, afterBulletHits, updatedScore) = resolveBulletEnemyCollisions(
                bullets = bullets,
                enemies = enemies,
                currentScore = score
            )
            bullets = remainingBullets
            enemies = afterBulletHits
            score = updatedScore

            val currentPlayer = Player(x = playerX, y = playerY, lives = lives)
            val (updatedPlayer, afterShipHits) = resolvePlayerEnemyCollisions(
                player = currentPlayer,
                enemies = enemies
            )
            enemies = afterShipHits
            lives = updatedPlayer.lives

            if (lives == 0) {
                gameStarted = false
                gameOver = true
            }

            if (screenHeight > 0f) {
                enemies = removeBottomEnemies(
                    enemies = enemies,
                    screenHeight = screenHeight
                )
            }

            delay(16L)
        }
    }

    LaunchedEffect(gameStarted) {
        while (gameStarted) {
            delay(100L)
            if (enemies.size <= 8 && screenWidth > 0f) {
                enemies = enemies + generateEnemy(screenWidth = screenWidth)
            }
        }
    }

    fun restGame() {
        score = 0
        lives = 3
        bullets = emptyList()
        enemies = createEnemyFormation(screenWidth = screenWidth, screenHeight = screenHeight)
        enemyDirection = 1f
        val (startX, startY) = playerController.initialPosition(screenWidth, screenHeight)
        playerX = startX
        playerY = startY
        gameOver = false
        gameStarted = true
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        GameHud(score = score, lives = lives)

        GameStatusBanner(
            gameStarted = gameStarted,
            gameOver = gameOver
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            GameCanvasView(
                playerX = playerX,
                playerY = playerY,
                enemies = enemies,
                bullets = bullets,
                onSizeChanged = { width, height ->
                    screenWidth = width
                    screenHeight = height
                    if (!playerInitialized) {
                        val (startX, startY) = playerController.initialPosition(
                            screenWidth = screenWidth,
                            screenHeight = screenHeight
                        )
                        playerX = startX
                        playerY = startY
                        enemies = createEnemyFormation(
                            screenWidth = screenWidth,
                            screenHeight = screenHeight
                        )
                        playerInitialized = true
                    }
                },
                onDrag = { dragX, dragY ->
                    val movedPlayer = playerController.movePlayer(
                        player = Player(x = playerX, y = playerY, lives = lives),
                        dragX = dragX,
                        dragY = dragY,
                        screenWidth = screenWidth,
                        screenHeight = screenHeight,
                        canMove = gameStarted
                    )
                    playerX = movedPlayer.x
                    playerY = movedPlayer.y
                }
            )
        }

        GameActionControls(
            gameStarted = gameStarted,
            gameOver = gameOver,
            onStart = { gameStarted = true },
            onRestart = { restGame() }
        )
    }
}