package com.example.ui

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.VaultPreferences
import com.example.data.repository.BlockerRepository
import com.example.data.repository.DictionaryRepository
import com.example.data.repository.LookupResult
import com.example.domain.RecurringStrictSchedule
import com.example.domain.StrictModeConfig
import com.example.domain.StrictModeEvaluator
import com.example.domain.StrictScheduleRepeat
import java.util.UUID
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface DictionaryUiState {
  data object Idle : DictionaryUiState

  data class Loading(val word: String) : DictionaryUiState

  data class Success(val word: String, val formattedReply: String) : DictionaryUiState

  data class MissingApiKey(val query: String) : DictionaryUiState

  data class Error(val message: String, val query: String) : DictionaryUiState
}

data class StrictUiState(
  val nowMillis: Long = System.currentTimeMillis(),
  val isActiveNow: Boolean = false,
  val isOneTimeActiveNow: Boolean = false,
  val isScheduledFuture: Boolean = false,
  val activeStartMillis: Long = 0L,
  val activeEndMillis: Long = 0L,
  val draftStartMillis: Long = nowMillis,
  val draftEndMillis: Long = nowMillis + DEFAULT_DURATION_MILLIS,
  val recurringSchedules: List<RecurringStrictSchedule> = emptyList(),
  val feedbackMessage: String? = null,
  val isError: Boolean = false,
) {
  companion object {
    const val DEFAULT_DURATION_MILLIS = 60L * 60L * 1000L
  }
}

class LexiViewModel(
  private val dictionaryRepository: DictionaryRepository,
  private val blockerRepository: BlockerRepository,
) : ViewModel() {

  private val _searchQuery = MutableStateFlow("")
  val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

  private val _dictionaryState = MutableStateFlow<DictionaryUiState>(DictionaryUiState.Idle)
  val dictionaryState: StateFlow<DictionaryUiState> = _dictionaryState.asStateFlow()

  private val _apiKeyInput = MutableStateFlow("")
  val apiKeyInput: StateFlow<String> = _apiKeyInput.asStateFlow()

  private val _apiKeyFeedback = MutableStateFlow<String?>(null)
  val apiKeyFeedback: StateFlow<String?> = _apiKeyFeedback.asStateFlow()

  private val _isVaultUnlocked = MutableStateFlow(false)
  val isVaultUnlocked: StateFlow<Boolean> = _isVaultUnlocked.asStateFlow()

  private val _isAccessibilityEnabled = MutableStateFlow(false)
  val isAccessibilityEnabled: StateFlow<Boolean> = _isAccessibilityEnabled.asStateFlow()

  private val _newSecretCode = MutableStateFlow("")
  val newSecretCode: StateFlow<String> = _newSecretCode.asStateFlow()

  private val _codeFeedback = MutableStateFlow<String?>(null)
  val codeFeedback: StateFlow<String?> = _codeFeedback.asStateFlow()

  private val _nowMillis = MutableStateFlow(System.currentTimeMillis())
  private val _draftStartMillis = MutableStateFlow<Long?>(null)
  private val _draftEndMillis = MutableStateFlow<Long?>(null)
  private val _strictFeedback = MutableStateFlow<Pair<String, Boolean>?>(null)

  init {
    viewModelScope.launch {
      while (true) {
        delay(1_000L)
        val now = System.currentTimeMillis()
        _nowMillis.value = now
        if (blockerRepository.clearExpiredScheduleIfNeeded()) {
          _draftStartMillis.value = null
          _draftEndMillis.value = null
        }
      }
    }
  }

  val currentApiKey: StateFlow<String> =
    dictionaryRepository.groqApiKey.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = "",
    )

  val isAdultBlockEnabled: StateFlow<Boolean> =
    blockerRepository.isAdultBlockEnabled.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = false,
    )

  private data class StrictBaseInputs(
    val config: StrictModeConfig,
    val recurring: List<RecurringStrictSchedule>,
    val now: Long,
    val draftStart: Long?,
    val draftEnd: Long?,
  )

  val strictUiState: StateFlow<StrictUiState> =
    combine(
        combine(
          blockerRepository.strictModeConfig,
          blockerRepository.recurringSchedules,
          _nowMillis,
          _draftStartMillis,
          _draftEndMillis,
        ) { config, recurring, now, draftStart, draftEnd ->
          StrictBaseInputs(config, recurring, now, draftStart, draftEnd)
        },
        _strictFeedback,
      ) { base, feedback ->
        val config = base.config
        val recurring = base.recurring
        val now = base.now
        val oneTimeActive = config.isActiveAt(now)
        val effectiveActiveEnd =
          StrictModeEvaluator.effectiveActiveEndMillisAt(config, recurring, now)
        val effectiveActive = effectiveActiveEnd != null
        val scheduledFuture = config.isScheduledFutureAt(now)
        val hasLiveOneTime = oneTimeActive || scheduledFuture

        val effectiveStart =
          if (oneTimeActive) config.startTimeMillis
          else base.draftStart ?: if (hasLiveOneTime) config.startTimeMillis else now

        val effectiveEnd =
          base.draftEnd
            ?: if (hasLiveOneTime) config.endTimeMillis
            else now + StrictUiState.DEFAULT_DURATION_MILLIS

        StrictUiState(
          nowMillis = now,
          isActiveNow = effectiveActive,
          isOneTimeActiveNow = oneTimeActive,
          isScheduledFuture = scheduledFuture,
          activeStartMillis = config.startTimeMillis,
          activeEndMillis = effectiveActiveEnd ?: config.endTimeMillis,
          draftStartMillis = effectiveStart,
          draftEndMillis = effectiveEnd,
          recurringSchedules = recurring,
          feedbackMessage = feedback?.first,
          isError = feedback?.second ?: false,
        )
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = StrictUiState(),
      )

  fun refreshClock() {
    _nowMillis.value = System.currentTimeMillis()
    viewModelScope.launch {
      if (blockerRepository.clearExpiredScheduleIfNeeded()) {
        _draftStartMillis.value = null
        _draftEndMillis.value = null
      }
    }
  }

  fun onSearchQueryChanged(newValue: String) {
    _searchQuery.value = newValue
  }

  fun clearSearch() {
    _searchQuery.value = ""
    _dictionaryState.value = DictionaryUiState.Idle
  }

  fun onApiKeyInputChanged(value: String) {
    _apiKeyInput.value = value
    if (_apiKeyFeedback.value != null) _apiKeyFeedback.value = null
  }

  fun saveApiKey() {
    val trimmed = _apiKeyInput.value.trim()
    if (trimmed.isEmpty()) {
      _apiKeyFeedback.value = "Paste a valid Groq API key first."
      return
    }
    viewModelScope.launch {
      dictionaryRepository.saveApiKey(trimmed)
      _apiKeyInput.value = ""
      _apiKeyFeedback.value = "Groq API key saved."

      val pendingState = _dictionaryState.value
      if (pendingState is DictionaryUiState.MissingApiKey && pendingState.query.isNotBlank()) {
        submitSearch(pendingState.query)
      }
    }
  }

  fun clearCustomApiKey() {
    viewModelScope.launch {
      dictionaryRepository.saveApiKey("")
      _apiKeyInput.value = ""
      _apiKeyFeedback.value = "Saved API key cleared."
    }
  }

  fun submitSearch(overrideQuery: String? = null) {
    val raw = (overrideQuery ?: _searchQuery.value).trim()
    if (raw.isEmpty()) return

    if (overrideQuery != null) {
      _searchQuery.value = overrideQuery
    }

    viewModelScope.launch {
      if (blockerRepository.matchesSecretCode(raw)) {
        _searchQuery.value = ""
        _codeFeedback.value = null
        _apiKeyFeedback.value = null
        _apiKeyInput.value = ""
        _strictFeedback.value = null
        _nowMillis.value = System.currentTimeMillis()
        _isVaultUnlocked.value = true
        return@launch
      }

      _dictionaryState.value = DictionaryUiState.Loading(raw)
      when (val result = dictionaryRepository.lookupWord(raw)) {
        is LookupResult.Success -> {
          _dictionaryState.value = DictionaryUiState.Success(raw, result.formattedReply)
        }
        is LookupResult.MissingApiKey -> {
          _dictionaryState.value = DictionaryUiState.MissingApiKey(raw)
        }
        is LookupResult.Error -> {
          _dictionaryState.value = DictionaryUiState.Error(result.message, raw)
        }
      }
    }
  }

  fun refreshAccessibilityStatus(isEnabled: Boolean) {
    _isAccessibilityEnabled.value = isEnabled
  }

  fun lockVault() {
    if (_isVaultUnlocked.value) {
      _isVaultUnlocked.value = false
      _newSecretCode.value = ""
      _codeFeedback.value = null
      _apiKeyInput.value = ""
      _apiKeyFeedback.value = null
      _strictFeedback.value = null
      _draftStartMillis.value = null
      _draftEndMillis.value = null
    }
  }

  fun setAdultBlockEnabled(enabled: Boolean) {
    viewModelScope.launch {
      blockerRepository.setAdultBlockEnabled(enabled).onFailure { err ->
        _strictFeedback.value = (err.message ?: "Locked by Strict Mode.") to true
      }
    }
  }

  fun setDraftStartMillis(millis: Long) {
    if (strictUiState.value.isOneTimeActiveNow) {
      _strictFeedback.value = "Start time is locked while Strict Mode is active." to true
      return
    }
    _draftStartMillis.value = millis
    _strictFeedback.value = null
  }

  fun setDraftEndMillis(millis: Long) {
    val state = strictUiState.value
    if (state.isOneTimeActiveNow && millis <= state.activeEndMillis) {
      _strictFeedback.value = "End time cannot be decreased while Strict Mode is active." to true
      return
    }
    _draftEndMillis.value = millis
    _strictFeedback.value = null
  }

  fun applyStrictPreset(durationMillis: Long) {
    val state = strictUiState.value
    if (state.isOneTimeActiveNow) {
      _strictFeedback.value = "Cannot reset schedule while Strict Mode is active." to true
      return
    }
    val now = System.currentTimeMillis()
    _nowMillis.value = now
    _draftStartMillis.value = now
    _draftEndMillis.value = now + durationMillis
    _strictFeedback.value = null
  }

  fun enableOrUpdateStrictSchedule() {
    val current = strictUiState.value
    val start = current.draftStartMillis
    val end = current.draftEndMillis
    viewModelScope.launch {
      _nowMillis.value = System.currentTimeMillis()
      val result = blockerRepository.activateStrictSchedule(start, end)
      result.fold(
        onSuccess = {
          _draftStartMillis.value = null
          _draftEndMillis.value = null
          _strictFeedback.value = "Strict Mode schedule saved." to false
        },
        onFailure = { err ->
          _strictFeedback.value = (err.message ?: "Invalid schedule.") to true
        },
      )
    }
  }

  fun cancelStrictSchedule() {
    viewModelScope.launch {
      _nowMillis.value = System.currentTimeMillis()
      blockerRepository.cancelStrictSchedule().fold(
        onSuccess = {
          _draftStartMillis.value = null
          _draftEndMillis.value = null
          _strictFeedback.value = "Scheduled lock canceled." to false
        },
        onFailure = { err ->
          _strictFeedback.value = (err.message ?: "Cannot cancel active Strict Mode.") to true
        },
      )
    }
  }

  fun saveRecurringSchedule(
    editingId: String?,
    repeatType: StrictScheduleRepeat,
    daysOfWeek: Set<Int>,
    startMinuteOfDay: Int,
    endMinuteOfDay: Int,
  ) {
    viewModelScope.launch {
      _nowMillis.value = System.currentTimeMillis()
      val schedule =
        RecurringStrictSchedule(
          id = editingId ?: UUID.randomUUID().toString(),
          repeatType = repeatType,
          daysOfWeek = daysOfWeek,
          startMinuteOfDay = startMinuteOfDay,
          endMinuteOfDay = endMinuteOfDay,
          isEnabled = true,
        )
      blockerRepository.saveRecurringSchedule(schedule).fold(
        onSuccess = {
          _strictFeedback.value =
            if (editingId == null) "Recurring Strict schedule added." to false
            else "Recurring Strict schedule updated." to false
        },
        onFailure = { err ->
          _strictFeedback.value = (err.message ?: "Cannot save schedule.") to true
        },
      )
    }
  }

  fun toggleRecurringSchedule(id: String, enabled: Boolean) {
    viewModelScope.launch {
      _nowMillis.value = System.currentTimeMillis()
      blockerRepository.toggleRecurringSchedule(id, enabled).onFailure { err ->
        _strictFeedback.value = (err.message ?: "Schedules can only be edited when Strict Mode is off.") to true
      }
    }
  }

  fun deleteRecurringSchedule(id: String) {
    viewModelScope.launch {
      _nowMillis.value = System.currentTimeMillis()
      blockerRepository.deleteRecurringSchedule(id).fold(
        onSuccess = { _strictFeedback.value = "Recurring schedule deleted." to false },
        onFailure = { err ->
          _strictFeedback.value =
            (err.message ?: "Schedules can only be edited when Strict Mode is off.") to true
        },
      )
    }
  }

  fun onNewSecretCodeChanged(value: String) {
    _newSecretCode.value = value
    if (_codeFeedback.value != null) _codeFeedback.value = null
  }

  fun updateSecretCode() {
    val candidate = _newSecretCode.value.trim()
    if (candidate.length < 4) {
      _codeFeedback.value = "Use at least 4 characters."
      return
    }
    viewModelScope.launch {
      blockerRepository.updateSecretCode(candidate)
      _newSecretCode.value = ""
      _codeFeedback.value = "Secret code updated."
    }
  }
}

class LexiViewModelFactory(private val application: Application) : ViewModelProvider.Factory {
  @Suppress("UNCHECKED_CAST")
  override fun <T : ViewModel> create(modelClass: Class<T>): T {
    val prefs = VaultPreferences(application)
    val dictionaryRepo = DictionaryRepository(prefs)
    val blockerRepo = BlockerRepository(vaultPreferences = prefs)
    return LexiViewModel(dictionaryRepo, blockerRepo) as T
  }
}
