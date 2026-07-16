package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.AdEarnDatabase
import com.example.data.AdEarnRepository
import com.example.data.UserStats
import com.example.data.WithdrawRequest
import com.example.data.ActivityLog
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AdEarnViewModel(application: Application, private val repository: AdEarnRepository) : AndroidViewModel(application) {

    // Main Flows
    val userStats: StateFlow<UserStats?> = repository.userStatsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = UserStats()
        )

    val withdrawRequests: StateFlow<List<WithdrawRequest>> = repository.allWithdrawRequests
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val activityLogs: StateFlow<List<ActivityLog>> = repository.allActivityLogs
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // UI Interactive States
    private val _isWatchingAd = MutableStateFlow(false)
    val isWatchingAd = _isWatchingAd.asStateFlow()

    private val _adTimer = MutableStateFlow(0)
    val adTimer = _adTimer.asStateFlow()

    private val _activeAdName = MutableStateFlow("")
    val activeAdName = _activeAdName.asStateFlow()

    private val _activeAdPoints = MutableStateFlow(0)
    val activeAdPoints = _activeAdPoints.asStateFlow()

    private val _uiMessage = MutableStateFlow<String?>(null)
    val uiMessage = _uiMessage.asStateFlow()

    private var adJob: Job? = null

    // Conversion rate: 10,000 Points = $1.00 (or 100 BDT) -> 1 Point = 0.01 BDT
    val conversionRate = 0.01 // BDT per point

    fun showMessage(msg: String) {
        viewModelScope.launch {
            _uiMessage.value = msg
            delay(3000)
            if (_uiMessage.value == msg) {
                _uiMessage.value = null
            }
        }
    }

    fun clearMessage() {
        _uiMessage.value = null
    }

    fun watchAd(adType: String, durationSec: Int, points: Int) {
        if (_isWatchingAd.value) return

        _activeAdName.value = adType
        _activeAdPoints.value = points
        _adTimer.value = durationSec
        _isWatchingAd.value = true

        adJob?.cancel()
        adJob = viewModelScope.launch {
            while (_adTimer.value > 0) {
                delay(1000)
                _adTimer.value -= 1
            }
            // Reward user
            repository.addPointsForAd(points, adType)
            _isWatchingAd.value = false
            showMessage("🎉 Successfully watched $adType! +$points Points credited to your wallet.")
        }
    }

    fun skipAdEarly() {
        adJob?.cancel()
        _isWatchingAd.value = false
        showMessage("⚠️ Ad skipped! No rewards credited.")
    }

    fun claimDailyBonus() {
        viewModelScope.launch {
            val success = repository.claimDailyBonus(50) // 50 points daily bonus
            if (success) {
                showMessage("🎁 Daily Check-in Success! +50 Points received!")
            } else {
                showMessage("❌ Already claimed today! Come back tomorrow.")
            }
        }
    }

    fun requestWithdrawal(points: Int, method: String, address: String) {
        if (address.isBlank()) {
            showMessage("❌ Please enter a valid account address or phone number.")
            return
        }

        if (points < 1000) {
            showMessage("❌ Minimum payout amount is 1,000 points (10 BDT).")
            return
        }

        viewModelScope.launch {
            val success = repository.requestWithdrawal(points, method, address, conversionRate)
            if (success) {
                showMessage("💸 Withdrawal request submitted! Our moderators will process it shortly.")
            } else {
                showMessage("❌ Insufficient balance to redeem $points points.")
            }
        }
    }

    fun simulateApprove(request: WithdrawRequest) {
        viewModelScope.launch {
            repository.simulateApproveRequest(request)
            showMessage("✅ Withdrawal request approved. Cash sent successfully!")
        }
    }

    fun simulateReject(request: WithdrawRequest) {
        viewModelScope.launch {
            repository.simulateRejectRequest(request)
            showMessage("❌ Withdrawal request rejected. Points refunded to balance.")
        }
    }

    fun playSpinWheel(earnedPoints: Int) {
        viewModelScope.launch {
            repository.addPointsForActivity(earnedPoints, "Lucky Spin Wheel", "SPIN_WHEEL")
            showMessage("🎯 You won $earnedPoints Points from the Spin Wheel!")
        }
    }

    fun solveQuiz(earnedPoints: Int) {
        viewModelScope.launch {
            repository.addPointsForActivity(earnedPoints, "Math Quiz Solved", "QUIZ")
            showMessage("🧠 Correct! +$earnedPoints Points rewarded.")
        }
    }
}

// ViewModel Factory
class AdEarnViewModelFactory(
    private val application: Application,
    private val repository: AdEarnRepository
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(AdEarnViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return AdEarnViewModel(application, repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
