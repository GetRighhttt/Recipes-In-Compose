package com.example.recipe_app_compose.core.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

const val LoadingDotDimAlpha = 0.36f
private const val DotCount = 3
private const val DotStepMillis = 130L

/**
 * Cycles the same three dots for loading and work in progress.
 * @author Stefan Bayne
 * @since 2026-12-04
 */
@Composable
fun AppLoadingIndicator(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    dotSize: Dp = 6.dp,
) {
    val activeDot by rememberActiveLoadingDot()

    Row(
        modifier = modifier.semantics { progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate },
        horizontalArrangement = Arrangement.spacedBy(dotSize),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(DotCount) { dot ->
            val opacity = if (activeDot == null || dot == activeDot) 1f else LoadingDotDimAlpha
            Box(Modifier.size(dotSize).background(color.copy(alpha = opacity), CircleShape))
        }
    }
}

@Composable
fun rememberActiveLoadingDot(): State<Int?> {
    val activeDot = remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(Unit) {
        val durationScale = coroutineContext[MotionDurationScale]?.scaleFactor ?: 1f
        if (durationScale == 0f) return@LaunchedEffect

        var step = 0
        while (isActive) {
            activeDot.value = step
            delay((DotStepMillis * durationScale).toLong().coerceAtLeast(1L))
            step = (step + 1) % DotCount
        }
    }
    return activeDot
}
