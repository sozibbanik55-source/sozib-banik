package com.example.data

import android.text.format.DateUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.util.Calendar

class AdEarnRepository(private val dao: AdEarnDao) {

    val userStatsFlow: Flow<UserStats?> = dao.getUserStatsFlow()
    val allWithdrawRequests: Flow<List<WithdrawRequest>> = dao.getAllWithdrawRequests()
    val allActivityLogs: Flow<List<ActivityLog>> = dao.getAllActivityLogs()

    // Helper to get or create initial stats
    private suspend fun getOrCreateStats(): UserStats {
        val stats = dao.getUserStats()
        if (stats == null) {
            val defaultStats = UserStats()
            dao.insertOrUpdateUserStats(defaultStats)
            return defaultStats
        }
        
        // Reset daily ads watched if it's a new day
        if (!isToday(stats.lastActiveTimestamp)) {
            val resetStats = stats.copy(
                dailyAdsWatched = 0,
                lastActiveTimestamp = System.currentTimeMillis()
            )
            dao.insertOrUpdateUserStats(resetStats)
            return resetStats
        }
        
        return stats
    }

    suspend fun addPointsForAd(pointsEarned: Int, adType: String) = withContext(Dispatchers.IO) {
        val stats = getOrCreateStats()
        val updatedStats = stats.copy(
            points = stats.points + pointsEarned,
            totalAdsWatched = stats.totalAdsWatched + 1,
            dailyAdsWatched = stats.dailyAdsWatched + 1,
            lastActiveTimestamp = System.currentTimeMillis()
        )
        dao.insertOrUpdateUserStats(updatedStats)

        dao.insertActivityLog(
            ActivityLog(
                type = "AD_VIEW",
                description = "Watched $adType (+ $pointsEarned pts)",
                points = pointsEarned
            )
        )
    }

    suspend fun addPointsForActivity(pointsEarned: Int, activityName: String, logType: String) = withContext(Dispatchers.IO) {
        val stats = getOrCreateStats()
        val updatedStats = stats.copy(
            points = stats.points + pointsEarned,
            lastActiveTimestamp = System.currentTimeMillis()
        )
        dao.insertOrUpdateUserStats(updatedStats)

        dao.insertActivityLog(
            ActivityLog(
                type = logType,
                description = "$activityName (+ $pointsEarned pts)",
                points = pointsEarned
            )
        )
    }

    suspend fun claimDailyBonus(bonusAmount: Int): Boolean = withContext(Dispatchers.IO) {
        val stats = getOrCreateStats()
        if (isToday(stats.lastCheckInTimestamp)) {
            return@withContext false // Already claimed today
        }

        val updatedStats = stats.copy(
            points = stats.points + bonusAmount,
            lastCheckInTimestamp = System.currentTimeMillis(),
            lastActiveTimestamp = System.currentTimeMillis()
        )
        dao.insertOrUpdateUserStats(updatedStats)

        dao.insertActivityLog(
            ActivityLog(
                type = "DAILY_BONUS",
                description = "Daily Reward claimed (+ $bonusAmount pts)",
                points = bonusAmount
            )
        )
        return@withContext true
    }

    suspend fun requestWithdrawal(pointsToRedeem: Int, method: String, address: String, conversionRate: Double): Boolean = withContext(Dispatchers.IO) {
        val stats = getOrCreateStats()
        if (stats.points < pointsToRedeem) {
            return@withContext false // Insufficient funds
        }

        // Subtract points
        val updatedStats = stats.copy(
            points = stats.points - pointsToRedeem,
            lastActiveTimestamp = System.currentTimeMillis()
        )
        dao.insertOrUpdateUserStats(updatedStats)

        // Calculate cash (e.g. 1000 points = $0.10 or 10 BDT)
        val cashAmount = pointsToRedeem * conversionRate

        // Insert withdraw request
        dao.insertWithdrawRequest(
            WithdrawRequest(
                amountPoints = pointsToRedeem,
                amountCash = cashAmount,
                method = method,
                paymentAddress = address,
                status = "Pending"
            )
        )

        // Log transaction
        dao.insertActivityLog(
            ActivityLog(
                type = "WITHDRAW",
                description = "Requested payout via $method (- $pointsToRedeem pts)",
                points = -pointsToRedeem
            )
        )
        return@withContext true
    }

    suspend fun simulateApproveRequest(request: WithdrawRequest) = withContext(Dispatchers.IO) {
        val approvedRequest = request.copy(status = "Approved")
        dao.updateWithdrawRequest(approvedRequest)

        dao.insertActivityLog(
            ActivityLog(
                type = "WITHDRAW",
                description = "Payout request of ${request.amountPoints} pts via ${request.method} APPROVED ✅",
                points = 0
            )
        )
    }

    suspend fun simulateRejectRequest(request: WithdrawRequest) = withContext(Dispatchers.IO) {
        val rejectedRequest = request.copy(status = "Rejected")
        dao.updateWithdrawRequest(rejectedRequest)

        // Refund points
        val stats = getOrCreateStats()
        val updatedStats = stats.copy(
            points = stats.points + request.amountPoints,
            lastActiveTimestamp = System.currentTimeMillis()
        )
        dao.insertOrUpdateUserStats(updatedStats)

        dao.insertActivityLog(
            ActivityLog(
                type = "WITHDRAW",
                description = "Payout request of ${request.amountPoints} pts REJECTED. Points refunded ❌",
                points = request.amountPoints
            )
        )
    }

    private fun isToday(timestamp: Long): Boolean {
        if (timestamp == 0L) return false
        val now = Calendar.getInstance()
        val timeToCheck = Calendar.getInstance().apply { timeInMillis = timestamp }
        return now.get(Calendar.YEAR) == timeToCheck.get(Calendar.YEAR) &&
                now.get(Calendar.DAY_OF_YEAR) == timeToCheck.get(Calendar.DAY_OF_YEAR)
    }
}
