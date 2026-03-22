package io.github.shvmsaini.smsforward.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.shvmsaini.smsforward.data.SmsMessageData
import io.github.shvmsaini.smsforward.data.SmsRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class MainViewModel : ViewModel() {

    private val _smsPermissionGranted = MutableStateFlow(false)
    val smsPermissionGranted: StateFlow<Boolean> = _smsPermissionGranted.asStateFlow()

    private val _requestSmsPermission = MutableSharedFlow<Unit>()
    val requestSmsPermission: SharedFlow<Unit> = _requestSmsPermission.asSharedFlow()

    val messages: StateFlow<List<SmsMessageData>> = SmsRepository.messages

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