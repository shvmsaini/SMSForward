package io.github.shvmsaini.smsforward.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.shvmsaini.smsforward.data.BackendRepository
import io.github.shvmsaini.smsforward.data.PreferenceRepository
import io.github.shvmsaini.smsforward.data.SmsMessageData
import io.github.shvmsaini.smsforward.util.CryptoUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class ReceiverViewModel(
    private val backendRepository: BackendRepository,
    private val preferenceRepository: PreferenceRepository
) : ViewModel() {

    private val _messages = MutableStateFlow<List<SmsMessageData>>(emptyList())
    val messages: StateFlow<List<SmsMessageData>> = _messages.asStateFlow()

    private var observationJob: kotlinx.coroutines.Job? = null

    init {
        viewModelScope.launch {
            val savedMessages = preferenceRepository.userPreferencesFlow.first().smsHistoryList.map { saved ->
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

    fun startObserving(pairingCode: String) {
        // Cancel any existing observation to prevent stale observers from stealing messages (Atomic Pop)
        observationJob?.cancel()
        
        observationJob = viewModelScope.launch {
            val routingId = CryptoUtils.getRoutingId(pairingCode)
            Log.d("ReceiverViewModel", "Starting observation for routingId: $routingId")
            
            backendRepository.observeMessages(routingId).collect { encryptedMessages ->
                if (encryptedMessages.isEmpty()) return@collect
                
                Log.d("ReceiverViewModel", "Received ${encryptedMessages.size} messages from backend for $routingId")
                
                val newDecryptedMessages = encryptedMessages.mapNotNull { sms ->
                    try {
                        SmsMessageData(
                            id = sms.id,
                            sender = CryptoUtils.decrypt(sms.sender, pairingCode),
                            body = CryptoUtils.decrypt(sms.body, pairingCode),
                            timestamp = sms.timestamp
                        )
                    } catch (e: Exception) {
                        Log.e("ReceiverViewModel", "Failed to decrypt message", e)
                        null
                    }
                }
                
                if (newDecryptedMessages.isNotEmpty()) {
                    val updatedList = (newDecryptedMessages + _messages.value)
                        .distinctBy { it.id }
                        .sortedByDescending { it.timestamp }
                        .take(50)
                    _messages.value = updatedList
                    preferenceRepository.saveMessages(updatedList)
                }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        observationJob?.cancel()
    }
}
