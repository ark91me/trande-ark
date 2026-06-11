package com.example.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.database.dao.TradingDao
import com.example.data.database.entities.Bet
import com.example.data.database.entities.GameRound
import com.example.data.database.entities.UserWallet

@Database(entities = [GameRound::class, Bet::class, UserWallet::class], version = 1, exportSchema = false)
abstract class ColorTradingDatabase : RoomDatabase() {
    abstract fun tradingDao(): TradingDao

    companion object {
        @Volatile
        private var INSTANCE: ColorTradingDatabase? = null

        fun getDatabase(context: Context): ColorTradingDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    ColorTradingDatabase::class.java,
                    "color_trading_database"
                )
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
