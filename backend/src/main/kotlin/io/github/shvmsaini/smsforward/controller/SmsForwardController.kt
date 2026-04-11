package io.github.shvmsaini.smsforward.controller

import io.github.shvmsaini.smsforward.model.PairingRequest
import io.github.shvmsaini.smsforward.model.SmsMessageData
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import java.util.concurrent.ConcurrentHashMap

@RestController
@RequestMapping("/api")
class SmsForwardController {

    // Simple in-memory storage: routingId -> messages (messageId -> message)
    private val messages = ConcurrentHashMap<String, MutableMap<String, SmsMessageData>>()
    
    // routingId -> pairingRequest
    private val pairingRequests = ConcurrentHashMap<String, PairingRequest>()

    @GetMapping("/health")
    fun healthCheck(): String {
        return "SMS Forward Backend is running!"
    }

    @PostMapping("/messages/{routingId}")
    fun sendMessage(@PathVariable routingId: String, @RequestBody sms: SmsMessageData): SmsMessageData {
        val routingMessages = messages.computeIfAbsent(routingId) { ConcurrentHashMap() }
        val messageWithId = if (sms.id.isEmpty()) sms.copy(id = java.util.UUID.randomUUID().toString()) else sms
        routingMessages[messageWithId.id] = messageWithId
        return messageWithId
    }

    @GetMapping("/messages/{routingId}")
    fun getMessages(@PathVariable routingId: String): List<SmsMessageData> {
        // Atomic "Pop": Retrieve and remove from the map in one go
        val routingMessages = messages.remove(routingId)
        return routingMessages?.values?.toList()?.sortedByDescending { it.timestamp } ?: emptyList()
    }

    @Deprecated("Deletion is now handled automatically by GET")
    @DeleteMapping("/messages/{routingId}/{messageId}")
    fun deleteMessage(@PathVariable routingId: String, @PathVariable messageId: String): ResponseEntity<Unit> {
        messages[routingId]?.remove(messageId)
        return ResponseEntity.noContent().build()
    }

    @PostMapping("/pairing-requests/{routingId}")
    fun sendPairingRequest(@PathVariable routingId: String, @RequestBody request: PairingRequest): PairingRequest {
        pairingRequests[routingId] = request
        return request
    }

    @GetMapping("/pairing-requests/{routingId}")
    fun getPairingRequest(@PathVariable routingId: String): ResponseEntity<PairingRequest> {
        val request = pairingRequests[routingId]
        return if (request != null) {
            ResponseEntity.ok(request)
        } else {
            ResponseEntity.noContent().build()
        }
    }

    @PatchMapping("/pairing-requests/{routingId}")
    fun respondToPairingRequest(@PathVariable routingId: String, @RequestParam status: String): ResponseEntity<Unit> {
        val request = pairingRequests[routingId]
        if (request != null) {
            pairingRequests[routingId] = request.copy(status = status)
            return ResponseEntity.ok().build()
        }
        return ResponseEntity.notFound().build()
    }

    @DeleteMapping("/pairing-requests/{routingId}")
    fun clearPairingRequest(@PathVariable routingId: String): ResponseEntity<Unit> {
        pairingRequests.remove(routingId)
        return ResponseEntity.noContent().build()
    }
}
