package com.overwiper.android.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.overwiper.android.engine.OverWiperEngine
import com.overwiper.android.model.OverwriteState
import com.overwiper.android.model.StorageStats
import com.overwiper.android.model.StorageTarget
import com.overwiper.android.model.WipeStandard
import com.overwiper.android.service.OverWiperForegroundService
import com.overwiper.android.service.OverWiperServiceBridge
import com.overwiper.android.util.BatteryHelper
import com.overwiper.android.util.BatteryStatus
import com.overwiper.android.util.WakeLockHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class OverWiperViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = application.getSharedPreferences("overwiper_prefs", Context.MODE_PRIVATE)
    val engine = OverWiperEngine(application)
    private val wakeLockHelper = WakeLockHelper(application)

    private val _hasCompletedOnboarding = MutableStateFlow(
        prefs.getBoolean("has_completed_onboarding", false)
    )
    val hasCompletedOnboarding: StateFlow<Boolean> = _hasCompletedOnboarding.asStateFlow()

    private val _isShowingTutorialExplicitly = MutableStateFlow(false)
    val isShowingTutorialExplicitly: StateFlow<Boolean> = _isShowingTutorialExplicitly.asStateFlow()

    val overwriteState: StateFlow<OverwriteState> = engine.state
    val storageStats: StateFlow<StorageStats> = engine.storageStats

    val availableTargets: StateFlow<List<StorageTarget>> = engine.availableTargets
    val selectedTarget: StateFlow<StorageTarget?> = engine.selectedTarget
    val selectedStandard: StateFlow<WipeStandard> = engine.selectedStandard
    val safetyBufferMb: StateFlow<Int> = engine.safetyBufferMb

    val batteryStatus: StateFlow<BatteryStatus> = BatteryHelper.observeBatteryStatus(application)
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            BatteryHelper.getBatteryStatus(application)
        )

    private val _isPurging = MutableStateFlow(false)
    val isPurging: StateFlow<Boolean> = _isPurging.asStateFlow()

    private val _showPreFlightChecklist = MutableStateFlow(false)
    val showPreFlightChecklist: StateFlow<Boolean> = _showPreFlightChecklist.asStateFlow()

    private val _showLowBatteryWarningDialog = MutableStateFlow(false)
    val showLowBatteryWarningDialog: StateFlow<Boolean> = _showLowBatteryWarningDialog.asStateFlow()

    private val _showAbortConfirmationDialog = MutableStateFlow(false)
    val showAbortConfirmationDialog: StateFlow<Boolean> = _showAbortConfirmationDialog.asStateFlow()

    init {
        // Restore safety buffer preference
        val savedBufferMb = prefs.getInt("safety_buffer_mb", 50)
        engine.setSafetyBufferMb(savedBufferMb)

        // Link engine to foreground service bridge
        OverWiperServiceBridge.engine = engine

        // Manage WakeLock and Foreground Service strictly on active/inactive state transitions
        viewModelScope.launch {
            var wasActive = false
            overwriteState
                .map { it is OverwriteState.Running || it is OverwriteState.Preparing }
                .distinctUntilChanged()
                .collect { isActive ->
                    if (isActive) {
                        wakeLockHelper.acquire()
                        OverWiperForegroundService.start(getApplication())
                    } else if (wasActive) {
                        wakeLockHelper.release()
                        OverWiperForegroundService.stop(getApplication())
                    }
                    wasActive = isActive
                }
        }
    }

    fun setSafetyBufferMb(mb: Int) {
        engine.setSafetyBufferMb(mb)
        prefs.edit().putInt("safety_buffer_mb", mb).apply()
    }

    fun selectStandard(standard: WipeStandard) {
        engine.setWipeStandard(standard)
    }

    fun selectTarget(target: StorageTarget) {
        engine.selectStorageTarget(target)
    }

    fun completeOnboarding() {
        prefs.edit().putBoolean("has_completed_onboarding", true).apply()
        _hasCompletedOnboarding.value = true
        _isShowingTutorialExplicitly.value = false
    }

    fun openTutorial() {
        _isShowingTutorialExplicitly.value = true
    }

    fun closeTutorial() {
        _isShowingTutorialExplicitly.value = false
    }

    fun refreshStats() {
        engine.refreshStorageTargets()
    }

    fun requestStartOverwrite() {
        _showPreFlightChecklist.value = true
    }

    fun dismissPreFlightChecklist() {
        _showPreFlightChecklist.value = false
    }

    fun confirmPreFlightAndStart() {
        _showPreFlightChecklist.value = false
        val currentBattery = batteryStatus.value
        if (!currentBattery.isAdequateForOverwrite) {
            _showLowBatteryWarningDialog.value = true
        } else {
            proceedStartOverwrite()
        }
    }

    fun dismissLowBatteryWarning() {
        _showLowBatteryWarningDialog.value = false
    }

    fun proceedStartOverwrite() {
        _showLowBatteryWarningDialog.value = false
        engine.startOverwrite()
    }

    fun requestAbort() {
        _showAbortConfirmationDialog.value = true
    }

    fun dismissAbortDialog() {
        _showAbortConfirmationDialog.value = false
    }

    fun confirmAbort(purgeFilesNow: Boolean) {
        _showAbortConfirmationDialog.value = false
        viewModelScope.launch {
            engine.abortAndWait()
            if (purgeFilesNow) {
                _isPurging.value = true
                engine.purgeResidualFiles()
                _isPurging.value = false
                engine.resetToIdle()
            }
        }
    }

    fun purgeDummyFiles() {
        if (_isPurging.value) return
        viewModelScope.launch {
            _isPurging.value = true
            engine.purgeResidualFiles()
            _isPurging.value = false
            engine.resetToIdle()
        }
    }

    fun returnToDashboard() {
        engine.resetToIdle()
    }

    override fun onCleared() {
        wakeLockHelper.release()
        OverWiperForegroundService.stop(getApplication())
        if (OverWiperServiceBridge.engine === engine) {
            OverWiperServiceBridge.engine = null
        }
        engine.shutdown()
        super.onCleared()
    }
}
