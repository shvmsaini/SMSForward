package io.github.shvmsaini.smsforward

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import android.telephony.SmsMessage
import android.util.Log
import io.github.shvmsaini.smsforward.data.DeviceRole
import io.github.shvmsaini.smsforward.data.FirebaseRepository
import io.github.shvmsaini.smsforward.data.PreferenceRepository
import io.github.shvmsaini.smsforward.data.SmsMessageData
import io.github.shvmsaini.smsforward.data.SmsRepository
import io.github.shvmsaini.smsforward.util.CryptoUtils

class SmsReceiver : BroadcastReceiver() {

    private val TAG = "SmsReceiver"
    private val firebaseRepository = FirebaseRepository()

    override fun onReceive(context: Context?, intent: Intent?) {
        if (context == null) return
        val preferenceRepository = PreferenceRepository(context)

        if (intent?.action == Telephony.Sms.Intents.SMS_RECEIVED_ACTION) {
            val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
            for (smsMessage in messages) {
                val sender = smsMessage.displayOriginatingAddress ?: "Unknown"
                val messageBody = smsMessage.messageBody ?: ""
                Log.d(TAG, "SMS from: $sender - Message: $messageBody")

                val smsData = SmsMessageData(sender = sender, body = messageBody)
                SmsRepository.onNewSmsReceived(smsData)

                // Forward to Firebase if this device is a paired Sender
                if (preferenceRepository.getDeviceRole() == DeviceRole.SENDER && preferenceRepository.isPaired()) {
                    val pairingCode = preferenceRepository.getActivePairingIdentifier()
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
                        firebaseRepository.sendMessage(routingId, encryptedSmsData)
                        Log.d(TAG, "Forwarded encrypted SMS to Firebase with routingId: $routingId")
                    }
                }
            }
        }
    }
}
