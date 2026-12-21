package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface IdentifierDao {
    @Query("SELECT * FROM monitored_identifiers ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<MonitoredIdentifier>>

    @Query("SELECT * FROM monitored_identifiers ORDER BY createdAt DESC")
    suspend fun getAll(): List<MonitoredIdentifier>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: MonitoredIdentifier): Long

    @Update
    suspend fun update(item: MonitoredIdentifier)

    @Query("DELETE FROM monitored_identifiers WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM monitored_identifiers")
    suspend fun deleteAll()
}

@Dao
interface BrokerDao {
    @Query("SELECT * FROM broker_entries ORDER BY isCustom DESC, CASE riskLevel WHEN 'CRITICAL' THEN 0 WHEN 'HIGH' THEN 1 WHEN 'MEDIUM' THEN 2 ELSE 3 END, name ASC")
    fun observeAll(): Flow<List<BrokerEntry>>

    @Query("SELECT * FROM broker_entries")
    suspend fun getAll(): List<BrokerEntry>

    @Query("SELECT * FROM broker_entries WHERE id = :id LIMIT 1")
    fun observeById(id: Long): Flow<BrokerEntry?>

    @Query("SELECT * FROM broker_entries WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): BrokerEntry?

    @Query("SELECT COUNT(*) FROM broker_entries")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<BrokerEntry>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: BrokerEntry): Long

    @Update
    suspend fun update(item: BrokerEntry)

    @Query("DELETE FROM broker_entries WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM broker_entries")
    suspend fun deleteAll()
}

@Dao
interface AlertDao {
    @Query("SELECT * FROM privacy_alerts ORDER BY isResolved ASC, createdAt DESC")
    fun observeAll(): Flow<List<PrivacyAlert>>

    @Query("SELECT * FROM privacy_alerts WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): PrivacyAlert?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(alert: PrivacyAlert): Long

    @Update
    suspend fun update(alert: PrivacyAlert)

    @Query("UPDATE privacy_alerts SET isRead = 1")
    suspend fun markAllRead()

    @Query("UPDATE privacy_alerts SET isRead = 1, isResolved = 1 WHERE id = :id")
    suspend fun resolveById(id: Long)

    @Query("DELETE FROM privacy_alerts WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM privacy_alerts")
    suspend fun deleteAll()

    @Query("SELECT COUNT(*) FROM privacy_alerts WHERE title = :title AND source = :source AND isResolved = 0")
    suspend fun countActiveMatching(title: String, source: String): Int
}
