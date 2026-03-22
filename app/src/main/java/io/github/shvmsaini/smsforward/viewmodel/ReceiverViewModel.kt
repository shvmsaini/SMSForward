package io.github.shvmsaini.smsforward.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.shvmsaini.smsforward.data.FirebaseRepository
import io.github.shvmsaini.smsforward.data.SmsMessageData
import io.github.shvmsaini.smsforward.util.CryptoUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class ReceiverViewModel(
    private val firebaseRepository: FirebaseRepository,
    private val pairingCode: String
) : ViewModel() {

    private val _messages = MutableStateFlow<List<SmsMessageData>>(emptyList())
    val messages: StateFlow<List<SmsMessageData>> = _messages.asStateFlow()

    init {
        viewModelScope.launch {
            val routingId = CryptoUtils.getRoutingId(pairingCode)
            Log.d("ReceiverViewModel", "Starting observation for routingId: $routingId")
            firebaseRepository.observeMessages(routingId).collect { encryptedMessages ->
                Log.d("ReceiverViewModel", "Received ${encryptedMessages.size} messages from Firebase")
                
                // Track current IDs to avoid duplicates
                val currentMessageIds = _messages.value.map { it.id }.toSet()
                val newMessages = mutableListOf<SmsMessageData>()

                encryptedMessages.forEach { sms ->
                    if (sms.id !in currentMessageIds) {
                        try {
                            val decrypted = SmsMessageData(
                                id = sms.id,
                                sender = CryptoUtils.decrypt(sms.sender, pairingCode),
                                body = CryptoUtils.decrypt(sms.body, pairingCode),
                                timestamp = sms.timestamp
                            )
                            newMessages.add(decrypted)
                            
                            // 🚀 Delete from server once we've processed it
                            firebaseRepository.deleteMessage(routingId, sms.id)
                        } catch (e: Exception) {
                            Log.e("ReceiverViewModel", "Failed to decrypt message", e)
                        }
                    }
                }
                
                if (newMessages.isNotEmpty()) {
                    // Prepend new messages and keep only the last 50
                    _messages.value = (newMessages.reversed() + _messages.value).take(50)
                }
            }
        }
    }
}
