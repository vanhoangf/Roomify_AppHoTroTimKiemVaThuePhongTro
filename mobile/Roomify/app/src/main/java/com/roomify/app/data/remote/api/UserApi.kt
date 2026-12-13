package com.roomify.app.data.remote.api

import com.roomify.app.data.remote.dto.users.LandlordProfileResponse
import com.roomify.app.data.remote.dto.users.StudentProfileResponse
import com.roomify.app.data.remote.dto.users.UpdateLandlordProfileRequest
import com.roomify.app.data.remote.dto.users.UpdateStudentProfileRequest
import com.roomify.app.data.remote.dto.users.UpdateUserRequest
import com.roomify.app.data.remote.dto.users.UserMeResponse

import okhttp3.MultipartBody
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PUT

interface UserApi {

    @GET("api/users/me")
    suspend fun getMe():
            Response<UserMeResponse>

    @PUT("api/users/me")
    suspend fun updateMe(
        @Body
        request: UpdateUserRequest
    ): Response<UserMeResponse>

    @PUT("api/users/me/student-profile")
    suspend fun updateStudentProfile(
        @Body
        request: UpdateStudentProfileRequest
    ): Response<StudentProfileResponse>

    @PUT("api/users/me/landlord-profile")
    suspend fun updateLandlordProfile(
        @Body
        request: UpdateLandlordProfileRequest
    ): Response<LandlordProfileResponse>
    @Multipart
    @POST("api/users/me/avatar")
    suspend fun updateAvatar(@Part file: MultipartBody.Part): Response<UserMeResponse>

    @Multipart
    @POST("api/users/me/student-card")
    suspend fun uploadStudentCard(@Part file: MultipartBody.Part): Response<StudentProfileResponse>
}
