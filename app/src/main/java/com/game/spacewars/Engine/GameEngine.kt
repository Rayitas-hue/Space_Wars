package com.game.spacewars.Engine

import com.game.spacewars.Game.createEnemyFormation
import com.game.spacewars.Game.generateEnemy
import com.game.spacewars.Game.isGameOver
import com.game.spacewars.Game.removeBottomEnemies
import com.game.spacewars.Game.resolveBulletEnemyCollisions
import com.game.spacewars.Game.resolvePlayerEnemyCollisions
import com.game.spacewars.Game.updateEnemiesHorizontal
import com.game.spacewars.Model.Bullet
import com.game.spacewars.Model.Enemy
import com.game.spacewars.Model.Player
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

// Estado lógico inmutable de la partida expuesto hacia la interfaz de usuario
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
    val enemySpawnTimerSeconds: Float = 0f,
    val bulletSpawnTimerSeconds: Float = 0f,
    val bullets: List<Bullet> = emptyList(),
    val lastDeltaTimeSeconds: Float = 0f,
    val lastTimeScale: Float = 0f
)

// Motor de ejecución optimizado para no desperdiciar recursos cuando el juego está detenido
class GameEngine(
    private val defaultDispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val nanoTimeProvider: () -> Long = System::nanoTime
) {
    companion object {
        const val DEFAULT_TICK_DELAY_MS: Long = 16L
        const val REFERENCE_STEP_SECONDS: Float = 0.016f
        const val MIN_DELTA_TIME_SECONDS: Float = 0.001f
        const val MAX_DELTA_TIME_SECONDS: Float = 0.05f
        const val DEFAULT_MAX_ENEMIES: Int = 8
        const val DEFAULT_ENEMY_SPAWN_INTERVAL_SECONDS: Float = 1.6f
        const val DEFAULT_BULLET_INTERVAL_SECONDS: Float = 0.32f
        const val DEFAULT_BULLET_SPEED_PX_PER_SEC: Float = 750f
        const val DEFAULT_MUZZLE_OFFSET_Y: Float = 40f
        const val DEFAULT_INITIAL_LIVES: Int = 3
        private const val NANOS_PER_SECOND: Float = 1_000_000_000.0f
        private const val SMOOTHING_ALPHA: Float = 0.25f
    }

    private val loopMutex = Mutex()
    private var loopJob: Job? = null
    private var loopGeneration: Long = 0L
    private var lastFrameNanos: Long? = null
    private var lastSmoothedDeltaSeconds: Float = REFERENCE_STEP_SECONDS

    private val _uiState = MutableStateFlow(createInitialState())
    val uiState: StateFlow<GameState> = _uiState.asStateFlow()

    val currentState: GameState
        get() = _uiState.value

    // Verifica si la simulación se encuentra activamente en curso
    fun isSimulationActive(state: GameState): Boolean {
        return state.gameStarted && !state.gameOver
    }

    // Confirma que no haya corrutinas de bucle activas ni referencias temporales retenidas
    fun hasNoWastedLoopResources(): Boolean {
        val noActiveJob = loopJob?.isActive != true
        val noRetainedFrameTime = lastFrameNanos == null
        return noActiveJob && noRetainedFrameTime
    }

    // Comprueba que posiciones, puntuación y temporizadores no cambien entre dos estados
    fun hasUnchangedPositionsScoreAndTimers(before: GameState, after: GameState): Boolean {
        return before.playerX == after.playerX &&
                before.playerY == after.playerY &&
                before.enemies == after.enemies &&
                before.bullets == after.bullets &&
                before.score == after.score &&
                before.enemySpawnTimerSeconds == after.enemySpawnTimerSeconds &&
                before.bulletSpawnTimerSeconds == after.bulletSpawnTimerSeconds
    }

    // Avanza un temporizador periódico únicamente cuando el juego está en estado activo
    fun advancePeriodicTimer(
        state: GameState,
        currentTimerSeconds: Float,
        deltaTimeSeconds: Float,
        intervalSeconds: Float
    ): Pair<Float, Boolean> {
        if (!isSimulationActive(state) || intervalSeconds <= 0f) {
            return currentTimerSeconds to false
        }
        val safeDelta = normalizeDeltaTimeSeconds(deltaTimeSeconds)
        if (safeDelta <= 0f) {
            return currentTimerSeconds to false
        }
        val accumulated = currentTimerSeconds + safeDelta
        if (accumulated < intervalSeconds) {
            return accumulated to false
        }
        return (accumulated % intervalSeconds) to true
    }

    // Reinicia la referencia temporal y el suavizado para arrancar limpios tras pausas o reinicios
    fun resetFrameTiming() {
        lastFrameNanos = null
        lastSmoothedDeltaSeconds = REFERENCE_STEP_SECONDS
    }

    // Sanea y acota deltaTime para evitar saltos bruscos al volver de pausa o segundo plano
    fun clampDeltaTimeSeconds(deltaTimeSeconds: Float): Float {
        if (!deltaTimeSeconds.isFinite() || deltaTimeSeconds <= 0f) {
            return 0f
        }
        return deltaTimeSeconds.coerceAtMost(MAX_DELTA_TIME_SECONDS)
    }

    // Normaliza deltaTime aplicando acotación y umbral mínimo para evitar variaciones anómalas
    fun normalizeDeltaTimeSeconds(deltaTimeSeconds: Float): Float {
        val clamped = clampDeltaTimeSeconds(deltaTimeSeconds)
        if (clamped < MIN_DELTA_TIME_SECONDS) {
            return 0f
        }
        return clamped
    }

    // Suaviza el deltaTime entre ciclos para amortiguar micro-variaciones de frecuencia
    fun smoothDeltaTimeSeconds(rawDeltaSeconds: Float): Float {
        val normalized = normalizeDeltaTimeSeconds(rawDeltaSeconds)
        if (normalized <= 0f) return 0f
        val smoothed = lastSmoothedDeltaSeconds + SMOOTHING_ALPHA * (normalized - lastSmoothedDeltaSeconds)
        lastSmoothedDeltaSeconds = smoothed
        return smoothed
    }

    // Calcula el tiempo transcurrido en segundos (deltaTime) acotado desde la última actualización
    fun computeDeltaTimeSeconds(nowNanos: Long = nanoTimeProvider()): Float {
        val previousNanos = lastFrameNanos
        lastFrameNanos = nowNanos
        if (previousNanos == null || nowNanos <= previousNanos) {
            return 0f
        }
        val rawSeconds = (nowNanos - previousNanos) / NANOS_PER_SECOND
        return smoothDeltaTimeSeconds(rawSeconds)
    }

    // Calcula el factor de escala proporcional normalizado relativo al paso de referencia de ~60 Hz
    fun deltaTimeScale(deltaTimeSeconds: Float): Float {
        val normalized = normalizeDeltaTimeSeconds(deltaTimeSeconds)
        if (normalized <= 0f) return 0f
        return normalized / REFERENCE_STEP_SECONDS
    }

    // Crea el estado inicial por defecto del juego
    fun createInitialState(): GameState = GameState()

    // Inicia la partida, limpia el estado de game over y reinicia la marca de tiempo
    fun startGame() {
        resetFrameTiming()
        _uiState.update { startGame(it) }
    }

    // Inicia la partida sobre un estado dado y limpia el estado de game over
    fun startGame(state: GameState): GameState {
        return state.copy(
            gameStarted = true,
            gameOver = false,
            enemySpawnTimerSeconds = 0f,
            bulletSpawnTimerSeconds = 0f,
            lastDeltaTimeSeconds = 0f,
            lastTimeScale = 0f
        )
    }

    // Pausa la partida activa conservando el progreso actual y limpiando métricas del ciclo
    fun pauseGame() {
        resetFrameTiming()
        _uiState.update { pauseGame(it) }
    }

    // Pausa la partida sin alterar posiciones, puntuación ni temporizadores
    fun pauseGame(state: GameState): GameState {
        if (!isSimulationActive(state)) return state
        return state.copy(
            gameStarted = false,
            lastDeltaTimeSeconds = 0f,
            lastTimeScale = 0f
        )
    }

    // Reanuda una partida pausada si aún no ha terminado
    fun resumeGame() {
        resetFrameTiming()
        _uiState.update { resumeGame(it) }
    }

    // Reanuda una partida detenida si aún no ha terminado
    fun resumeGame(state: GameState): GameState {
        if (state.gameOver || state.gameStarted) return state
        return state.copy(gameStarted = true)
    }

    // Detiene la partida y marca el estado de finalización
    fun stopGame() {
        resetFrameTiming()
        _uiState.update { stopGame(it) }
    }

    // Detiene la partida sin alterar posiciones, puntuación ni temporizadores
    fun stopGame(state: GameState): GameState {
        return state.copy(
            gameStarted = false,
            gameOver = true,
            lastDeltaTimeSeconds = 0f,
            lastTimeScale = 0f
        )
    }

    // Reinicia la partida, restablece el control de tiempo y actualiza el estado expuesto
    fun restartGame(initialPlayerX: Float, initialPlayerY: Float) {
        resetFrameTiming()
        _uiState.update { restartGame(it, initialPlayerX, initialPlayerY) }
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
            lives = DEFAULT_INITIAL_LIVES,
            bullets = emptyList(),
            enemies = createEnemyFormation(
                screenWidth = state.screenWidth,
                screenHeight = state.screenHeight
            ),
            enemyDirection = 1f,
            enemySpawnTimerSeconds = 0f,
            bulletSpawnTimerSeconds = 0f,
            playerX = initialPlayerX,
            playerY = initialPlayerY,
            lastDeltaTimeSeconds = 0f,
            lastTimeScale = 0f
        )
    }

    // Actualiza dimensiones de pantalla en el estado expuesto
    fun updateScreenSize(
        width: Float,
        height: Float,
        initialPlayerX: Float,
        initialPlayerY: Float
    ) {
        _uiState.update {
            updateScreenSize(it, width, height, initialPlayerX, initialPlayerY)
        }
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

    // Actualiza la posición del jugador en el estado expuesto
    fun updatePlayerPosition(newX: Float, newY: Float) {
        _uiState.update { updatePlayerPosition(it, newX, newY) }
    }

    // Actualiza la posición lógica del jugador solo cuando el juego está activo
    fun updatePlayerPosition(
        state: GameState,
        newX: Float,
        newY: Float
    ): GameState {
        if (!isSimulationActive(state)) return state
        return state.copy(
            playerX = newX,
            playerY = newY
        )
    }

    // Agrega un nuevo proyectil al estado expuesto
    fun addBullet(bullet: Bullet) {
        _uiState.update { addBullet(it, bullet) }
    }

    // Agrega un nuevo proyectil cuando la partida está activa y no finalizada
    fun addBullet(state: GameState, bullet: Bullet): GameState {
        if (!isSimulationActive(state)) return state
        return state.copy(bullets = state.bullets + bullet)
    }

    // Avanza el temporizador periódico de disparo y crea proyectiles solo en estado activo
    fun advanceBulletFire(
        state: GameState,
        deltaTimeSeconds: Float,
        fireIntervalSeconds: Float = DEFAULT_BULLET_INTERVAL_SECONDS,
        muzzleOffsetY: Float = DEFAULT_MUZZLE_OFFSET_Y
    ): GameState {
        if (!isSimulationActive(state)) return state
        val (nextTimer, shouldFire) = advancePeriodicTimer(
            state = state,
            currentTimerSeconds = state.bulletSpawnTimerSeconds,
            deltaTimeSeconds = deltaTimeSeconds,
            intervalSeconds = fireIntervalSeconds
        )
        if (!shouldFire) {
            return state.copy(bulletSpawnTimerSeconds = nextTimer)
        }
        val newBullet = Bullet(
            x = state.playerX,
            y = state.playerY - muzzleOffsetY
        )
        return state.copy(
            bullets = state.bullets + newBullet,
            bulletSpawnTimerSeconds = nextTimer
        )
    }

    // Avanza proyectiles en el estado expuesto usando el paso de referencia
    fun stepBullets() {
        _uiState.update { stepBullets(it) }
    }

    // Avanza la posición vertical de los proyectiles en proporción directa a deltaTimeSeconds
    fun stepBullets(
        state: GameState,
        deltaTimeSeconds: Float = REFERENCE_STEP_SECONDS
    ): GameState {
        if (!isSimulationActive(state) || state.bullets.isEmpty()) return state
        val safeDelta = normalizeDeltaTimeSeconds(deltaTimeSeconds)
        if (safeDelta <= 0f) return state
        val displacementY = DEFAULT_BULLET_SPEED_PX_PER_SEC * safeDelta
        val updatedBullets = state.bullets
            .map { bullet -> bullet.copy(y = bullet.y - displacementY) }
            .filter { bullet -> bullet.y > -24f }
        return state.copy(bullets = updatedBullets)
    }

    // Mueve enemigos horizontalmente en el estado expuesto usando el paso de referencia
    fun stepEnemiesHorizontal() {
        _uiState.update { stepEnemiesHorizontal(it) }
    }

    // Mueve la formación enemiga con desplazamiento uniforme escalado por deltaTime
    fun stepEnemiesHorizontal(
        state: GameState,
        deltaTimeSeconds: Float = REFERENCE_STEP_SECONDS
    ): GameState {
        if (!isSimulationActive(state) || state.screenWidth <= 0f || state.enemies.isEmpty()) {
            return state
        }
        val scale = deltaTimeScale(deltaTimeSeconds)
        if (scale <= 0f) return state

        val horizontalStepBase = 4.5f * state.enemyDirection * scale
        val margin = 32f
        val minX = margin
        val maxX = (state.screenWidth - margin).coerceAtLeast(minX)

        var hitBoundary = false
        val movedEnemies = state.enemies.map { enemy ->
            val nextX = enemy.x + horizontalStepBase
            if (nextX <= minX || nextX >= maxX) {
                hitBoundary = true
            }
            enemy.copy(
                x = nextX.coerceIn(minX, maxX)
            )
        }

        if (!hitBoundary) {
            return state.copy(enemies = movedEnemies)
        }

        val nextDirection = -state.enemyDirection
        val dropStep = 14f
        val droppedEnemies = movedEnemies.map { enemy ->
            enemy.copy(y = enemy.y + dropStep)
        }
        return state.copy(
            enemies = droppedEnemies,
            enemyDirection = nextDirection
        )
    }

    // Genera un nuevo enemigo en el estado expuesto si no se supera el máximo
    fun spawnEnemyIfNeeded(maxEnemies: Int = DEFAULT_MAX_ENEMIES) {
        _uiState.update { spawnEnemyIfNeeded(it, maxEnemies) }
    }

    // Genera un nuevo enemigo en la parte superior si no se supera el máximo activo
    fun spawnEnemyIfNeeded(state: GameState, maxEnemies: Int = DEFAULT_MAX_ENEMIES): GameState {
        if (!isSimulationActive(state) || state.screenWidth <= 0f || state.enemies.size >= maxEnemies) {
            return state
        }
        return state.copy(
            enemies = state.enemies + generateEnemy(screenWidth = state.screenWidth)
        )
    }

    // Avanza el temporizador periódico de aparición y genera un enemigo solo en estado activo
    fun advanceEnemySpawn(
        state: GameState,
        deltaTimeSeconds: Float,
        spawnIntervalSeconds: Float = DEFAULT_ENEMY_SPAWN_INTERVAL_SECONDS,
        maxEnemies: Int = DEFAULT_MAX_ENEMIES
    ): GameState {
        if (!isSimulationActive(state) || state.screenWidth <= 0f) {
            return state
        }
        if (state.enemies.size >= maxEnemies) {
            return state.copy(enemySpawnTimerSeconds = 0f)
        }
        val (nextTimer, shouldSpawn) = advancePeriodicTimer(
            state = state,
            currentTimerSeconds = state.enemySpawnTimerSeconds,
            deltaTimeSeconds = deltaTimeSeconds,
            intervalSeconds = spawnIntervalSeconds
        )
        if (!shouldSpawn) {
            return state.copy(enemySpawnTimerSeconds = nextTimer)
        }
        return state.copy(
            enemies = state.enemies + generateEnemy(screenWidth = state.screenWidth),
            enemySpawnTimerSeconds = nextTimer
        )
    }

    // Resuelve colisiones y reglas en el estado expuesto
    fun stepCollisionsAndRules() {
        _uiState.update { stepCollisionsAndRules(it) }
    }

    // Resuelve colisiones de proyectiles y nave, elimina enemigos en borde inferior y evalúa game over
    fun stepCollisionsAndRules(state: GameState): GameState {
        if (!isSimulationActive(state)) return state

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

    // Ejecuta un ciclo completo de simulación lógica sobre el estado recibido
    fun stepSimulation(state: GameState): GameState {
        return stepSimulation(state = state, deltaTimeSeconds = REFERENCE_STEP_SECONDS)
    }

    // Ejecuta un ciclo completo de simulación únicamente cuando el juego está activo
    fun stepSimulation(
        state: GameState,
        deltaTimeSeconds: Float,
        muzzleOffsetY: Float = DEFAULT_MUZZLE_OFFSET_Y
    ): GameState {
        if (!isSimulationActive(state)) return state
        val safeDelta = normalizeDeltaTimeSeconds(deltaTimeSeconds)
        val scale = deltaTimeScale(safeDelta)
        if (safeDelta <= 0f || scale <= 0f) {
            return state.copy(
                lastDeltaTimeSeconds = 0f,
                lastTimeScale = 0f
            )
        }
        val withNewBullet = advanceBulletFire(
            state = state,
            deltaTimeSeconds = safeDelta,
            muzzleOffsetY = muzzleOffsetY
        )
        val movedBullets = stepBullets(state = withNewBullet, deltaTimeSeconds = safeDelta)
        val movedEnemies = stepEnemiesHorizontal(state = movedBullets, deltaTimeSeconds = safeDelta)
        val resolvedState = stepCollisionsAndRules(movedEnemies)
        val spawnedState = advanceEnemySpawn(
            state = resolvedState,
            deltaTimeSeconds = safeDelta
        )
        return spawnedState.copy(
            lastDeltaTimeSeconds = safeDelta,
            lastTimeScale = scale
        )
    }

    // Indica si existe actualmente un bucle activo sin lanzar duplicados
    fun isLoopRunning(): Boolean = loopJob?.isActive == true

    // Ejecuta el bucle continuo de actualización publicando directamente en uiState
    suspend fun runGameLoop(
        tickDelayMs: Long = DEFAULT_TICK_DELAY_MS,
        dispatcher: CoroutineDispatcher = defaultDispatcher,
        isGenerationCurrent: () -> Boolean = { true }
    ) {
        runGameLoop(
            currentStateProvider = { _uiState.value },
            onStateUpdated = { nextState -> _uiState.value = nextState },
            tickDelayMs = tickDelayMs,
            dispatcher = dispatcher,
            isGenerationCurrent = isGenerationCurrent
        )
    }

    // Ejecuta el bucle continuo de actualización condicionado al estado activo de la partida
    suspend fun runGameLoop(
        currentStateProvider: () -> GameState,
        onStateUpdated: (GameState) -> Unit,
        tickDelayMs: Long = DEFAULT_TICK_DELAY_MS,
        dispatcher: CoroutineDispatcher = defaultDispatcher,
        isGenerationCurrent: () -> Boolean = { true }
    ) {
        val safeDelayMs = tickDelayMs.coerceAtLeast(1L)
        try {
            withContext(dispatcher) {
                while (true) {
                    ensureActive()
                    if (!isGenerationCurrent()) {
                        break
                    }
                    val current = currentStateProvider()
                    if (!isSimulationActive(current)) {
                        resetFrameTiming()
                        break
                    }
                    val deltaSeconds = computeDeltaTimeSeconds()
                    val nextState = if (isSimulationActive(current)) {
                        stepSimulation(current, deltaSeconds)
                    } else {
                        current
                    }
                    if (!isGenerationCurrent()) {
                        break
                    }
                    withContext(Dispatchers.Main.immediate) {
                        if (isGenerationCurrent() && isSimulationActive(nextState)) {
                            onStateUpdated(nextState)
                        } else if (isGenerationCurrent() && nextState.gameOver) {
                            onStateUpdated(nextState)
                        }
                    }
                    if (!isSimulationActive(nextState) || !isGenerationCurrent()) {
                        resetFrameTiming()
                        break
                    }
                    delay(safeDelayMs)
                }
            }
        } catch (cancellation: CancellationException) {
            resetFrameTiming()
            throw cancellation
        }
    }

    // Inicia el bucle conectado al StateFlow interno del motor
    suspend fun startLoop(
        scope: CoroutineScope,
        tickDelayMs: Long = DEFAULT_TICK_DELAY_MS
    ): Job = startLoop(
        scope = scope,
        currentStateProvider = { _uiState.value },
        onStateUpdated = { nextState -> _uiState.value = nextState },
        tickDelayMs = tickDelayMs
    )

    // Inicia un bucle con nueva generación, limpia marcas previas y cancela jobs activos
    suspend fun startLoop(
        scope: CoroutineScope,
        currentStateProvider: () -> GameState,
        onStateUpdated: (GameState) -> Unit,
        tickDelayMs: Long = DEFAULT_TICK_DELAY_MS
    ): Job = loopMutex.withLock {
        val previousJob = loopJob
        val generation = ++loopGeneration
        resetFrameTiming()
        val newJob = scope.launch {
            previousJob?.cancelAndJoin()
            runGameLoop(
                currentStateProvider = currentStateProvider,
                onStateUpdated = onStateUpdated,
                tickDelayMs = tickDelayMs,
                isGenerationCurrent = { loopGeneration == generation }
            )
        }
        newJob.invokeOnCompletion {
            if (loopJob === newJob) {
                loopJob = null
            }
        }
        loopJob = newJob
        return newJob
    }

    // Pausa el juego si está activo y detiene el bucle al pasar a segundo plano o bloquear pantalla
    suspend fun handleBackgroundOrLock() {
        if (isSimulationActive(_uiState.value)) {
            pauseGame()
        }
        stopLoop()
    }

    // Cancela el bucle activo, invalida la generación en curso y espera su detención limpia
    suspend fun stopLoop() {
        val jobToStop = loopMutex.withLock {
            loopGeneration++
            resetFrameTiming()
            val current = loopJob
            loopJob = null
            current
        }
        jobToStop?.cancelAndJoin()
    }

}