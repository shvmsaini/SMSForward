package io.github.shvmsaini.smsforward

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import android.telephony.SmsMessage
import android.util.Log
import io.github.shvmsaini.smsforward.data.DeviceRole
import io.github.shvmsaini.smsforward.data.BackendRepository
import io.github.shvmsaini.smsforward.data.PreferenceRepository
import io.github.shvmsaini.smsforward.data.SmsMessageData
import io.github.shvmsaini.smsforward.data.SmsRepository
import io.github.shvmsaini.smsforward.util.CryptoUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class SmsReceiver : BroadcastReceiver() {

    private val TAG = "SmsReceiver"
    private val backendRepository = BackendRepository()

    override fun onReceive(context: Context?, intent: Intent?) {
        if (context == null) return
        val pendingResult = goAsync()
        val preferenceRepository = PreferenceRepository(context)

        if (intent?.action == Telephony.Sms.Intents.SMS_RECEIVED_ACTION) {
            val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
            
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    for (smsMessage in messages) {
                        val sender = smsMessage.displayOriginatingAddress ?: "Unknown"
                        val messageBody = smsMessage.messageBody ?: ""
                        Log.d(TAG, "SMS from: $sender - Message: $messageBody")

                        val smsData = SmsMessageData(sender = sender, body = messageBody)
                        SmsRepository.onNewSmsReceived(smsData)

                        // Forward to backend if this device is a paired Sender
                        val role = preferenceRepository.getDeviceRole()
                        val isPaired = preferenceRepository.isPaired()
                        Log.d(TAG, "Device role: $role, isPaired: $isPaired")

                        if (role == DeviceRole.SENDER && isPaired) {
                            val pairingCode = preferenceRepository.getActivePairingIdentifier()
                            Log.d(TAG, "Active pairing code: $pairingCode")
                            if (pairingCode != null) {
                                // Encrypt before sending
                                val encryptedBody = CryptoUtils.encrypt(messageBody, pairingCode)
                                val encryptedSender = CryptoUtils.encrypt(sender, pairingCode)
                                val encryptedSmsData = SmsMessageData(
                                    sender = encryptedSender,
                                    body = encryptedBody,
                                    timestamp = smsData.timestamp
                                )
                                val routingId = CryptoUtils.getRoutingId(pairingCode)
                                Log.d(TAG, "Attempting to send encrypted SMS to routingId: $routingId")
                                try {
                                    backendRepository.sendMessage(routingId, encryptedSmsData)
                                    Log.d(TAG, "Successfully called sendMessage for routingId: $routingId")
                                } catch (e: Exception) {
                                    Log.e(TAG, "Failed to send message to backend", e)
                                }
                            } else {
                                Log.w(TAG, "Paired but no pairing code found!")
                            }
                        }
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Error processing SMS", e)
                } finally {
                    pendingResult.finish()
                }
            }
        } else {
            pendingResult.finish()
        }
    }
}
