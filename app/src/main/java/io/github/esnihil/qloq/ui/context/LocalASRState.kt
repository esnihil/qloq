package io.github.esnihil.qloq.ui.context

import androidx.compose.runtime.compositionLocalOf
import io.github.esnihil.qloq.ui.hooks.CustomAsrState

val LocalASRState = compositionLocalOf<CustomAsrState> { error("Not provided yet") }

