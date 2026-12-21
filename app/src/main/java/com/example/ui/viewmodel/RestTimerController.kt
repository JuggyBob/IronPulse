/*
 * Licensed under the PolyForm Noncommercial License 1.0.0.
 * See LICENSES/POLYFORM-NONCOMMERCIAL-1.0.0.txt.
 *
 * This is new code authored after the repository's 3.0.0 licensing boundary.
 */
package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import android.util.Log
import com.example.data.model.ActiveRestTimerState
import com.example.data.model.CustomRestTimer
import com.example.data.preferences.UserPreferencesRepository
import com.example.util.RestTimerAlertCoordinator
import com.example.util.RestTimerEventManager
import com.example.util.RestTimerScheduler
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Owns the rest-timer countdown, its exact-alarm scheduling and the saved timer presets.
 *
 * Extracted from [MainViewModel] without changing the public state or callable surface used by
 * the timer components. The owning ViewModel's scope is supplied explicitly so the countdown keeps
 * exactly the same lifecycle as before.
 */
class RestTimerController(
    private val application: Application,
    private val preferences: UserPreferencesRepository,
    private val scope: CoroutineScope
) {
    val savedRestTimers: StateFlow<List<CustomRestTimer>> = preferences.savedRestTimersFlow
        .stateIn(scope, SharingStarted.Lazily, preferences.defaultRestTimers)

    private val _activeRestTimer = MutableStateFlow(ActiveRestTimerState())
    val activeRestTimer: StateFlow<ActiveRestTimerState> = _activeRestTimer.asStateFlow()

    private var restTimerJob: Job? = null

    init {
        scope.launch {
            RestTimerEventManager.timerFinishedFlow.collect { finishedEndTime ->
                // 04-005: only a finish for this timer at/past its end time may finish it. A
                // stale emission queued for an earlier timer must not kill a paused timer or
                // one just started (its end time is still in the future). The event carries the
                // finished timer's end time; 0 is the legacy unknown signal and is accepted.
                val snapshot = _activeRestTimer.value
                val now = System.currentTimeMillis()
                if (!snapshot.isRunning || snapshot.isPaused ||
                    snapshot.endTimeMillis <= 0L || snapshot.endTimeMillis > now ||
                    (finishedEndTime != 0L && finishedEndTime != snapshot.endTimeMillis)
                ) {
                    return@collect
                }
                val intended = snapshot.copy(
                    remainingSeconds = 0,
                    isRunning = false,
                    isPaused = false,
                    hasFinished = true
                )
                _activeRestTimer.update { current ->
                    if (current == snapshot) intended else current
                }
                if (_activeRestTimer.value == intended) {
                    persistActiveTimer(intended)
                }
            }
        }
        // 04-008: rehydrate a timer that survived process death; the exact alarm alone left
        // the in-app card and its controls gone until the alarm fired.
        scope.launch(Dispatchers.IO) {
            restorePersistedTimer()
        }
    }

    private fun playFinishedAlert(endTimeMillis: Long) {
        val key = if (endTimeMillis > 0L) {
            endTimeMillis.toString()
        } else {
            "inapp_${System.currentTimeMillis()}"
        }
        RestTimerAlertCoordinator.playFinishedAlert(application, key)
    }

    /** Full-state replacement plus (04-008) persistence. Tick updates skip persistence because
     * the end time was already persisted when the timer started/was extended. */
    private fun setActiveTimer(state: ActiveRestTimerState) {
        _activeRestTimer.value = state
        persistActiveTimer(state)
    }

    private fun persistActiveTimer(state: ActiveRestTimerState) {
        runCatching {
            val prefs = application.getSharedPreferences(
                ACTIVE_TIMER_PREFS, Context.MODE_PRIVATE
            )
            val editor = prefs.edit()
            if (!state.isRunning && !state.hasFinished && state.totalSeconds <= 0) {
                editor.clear().apply()
                return@runCatching
            }
            editor
                .putBoolean(KEY_RUNNING, state.isRunning)
                .putBoolean(KEY_PAUSED, state.isPaused)
                .putBoolean(KEY_FINISHED, state.hasFinished)
                .putInt(KEY_TOTAL, state.totalSeconds)
                .putInt(KEY_REMAINING, state.remainingSeconds)
                .putString(KEY_NAME, state.timerName)
                .putLong(KEY_END_TIME, state.endTimeMillis)
                .apply()
        }
    }

    private fun restorePersistedTimer() {
        val restored = runCatching {
            val prefs = application.getSharedPreferences(
                ACTIVE_TIMER_PREFS, Context.MODE_PRIVATE
            )
            val endTime = prefs.getLong(KEY_END_TIME, 0L)
            val running = prefs.getBoolean(KEY_RUNNING, false)
            val finished = prefs.getBoolean(KEY_FINISHED, false)
            if (endTime <= 0L && !running && !finished) {
                null
            } else {
                ActiveRestTimerState(
                    isRunning = running,
                    isPaused = prefs.getBoolean(KEY_PAUSED, false),
                    totalSeconds = prefs.getInt(KEY_TOTAL, 0),
                    remainingSeconds = prefs.getInt(KEY_REMAINING, 0),
                    timerName = prefs.getString(KEY_NAME, null) ?: "Rest Timer",
                    hasFinished = finished,
                    endTimeMillis = endTime
                )
            }
        }.getOrNull() ?: return
        if (restored.totalSeconds <= 0 && !restored.isRunning && !restored.hasFinished) return

        val now = System.currentTimeMillis()
        val intended = when {
            restored.hasFinished -> restored.copy(
                remainingSeconds = 0, isRunning = false, isPaused = false, hasFinished = true
            )
            restored.isPaused -> if (restored.remainingSeconds > 0) {
                restored
            } else {
                restored.copy(
                    remainingSeconds = 0, isRunning = false, isPaused = false, hasFinished = true
                )
            }
            restored.isRunning && restored.endTimeMillis > now -> restored.copy(
                remainingSeconds = ceilingSeconds(restored.endTimeMillis - now)
            )
            restored.isRunning -> restored.copy(
                remainingSeconds = 0, isRunning = false, isPaused = false, hasFinished = true
            )
            else -> return
        }
        // Never overwrite a timer the user already started after process launch.
        _activeRestTimer.update { current ->
            if (!current.isRunning && !current.hasFinished && current.totalSeconds == 0) {
                intended
            } else {
                current
            }
        }
        if (_activeRestTimer.value != intended) return
        if (intended.isRunning && !intended.isPaused) {
            // Re-arm the alarm as well: it may have been lost with the process (or a reboot)
            // even though the persisted end time is still in the future.
            RestTimerScheduler.scheduleRestTimer(
                application, intended.remainingSeconds, intended.timerName, intended.endTimeMillis
            )
            launchCountdown(intended.endTimeMillis)
        }
    }

    private fun ceilingSeconds(milliseconds: Long): Int =
        ((milliseconds.coerceAtLeast(0L) + 999L) / 1000L).toInt()

    fun start(seconds: Int, name: String = "Rest Timer") {
        val total = seconds.coerceAtLeast(1)
        val endTime = System.currentTimeMillis() + (total * 1000L)
        restTimerJob?.cancel()
        setActiveTimer(
            ActiveRestTimerState(
                isRunning = true,
                isPaused = false,
                totalSeconds = total,
                remainingSeconds = total,
                timerName = name,
                hasFinished = false,
                endTimeMillis = endTime
            )
        )

        RestTimerScheduler.scheduleRestTimer(application, total, name, endTime)
        launchCountdown(endTime)
    }

    /** Countdown for one specific end time; ticks are CAS-guarded on that end time (04-006). */
    private fun launchCountdown(endTimeMillis: Long) {
        restTimerJob?.cancel()
        restTimerJob = scope.launch(Dispatchers.Default) {
            while (isActive) {
                delay(1000L)
                _activeRestTimer.update { current ->
                    if (!current.isRunning || current.isPaused ||
                        current.endTimeMillis != endTimeMillis
                    ) {
                        current
                    } else {
                        val remainingMillis = current.endTimeMillis - System.currentTimeMillis()
                        if (remainingMillis <= 0L) {
                            current.copy(
                                remainingSeconds = 0,
                                isRunning = false,
                                isPaused = false,
                                hasFinished = true
                            )
                        } else {
                            current.copy(remainingSeconds = ceilingSeconds(remainingMillis))
                        }
                    }
                }
                val current = _activeRestTimer.value
                if (current.hasFinished && !current.isRunning &&
                    current.endTimeMillis == endTimeMillis
                ) {
                    persistActiveTimer(current)
                    playFinishedAlert(current.endTimeMillis)
                    break
                }
            }
        }
    }

    fun pause() {
        val snapshot = _activeRestTimer.value
        if (!snapshot.isRunning || snapshot.isPaused) return
        val remainingMillis = snapshot.endTimeMillis - System.currentTimeMillis()
        // 04-007: ceiling division so pausing with <1s left keeps 1s instead of an
        // unresumable 0; an already-expired timer finishes cleanly instead of pausing.
        val intended = if (remainingMillis <= 0L) {
            snapshot.copy(
                remainingSeconds = 0, isRunning = false, isPaused = false, hasFinished = true
            )
        } else {
            snapshot.copy(
                isPaused = true,
                remainingSeconds = ceilingSeconds(remainingMillis)
            )
        }
        _activeRestTimer.update { current ->
            if (current == snapshot) intended else current
        }
        if (_activeRestTimer.value != intended) return
        restTimerJob?.cancel()
        RestTimerScheduler.cancelRestTimer(application)
        persistActiveTimer(intended)
        if (intended.hasFinished) {
            playFinishedAlert(intended.endTimeMillis)
        }
    }

    fun resume() {
        val snapshot = _activeRestTimer.value
        if (!snapshot.isRunning || !snapshot.isPaused) return
        // 04-007: preserve the original total (Reset restarts the full timer) and allow a
        // stored 0 to finish cleanly instead of dead-ending.
        val intended = if (snapshot.remainingSeconds <= 0) {
            snapshot.copy(
                remainingSeconds = 0, isRunning = false, isPaused = false, hasFinished = true
            )
        } else {
            snapshot.copy(
                isPaused = false,
                endTimeMillis = System.currentTimeMillis() +
                    (snapshot.remainingSeconds * 1000L)
            )
        }
        _activeRestTimer.update { current ->
            if (current == snapshot) intended else current
        }
        if (_activeRestTimer.value != intended) return
        if (intended.hasFinished) {
            persistActiveTimer(intended)
            playFinishedAlert(intended.endTimeMillis)
        } else {
            persistActiveTimer(intended)
            RestTimerScheduler.scheduleRestTimer(
                application, intended.remainingSeconds, intended.timerName, intended.endTimeMillis
            )
            launchCountdown(intended.endTimeMillis)
        }
    }

    fun reset() {
        val current = _activeRestTimer.value
        if (current.totalSeconds > 0) {
            start(current.totalSeconds, current.timerName)
        }
    }

    fun stop() {
        restTimerJob?.cancel()
        RestTimerScheduler.cancelRestTimer(application)
        setActiveTimer(ActiveRestTimerState())
    }

    fun addSeconds(secondsToAdd: Int) {
        val snapshot = _activeRestTimer.value
        when {
            snapshot.isRunning && snapshot.isPaused -> {
                // 04-007: extending a paused timer grows the stored remaining/total only.
                // Scheduling here fired a phantom alarm for a timer the user had paused
                // (and, using the stale end time, could even shrink the shown remaining).
                val newRemaining =
                    (snapshot.remainingSeconds + secondsToAdd).coerceAtLeast(1)
                val intended = snapshot.copy(
                    totalSeconds = (snapshot.totalSeconds + secondsToAdd).coerceAtLeast(1),
                    remainingSeconds = newRemaining,
                    endTimeMillis = System.currentTimeMillis() + (newRemaining * 1000L)
                )
                _activeRestTimer.update { current ->
                    if (current == snapshot) intended else current
                }
                if (_activeRestTimer.value == intended) {
                    persistActiveTimer(intended)
                }
            }
            snapshot.isRunning && snapshot.remainingSeconds > 0 -> {
                val newTotal = (snapshot.totalSeconds + secondsToAdd).coerceAtLeast(1)
                val newEndTime = snapshot.endTimeMillis + (secondsToAdd * 1000L)
                val newRemaining =
                    ceilingSeconds(newEndTime - System.currentTimeMillis()).coerceAtLeast(1)
                val intended = snapshot.copy(
                    totalSeconds = newTotal,
                    remainingSeconds = newRemaining,
                    endTimeMillis = newEndTime
                )
                _activeRestTimer.update { current ->
                    if (current == snapshot) intended else current
                }
                if (_activeRestTimer.value == intended) {
                    persistActiveTimer(intended)
                    RestTimerScheduler.cancelRestTimer(application)
                    RestTimerScheduler.scheduleRestTimer(
                        application, newRemaining, snapshot.timerName, newEndTime
                    )
                    // The countdown job captured the OLD end time; without relaunch its
                    // CAS guard silently no-ops every tick and the display freezes.
                    launchCountdown(newEndTime)
                }
            }
            snapshot.hasFinished || !snapshot.isRunning -> {
                start(
                    secondsToAdd.coerceAtLeast(1),
                    if (snapshot.timerName.isNotBlank()) snapshot.timerName else "Rest Timer"
                )
            }
        }
    }

    fun saveCustomTimer(name: String, totalSeconds: Int) {
        val cleanName = name.trim().ifBlank { "Rest Timer" }
        val cleanSeconds = totalSeconds.coerceAtLeast(5)
        scope.launch {
            try {
                // Atomic read-modify-write: two quick saves, or a delete immediately after a save,
                // must not start from a stale snapshot.
                preferences.updateRestTimers { current ->
                    val updated = current.toMutableList()
                    val existingIndex = updated.indexOfFirst {
                        it.name.equals(cleanName, ignoreCase = true)
                    }
                    val newTimer = CustomRestTimer(name = cleanName, totalSeconds = cleanSeconds)
                    if (existingIndex >= 0) {
                        updated[existingIndex] = newTimer
                    } else {
                        updated.add(newTimer)
                    }
                    updated
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // 04-004: a DataStore failure must not escape as an uncaught coroutine crash.
                Log.e("RestTimerController", "saveCustomTimer failed", e)
            }
        }
    }

    fun deleteCustomTimer(id: String) {
        scope.launch {
            try {
                preferences.updateRestTimers { current ->
                    current.filter { it.id != id }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("RestTimerController", "deleteCustomTimer failed", e)
            }
        }
    }

    private companion object {
        const val ACTIVE_TIMER_PREFS = "active_rest_timer"
        const val KEY_RUNNING = "is_running"
        const val KEY_PAUSED = "is_paused"
        const val KEY_FINISHED = "has_finished"
        const val KEY_TOTAL = "total_seconds"
        const val KEY_REMAINING = "remaining_seconds"
        const val KEY_NAME = "timer_name"
        const val KEY_END_TIME = "end_time_millis"
    }
}