package io.github.shvmsaini.smsforward.data

import android.util.Log
import com.google.android.gms.tasks.OnFailureListener
import com.google.android.gms.tasks.OnSuccessListener
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

/**
 * Repository for interacting with Firebase Realtime Database.
 * NOTE: Requires a valid google-services.json file in the app/ directory.
 */
class FirebaseRepository {

    private val TAG = "FirebaseRepository"
    // Use the project ID from google-services.json to construct the URL if it's not working automatically
    private val database = FirebaseDatabase.getInstance("https://sms-dialog-56f63-default-rtdb.europe-west1.firebasedatabase.app/").reference

    /**
     * Sends an encrypted message.
     * @param routingId A hash of the pairing code, NOT the pairing code itself.
     * @param sms The encrypted message data.
     */
    fun sendMessage(routingId: String, sms: SmsMessageData) {
        val messageId = database.child("messages").child(routingId).push().key
        if (messageId == null) {
            Log.e(TAG, "Failed to generate message ID")
            return
        }
        val smsWithId = sms.copy(id = messageId)
        database.child("messages").child(routingId).child(messageId).setValue(smsWithId)
            .addOnSuccessListener {
                Log.d(TAG, "Message sent successfully to path: messages/$routingId/$messageId")
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Failed to send message", e)
            }
    }

    /**
     * Deletes a message from the relay server after it has been received.
     */
    fun deleteMessage(routingId: String, messageId: String) {
        database.child("messages").child(routingId).child(messageId).removeValue()
            .addOnSuccessListener {
                Log.d(TAG, "Message deleted successfully: $messageId")
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Failed to delete message: $messageId", e)
            }
    }

    /**
     * Observes encrypted messages.
     * @param routingId A hash of the pairing code, NOT the pairing code itself.
     */
    fun observeMessages(routingId: String): Flow<List<SmsMessageData>> = callbackFlow {
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val messagesList = mutableListOf<SmsMessageData>()
                snapshot.children.forEach { child ->
                    try {
                        val sms = child.getValue(SmsMessageData::class.java)
                        if (sms != null) {
                            messagesList.add(sms)
                        }
                    } catch (e: Exception) {
                        Log.e(TAG, "Error parsing message", e)
                    }
                }
                trySend(messagesList.sortedByDescending { it.timestamp })
            }

            override fun onCancelled(error: DatabaseError) {
                Log.e(TAG, "Database error: ${error.message}")
                close(error.toException())
            }
        }

        val query = database.child("messages").child(routingId).limitToLast(50)
        query.addValueEventListener(listener)

        awaitClose {
            query.removeEventListener(listener)
        }
    }

    /**
     * Sends a pairing request from a Sender to a Receiver.
     */
    fun sendPairingRequest(routingId: String, deviceName: String) {
        val request = mapOf(
            "deviceName" to deviceName,
            "status" to "pending",
            "timestamp" to System.currentTimeMillis()
        )
        database.child("pairing_requests").child(routingId).setValue(request)
    }

    /**
     * Responds to a pairing request (Receiver side).
     */
    fun respondToPairingRequest(routingId: String, accept: Boolean) {
        val status = if (accept) "accepted" else "declined"
        database.child("pairing_requests").child(routingId).child("status").setValue(status)
    }

    /**
     * Observes pairing requests (Receiver side) or responses (Sender side).
     */
    fun observePairingRequest(routingId: String): Flow<Map<String, Any>?> = callbackFlow {
        val ref = database.child("pairing_requests").child(routingId)
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                @Suppress("UNCHECKED_CAST")
                trySend(snapshot.value as? Map<String, Any>)
            }
            override fun onCancelled(error: DatabaseError) {
                close(error.toException())
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    /**
     * Clears a pairing request after completion or cancellation.
     */
    fun clearPairingRequest(routingId: String) {
        database.child("pairing_requests").child(routingId).removeValue()
    }
}
