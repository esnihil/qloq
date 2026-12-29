package io.github.esnihil.qloq.data.repository

import io.github.esnihil.qloq.data.db.entity.FavoriteEntity
import io.github.esnihil.qloq.data.model.FavoriteType

interface FavoriteAdapter<T> {
    val type: FavoriteType

    fun buildRefKey(target: T): String

    fun buildFavoriteEntity(
        target: T,
        existing: FavoriteEntity? = null,
        now: Long = System.currentTimeMillis()
    ): FavoriteEntity
}
