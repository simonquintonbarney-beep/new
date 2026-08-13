package com.example.locationtracker

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * One GPS fix logged locally. Rows accumulate even with zero connectivity —
 * that's what makes offline tracking possible. They get marked "synced"
 * once successfully uploaded (see SyncWorker).
 */
@Entity(tableName = "location_log")
data class LocationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Float,
    val timestampMillis: Long,
    val synced: Boolean = false
)
