package com.roomify.app.data.repository

import com.roomify.app.data.remote.api.UserApi
import com.roomify.app.data.remote.common.ApiResult
import com.roomify.app.data.remote.common.safeApiCall
import com.roomify.app.data.remote.dto.users.LandlordProfileResponse
import com.roomify.app.data.remote.dto.users.StudentProfileResponse
import com.roomify.app.data.remote.dto.users.UpdateLandlordProfileRequest
import com.roomify.app.data.remote.dto.users.UpdateStudentProfileRequest
import com.roomify.app.data.remote.dto.users.UpdateUserRequest
import com.roomify.app.data.remote.dto.users.UserMeResponse

import okhttp3.MultipartBody

class UserRepository(
    private val api: UserApi
) {

    suspend fun getMe():
            ApiResult<UserMeResponse> {

        return safeApiCall {
            api.getMe()
        }
    }

    suspend fun updateMe(
        request: UpdateUserRequest
    ): ApiResult<UserMeResponse> {

        return safeApiCall {
            api.updateMe(
                request
            )
        }
    }

    suspend fun updateStudentProfile(
        request: UpdateStudentProfileRequest
    ): ApiResult<StudentProfileResponse> {

        return safeApiCall {
            api.updateStudentProfile(
                request
            )
        }
    }

    suspend fun updateLandlordProfile(
        request: UpdateLandlordProfileRequest
    ): ApiResult<LandlordProfileResponse> {

        return safeApiCall {
            api.updateLandlordProfile(
                request
            )
        }
    }
    suspend fun updateAvatar(file: MultipartBody.Part): ApiResult<UserMeResponse> =
        safeApiCall { api.updateAvatar(file) }

    suspend fun uploadStudentCard(file: MultipartBody.Part): ApiResult<StudentProfileResponse> =
        safeApiCall { api.uploadStudentCard(file) }
}
