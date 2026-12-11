# Arquitectura de Space Wars (`com.game.spacewars`)

## 1. Visión general

`Space Wars` está organizado bajo una arquitectura modular por capas en Kotlin y Jetpack Compose. El objetivo de esta estructura es evitar concentrar toda la lógica en una sola pantalla (`GameScreen.kt`), separando claramente el estado y su coordinación (`Engine`), las reglas de simulación (`Game`), las acciones del jugador (`Controller`), los datos de dominio (`Model`) y la presentación visual (`ui`).

---

## 2. Estructura de paquetes

* `app/src/main/java/com/game/spacewars`
  * `Model/`
    * `Player.kt`
    * `Enemy.kt`
    * `Bullet.kt`
  * `Game/`
    * `GameLogic.kt`
  * `Controller/`
    * `PlayerController.kt`
  * `Engine/`
    * `GameEngine.kt` *(contiene `GameState` y `GameEngine`)*
  * `ui/`
    * `screens/`
      * `GameScreen.kt`
    * `components/`
      * `GameCanvasView.kt`
      * `GameHudAndControls.kt`

---

## 3. Responsabilidades por paquete e interacción entre capas

* **`Model` (`com.game.spacewars.Model`)**
  * **Propósito:** Define las entidades centrales del dominio (`Player`, `Enemy`, `Bullet`) con sus datos básicos (posición, vidas, etc.).
  * **Reglas:** No contiene lógica de simulación, control de estado global ni componentes de interfaz.
* **`Game` (`com.game.spacewars.Game`)**
  * **Propósito:** Implementa las reglas puras y la simulación del juego en `GameLogic.kt` (`updateBullets`, `updateEnemiesHorizontal`, `generateEnemy`, `createEnemyFormation`, `resolveBulletEnemyCollisions`, `resolvePlayerEnemyCollisions`, `removeBottomEnemies`, `isGameOver`).
  * **Reglas:** Recibe valores/colecciones y devuelve resultados calculados sin mutar estado de UI ni depender de Compose.
* **`Controller` (`com.game.spacewars.Controller`)**
  * **Propósito:** Encapsula las acciones asociadas al jugador en `PlayerController.kt` (posición inicial según dimensiones de pantalla, desplazamiento ante arrastre respetando límites y generación de proyectiles).
  * **Reglas:** Opera sobre `Player` y `Bullet` sin dibujar en pantalla ni gestionar el ciclo global de la partida.
* **`Engine` (`com.game.spacewars.Engine`)**
  * **Propósito:** Centraliza el estado inmutable de la partida (`GameState`) y coordina su evolución (`GameEngine.kt`) mediante métodos como `createInitialState`, `startGame`, `restartGame`, `updateScreenSize`, `updatePlayerPosition`, `addBullet`, `stepBullets`, `stepEnemiesHorizontal`, `spawnEnemyIfNeeded` y `stepCollisionsAndRules`.
  * **Reglas:** Invoca las funciones de `GameLogic` y trabaja con `Model`, manteniéndose libre de detalles de dibujo (`Canvas`, `Color`, `DrawScope`) o componentes de `ui`.
* **`ui` (`com.game.spacewars.ui.screens` y `com.game.spacewars.ui.components`)**
  * **Propósito:** `GameScreen.kt` observa `gameState`, gestiona los ciclos periódicos (`LaunchedEffect`) y conecta los eventos de usuario con `PlayerController` y `GameEngine`. Los componentes (`GameCanvasView.kt`, `GameHudAndControls.kt`) se encargan de renderizar el lienzo, HUD, estados y controles.
  * **Reglas:** No contiene fórmulas de colisiones, simulación ni reglas del juego.

---

## 4. Flujo de ejecución y comunicación

1. **Inicialización y dimensiones:** `GameScreen` crea `GameEngine` y `PlayerController` con `remember` e inicializa `gameState`. Al cambiar el tamaño del lienzo (`onSizeChanged`), calcula la posición inicial con `PlayerController` y actualiza el estado mediante `GameEngine.updateScreenSize(...)`.
2. **Controles del jugador:** Al arrastrar (`onDrag`), `PlayerController.movePlayer(...)` calcula la nueva posición válida del jugador y `GameEngine.updatePlayerPosition(...)` actualiza `gameState`. De forma periódica durante la partida activa, `PlayerController.fireBullet(...)` genera un proyectil que se agrega vía `GameEngine.addBullet(...)`.
3. **Ciclo de simulación y reglas:** Los bucles en `GameScreen` invocan métodos de `GameEngine` (`stepBullets`, `stepEnemiesHorizontal`, `spawnEnemyIfNeeded`, `stepCollisionsAndRules`), los cuales delegan los cálculos a `GameLogic` y producen una nueva copia inmutable de `GameState`.
4. **Renderizado:** Al actualizarse `gameState`, Compose recompone únicamente las partes observables de la interfaz (`GameHud`, `GameStatusBanner`, `GameCanvasView` y `GameActionControls`).

---

## 5. Verificación y mantenimiento

* **Verificación por bloques y compilación:** Las capas se prueban y compilan de forma incremental (`./gradlew.bat :app:compileDebugKotlin`, `:app:assembleDebug` y pruebas unitarias locales en `src/test/java/com/game/spacewars/`).
* **Validación funcional del MVP:** Se comprueba en emulador o dispositivo físico que inicio, movimiento, disparos, enemigos, colisiones, puntuación, vidas, `Game Over` y reinicio operen sin regresiones ni excepciones en Logcat.
* **Extensión futura:** Para agregar nuevas mecánicas (oleadas, tipos de enemigos, power-ups, etc.), se añaden reglas en `GameLogic`, se coordina su transición en `GameEngine` / `GameState` y se refleja el estado en `ui` sin acoplar lógica a los composables.

---

## 6. Enfoque del motor de ejecución (Game Loop)

Para evitar temporizadores dispersos y ciclos independientes descoordinados (objetivo de **HU-02**), el motor de ejecución de `Space Wars` adopta el siguiente enfoque:

* **Ciclo coordinado y no bloqueante:** En Kotlin y Jetpack Compose se utilizan corrutinas vinculadas al estado activo de la partida (`gameState.gameStarted`), evitando bloquear el hilo principal y deteniendo cualquier actualización innecesaria cuando el juego no está en curso.
* **Orden predecible sobre estado inmutable:** Cada actualización pasa por `GameEngine`, que aplica de forma secuencial las transiciones sobre `GameState` apoyándose en `GameLogic` y `PlayerController`, garantizando consistencia entre proyectiles, enemigos, colisiones y reglas.
* **Sincronización reactiva con la UI:** `GameState` funciona como puente único entre la simulación y el renderizado; al generarse un nuevo estado, Compose actualiza la escena en pantalla (`GameCanvasView`, `GameHud`, `GameStatusBanner` y controles) sin mezclar lógica de simulación con el dibujo.

---

## 7. Procesos periódicos y orden de ejecución por ciclo

### Desplazamiento de elementos

* **Nave:** Desplazamiento controlado por entrada del jugador dentro de los límites del escenario.
* **Proyectiles:** Avance continuo vertical hacia arriba hasta salir de pantalla.
* **Enemigos:** Desplazamiento horizontal, rebote/descenso en bordes laterales y retiro al llegar abajo.
* **Asteroides:** Trayectorias continuas por el escenario como obstáculos móviles en cada ciclo.
* **Power-ups:** Movimiento progresivo en pantalla disponible para recolección antes de salir del límite.
* **Jefes:** Patrones de desplazamiento propios (laterales, de entrada o por fases) actualizados en cada ciclo del juego.

### Procesos del ciclo y reglas

* **Evaluación de colisiones:** Impactos entre proyectiles y objetivos (enemigos, asteroides, jefes), colisiones de amenazas contra la nave y recolección de power-ups.
* **Temporizadores de efectos:** Seguimiento y expiración periódica de mejoras o estados temporales activos durante la partida.
* **Generación de elementos:** Aparición controlada de enemigos, asteroides, power-ups y jefes según reglas y límites del juego.
* **Limpieza fuera de límites:** Depuración de proyectiles, enemigos, asteroides y power-ups que salgan del área visible o queden inactivos.

### Secuencia ordenada por ciclo

1. **Temporizadores y estado activo:** Actualizar duraciones de efectos y confirmar que el juego está en ejecución activa.
2. **Nave y disparos:** Resolver posición de la nave dentro de límites y generación de proyectiles.
3. **Desplazamiento de entidades:** Mover proyectiles, enemigos, asteroides, power-ups y jefes en el ciclo actual.
4. **Generación:** Incorporar nuevos elementos según las reglas y topes permitidos.
5. **Colisiones y reglas:** Resolver impactos, recolección de mejoras, puntuación y vidas.
6. **Limpieza y cierre de paso:** Depurar elementos fuera de límites o eliminados y evaluar condiciones de `Game Over` antes de renderizar.
