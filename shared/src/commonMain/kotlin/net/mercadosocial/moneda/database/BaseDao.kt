package net.mercadosocial.moneda.database

import androidx.room3.Delete
import androidx.room3.Upsert

interface BaseDao<T> {
    @Upsert
    suspend fun upsert(item: T)

    @Upsert
    suspend fun upsertAll(items: List<T>)

    @Delete
    suspend fun delete(item: T)
}
