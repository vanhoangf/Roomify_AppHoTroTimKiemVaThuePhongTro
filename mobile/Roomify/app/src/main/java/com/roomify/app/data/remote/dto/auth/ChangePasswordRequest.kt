package com.roomify.app.data.remote.dto.auth

/**
 * Dữ liệu gửi lên Backend để đổi mật khẩu.
 */
data class ChangePasswordRequest(
    val currentPassword: String,
    val newPassword: String,
    val confirmPassword: String
)