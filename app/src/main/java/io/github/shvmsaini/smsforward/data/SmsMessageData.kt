package io.github.shvmsaini.smsforward.data

data class SmsMessageData(
    val id: String = "",
    val sender: String = "",
    val body: String = "",
    val timestamp: Long = System.currentTimeMillis()
)