package com.example.data.repository

import com.example.data.database.dao.TradingDao
import com.example.data.database.entities.Bet
import com.example.data.database.entities.GameRound
import com.example.data.database.entities.UserWallet
import kotlinx.coroutines.flow.Flow

class TradingRepository(private val tradingDao: TradingDao) {
    val allGameRounds: Flow<List<GameRound>> = tradingDao.getAllGameRounds()
    val allBets: Flow<List<Bet>> = tradingDao.getAllBets()
    val wallet: Flow<UserWallet?> = tradingDao.getWallet()

    suspend fun getWalletDirect(): UserWallet? = tradingDao.getWalletDirect()

    suspend fun initializeWalletIfEmpty(initialBalance: Int) {
        val current = tradingDao.getWalletDirect()
        if (current == null) {
            tradingDao.insertOrUpdateWallet(UserWallet(balance = initialBalance))
        }
    }

    suspend fun updateBalance(newBalance: Int) {
        tradingDao.insertOrUpdateWallet(UserWallet(balance = newBalance))
    }

    suspend fun placeBet(bet: Bet): Boolean {
        val currentWallet = tradingDao.getWalletDirect() ?: return false
        if (currentWallet.balance >= bet.amount) {
            tradingDao.insertOrUpdateWallet(currentWallet.copy(balance = currentWallet.balance - bet.amount))
            tradingDao.insertBet(bet)
            return true
        }
        return false
    }

    suspend fun insertGameRound(round: GameRound) {
        tradingDao.insertGameRound(round)
    }

    suspend fun updateBetResult(bet: Bet) {
        tradingDao.updateBet(bet)
    }

    suspend fun getBetsForPeriod(periodId: String): List<Bet> {
        return tradingDao.getBetsForPeriod(periodId)
    }
}
