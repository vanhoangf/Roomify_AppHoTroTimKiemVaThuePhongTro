package com.roomify.app.extensions

import com.roomify.app.helpers.PasswordValidator

/**
 * Kiểm tra mật khẩu có đáp ứng chính sách bảo mật.
 */
fun String?.isStrongPassword(): Boolean {
    return PasswordValidator.isValid(this)
}

/**
 * Lấy danh sách lỗi của mật khẩu.
 */
fun String?.getPasswordErrors(): List<String> {
    return PasswordValidator.getValidationErrors(this)
}