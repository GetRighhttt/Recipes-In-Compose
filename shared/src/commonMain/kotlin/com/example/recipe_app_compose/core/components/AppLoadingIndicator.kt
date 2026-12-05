package com.example.recipe_app_compose.core.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.graphicsLayer
import com.example.recipe_app_compose.shared.generated.resources.Res
import com.example.recipe_app_compose.shared.generated.resources.crumb_mark
import com.example.recipe_app_compose.shared.generated.resources.following_crumbs
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

/**
 * Renders crumb progress feedback and respects the system motion setting.
 *
 * @author Stefan Bayne
 * @since 2026-12-04
 */
const val LoadingDotDimAlpha = 0.36f
private const val DotCount = 3
private const val DotStepMillis = 130L

@Composable
fun AppLoadingIndicator(
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
) {
    val angle = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        if (coroutineContext[MotionDurationScale]?.scaleFactor == 0f) return@LaunchedEffect
        while (isActive) {
            angle.animateTo(-12f, tween(240))
            angle.animateTo(8f, tween(330))
            angle.animateTo(0f, tween(240))
            delay(420)
        }
    }
    Image(
        painter = painterResource(Res.drawable.crumb_mark),
        contentDescription = stringResource(Res.string.following_crumbs),
        modifier = modifier
            .size(size)
            .semantics { progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate }
            .graphicsLayer { rotationZ = angle.value },
    )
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
