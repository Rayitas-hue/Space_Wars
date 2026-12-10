package com.game.spacewars.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun GameHud(
    score: Int,
    lives: Int,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 20.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = "SCORE",
                color = Color.LightGray,
                fontSize = 12.sp
            )
            Text(
                text = "%04d".format(score),
                color = Color.White,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = "LIVES",
                color = Color.LightGray,
                fontSize = 12.sp
            )
            Text(
                text = "🚀".repeat(lives.coerceAtLeast(0)),
                color = Color.Red,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun GameStatusBanner(
    gameStarted: Boolean,
    gameOver: Boolean,
    modifier: Modifier = Modifier
) {
    if (!gameStarted) {
        Text(
            text = "SPACE WARS",
            color = Color.White,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            modifier = modifier.padding(vertical = 8.dp)
        )
    }

    if (gameOver) {
        Text(
            text = "GAME OVER",
            color = Color.Red,
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
            modifier = modifier
                .fillMaxWidth()
                .padding(16.dp),
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun GameActionControls(
    gameStarted: Boolean,
    gameOver: Boolean,
    onStart: () -> Unit,
    onRestart: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 30.dp),
        horizontalArrangement = Arrangement.spacedBy(
            12.dp,
            alignment = Alignment.CenterHorizontally
        ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (gameOver) {
            Button(
                onClick = onRestart,
                modifier = Modifier.weight(1f)
            ) {
                Text(text = "RESTART")
            }
        } else if (!gameStarted) {
            Button(
                onClick = onStart,
                modifier = Modifier.weight(1f)
            ) {
                Text(text = "START")
            }
        }
    }
}