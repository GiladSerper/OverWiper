package com.overwiper.android.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.overwiper.android.model.OverwriteState
import com.overwiper.android.ui.screens.ActiveOperationScreen
import com.overwiper.android.ui.screens.CompletionScreen
import com.overwiper.android.ui.screens.DashboardScreen
import com.overwiper.android.ui.screens.OnboardingScreen
import com.overwiper.android.ui.theme.SlateBackground

@Composable
fun OverWiperApp(
    viewModel: OverWiperViewModel,
    modifier: Modifier = Modifier
) {
    val hasCompletedOnboarding by viewModel.hasCompletedOnboarding.collectAsStateWithLifecycle()
    val isShowingTutorialExplicitly by viewModel.isShowingTutorialExplicitly.collectAsStateWithLifecycle()
    val overwriteState by viewModel.overwriteState.collectAsStateWithLifecycle()
    val storageStats by viewModel.storageStats.collectAsStateWithLifecycle()
    val batteryStatus by viewModel.batteryStatus.collectAsStateWithLifecycle()
    val availableTargets by viewModel.availableTargets.collectAsStateWithLifecycle()
    val selectedTarget by viewModel.selectedTarget.collectAsStateWithLifecycle()
    val selectedStandard by viewModel.selectedStandard.collectAsStateWithLifecycle()
    val safetyBufferMb by viewModel.safetyBufferMb.collectAsStateWithLifecycle()
    val isPurging by viewModel.isPurging.collectAsStateWithLifecycle()
    val showPreFlightChecklist by viewModel.showPreFlightChecklist.collectAsStateWithLifecycle()
    val showLowBatteryDialog by viewModel.showLowBatteryWarningDialog.collectAsStateWithLifecycle()
    val showAbortDialog by viewModel.showAbortConfirmationDialog.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(overwriteState) {
        when (val state = overwriteState) {
            is OverwriteState.Aborted -> {
                snackbarHostState.showSnackbar(
                    "Sanitization halted. ${state.filesWrittenCount} dummy blocks created."
                )
            }
            is OverwriteState.Error -> {
                snackbarHostState.showSnackbar("Notice: ${state.message}")
            }
            else -> {}
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(SlateBackground)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        when {
            // Tutorial / Onboarding Flow
            !hasCompletedOnboarding || isShowingTutorialExplicitly -> {
                BackHandler(enabled = isShowingTutorialExplicitly) {
                    viewModel.closeTutorial()
                }
                OnboardingScreen(
                    onFinish = {
                        if (!hasCompletedOnboarding) {
                            viewModel.completeOnboarding()
                        } else {
                            viewModel.closeTutorial()
                        }
                    }
                )
            }

            // Active Operation
            overwriteState is OverwriteState.Running -> {
                BackHandler {
                    viewModel.requestAbort()
                }
                ActiveOperationScreen(
                    state = overwriteState as OverwriteState.Running,
                    systemPercent = storageStats.systemRatio,
                    showAbortDialog = showAbortDialog,
                    onRequestAbort = viewModel::requestAbort,
                    onDismissAbortDialog = viewModel::dismissAbortDialog,
                    onConfirmAbort = viewModel::confirmAbort
                )
            }

            // Preparing state
            overwriteState is OverwriteState.Preparing -> {
                BackHandler {
                    viewModel.requestAbort()
                }
                ActiveOperationScreen(
                    state = OverwriteState.Running(
                        phaseDescription = "Initializing ${selectedStandard.title} buffers...",
                        standard = selectedStandard
                    ),
                    systemPercent = storageStats.systemRatio,
                    showAbortDialog = showAbortDialog,
                    onRequestAbort = viewModel::requestAbort,
                    onDismissAbortDialog = viewModel::dismissAbortDialog,
                    onConfirmAbort = viewModel::confirmAbort
                )
            }

            // Success / Completion
            overwriteState is OverwriteState.Completed -> {
                BackHandler(enabled = !isPurging) {
                    viewModel.returnToDashboard()
                }
                CompletionScreen(
                    state = overwriteState as OverwriteState.Completed,
                    isPurging = isPurging,
                    onPurgeAndClean = viewModel::purgeDummyFiles,
                    onKeepFilesForReset = viewModel::returnToDashboard
                )
            }

            // Main Dashboard (Idle, Aborted, Error)
            else -> {
                DashboardScreen(
                    storageStats = storageStats,
                    batteryStatus = batteryStatus,
                    availableTargets = availableTargets,
                    selectedTarget = selectedTarget,
                    selectedStandard = selectedStandard,
                    safetyBufferMb = safetyBufferMb,
                    isPurging = isPurging,
                    showPreFlightChecklist = showPreFlightChecklist,
                    showLowBatteryDialog = showLowBatteryDialog,
                    onSelectTarget = viewModel::selectTarget,
                    onSelectStandard = viewModel::selectStandard,
                    onSelectSafetyBuffer = viewModel::setSafetyBufferMb,
                    onStartOverwrite = viewModel::requestStartOverwrite,
                    onConfirmPreFlightAndStart = viewModel::confirmPreFlightAndStart,
                    onDismissPreFlightChecklist = viewModel::dismissPreFlightChecklist,
                    onPurgeResidualFiles = viewModel::purgeDummyFiles,
                    onRefreshStats = viewModel::refreshStats,
                    onOpenTutorial = viewModel::openTutorial,
                    onDismissLowBatteryDialog = viewModel::dismissLowBatteryWarning,
                    onProceedWithLowBattery = viewModel::proceedStartOverwrite
                )
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}
