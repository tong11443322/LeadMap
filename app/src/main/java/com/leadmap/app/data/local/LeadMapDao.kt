package com.leadmap.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SavedLeadDao {
    @Query("SELECT * FROM saved_leads ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<SavedLeadEntity>>

    @Query("SELECT * FROM saved_leads WHERE id = :id LIMIT 1")
    fun observeById(id: String): Flow<SavedLeadEntity?>

    @Query("SELECT * FROM saved_leads WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): SavedLeadEntity?

    @Query("SELECT id FROM saved_leads")
    fun observeIds(): Flow<List<String>>

    @Query("SELECT * FROM saved_leads ORDER BY updatedAt DESC")
    suspend fun getAllSnapshot(): List<SavedLeadEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: SavedLeadEntity)

    @Query("UPDATE saved_leads SET status = :status, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateStatus(id: String, status: String, updatedAt: Long)

    @Query("UPDATE saved_leads SET notes = :notes, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateNotes(id: String, notes: String, updatedAt: Long)

    @Query("DELETE FROM saved_leads WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface CachedPlaceDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(places: List<CachedPlaceEntity>)

    @Query("SELECT * FROM cached_places WHERE queryKey = :queryKey ORDER BY rating DESC")
    suspend fun getByQueryKey(queryKey: String): List<CachedPlaceEntity>

    @Query("SELECT * FROM cached_places WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): CachedPlaceEntity?

    @Query("DELETE FROM cached_places WHERE cachedAt < :olderThan")
    suspend fun purgeOlderThan(olderThan: Long)
}
