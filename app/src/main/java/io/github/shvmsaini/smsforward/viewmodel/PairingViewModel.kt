package io.github.shvmsaini.smsforward.viewmodel

import android.app.Application
import android.os.Build
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.shvmsaini.smsforward.data.DeviceRole
import io.github.shvmsaini.smsforward.data.FirebaseRepository
import io.github.shvmsaini.smsforward.data.PreferenceRepository
import io.github.shvmsaini.smsforward.util.CryptoUtils
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID

class PairingViewModel(application: Application) : ViewModel() {

    private val preferenceRepository = PreferenceRepository(application)
    private val firebaseRepository = FirebaseRepository()

    private val _deviceRole = MutableStateFlow(DeviceRole.UNKNOWN)
    val deviceRole: StateFlow<DeviceRole> = _deviceRole.asStateFlow()

    private val _isPaired = MutableStateFlow(false)
    val isPaired: StateFlow<Boolean> = _isPaired.asStateFlow()

    private val _receiverPairingCode = MutableStateFlow<String?>(null)
    val receiverPairingCode: StateFlow<String?> = _receiverPairingCode.asStateFlow()

    private val _activePairingIdentifier = MutableStateFlow<String?>(null)
    val activePairingIdentifier: StateFlow<String?> = _activePairingIdentifier.asStateFlow()

    private val _pairingRequest = MutableStateFlow<Map<String, Any>?>(null)
    val pairingRequest: StateFlow<Map<String, Any>?> = _pairingRequest.asStateFlow()

    private var receiverCodeExpirationJob: Job? = null
    private var pairingRequestJob: Job? = null

    companion object {
        private const val CODE_VALIDITY_DURATION_MS = 300_000L // 5 minutes
    }

    init {
        val savedRole = preferenceRepository.getDeviceRole()
        _deviceRole.value = savedRole

        val savedIdentifier = preferenceRepository.getActivePairingIdentifier()
        _activePairingIdentifier.value = savedIdentifier

        val savedIsPaired = preferenceRepository.isPaired()

        if (savedIsPaired && savedIdentifier != null) {
            _isPaired.value = true
        } else {
            _isPaired.value = false
            if (savedIsPaired) {
                preferenceRepository.setPaired(false)
            }

            if (savedRole == DeviceRole.RECEIVER) {
                generateAndManageNewReceiverCode()
            }
        }
    }

    fun generateNewCode() {
        if (_deviceRole.value == DeviceRole.RECEIVER && !_isPaired.value) {
            generateAndManageNewReceiverCode()
        }
    }

    private fun generateAndManageNewReceiverCode() {
        receiverCodeExpirationJob?.cancel()
        pairingRequestJob?.cancel()
        
        val newCode = UUID.randomUUID().toString().replace("-", "").take(12).uppercase()
        _receiverPairingCode.value = newCode
        
        val routingId = CryptoUtils.getRoutingId(newCode)
        
        pairingRequestJob = viewModelScope.launch {
            firebaseRepository.observePairingRequest(routingId).collect { request ->
                _pairingRequest.value = request
            }
        }
        
        startReceiverCodeExpirationTimer(CODE_VALIDITY_DURATION_MS, newCode)
    }

    private fun startReceiverCodeExpirationTimer(durationMs: Long, codeThatWillExpire: String) {
        receiverCodeExpirationJob?.cancel()
        receiverCodeExpirationJob = viewModelScope.launch {
            delay(durationMs)
            if (_receiverPairingCode.value == codeThatWillExpire) {
                _receiverPairingCode.value = null
                _pairingRequest.value = null
            }
        }
    }

    private fun clearEphemeralReceiverCodeData() {
        receiverCodeExpirationJob?.cancel()
        receiverCodeExpirationJob = null
        pairingRequestJob?.cancel()
        pairingRequestJob = null
        _receiverPairingCode.value = null
        _pairingRequest.value = null
    }

    fun selectSenderRole() {
        clearEphemeralReceiverCodeData()
        _deviceRole.value = DeviceRole.SENDER
        preferenceRepository.setDeviceRole(DeviceRole.SENDER)
        _isPaired.value = false
        preferenceRepository.setPaired(false)
        _activePairingIdentifier.value = null
        preferenceRepository.setActivePairingIdentifier(null)
    }

    fun selectReceiverRole() {
        clearEphemeralReceiverCodeData()
        _deviceRole.value = DeviceRole.RECEIVER
        preferenceRepository.setDeviceRole(DeviceRole.RECEIVER)
        _isPaired.value = false
        preferenceRepository.setPaired(false)
        _activePairingIdentifier.value = null
        preferenceRepository.setActivePairingIdentifier(null)
        generateAndManageNewReceiverCode()
    }

    fun submitPairingCode(code: String) {
        if (code.isNotBlank() && _deviceRole.value == DeviceRole.SENDER) {
            val routingId = CryptoUtils.getRoutingId(code)
            viewModelScope.launch {
                firebaseRepository.sendPairingRequest(routingId, Build.MODEL)
                
                firebaseRepository.observePairingRequest(routingId).collect { response ->
                    val status = response?.get("status") as? String
                    if (status == "accepted") {
                        _isPaired.value = true
                        preferenceRepository.setPaired(true)
                        _activePairingIdentifier.value = code
                        preferenceRepository.setActivePairingIdentifier(code)
                        firebaseRepository.clearPairingRequest(routingId)
                    } else if (status == "declined") {
                        firebaseRepository.clearPairingRequest(routingId)
                    }
                }
            }
        }
    }

    fun respondToPairingRequest(accept: Boolean) {
        val currentCode = _receiverPairingCode.value ?: return
        val routingId = CryptoUtils.getRoutingId(currentCode)
        
        viewModelScope.launch {
            if (accept) {
                firebaseRepository.respondToPairingRequest(routingId, true)
                _isPaired.value = true
                preferenceRepository.setPaired(true)
                _activePairingIdentifier.value = currentCode
                preferenceRepository.setActivePairingIdentifier(currentCode)
            } else {
                firebaseRepository.respondToPairingRequest(routingId, false)
                _pairingRequest.value = null
            }
        }
    }

    fun confirmReceiverPairing() {
        // This is now replaced by respondToPairingRequest but keeping for compatibility if needed
        val currentCode = _receiverPairingCode.value
        if (currentCode != null && _deviceRole.value == DeviceRole.RECEIVER) {
            _isPaired.value = true
            preferenceRepository.setPaired(true)
            _activePairingIdentifier.value = currentCode
            preferenceRepository.setActivePairingIdentifier(currentCode)
        }
    }

    fun unpairDevice() {
        clearEphemeralReceiverCodeData()
        _deviceRole.value = DeviceRole.UNKNOWN
        _isPaired.value = false
        _activePairingIdentifier.value = null
        preferenceRepository.clearAll()
    }

    override fun onCleared() {
        super.onCleared()
        receiverCodeExpirationJob?.cancel()
        pairingRequestJob?.cancel()
    }
}
