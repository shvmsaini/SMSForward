package io.github.shvmsaini.smsforward.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.shvmsaini.smsforward.data.PreferenceRepository
import io.github.shvmsaini.smsforward.data.SmsMessageData
import io.github.shvmsaini.smsforward.data.SmsRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val preferenceRepository = PreferenceRepository(application)
    
    private val _smsPermissionGranted = MutableStateFlow(false)
    val smsPermissionGranted: StateFlow<Boolean> = _smsPermissionGranted.asStateFlow()

    private val _requestSmsPermission = MutableSharedFlow<Unit>()
    val requestSmsPermission: SharedFlow<Unit> = _requestSmsPermission.asSharedFlow()

    private val _activeRoutingId = MutableStateFlow<String?>(null)
    val activeRoutingId: StateFlow<String?> = _activeRoutingId.asStateFlow()

    private val _messages = MutableStateFlow<List<SmsMessageData>>(emptyList())
    val messages: StateFlow<List<SmsMessageData>> = _messages.asStateFlow()

    init {
        viewModelScope.launch {
            preferenceRepository.userPreferencesFlow.collect { prefs ->
                _activeRoutingId.value = prefs.activePairingIdentifier.ifEmpty { null }
                
                val savedMessages = prefs.smsHistoryList.map { saved ->
                    SmsMessageData(
                        id = saved.id,
                        sender = saved.sender,
                        body = saved.body,
                        timestamp = saved.timestamp
                    )
                }
                _messages.value = savedMessages.sortedByDescending { it.timestamp }
            }
        }
        
        viewModelScope.launch {
            SmsRepository.messages.collect { newMessages ->
                if (newMessages.isNotEmpty()) {
                    val updatedList = (newMessages + _messages.value)
                        .distinctBy { it.id }
                        .sortedByDescending { it.timestamp }
                        .take(50)
                    _messages.value = updatedList
                    preferenceRepository.saveMessages(updatedList)
                }
            }
        }
    }

    fun onSmsPermissionRequested() {
        viewModelScope.launch {
            _requestSmsPermission.emit(Unit)
        }
    }

    fun onSmsPermissionResult(isGranted: Boolean) {
        _smsPermissionGranted.value = isGranted
        if (isGranted) {
            // TODO: Proceed with SMS-related tasks
        } else {
            // TODO: Handle permission denial (e.g., show a message to the user)
        }
    }
}
