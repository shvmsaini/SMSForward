package io.github.shvmsaini.smsforward.model

data class PairingRequest(
    val deviceName: String = "",
    val status: String = "pending",
    val timestamp: Long = System.currentTimeMillis()
)
