package io.github.shvmsaini.smsforward.data

import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object SmsRepository {

    private val _messages = MutableStateFlow<List<SmsMessageData>>(emptyList())
    val messages: StateFlow<List<SmsMessageData>> = _messages.asStateFlow()

    fun onNewSmsReceived(sms: SmsMessageData) {
        Log.d("SmsRepository", "New SMS received: ${sms.body}")
        _messages.value = (listOf(sms) + _messages.value).take(50)
    }
}
