package com.example.locationtracker

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface LocationDao {

    @Insert
    suspend fun insert(location: LocationEntity): Long

    // Most recent points first — this is your "last known locations" trail
    @Query("SELECT * FROM location_log ORDER BY timestampMillis DESC LIMIT :limit")
    fun getRecent(limit: Int = 200): Flow<List<LocationEntity>>

    @Query("SELECT * FROM location_log ORDER BY timestampMillis DESC LIMIT 1")
    suspend fun getLastKnown(): LocationEntity?

    @Query("SELECT * FROM location_log WHERE synced = 0 ORDER BY timestampMillis ASC")
    suspend fun getUnsynced(): List<LocationEntity>

    @Update
    suspend fun update(location: LocationEntity)

    @Query("DELETE FROM location_log WHERE timestampMillis < :olderThanMillis")
    suspend fun pruneOlderThan(olderThanMillis: Long)
}
