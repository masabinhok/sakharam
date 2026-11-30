package com.masabinhok.gati.core.designsystem.motion

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntOffset

/**
 * Gati's motion language: springs instead of fixed-duration animations.
 * Springs feel physical, can be interrupted smoothly, and settle naturally.
 */
object GatiMotion {
    /** General movement: screens, sheets, expanding cards. */
    fun <T> standard() = spring<T>(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow)

    /** Small, quick things: press feedback, chips, toggles. */
    fun <T> snappy() = spring<T>(dampingRatio = 0.75f, stiffness = Spring.StiffnessMedium)

    /** Screen slide transitions (position in pixels). */
    val screenSlide = spring(dampingRatio = 0.9f, stiffness = Spring.StiffnessMediumLow, visibilityThreshold = IntOffset(1, 1))

    const val PRESSED_SCALE = 0.97f
}

/**
 * Shrinks a component slightly while it's pressed, like One UI cards.
 * The scale is applied in the draw phase (graphicsLayer), so it never
 * triggers re-layout: cheap even on mid-range phones.
 */
@Composable
fun Modifier.pressScale(interactionSource: InteractionSource, enabled: Boolean = true): Modifier {
    if (!enabled) return this
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) GatiMotion.PRESSED_SCALE else 1f,
        animationSpec = GatiMotion.snappy(),
        label = "pressScale",
    )
    return graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}
