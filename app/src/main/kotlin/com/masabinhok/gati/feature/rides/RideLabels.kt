package com.masabinhok.gati.feature.rides

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.masabinhok.gati.R
import com.masabinhok.gati.core.designsystem.component.Tone
import com.masabinhok.gati.core.model.Difficulty

@Composable
fun Difficulty.label(): String = stringResource(
    when (this) {
        Difficulty.EASY -> R.string.difficulty_easy
        Difficulty.MEDIUM -> R.string.difficulty_medium
        Difficulty.HARD -> R.string.difficulty_hard
        Difficulty.OFFROAD -> R.string.difficulty_offroad
    },
)

val Difficulty.tone: Tone
    get() = when (this) {
        Difficulty.EASY -> Tone.GOOD
        Difficulty.MEDIUM -> Tone.ATTENTION
        Difficulty.HARD, Difficulty.OFFROAD -> Tone.BAD
    }
