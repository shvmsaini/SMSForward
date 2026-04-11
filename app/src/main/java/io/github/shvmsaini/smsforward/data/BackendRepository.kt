package io.github.shvmsaini.smsforward.data

import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.channels.awaitClose
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

/**
 * Repository for interacting with our own Spring Boot backend.
 */
class BackendRepository {

    private val TAG = "BackendRepository"
    
    // Replace with your local machine's IP address (not localhost/127.0.0.1 for emulator)
    // Or use 10.0.2.2 for the default Android Emulator
    private val BASE_URL = "http://10.0.2.2:8080/"

    private val api: SmsForwardApi = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(SmsForwardApi::class.java)

    private val scope = CoroutineScope(Dispatchers.IO)

    suspend fun sendMessage(routingId: String, sms: SmsMessageData) {
        try {
            val response = api.sendMessage(routingId, sms)
            if (response.isSuccessful) {
                Log.d(TAG, "Message sent successfully to backend: $routingId")
            } else {
                Log.e(TAG, "Failed to send message: ${response.errorBody()?.string()}")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Exception sending message", e)
            throw e
        }
    }

    suspend fun deleteMessage(routingId: String, messageId: String) {
        try {
            val response = api.deleteMessage(routingId, messageId)
            if (response.isSuccessful) {
                Log.d(TAG, "Message deleted successfully: $messageId")
            } else {
                Log.e(TAG, "Failed to delete message: $messageId")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Exception deleting message", e)
            throw e
        }
    }

    fun observeMessages(routingId: String): Flow<List<SmsMessageData>> = callbackFlow {
        val job = launch {
            while (isActive) {
                try {
                    val response = api.getMessages(routingId)
                    if (response.isSuccessful) {
                        trySend(response.body() ?: emptyList())
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Error fetching messages", e)
                }
                delay(2000) // Poll every 2 seconds
            }
        }
        awaitClose { job.cancel() }
    }

    suspend fun sendPairingRequest(routingId: String, deviceName: String) {
        try {
            val request = PairingRequestDto(deviceName = deviceName)
            api.sendPairingRequest(routingId, request)
        } catch (e: Exception) {
            Log.e(TAG, "Exception sending pairing request", e)
            throw e
        }
    }

    suspend fun respondToPairingRequest(routingId: String, accept: Boolean) {
        try {
            val status = if (accept) "accepted" else "declined"
            api.respondToPairingRequest(routingId, status)
        } catch (e: Exception) {
            Log.e(TAG, "Exception responding to pairing request", e)
            throw e
        }
    }

    fun observePairingRequest(routingId: String): Flow<PairingRequestDto?> = callbackFlow {
        val job = launch {
            while (isActive) {
                try {
                    val response = api.getPairingRequest(routingId)
                    if (response.isSuccessful) {
                        trySend(response.body())
                    } else if (response.code() == 204) {
                        trySend(null)
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Error fetching pairing request", e)
                }
                delay(2000)
            }
        }
        awaitClose { job.cancel() }
    }

    suspend fun clearPairingRequest(routingId: String) {
        try {
            api.clearPairingRequest(routingId)
        } catch (e: Exception) {
            Log.e(TAG, "Exception clearing pairing request", e)
            throw e
        }
    }
}
