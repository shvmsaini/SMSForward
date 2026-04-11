package io.github.shvmsaini.smsforward.data

import retrofit2.Response
import retrofit2.http.*

interface SmsForwardApi {

    @POST("api/messages/{routingId}")
    suspend fun sendMessage(
        @Path("routingId") routingId: String,
        @Body sms: SmsMessageData
    ): Response<SmsMessageData>

    @GET("api/messages/{routingId}")
    suspend fun getMessages(
        @Path("routingId") routingId: String
    ): Response<List<SmsMessageData>>

    @DELETE("api/messages/{routingId}/{messageId}")
    suspend fun deleteMessage(
        @Path("routingId") routingId: String,
        @Path("messageId") messageId: String
    ): Response<Unit>

    @POST("api/pairing-requests/{routingId}")
    suspend fun sendPairingRequest(
        @Path("routingId") routingId: String,
        @Body request: PairingRequestDto
    ): Response<PairingRequestDto>

    @GET("api/pairing-requests/{routingId}")
    suspend fun getPairingRequest(
        @Path("routingId") routingId: String
    ): Response<PairingRequestDto?>

    @PATCH("api/pairing-requests/{routingId}")
    suspend fun respondToPairingRequest(
        @Path("routingId") routingId: String,
        @Query("status") status: String
    ): Response<Unit>

    @DELETE("api/pairing-requests/{routingId}")
    suspend fun clearPairingRequest(
        @Path("routingId") routingId: String
    ): Response<Unit>
}
