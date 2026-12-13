package com.roomify.app.data.remote.dto.auth

import com.google.gson.annotations.SerializedName

/**
 * Thông tin phiên đăng nhập được xác minh từ Backend.
 */
data class AuthMeResponse(

    @SerializedName("userId")
    val userId: String?,

    @SerializedName("email")
    val email: String?,

    @SerializedName("fullName")
    val fullName: String?,

    @SerializedName("role")
    val role: String?,

    // Trạng thái bắt buộc đổi mật khẩu.
    @SerializedName("mustChangePassword")
    val mustChangePassword: Boolean? = null,

    // Thời điểm hết hạn mật khẩu tạm thời.
    @SerializedName("temporaryPasswordExpiresAt")
    val temporaryPasswordExpiresAt: String? = null
)