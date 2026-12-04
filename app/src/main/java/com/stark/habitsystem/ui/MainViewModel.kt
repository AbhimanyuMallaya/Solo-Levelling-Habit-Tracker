package com.stark.habitsystem.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.stark.habitsystem.data.AppDatabase
import com.stark.habitsystem.data.Completion
import com.stark.habitsystem.data.DayRecord
import com.stark.habitsystem.data.EventLog
import com.stark.habitsystem.data.Habit
import com.stark.habitsystem.data.Player
import com.stark.habitsystem.data.Stat
import com.stark.habitsystem.game.GameEngine
import com.stark.habitsystem.game.GameEvent
import com.stark.habitsystem.game.PresetQuest
import com.stark.habitsystem.work.Reminders
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(app: Application) : AndroidViewModel(app) {

    private val db = AppDatabase.get(app)
    private val engine = GameEngine(db)

    private val _today = MutableStateFlow(engine.currentDay(0))
    val today: StateFlow<Long> = _today.asStateFlow()

    private val _ready = MutableStateFlow(false)
    val ready: StateFlow<Boolean> = _ready.asStateFlow()

    val player: StateFlow<Player?> = db.playerDao().observe()
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val habits: StateFlow<List<Habit>> = db.habitDao().observeActive()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val completions: StateFlow<List<Completion>> = _today
        .flatMapLatest { db.completionDao().observeForDay(it) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val events: StateFlow<List<EventLog>> = db.eventDao().observeRecent(150)
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val dayRecords: StateFlow<List<DayRecord>> = _today
        .flatMapLatest { db.dayRecordDao().observeRange(it - 34, it) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _gameEvents = MutableSharedFlow<GameEvent>(extraBufferCapacity = 32)
    val gameEvents = _gameEvents.asSharedFlow()

    init {
        viewModelScope.launch {
            engine.ensurePlayer()
            refreshDay()
            _ready.value = true
        }
    }

    /** Re-evaluates "today" and settles any days that ended while the app was closed. */
    fun refreshDay() {
        viewModelScope.launch {
            val p = engine.ensurePlayer()
            _today.value = engine.currentDay(p.dayEndHour)
            emitEvents(engine.settle())
            Reminders.scheduleAll(getApplication())
        }
    }

    fun increment(habitId: Long) { viewModelScope.launch { emitEvents(engine.increment(habitId)) } }
    fun decrement(habitId: Long) { viewModelScope.launch { emitEvents(engine.decrement(habitId)) } }
    fun toggleRest(habitId: Long) { viewModelScope.launch { emitEvents(engine.toggleRest(habitId)) } }
    fun allocatePoint(stat: Stat) { viewModelScope.launch { engine.allocatePoint(stat) } }

    fun saveHabit(habit: Habit) { viewModelScope.launch { engine.saveHabit(habit) } }
    fun archiveHabit(id: Long) { viewModelScope.launch { engine.archiveHabit(id) } }
    fun deleteHabit(id: Long) { viewModelScope.launch { engine.deleteHabit(id) } }

    fun completeOnboarding(name: String, job: String, presets: List<PresetQuest>) {
        viewModelScope.launch {
            engine.completeOnboarding(name, job, presets)
            refreshDay()
        }
    }

    fun updateProfile(name: String, job: String, titleId: String) {
        viewModelScope.launch { engine.updateProfile(name, job, titleId) }
    }

    fun updateSettings(dayEndHour: Int, remindersEnabled: Boolean, morningHour: Int, eveningHour: Int) {
        viewModelScope.launch {
            engine.updateSettings(dayEndHour, remindersEnabled, morningHour, eveningHour)
            refreshDay()
        }
    }

    private suspend fun emitEvents(list: List<GameEvent>) {
        list.forEach { _gameEvents.emit(it) }
    }
}
