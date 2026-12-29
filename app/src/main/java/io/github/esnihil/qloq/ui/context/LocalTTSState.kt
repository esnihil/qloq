package io.github.esnihil.qloq.ui.context

import androidx.compose.runtime.compositionLocalOf
import io.github.esnihil.qloq.ui.hooks.CustomTtsState

val LocalTTSState = compositionLocalOf<CustomTtsState> { error("Not provided yet") }
