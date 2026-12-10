# Arquitectura de Space Wars (`com.game.spacewars`)

## 1. Visión general

`Space Wars` está organizado bajo una arquitectura modular por capas en Kotlin y Jetpack Compose. El objetivo de esta estructura es evitar concentrar toda la lógica en una sola pantalla (`GameScreen.kt`), separando claramente el estado y su coordinación (`Engine`), las reglas de simulación (`Game`), las acciones del jugador (`Controller`), los datos de dominio (`Model`) y la presentación visual (`ui`).

---

## 2. Estructura de paquetes

```
text
app/src/main/java/com/game/spacewars
├── Model/
│   ├── Player.kt
│   ├── Enemy.kt
│   └── Bullet.kt
├── Game/
│   └── GameLogic.kt
├── Controller/
│   └── PlayerController.kt
├── Engine/
│   └── GameEngine.kt          # Contiene GameState y GameEngine
└── ui/
    ├── screens/
    │   └── GameScreen.kt
    └── components/
        ├── GameCanvasView.kt
        └── GameHudAndControls.kt
```
