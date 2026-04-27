package com.tracktime.laptimer

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class LapRecord(
    val lapNumber: Int,
    val timeMs: Long,
    val timestamp: Long = System.currentTimeMillis()
)

class LapTimer {

    private val _state = MutableStateFlow(LapTimerState())
    val state: StateFlow<LapTimerState> = _state.asStateFlow()

    private var lapStartTimeMs: Long = 0
    private var currentLapStartTimeMs: Long = 0

    /** СТАРТ: запускает таймер текущего круга */
    fun startLap() {
        val now = System.currentTimeMillis()
        lapStartTimeMs = now
        currentLapStartTimeMs = now
        val s = _state.value
        _state.value = s.copy(
            isLapRunning = true,
            currentLapMs = 0,
            lapNumber = if (s.lapNumber == 0) 1 else s.lapNumber
        )
    }

    /** Next: сбрасывает текущий круг, добавляет в пройденные и начинает следующий */
    fun nextLap() {
        val s = _state.value
        if (!s.isLapRunning) return
        val now = System.currentTimeMillis()
        val lapTimeMs = now - lapStartTimeMs
        val newLaps = s.laps + LapRecord(lapNumber = s.lapNumber, timeMs = lapTimeMs)
        val newBest = minOf(s.bestLapMs ?: Long.MAX_VALUE, lapTimeMs)
        lapStartTimeMs = now
        currentLapStartTimeMs = now
        _state.value = s.copy(
            lapNumber = s.lapNumber + 1,
            laps = newLaps.takeLast(20),
            bestLapMs = if (newBest != Long.MAX_VALUE) newBest else lapTimeMs,
            currentLapMs = 0,
            isLapRunning = true
        )
    }

    /** СТОП: останавливает таймер и фиксирует круг */
    fun stopLap() {
        val s = _state.value
        if (!s.isLapRunning) return
        val now = System.currentTimeMillis()
        val lapTimeMs = now - lapStartTimeMs
        currentLapStartTimeMs = 0
        val newLaps = s.laps + LapRecord(lapNumber = s.lapNumber, timeMs = lapTimeMs)
        val newBest = minOf(s.bestLapMs ?: Long.MAX_VALUE, lapTimeMs)
        _state.value = s.copy(
            lapNumber = s.lapNumber + 1,
            laps = newLaps.takeLast(20),
            bestLapMs = if (newBest != Long.MAX_VALUE) newBest else lapTimeMs,
            currentLapMs = 0,
            isLapRunning = false
        )
    }

    /** СБРОС: обнуляет все значения */
    fun reset() {
        lapStartTimeMs = 0
        currentLapStartTimeMs = 0
        _state.value = LapTimerState()
    }

    fun tick() {
        val s = _state.value
        if (!s.isLapRunning || currentLapStartTimeMs == 0L) return
        _state.value = s.copy(currentLapMs = System.currentTimeMillis() - currentLapStartTimeMs)
    }
}

data class LapTimerState(
    val lapNumber: Int = 0,
    val laps: List<LapRecord> = emptyList(),
    val bestLapMs: Long? = null,
    val currentLapMs: Long = 0,
    val isLapRunning: Boolean = false
)
