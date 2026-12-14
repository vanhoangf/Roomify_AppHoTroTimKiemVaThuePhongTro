package com.roomify.app.data.remote.api

import com.roomify.app.data.remote.dto.landlord.LandlordPhoneContactSettingsRequest
import com.roomify.app.data.remote.dto.landlord.LandlordPhoneContactSettingsResponse
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PUT

interface LandlordContactSettingsApi {
    @GET("api/landlord/contact-settings")
    suspend fun get(): Response<LandlordPhoneContactSettingsResponse>

    @PUT("api/landlord/contact-settings")
    suspend fun update(
        @Body request: LandlordPhoneContactSettingsRequest
    ): Response<LandlordPhoneContactSettingsResponse>
}
