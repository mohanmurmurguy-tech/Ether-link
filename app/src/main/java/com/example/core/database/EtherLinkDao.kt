package com.example.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface EtherLinkDao {

    // Connection history
    @Query("SELECT * FROM ethernet_connections ORDER BY timestampMs DESC LIMIT 150")
    fun observeConnectionHistory(): Flow<List<EthernetConnectionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertConnectionEvent(entity: EthernetConnectionEntity)

    @Query("DELETE FROM ethernet_connections")
    suspend fun clearConnectionHistory()

    // Speed test history
    @Query("SELECT * FROM speed_tests ORDER BY timestampMs DESC LIMIT 100")
    fun observeSpeedTests(): Flow<List<SpeedTestEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSpeedTest(entity: SpeedTestEntity)

    @Query("DELETE FROM speed_tests")
    suspend fun clearSpeedTests()

    // Diagnostics history
    @Query("SELECT * FROM network_diagnostics ORDER BY timestampMs DESC LIMIT 100")
    fun observeDiagnostics(): Flow<List<NetworkDiagnosticEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDiagnostic(entity: NetworkDiagnosticEntity)

    @Query("DELETE FROM network_diagnostics")
    suspend fun clearDiagnostics()

    // Traffic history
    @Query("SELECT * FROM traffic_history ORDER BY timestampMs DESC LIMIT 200")
    fun observeTrafficHistory(): Flow<List<TrafficHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTrafficHistory(entity: TrafficHistoryEntity)

    @Query("DELETE FROM traffic_history")
    suspend fun clearTrafficHistory()
}
