package io.github.esnihil.qloq.ui.context

import androidx.compose.runtime.compositionLocalOf
import io.github.esnihil.qloq.data.datastore.Settings

val LocalSettings = compositionLocalOf<Settings> {
    error("No SettingsStore provided")
}
