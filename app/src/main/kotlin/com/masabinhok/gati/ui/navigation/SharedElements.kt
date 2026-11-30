package com.masabinhok.gati.ui.navigation

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/*
 * Shared-element transitions: the scooter photo on the Scooty tab "flies" into
 * the big photo on the Profile screen. Both screens mark their image with the
 * same key, and Compose animates between them.
 *
 * These two CompositionLocals pass the animation scopes down the tree, so a
 * screen doesn't need extra parameters to take part.
 */
val LocalSharedTransitionScope = compositionLocalOf<SharedTransitionScope?> { null }
val LocalNavAnimatedVisibilityScope = compositionLocalOf<AnimatedVisibilityScope?> { null }

object SharedKeys {
    const val VEHICLE_COVER = "vehicle-cover"
}

/** Marks this element as shared under [key]. Does nothing outside navigation. */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.sharedElement(key: String, cornerRadius: Int = 26): Modifier {
    val shared = LocalSharedTransitionScope.current ?: return this
    val anim = LocalNavAnimatedVisibilityScope.current ?: return this
    return with(shared) {
        this@sharedElement.sharedElement(
            sharedContentState = rememberSharedContentState(key),
            animatedVisibilityScope = anim,
            clipInOverlayDuringTransition = OverlayClip(RoundedCornerShape(cornerRadius.dp)),
        )
    }
}
