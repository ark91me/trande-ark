package com.example.data.database.dao

import androidx.room.*
import com.example.data.database.entities.Bet
import com.example.data.database.entities.GameRound
import com.example.data.database.entities.UserWallet
import kotlinx.coroutines.flow.Flow

@Dao
interface TradingDao {
    // Game Rounds queries
    @Query("SELECT * FROM game_rounds ORDER BY timestamp DESC LIMIT 50")
    fun getAllGameRounds(): Flow<List<GameRound>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGameRound(round: GameRound)

    // Bets queries
    @Query("SELECT * FROM bets ORDER BY timestamp DESC")
    fun getAllBets(): Flow<List<Bet>>

    @Query("SELECT * FROM bets WHERE periodId = :periodId")
    suspend fun getBetsForPeriod(periodId: String): List<Bet>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertBet(bet: Bet)

    @Update
    suspend fun updateBet(bet: Bet)

    // Wallet queries
    @Query("SELECT * FROM user_wallet WHERE id = 'user' LIMIT 1")
    fun getWallet(): Flow<UserWallet?>

    @Query("SELECT * FROM user_wallet WHERE id = 'user' LIMIT 1")
    suspend fun getWalletDirect(): UserWallet?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateWallet(wallet: UserWallet)
}
