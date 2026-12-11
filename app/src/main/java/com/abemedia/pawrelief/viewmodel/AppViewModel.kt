package com.abemedia.pawrelief.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.abemedia.pawrelief.BuildConfig
import com.abemedia.pawrelief.data.*
import com.abemedia.pawrelief.data.remote.AnalysisResult
import com.abemedia.pawrelief.data.remote.GeminiService
import com.abemedia.pawrelief.data.repository.AccountRepository
import com.abemedia.pawrelief.data.repository.DogRepository
import com.abemedia.pawrelief.notification.ReminderNotification
import com.abemedia.pawrelief.data.repository.ReminderRepository
import com.abemedia.pawrelief.data.repository.SymptomRepository
import com.abemedia.pawrelief.data.repository.TriggerRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

enum class ThemeMode(val label: String) {
    LIGHT("Light"),
    DARK("Dark"),
    SYSTEM("System")
}

class AppViewModel(application: Application) : AndroidViewModel(application) {

    private val dogRepo = DogRepository()
    private val symptomRepo = SymptomRepository()
    private val triggerRepo = TriggerRepository()
    private val reminderRepo = ReminderRepository()
    private val accountRepo = AccountRepository()

    private var _userId: String? = null
    val userId: String? get() = _userId

    private val _themeMode = MutableStateFlow(ThemeMode.LIGHT)
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    // Settings States
    private val _isRemindersEnabled = MutableStateFlow(true)
    val isRemindersEnabled: StateFlow<Boolean> = _isRemindersEnabled.asStateFlow()

    private val _isAllergenAlertsEnabled = MutableStateFlow(true)
    val isAllergenAlertsEnabled: StateFlow<Boolean> = _isAllergenAlertsEnabled.asStateFlow()

    private val _isWeeklySummaryEnabled = MutableStateFlow(false)
    val isWeeklySummaryEnabled: StateFlow<Boolean> = _isWeeklySummaryEnabled.asStateFlow()

    private val _isLocationAccessEnabled = MutableStateFlow(true)
    val isLocationAccessEnabled: StateFlow<Boolean> = _isLocationAccessEnabled.asStateFlow()

    private val _dogs = MutableStateFlow<List<DogProfile>>(emptyList())
    val dogs: StateFlow<List<DogProfile>> = _dogs.asStateFlow()

    private val _selectedDogId = MutableStateFlow<String?>(null)
    val selectedDogId: StateFlow<String?> = _selectedDogId.asStateFlow()

    private val _symptomLogs = MutableStateFlow<List<SymptomLog>>(emptyList())
    val symptomLogs: StateFlow<List<SymptomLog>> = _symptomLogs.asStateFlow()

    private val _triggerLogs = MutableStateFlow<List<TriggerLog>>(emptyList())
    val triggerLogs: StateFlow<List<TriggerLog>> = _triggerLogs.asStateFlow()

    private val _reminders = MutableStateFlow<List<Reminder>>(emptyList())
    val reminders: StateFlow<List<Reminder>> = _reminders.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    // --- AI Analysis Cache (per dog) ---
    private val _analysisCache = mutableMapOf<String, AnalysisResult>()
    private val _analysisResult = MutableStateFlow<AnalysisResult?>(null)
    val analysisResult: StateFlow<AnalysisResult?> = _analysisResult.asStateFlow()

    private val _analysisLoading = MutableStateFlow(false)
    val analysisLoading: StateFlow<Boolean> = _analysisLoading.asStateFlow()

    private val _analysisError = MutableStateFlow<String?>(null)
    val analysisError: StateFlow<String?> = _analysisError.asStateFlow()

    fun runAnalysis(forceRefresh: Boolean = false) {
        val dogId = _selectedDogId.value ?: return
        // Return cached if available and not forcing refresh
        if (!forceRefresh && _analysisCache.containsKey(dogId)) {
            _analysisResult.value = _analysisCache[dogId]
            return
        }
        _analysisLoading.value = true
        _analysisError.value = null
        viewModelScope.launch {
            try {
                val dogSymptoms = _symptomLogs.value.filter { it.dogId == dogId }
                val dogTriggers = _triggerLogs.value.filter { it.dogId == dogId }
                val result = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    GeminiService.analyzeSymptoms(dogSymptoms, dogTriggers)
                }
                _analysisCache[dogId] = result
                _analysisResult.value = result
            } catch (e: Exception) {
                Log.e("AppViewModel", "AI analysis failed", e)
                _analysisError.value = e.message ?: "Analysis failed"
            } finally {
                _analysisLoading.value = false
            }
        }
    }

    // --- Environmental Data ---
    private val repository = EnvironmentRepository()

    private val _currentLocation = MutableStateFlow<Pair<Double, Double>?>(null)
    val currentLocation: StateFlow<Pair<Double, Double>?> = _currentLocation.asStateFlow()

    private val _environmentalState = MutableStateFlow(EnvironmentalState())
    val environmentalState: StateFlow<EnvironmentalState> = _environmentalState.asStateFlow()

    init {
        // Fallback placeholder fetch (Phoenix, AZ) while waiting for device location
        fetchEnvironmentalData(33.4484, -112.0740)
    }

    fun setUserId(userId: String) {
        if (_userId == userId) return
        _userId = userId
        // Clear stale data and reload for this user
        _dogs.value = emptyList()
        _symptomLogs.value = emptyList()
        _triggerLogs.value = emptyList()
        _reminders.value = emptyList()
        _selectedDogId.value = null
        loadDogs()
    }

    fun clearUserData() {
        _userId = null
        _dogs.value = emptyList()
        _symptomLogs.value = emptyList()
        _triggerLogs.value = emptyList()
        _reminders.value = emptyList()
        _selectedDogId.value = null
    }

    // --- Delete Account ---

    private val _isDeletingAccount = MutableStateFlow(false)
    val isDeletingAccount: StateFlow<Boolean> = _isDeletingAccount.asStateFlow()

    private val _deleteAccountError = MutableStateFlow<String?>(null)
    val deleteAccountError: StateFlow<String?> = _deleteAccountError.asStateFlow()

    fun clearDeleteAccountError() { _deleteAccountError.value = null }

    /**
     * Permanently deletes the signed-in user's account in Supabase (their
     * data and the login itself, via the same `delete_account` function the
     * iOS app uses), then clears everything held on this device and ends the
     * session. If the remote delete fails nothing local is touched and the
     * user stays signed in so they can retry.
     */
    fun deleteAccount() {
        val uid = _userId ?: run {
            _deleteAccountError.value = "You're not signed in. Please sign in and try again."
            return
        }
        if (_isDeletingAccount.value) return
        _isDeletingAccount.value = true
        _deleteAccountError.value = null
        viewModelScope.launch {
            try {
                try {
                    accountRepo.deleteAccount(uid)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.e("AppViewModel", "Failed to delete account", e)
                    _deleteAccountError.value =
                        "We couldn't delete your account. Please check your connection and try again."
                    return@launch
                }

                // The account is gone — clear this device and end the session.
                clearLocalAccountData()
                accountRepo.signOut()
            } finally {
                _isDeletingAccount.value = false
            }
        }
    }

    private suspend fun clearLocalAccountData() {
        val app = getApplication<Application>()
        // Scheduled reminder notifications would otherwise still fire.
        _reminders.value.forEach { ReminderNotification.cancelReminder(app, it.id) }
        // Exported vet / analysis reports contain the pets' health data.
        withContext(Dispatchers.IO) {
            runCatching { File(app.cacheDir, "reports").deleteRecursively() }
        }
        _analysisCache.clear()
        _analysisResult.value = null
        _analysisError.value = null
        clearUserData()
    }

    // --- Data Loading ---

    private fun loadDogs() {
        val uid = _userId ?: return
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val dogs = dogRepo.getDogs(uid)
                _dogs.value = dogs
                if (_selectedDogId.value == null && dogs.isNotEmpty()) {
                    _selectedDogId.value = dogs.first().id
                }
                // Load data for all dogs
                loadAllData()
            } catch (e: Exception) {
                Log.e("AppViewModel", "Failed to load dogs", e)
            } finally {
                _isLoading.value = false
            }
        }
    }

    private fun loadAllData() {
        val dogIds = _dogs.value.map { it.id }
        dogIds.forEach { dogId ->
            loadSymptomLogs(dogId)
            loadTriggerLogs(dogId)
            loadReminders(dogId)
        }
    }

    private fun loadSymptomLogs(dogId: String) {
        viewModelScope.launch {
            try {
                val logs = symptomRepo.getSymptomLogs(dogId)
                _symptomLogs.update { current ->
                    current.filter { it.dogId != dogId } + logs
                }
            } catch (e: Exception) {
                Log.e("AppViewModel", "Failed to load symptom logs for $dogId", e)
            }
        }
    }

    private fun loadTriggerLogs(dogId: String) {
        viewModelScope.launch {
            try {
                val logs = triggerRepo.getTriggerLogs(dogId)
                _triggerLogs.update { current ->
                    current.filter { it.dogId != dogId } + logs
                }
            } catch (e: Exception) {
                Log.e("AppViewModel", "Failed to load trigger logs for $dogId", e)
            }
        }
    }

    private fun loadReminders(dogId: String) {
        viewModelScope.launch {
            try {
                val reminders = reminderRepo.getReminders(dogId)
                _reminders.update { current ->
                    current.filter { it.dogId != dogId } + reminders
                }
            } catch (e: Exception) {
                Log.e("AppViewModel", "Failed to load reminders for $dogId", e)
            }
        }
    }

    // --- Environmental ---

    fun setLocationAndFetch(lat: Double, lng: Double) {
        _currentLocation.value = Pair(lat, lng)
        fetchEnvironmentalData(lat, lng)
    }

    private fun fetchEnvironmentalData(lat: Double, lng: Double) {
        viewModelScope.launch {
            _environmentalState.value = _environmentalState.value.copy(isLoading = true, error = null)
            val apiKey = BuildConfig.API_KEY_1
            val result = repository.getEnvironmentalData(lat, lng, apiKey)
            _environmentalState.value = result
        }
    }

    // --- Settings ---

    fun toggleReminders(enabled: Boolean) { _isRemindersEnabled.value = enabled }
    fun toggleAllergenAlerts(enabled: Boolean) { _isAllergenAlertsEnabled.value = enabled }
    fun toggleWeeklySummary(enabled: Boolean) { _isWeeklySummaryEnabled.value = enabled }
    fun toggleLocationAccess(enabled: Boolean) { _isLocationAccessEnabled.value = enabled }
    fun setThemeMode(mode: ThemeMode) { _themeMode.value = mode }

    // --- Dog CRUD ---

    fun selectDog(id: String) {
        _selectedDogId.value = id
    }

    fun addDog(dog: DogProfile) {
        val uid = _userId ?: return
        val dogWithUser = dog.copy(userId = uid)
        viewModelScope.launch {
            try {
                val saved = dogRepo.addDog(dogWithUser)
                _dogs.update { it + saved }
                if (_selectedDogId.value == null) {
                    _selectedDogId.value = saved.id
                }
            } catch (e: Exception) {
                Log.e("AppViewModel", "Failed to add dog", e)
                // Fallback: add locally
                _dogs.update { it + dogWithUser }
                if (_selectedDogId.value == null) {
                    _selectedDogId.value = dogWithUser.id
                }
            }
        }
    }

    fun updateDog(updatedDog: DogProfile) {
        viewModelScope.launch {
            try {
                dogRepo.updateDog(updatedDog)
                _dogs.update { list ->
                    list.map { if (it.id == updatedDog.id) updatedDog else it }
                }
            } catch (e: Exception) {
                Log.e("AppViewModel", "Failed to update dog", e)
            }
        }
    }

    fun deleteDog(id: String) {
        viewModelScope.launch {
            try {
                dogRepo.deleteDog(id)
            } catch (e: Exception) {
                Log.e("AppViewModel", "Failed to delete dog remotely", e)
            }
            _dogs.update { list -> list.filter { it.id != id } }
            _symptomLogs.update { list -> list.filter { it.dogId != id } }
            _triggerLogs.update { list -> list.filter { it.dogId != id } }
            _reminders.update { list -> list.filter { it.dogId != id } }

            if (_selectedDogId.value == id) {
                _selectedDogId.value = _dogs.value.firstOrNull()?.id
            }
        }
    }

    // --- Symptom Log CRUD ---

    fun addSymptomLog(log: SymptomLog) {
        viewModelScope.launch {
            try {
                val saved = symptomRepo.addSymptomLog(log)
                _symptomLogs.update { it + saved }
            } catch (e: Exception) {
                Log.e("AppViewModel", "Failed to add symptom log", e)
                _symptomLogs.update { it + log }
            }
        }
    }

    fun deleteSymptomLog(id: String) {
        viewModelScope.launch {
            try {
                symptomRepo.deleteSymptomLog(id)
            } catch (e: Exception) {
                Log.e("AppViewModel", "Failed to delete symptom log remotely", e)
            }
            _symptomLogs.update { list -> list.filter { it.id != id } }
        }
    }

    // --- Trigger Log CRUD ---

    fun addTriggerLog(log: TriggerLog) {
        viewModelScope.launch {
            try {
                val saved = triggerRepo.addTriggerLog(log)
                _triggerLogs.update { it + saved }
            } catch (e: Exception) {
                Log.e("AppViewModel", "Failed to add trigger log", e)
                _triggerLogs.update { it + log }
            }
        }
    }

    fun deleteTriggerLog(id: String) {
        viewModelScope.launch {
            try {
                triggerRepo.deleteTriggerLog(id)
            } catch (e: Exception) {
                Log.e("AppViewModel", "Failed to delete trigger log remotely", e)
            }
            _triggerLogs.update { list -> list.filter { it.id != id } }
        }
    }

    // --- Reminder CRUD ---

    fun addReminder(reminder: Reminder) {
        viewModelScope.launch {
            try {
                val saved = reminderRepo.addReminder(reminder)
                _reminders.update { it + saved }
                scheduleReminderNotification(saved)
            } catch (e: Exception) {
                Log.e("AppViewModel", "Failed to add reminder", e)
                _reminders.update { it + reminder }
                scheduleReminderNotification(reminder)
            }
        }
    }

    private fun scheduleReminderNotification(reminder: Reminder) {
        val dog = _dogs.value.find { it.id == reminder.dogId }
        val petName = dog?.name ?: "your pet"
        ReminderNotification.scheduleReminder(
            context = getApplication(),
            reminderId = reminder.id,
            title = "Paw Relief - ${reminder.name}",
            body = "${reminder.dosage ?: reminder.name} for $petName",
            triggerAtIso = reminder.nextDue
        )
    }

    fun toggleReminder(id: String) {
        val reminder = _reminders.value.find { it.id == id } ?: return
        val newCompleted = !reminder.completed
        _reminders.update { list ->
            list.map { if (it.id == id) it.copy(completed = newCompleted) else it }
        }
        viewModelScope.launch {
            try {
                reminderRepo.toggleComplete(id, newCompleted)
            } catch (e: Exception) {
                Log.e("AppViewModel", "Failed to toggle reminder remotely", e)
            }
        }
    }

    fun deleteReminder(id: String) {
        ReminderNotification.cancelReminder(getApplication(), id)
        viewModelScope.launch {
            try {
                reminderRepo.deleteReminder(id)
            } catch (e: Exception) {
                Log.e("AppViewModel", "Failed to delete reminder remotely", e)
            }
            _reminders.update { list -> list.filter { it.id != id } }
        }
    }
}
