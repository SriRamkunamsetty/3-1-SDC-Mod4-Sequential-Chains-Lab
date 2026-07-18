package com.example.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.ChainEntity
import com.example.data.model.HistoryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ChainDao {
    @Query("SELECT * FROM chains ORDER BY isPrebuilt DESC, id ASC")
    fun getAllChains(): Flow<List<ChainEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChain(chain: ChainEntity): Long

    @Query("DELETE FROM chains WHERE id = :id")
    suspend fun deleteChainById(id: Int)
}

@Dao
interface HistoryDao {
    @Query("SELECT * FROM history ORDER BY timestamp DESC")
    fun getAllHistory(): Flow<List<HistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistory(history: HistoryEntity): Long

    @Query("DELETE FROM history WHERE id = :id")
    suspend fun deleteHistoryById(id: Int)

    @Query("DELETE FROM history")
    suspend fun clearAllHistory()
}
