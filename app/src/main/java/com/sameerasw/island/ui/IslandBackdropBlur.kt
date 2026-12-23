package com.sameerasw.island.ui

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

// Blurring what is behind the window needs a hidden API
internal object IslandBackdropBlurSupport {
    enum class Status { Available, Unsupported }

    fun status(context: Context): Status = Status.Unsupported
}

@Composable
internal fun IslandBackdropBlur(
    frame: () -> IslandVisualFrame,
    radiusPx: Float,
    modifier: Modifier = Modifier,
    radiusScale: () -> Float = { 1f },
) = Unit
