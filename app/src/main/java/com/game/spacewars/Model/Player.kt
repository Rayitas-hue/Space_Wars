package com.game.spacewars.Model

data class Player(
    val x: Float,
    val y: Float,
    val lives: Int = 5,
    val score: Int = 0
)