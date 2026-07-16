package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_stats")
data class UserStats(
    @PrimaryKey val id: Int = 1,
    val points: Int = 100, // Starts with a 100 points welcome bonus!
    val totalAdsWatched: Int = 0,
    val dailyAdsWatched: Int = 0,
    val lastCheckInTimestamp: Long = 0L,
    val lastActiveTimestamp: Long = 0L
)

@Entity(tableName = "withdraw_requests")
data class WithdrawRequest(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val amountPoints: Int,
    val amountCash: Double, // Calculated cash value
    val method: String, // bKash, Nagad, Rocket, PayPal, UPI
    val paymentAddress: String, // Phone number or Address
    val status: String = "Pending", // Pending, Approved, Rejected
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "activity_logs")
data class ActivityLog(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val type: String, // "AD_VIEW", "DAILY_BONUS", "SPIN_WHEEL", "WITHDRAW", "QUIZ"
    val description: String,
    val points: Int,
    val timestamp: Long = System.currentTimeMillis()
)
