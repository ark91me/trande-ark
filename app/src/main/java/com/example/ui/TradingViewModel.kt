package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.database.ColorTradingDatabase
import com.example.data.database.entities.Bet
import com.example.data.database.entities.GameRound
import com.example.data.database.entities.UserWallet
import com.example.data.repository.TradingRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

data class TradingUiState(
    val balance: Int = 10000,
    val currentPeriodId: String = "",
    val timeLeftSeconds: Int = 30,
    val isBettingLocked: Boolean = false,
    val recentGameRounds: List<GameRound> = emptyList(),
    val userBets: List<Bet> = emptyList(),
    val showResultDialog: Boolean = false,
    val lastResultNotification: RoundResultNotification? = null
)

data class RoundResultNotification(
    val periodId: String,
    val winningNumber: Int,
    val winningColors: List<String>,
    val userBetsPlaced: Int,
    val userWon: Boolean,
    val totalWonAmount: Int,
    val totalBetAmount: Int
)

class TradingViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: TradingRepository
    private val _uiState = MutableStateFlow(TradingUiState())
    val uiState: StateFlow<TradingUiState> = _uiState.asStateFlow()

    private var timerJob: Job? = null

    init {
        val database = ColorTradingDatabase.getDatabase(application)
        repository = TradingRepository(database.tradingDao())

        // Start flows observation
        observeDatabaseFlows()

        // Initialize state & timer
        viewModelScope.launch {
            repository.initializeWalletIfEmpty(10000)
            prepopulateHistoryIfEmpty()
            startGlobalTimer()
        }
    }

    private fun observeDatabaseFlows() {
        viewModelScope.launch {
            // Combine wallet, game rounds and user bets to update UI state
            combine(
                repository.wallet,
                repository.allGameRounds,
                repository.allBets
            ) { wallet, rounds, bets ->
                _uiState.update { currentState ->
                    currentState.copy(
                        balance = wallet?.balance ?: 10000,
                        recentGameRounds = rounds,
                        userBets = bets
                    )
                }
            }.collect()
        }
    }

    private suspend fun prepopulateHistoryIfEmpty() {
        // Prepopulate with 15 previous game periods so there is rich history on start
        repository.allGameRounds.firstOrNull()?.let { existingRounds ->
            if (existingRounds.isEmpty()) {
                val calendar = Calendar.getInstance()
                val sdf = SimpleDateFormat("yyyyMMdd", Locale.US)
                val baseTime = System.currentTimeMillis()

                for (i in 20 downTo 1) {
                    val timeForPeriod = baseTime - i * 30000L
                    calendar.timeInMillis = timeForPeriod
                    val ymd = sdf.format(calendar.time)
                    val intervals = calendar.get(Calendar.HOUR_OF_DAY) * 120 + calendar.get(Calendar.MINUTE) * 2 + calendar.get(Calendar.SECOND) / 30 + 1
                    val periodId = String.format("%s%04d", ymd, intervals)

                    val winningNo = (0..9).random()
                    val colors = getColorsForNumber(winningNo)

                    repository.insertGameRound(
                        GameRound(
                            periodId = periodId,
                            winningNumber = winningNo,
                            winningColors = colors.joinToString(","),
                            timestamp = timeForPeriod
                        )
                    )
                }
            }
        }
    }

    private fun startGlobalTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                val calendar = Calendar.getInstance()
                val seconds = calendar.get(Calendar.SECOND)
                val isFirstHalf = seconds < 30
                val timeRemaining = if (isFirstHalf) 30 - seconds else 60 - seconds

                // Generate active period ID
                val sdf = SimpleDateFormat("yyyyMMdd", Locale.US)
                val ymd = sdf.format(calendar.time)
                val intervals = calendar.get(Calendar.HOUR_OF_DAY) * 120 + calendar.get(Calendar.MINUTE) * 2 + calendar.get(Calendar.SECOND) / 30 + 1
                val currentPeriod = String.format("%s%04d", ymd, intervals)

                // Locked in last 5 seconds of the countdown
                val isLocked = timeRemaining <= 5

                _uiState.update {
                    it.copy(
                        currentPeriodId = currentPeriod,
                        timeLeftSeconds = timeRemaining,
                        isBettingLocked = isLocked
                    )
                }

                if (timeRemaining == 0) {
                    // Adjudicate current period
                    adjudicatePeriod(currentPeriod)
                    delay(1000) // Small breather before starting next period loop
                } else {
                    delay(1000)
                }
            }
        }
    }

    private suspend fun adjudicatePeriod(periodId: String) {
        // 1. Generate result
        val winningNumber = (0..9).random()
        val winningColors = getColorsForNumber(winningNumber)

        // 2. Fetch pending bets for this period
        val pendingBets = repository.getBetsForPeriod(periodId).filter { it.status == "PENDING" }
        var totalWon = 0
        var totalAmountBet = 0
        var userWonAnything = false

        pendingBets.forEach { bet ->
            totalAmountBet += bet.amount
            val isColorWin = when (bet.selection) {
                "GREEN" -> winningColors.contains("GREEN")
                "RED" -> winningColors.contains("RED")
                "VIOLET" -> winningColors.contains("VIOLET")
                else -> false
            }

            val isDigitWin = bet.selection == winningNumber.toString()

            if (isColorWin) {
                bet.status = "WON"
                bet.resultNumber = winningNumber
                bet.winAmount = when (bet.selection) {
                    "VIOLET" -> (bet.amount * 4.5).toInt()
                    "GREEN" -> if (winningNumber == 5) (bet.amount * 1.5).toInt() else bet.amount * 2
                    "RED" -> if (winningNumber == 0) (bet.amount * 1.5).toInt() else bet.amount * 2
                    else -> bet.amount * 2
                }
                totalWon += bet.winAmount
                userWonAnything = true
            } else if (isDigitWin) {
                bet.status = "WON"
                bet.resultNumber = winningNumber
                bet.winAmount = bet.amount * 9
                totalWon += bet.winAmount
                userWonAnything = true
            } else {
                bet.status = "LOST"
                bet.resultNumber = winningNumber
                bet.winAmount = 0
            }

            // Update bet record
            repository.updateBetResult(bet)
        }

        // 3. Save Game Round result
        val newRound = GameRound(
            periodId = periodId,
            winningNumber = winningNumber,
            winningColors = winningColors.joinToString(","),
            timestamp = System.currentTimeMillis()
        )
        repository.insertGameRound(newRound)

        // 4. Update balance if there is a win
        if (totalWon > 0) {
            val currentWallet = repository.getWalletDirect()
            if (currentWallet != null) {
                repository.updateBalance(currentWallet.balance + totalWon)
            }
        }

        // 5. Trigger result notification popup for user if they bet in this round
        if (pendingBets.isNotEmpty()) {
            _uiState.update {
                it.copy(
                    lastResultNotification = RoundResultNotification(
                        periodId = periodId,
                        winningNumber = winningNumber,
                        winningColors = winningColors,
                        userBetsPlaced = pendingBets.size,
                        userWon = userWonAnything,
                        totalWonAmount = totalWon,
                        totalBetAmount = totalAmountBet
                    ),
                    showResultDialog = true
                )
            }
        }
    }

    private fun getColorsForNumber(num: Int): List<String> {
        return when (num) {
            0 -> listOf("RED", "VIOLET")
            5 -> listOf("GREEN", "VIOLET")
            1, 3, 7, 9 -> listOf("GREEN")
            2, 4, 6, 8 -> listOf("RED")
            else -> emptyList()
        }
    }

    fun placeBet(selection: String, amount: Int, onSuccess: () -> Unit, onError: (String) -> Unit) {
        val state = _uiState.value
        if (state.isBettingLocked) {
            onError("Trading closed for the final 5 seconds of this round!")
            return
        }
        if (state.balance < amount) {
            onError("Insufficient balance! Please claim a Top-Up.")
            return
        }
        if (amount <= 0) {
            onError("Invalid contract amount!")
            return
        }

        viewModelScope.launch {
            val bet = Bet(
                periodId = state.currentPeriodId,
                selection = selection,
                amount = amount,
                timestamp = System.currentTimeMillis()
            )
            val success = repository.placeBet(bet)
            if (success) {
                onSuccess()
            } else {
                onError("Failed placing prediction. Please try again.")
            }
        }
    }

    fun dismissResultDialog() {
        _uiState.update {
            it.copy(showResultDialog = false)
        }
    }

    fun claimTopUp() {
        viewModelScope.launch {
            val current = repository.getWalletDirect()
            val newBalance = (current?.balance ?: 0) + 5000
            repository.updateBalance(newBalance)
        }
    }

    fun resetGame() {
        viewModelScope.launch {
            // Refill to 10,000 and keep history populated
            repository.updateBalance(10000)
        }
    }
}
