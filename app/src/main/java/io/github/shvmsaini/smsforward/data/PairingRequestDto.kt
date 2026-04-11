package io.github.shvmsaini.smsforward.data

data class PairingRequestDto(
    val deviceName: String = "",
    val status: String = "pending",
    val timestamp: Long = System.currentTimeMillis()
)
