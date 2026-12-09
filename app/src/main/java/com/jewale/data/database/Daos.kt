package com.jewale.data.database

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface ConnectionDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(connection: ConnectionEntity): Long

    @Query("SELECT * FROM connections ORDER BY timestamp DESC LIMIT :limit")
    fun getRecentFlow(limit: Int = 100): Flow<List<ConnectionEntity>>

    @Query("SELECT * FROM connections WHERE isSuspicious = 1 ORDER BY timestamp DESC")
    fun getSuspiciousFlow(): Flow<List<ConnectionEntity>>

    @Query("SELECT COUNT(*) FROM connections")
    fun getConnectionCountFlow(): Flow<Long>

    @Query("SELECT SUM(uploadBytes) FROM connections")
    fun getTotalUploadBytesFlow(): Flow<Long?>

    @Query("SELECT SUM(downloadBytes) FROM connections")
    fun getTotalDownloadBytesFlow(): Flow<Long?>

    @Query("DELETE FROM connections")
    suspend fun clearAll()
}

@Dao
interface ThreatDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(threat: ThreatEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(threats: List<ThreatEntity>)

    @Query("SELECT * FROM threats ORDER BY timestamp DESC")
    fun getAllFlow(): Flow<List<ThreatEntity>>

    @Query("SELECT * FROM threats ORDER BY timestamp DESC LIMIT :limit")
    fun getRecentFlow(limit: Int = 10): Flow<List<ThreatEntity>>

    @Query("SELECT COUNT(*) FROM threats WHERE status != 'RESOLVED' AND status != 'DISMISSED'")
    fun getActiveThreatCountFlow(): Flow<Int>

    @Query("UPDATE threats SET status = :status WHERE id = :id")
    suspend fun updateStatus(id: String, status: String)

    @Query("DELETE FROM threats WHERE id = :id")
    suspend fun delete(id: String)
}

@Dao
interface CallerDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(caller: CallerEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(callers: List<CallerEntity>)

    @Query("SELECT * FROM callers ORDER BY lastTimestamp DESC")
    fun getAllFlow(): Flow<List<CallerEntity>>

    @Query("SELECT * FROM callers WHERE phoneNumber = :number LIMIT 1")
    suspend fun findByNumber(number: String): CallerEntity?

    @Query("UPDATE callers SET status = :status WHERE id = :id")
    suspend fun updateStatus(id: Long, status: String)

    @Query("SELECT COUNT(*) FROM callers WHERE isSpam = 1")
    fun getSpamCountFlow(): Flow<Int>
}

@Dao
interface ScanDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(scan: ScanEntity)

    @Query("SELECT * FROM scans ORDER BY scanTime DESC")
    fun getAllFlow(): Flow<List<ScanEntity>>

    @Query("SELECT * FROM scans WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ScanEntity?
}
