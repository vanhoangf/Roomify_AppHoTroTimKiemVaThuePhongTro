package com.roomify.app.data.remote.api

import com.roomify.app.data.remote.dto.rooms.LandlordContactResponse
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Path

interface StudentRoomContactApi {
    @GET("api/student/rooms/{roomId}/contact")
    suspend fun getContact(
        @Path("roomId") roomId: Long
    ): Response<LandlordContactResponse>
}
