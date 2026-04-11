package io.github.shvmsaini.smsforward.model

import java.util.UUID

data class SmsMessageData(
    val id: String = UUID.randomUUID().toString(),
    val sender: String = "",
    val body: String = "",
    val timestamp: Long = System.currentTimeMillis()
)
