package com.game.spacewars.Engine

import com.game.spacewars.Game.createEnemyFormation
import com.game.spacewars.Game.generateEnemy
import com.game.spacewars.Game.isGameOver
import com.game.spacewars.Game.removeBottomEnemies
import com.game.spacewars.Game.resolveBulletEnemyCollisions
import com.game.spacewars.Game.resolvePlayerEnemyCollisions
import com.game.spacewars.Game.updateBullets
import com.game.spacewars.Game.updateEnemiesHorizontal
import com.game.spacewars.Model.Bullet
import com.game.spacewars.Model.Enemy
import com.game.spacewars.Model.Player

// Estado general de la partida
data class GameState(
    val gameStarted: Boolean = false,
    val gameOver: Boolean = false,
    val score: Int = 0,
    val lives: Int = 3,
    val playerX: Float = 0f,
    val playerY: Float = 0f,
    val playerInitialized: Boolean = false,
    val screenWidth: Float = 0f,
    val screenHeight: Float = 0f,
    val enemies: List<Enemy> = emptyList(),
    val enemyDirection: Float = 1f,
    val bullets: List<Bullet> = emptyList()
)

// Motor encargado de coordinar el estado de la partida apoyándose en GameLogic
class GameEngine {
    // Crea el estado inicial por defecto del juego
    fun createInitialState(): GameState = GameState()

    // Marca la partida como activa y limpia el estado de game over
    fun startGame(state: GameState): GameState {
        return state.copy(
            gameStarted = true,
            gameOver = false
        )
    }

    // Reinicia todos los valores de la partida y crea la formación inicial de enemigos
    fun restartGame(
        state: GameState,
        initialPlayerX: Float,
        initialPlayerY: Float
    ): GameState {
        return state.copy(
            gameStarted = true,
            gameOver = false,
            score = 0,
            lives = 3,
            bullets = emptyList(),
            enemies = createEnemyFormation(
                screenWidth = state.screenWidth,
                screenHeight = state.screenHeight
            ),
            enemyDirection = 1f,
            playerX = initialPlayerX,
            playerY = initialPlayerY
        )
    }

    // Actualiza dimensiones de pantalla e inicializa jugador y enemigos en la primera carga
    fun updateScreenSize(
        state: GameState,
        width: Float,
        height: Float,
        initialPlayerX: Float,
        initialPlayerY: Float
    ): GameState {
        if (state.playerInitialized) {
            return state.copy(
                screenWidth = width,
                screenHeight = height
            )
        }
        return state.copy(
            screenWidth = width,
            screenHeight = height,
            playerX = initialPlayerX,
            playerY = initialPlayerY,
            enemies = createEnemyFormation(
                screenWidth = width,
                screenHeight = height
            ),
            playerInitialized = true
        )
    }

    // Actualiza la posición del jugador dentro del estado actual
    fun updatePlayerPosition(
        state: GameState,
        newX: Float,
        newY: Float
    ): GameState {
        return state.copy(
            playerX = newX,
            playerY = newY
        )
    }

    // Agrega un nuevo proyectil cuando la partida está activa
    fun addBullet(state: GameState, bullet: Bullet): GameState {
        if (!state.gameStarted) return state
        return state.copy(bullets = state.bullets + bullet)
    }

    // Avanza la posición de los proyectiles y descarta los que salen de pantalla
    fun stepBullets(state: GameState): GameState {
        if (!state.gameStarted) return state
        return state.copy(bullets = updateBullets(bullets = state.bullets))
    }

    // Mueve la formación enemiga horizontalmente y controla rebote o descenso
    fun stepEnemiesHorizontal(state: GameState): GameState {
        if (!state.gameStarted || state.screenWidth <= 0f || state.enemies.isEmpty()) {
            return state
        }
        val (updatedEnemies, nextDirection) = updateEnemiesHorizontal(
            enemies = state.enemies,
            currentDirection = state.enemyDirection,
            screenWidth = state.screenWidth
        )
        return state.copy(
            enemies = updatedEnemies,
            enemyDirection = nextDirection
        )
    }

    // Genera un nuevo enemigo en la parte superior si no se supera el máximo activo
    fun spawnEnemyIfNeeded(state: GameState, maxEnemies: Int = 8): GameState {
        if (!state.gameStarted || state.screenWidth <= 0f || state.enemies.size > maxEnemies) {
            return state
        }
        return state.copy(
            enemies = state.enemies + generateEnemy(screenWidth = state.screenWidth)
        )
    }

    // Resuelve colisiones de proyectiles y nave, elimina enemigos en borde inferior y evalúa game over
    fun stepCollisionsAndRules(state: GameState): GameState {
        if (!state.gameStarted) return state

        val (remainingBullets, afterBulletHits, updatedScore) = resolveBulletEnemyCollisions(
            bullets = state.bullets,
            enemies = state.enemies,
            currentScore = state.score
        )

        val currentPlayer = Player(
            x = state.playerX,
            y = state.playerY,
            lives = state.lives
        )
        val (updatedPlayer, afterShipHits) = resolvePlayerEnemyCollisions(
            player = currentPlayer,
            enemies = afterBulletHits
        )

        val enemiesAfterBottomCheck = if (state.screenHeight > 0f) {
            removeBottomEnemies(
                enemies = afterShipHits,
                screenHeight = state.screenHeight
            )
        } else {
            afterShipHits
        }

        val gameEnded = isGameOver(updatedPlayer.lives)

        return state.copy(
            bullets = remainingBullets,
            enemies = enemiesAfterBottomCheck,
            score = updatedScore,
            lives = updatedPlayer.lives,
            gameStarted = !gameEnded,
            gameOver = gameEnded
        )
    }
}