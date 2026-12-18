package com.example.data.local

import com.example.model.MimicAppConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class MimicRepository(private val dao: MimicAppDao) {

    val allMimicApps: Flow<List<MimicAppConfig>> = dao.observeAllMimicApps()
        .map { list -> list.map { it.toDomain() } }

    fun observeById(id: String): Flow<MimicAppConfig?> = dao.observeMimicAppById(id)
        .map { it?.toDomain() }

    suspend fun getById(id: String): MimicAppConfig? = dao.getMimicAppById(id)?.toDomain()

    suspend fun save(config: MimicAppConfig) {
        dao.upsertMimicApp(config.copy(updatedAt = System.currentTimeMillis()).toEntity())
    }

    suspend fun delete(id: String) {
        dao.deleteMimicAppById(id)
    }
}
