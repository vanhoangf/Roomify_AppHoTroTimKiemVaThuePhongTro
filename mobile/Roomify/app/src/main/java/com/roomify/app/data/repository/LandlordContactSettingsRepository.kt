package com.roomify.app.data.repository

import com.roomify.app.data.remote.api.LandlordContactSettingsApi
import com.roomify.app.data.remote.common.ApiResult
import com.roomify.app.data.remote.common.safeApiCall
import com.roomify.app.data.remote.dto.landlord.LandlordPhoneContactSettingsRequest
import com.roomify.app.data.remote.dto.landlord.LandlordPhoneContactSettingsResponse

class LandlordContactSettingsRepository(
    private val api: LandlordContactSettingsApi
) {
    suspend fun get(): ApiResult<LandlordPhoneContactSettingsResponse> =
        safeApiCall { api.get() }

    suspend fun update(allow: Boolean): ApiResult<LandlordPhoneContactSettingsResponse> =
        safeApiCall { api.update(LandlordPhoneContactSettingsRequest(allow)) }
}
