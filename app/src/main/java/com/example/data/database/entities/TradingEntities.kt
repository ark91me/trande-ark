package com.example.data.database.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "game_rounds")
data class GameRound(
    @PrimaryKey val periodId: String,
    val winningNumber: Int,
    val winningColors: String, // Comma separated e.g. "RED,VIOLET"
    val timestamp: Long
)

@Entity(tableName = "bets")
data class Bet(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val periodId: String,
    val selection: String, // "GREEN", "RED", "VIOLET" or "0"-"9"
    val amount: Int,
    var status: String = "PENDING", // "PENDING", "WON", "LOST"
    var winAmount: Int = 0,
    var resultNumber: Int? = null,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "user_wallet")
data class UserWallet(
    @PrimaryKey val id: String = "user",
    val balance: Int
)
