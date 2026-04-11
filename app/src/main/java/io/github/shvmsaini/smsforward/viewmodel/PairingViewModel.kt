package io.github.shvmsaini.smsforward.viewmodel

import android.app.Application
import android.os.Build
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.shvmsaini.smsforward.data.DeviceRole
import io.github.shvmsaini.smsforward.data.BackendRepository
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
    private val backendRepository = BackendRepository()

    private val _deviceRole = MutableStateFlow(DeviceRole.UNKNOWN)
    val deviceRole: StateFlow<DeviceRole> = _deviceRole.asStateFlow()

    private val _isPaired = MutableStateFlow(false)
    val isPaired: StateFlow<Boolean> = _isPaired.asStateFlow()

    private val _receiverPairingCode = MutableStateFlow<String?>(null)
    val receiverPairingCode: StateFlow<String?> = _receiverPairingCode.asStateFlow()

    private val _activePairingIdentifier = MutableStateFlow<String?>(null)
    val activePairingIdentifier: StateFlow<String?> = _activePairingIdentifier.asStateFlow()

    private val _pairingRequest = MutableStateFlow<io.github.shvmsaini.smsforward.data.PairingRequestDto?>(null)
    val pairingRequest: StateFlow<io.github.shvmsaini.smsforward.data.PairingRequestDto?> = _pairingRequest.asStateFlow()

    private var receiverCodeExpirationJob: Job? = null
    private var pairingRequestJob: Job? = null

    companion object {
        private const val CODE_VALIDITY_DURATION_MS = 300_000L // 5 minutes
    }

    init {
        viewModelScope.launch {
            preferenceRepository.userPreferencesFlow.collect { prefs ->
                val savedRole = try {
                    DeviceRole.valueOf(prefs.deviceRole.ifEmpty { DeviceRole.UNKNOWN.name })
                } catch (e: IllegalArgumentException) {
                    DeviceRole.UNKNOWN
                }
                _deviceRole.value = savedRole

                val savedIdentifier = prefs.activePairingIdentifier.ifEmpty { null }
                _activePairingIdentifier.value = savedIdentifier

                val savedIsPaired = prefs.isPaired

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
            backendRepository.observePairingRequest(routingId).collect { request ->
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
        viewModelScope.launch {
            preferenceRepository.setDeviceRole(DeviceRole.SENDER)
            preferenceRepository.setPaired(false)
            preferenceRepository.setActivePairingIdentifier(null)
        }
        _isPaired.value = false
        _activePairingIdentifier.value = null
    }

    fun selectReceiverRole() {
        clearEphemeralReceiverCodeData()
        _deviceRole.value = DeviceRole.RECEIVER
        viewModelScope.launch {
            preferenceRepository.setDeviceRole(DeviceRole.RECEIVER)
            preferenceRepository.setPaired(false)
            preferenceRepository.setActivePairingIdentifier(null)
        }
        _isPaired.value = false
        _activePairingIdentifier.value = null
        generateAndManageNewReceiverCode()
    }

    fun submitPairingCode(code: String) {
        if (code.isNotBlank() && _deviceRole.value == DeviceRole.SENDER) {
            val routingId = CryptoUtils.getRoutingId(code)
            viewModelScope.launch {
                Log.d("PairingViewModel", "Sender submitting pairing code for routingId: $routingId")
                backendRepository.sendPairingRequest(routingId, Build.MODEL)
                
                // Observe the request status
                backendRepository.observePairingRequest(routingId).collect { response ->
                    _pairingRequest.value = response
                    val status = response?.status
                    Log.d("PairingViewModel", "Sender observed pairing status: $status")
                    
                    if (status == "accepted") {
                        _isPaired.value = true
                        _activePairingIdentifier.value = code
                        preferenceRepository.updatePairing(true, code)
                        backendRepository.clearPairingRequest(routingId)
                    } else if (status == "declined") {
                        _pairingRequest.value = null
                        backendRepository.clearPairingRequest(routingId)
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
                _isPaired.value = true
                _activePairingIdentifier.value = currentCode
                preferenceRepository.updatePairing(true, currentCode)
                backendRepository.respondToPairingRequest(routingId, true)
            } else {
                backendRepository.respondToPairingRequest(routingId, false)
                _pairingRequest.value = null
            }
        }
    }

    fun confirmReceiverPairing() {
        val currentCode = _receiverPairingCode.value
        if (currentCode != null && _deviceRole.value == DeviceRole.RECEIVER) {
            _isPaired.value = true
            _activePairingIdentifier.value = currentCode
            viewModelScope.launch {
                preferenceRepository.updatePairing(true, currentCode)
            }
        }
    }

    fun unpairDevice() {
        clearEphemeralReceiverCodeData()
        _deviceRole.value = DeviceRole.UNKNOWN
        _isPaired.value = false
        _activePairingIdentifier.value = null
        viewModelScope.launch {
            preferenceRepository.clearAll()
        }
    }

    override fun onCleared() {
        super.onCleared()
        receiverCodeExpirationJob?.cancel()
        pairingRequestJob?.cancel()
    }
}
