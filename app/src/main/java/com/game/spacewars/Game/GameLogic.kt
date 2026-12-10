package com.game.spacewars.Game

import com.game.spacewars.Model.Bullet
import com.game.spacewars.Model.Enemy
import com.game.spacewars.Model.Player
import kotlin.math.abs
import kotlin.random.Random

// Movimiento y eliminación de proyectiles
fun updateBullets(bullets: List<Bullet>, bulletSpeed: Float = 20f): List<Bullet> {
    return bullets
        // Desplazar cada proyectil hacia arriba en el eje Y
        .map { bullet -> bullet.copy(y = bullet.y - bulletSpeed) }
        // Eliminar los proyectiles cuando salen de la pantalla
        .filter { bullet -> bullet.y > 0f }
}

// Movimiento horizontal y descenso de los enemigos al llegar a los bordes
fun updateEnemiesHorizontal(
    enemies: List<Enemy>,
    currentDirection: Float,
    screenWidth: Float,
    enemyWidth: Float = 60f,
    speed: Float = 8f,
    dropDistance: Float = 20f
): Pair<List<Enemy>, Float> { // Retorna la lista de enemigos actualizada y la nueva dirección
    if (screenWidth <= 0f || enemies.isEmpty()) {
        return enemies to currentDirection
    }
    // Calcular márgenes y bordes extremos de la formación
    val margin = enemyWidth / 2f
    val leftEdge = enemies.minOf { it.x - margin }
    val rightEdge = enemies.maxOf { it.x + margin }
    // Detectar si algún enemigo alcanzó el borde izquierdo o derecho
    val reachedEdge = (currentDirection > 0f && rightEdge + speed >= screenWidth) ||
            (currentDirection < 0f && leftEdge - speed <= 0f)
    // Invertir dirección si alcanzó un borde y actualizar posición X (y descenso en Y)
    val nextDirection = if (reachedEdge) -currentDirection else currentDirection
    val movedEnemies = enemies.map { enemy ->
        val droppedY = if (reachedEdge) enemy.y + dropDistance else enemy.y
        enemy.copy(x = enemy.x + (speed * nextDirection), y = droppedY)
    }
    return movedEnemies to nextDirection
}

// Generación aleatoria de un enemigo en la parte superior
fun generateEnemy(screenWidth: Float, enemyWidth: Float = 60f, spawnY: Float = 40f): Enemy {
    val randomX = Random.nextFloat() * (screenWidth - enemyWidth) + enemyWidth / 2f
    return Enemy(x = randomX, y = spawnY)
}

// Crear la formación inicial de enemigos
fun createEnemyFormation(screenWidth: Float = 600f, screenHeight: Float = 800f): List<Enemy> {
    return listOf(
        Enemy(x = screenWidth * 0.25f, y = screenHeight * 0.18f),
        Enemy(x = screenWidth * 0.50f, y = screenHeight * 0.18f),
        Enemy(x = screenWidth * 0.75f, y = screenHeight * 0.18f)
    )
}

// Colisiones entre enemigos y proyectiles
fun resolveBulletEnemyCollisions(
    bullets: List<Bullet>,
    enemies: List<Enemy>,
    currentScore: Int,
    pointsPerEnemy: Int = 100
): Triple<List<Bullet>, List<Enemy>, Int> {
    val hitBullets = mutableSetOf<Bullet>()
    val hitEnemies = mutableSetOf<Enemy>()

    bullets.forEach { bullet ->
        enemies.forEach { enemy ->
            val collisionX = abs(bullet.x - enemy.x) < 34f
            val collisionY = abs(bullet.y - enemy.y) < 20f
            if (collisionX && collisionY) {
                hitBullets.add(bullet)
                hitEnemies.add(enemy)
            }
        }
    }

    val remainingBullets = bullets.filterNot { it in hitBullets }
    val remainingEnemies = enemies.filterNot { it in hitEnemies }
    val updatedScore = currentScore + (hitEnemies.size * pointsPerEnemy)
    return Triple(remainingBullets, remainingEnemies, updatedScore)
}

// Colisiones entre enemigos y la nave del jugador
fun resolvePlayerEnemyCollisions(
    player: Player,
    enemies: List<Enemy>
): Pair<Player, List<Enemy>> {
    val hitShip = enemies.filter { enemy ->
        val collisionX = abs(enemy.x - player.x) < 70f
        val collisionY = abs(enemy.y - player.y) < 50f
        collisionX && collisionY
    }
    val remainingEnemies = enemies.filterNot { it in hitShip }
    val updatedLives = (player.lives - hitShip.size).coerceAtLeast(0)
    return player.copy(lives = updatedLives) to remainingEnemies
}

// Eliminación de los enemigos que lleguen al límite inferior de la pantalla
fun removeBottomEnemies(
    enemies: List<Enemy>,
    screenHeight: Float,
    bottomMargin: Float = 100f
): List<Enemy> {
    return enemies.filterNot { enemy -> enemy.y + bottomMargin >= screenHeight }
}

// Evalúa si la partida ha terminado según las vidas restantes
fun isGameOver(lives: Int): Boolean {
    return lives <= 0
}