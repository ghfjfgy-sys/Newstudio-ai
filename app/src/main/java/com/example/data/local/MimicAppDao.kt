package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface MimicAppDao {
    @Query("SELECT * FROM mimic_apps ORDER BY sortOrder ASC, updatedAt DESC")
    fun observeAllMimicApps(): Flow<List<MimicAppEntity>>

    @Query("SELECT * FROM mimic_apps WHERE id = :id LIMIT 1")
    fun observeMimicAppById(id: String): Flow<MimicAppEntity?>

    @Query("SELECT * FROM mimic_apps WHERE id = :id LIMIT 1")
    suspend fun getMimicAppById(id: String): MimicAppEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMimicApp(entity: MimicAppEntity)

    @Query("DELETE FROM mimic_apps WHERE id = :id")
    suspend fun deleteMimicAppById(id: String)
}
