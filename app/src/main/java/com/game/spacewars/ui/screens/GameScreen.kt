package com.game.spacewars.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.game.spacewars.Controller.PlayerController
import com.game.spacewars.Engine.GameEngine
import com.game.spacewars.Model.Player
import com.game.spacewars.ui.components.GameActionControls
import com.game.spacewars.ui.components.GameCanvasView
import com.game.spacewars.ui.components.GameHud
import com.game.spacewars.ui.components.GameStatusBanner
import kotlinx.coroutines.launch

@Composable
fun GameScreen() {
    val playerController = remember { PlayerController() }
    val gameEngine = remember { GameEngine() }
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    val gameState by gameEngine.uiState.collectAsState()

    val isGameActive = gameState.gameStarted && !gameState.gameOver

    fun currentPlayer(): Player = Player(
        x = gameState.playerX,
        y = gameState.playerY,
        lives = gameState.lives
    )

    fun handleStart() {
        gameEngine.startGame()
    }

    fun handleRestart() {
        val (startX, startY) = playerController.initialPosition(
            screenWidth = gameState.screenWidth,
            screenHeight = gameState.screenHeight
        )
        gameEngine.restartGame(
            initialPlayerX = startX,
            initialPlayerY = startY
        )
    }

    fun handleScreenSizeChanged(width: Float, height: Float) {
        val (startX, startY) = playerController.initialPosition(
            screenWidth = width,
            screenHeight = height
        )
        gameEngine.updateScreenSize(
            width = width,
            height = height,
            initialPlayerX = startX,
            initialPlayerY = startY
        )
    }

    fun handlePlayerDrag(dragX: Float, dragY: Float) {
        if (!isGameActive) return
        val movedPlayer = playerController.movePlayer(
            player = currentPlayer(),
            dragX = dragX,
            dragY = dragY,
            screenWidth = gameState.screenWidth,
            screenHeight = gameState.screenHeight,
            canMove = isGameActive
        )
        gameEngine.updatePlayerPosition(
            newX = movedPlayer.x,
            newY = movedPlayer.y
        )
    }

    // Coordina el bucle periódico solo cuando la partida se encuentra activa
    LaunchedEffect(isGameActive) {
        if (isGameActive) {
            gameEngine.startLoop(
                scope = scope,
                tickDelayMs = GameEngine.DEFAULT_TICK_DELAY_MS
            )
        } else {
            gameEngine.stopLoop()
        }
    }

    // Detiene el bucle y pausa la partida activa cuando la app pasa a segundo plano o se bloquea la pantalla
    DisposableEffect(lifecycleOwner, gameEngine) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP || event == Lifecycle.Event.ON_PAUSE) {
                scope.launch {
                    if (gameEngine.isSimulationActive(gameEngine.currentState)) {
                        gameEngine.pauseGame()
                    }
                    gameEngine.stopLoop()
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Detiene cualquier ciclo pendiente cuando la pantalla abandona la composición
    DisposableEffect(gameEngine) {
        onDispose {
            scope.launch {
                gameEngine.stopLoop()
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF04060C))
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
            onSizeChanged = ::handleScreenSizeChanged,
            onDrag = ::handlePlayerDrag
        )

        GameActionControls(
            gameStarted = gameState.gameStarted,
            gameOver = gameState.gameOver,
            onStart = ::handleStart,
            onRestart = ::handleRestart
        )
    }

}