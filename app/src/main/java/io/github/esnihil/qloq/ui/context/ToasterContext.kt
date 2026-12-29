package io.github.esnihil.qloq.ui.context

import androidx.compose.runtime.staticCompositionLocalOf
import io.github.esnihil.qloq.ui.toast.ToasterState

val LocalToaster = staticCompositionLocalOf<ToasterState> { error("Not provided") }