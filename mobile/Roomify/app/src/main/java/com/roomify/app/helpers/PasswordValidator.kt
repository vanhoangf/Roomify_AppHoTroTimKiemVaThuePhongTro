package com.roomify.app.helpers

/**
 * Kiểm tra mật khẩu theo chính sách bảo mật Roomify.
 * Đồng bộ với PasswordValidator của Backend.
 */
object PasswordValidator {

    const val MIN_LENGTH = 8
    const val MAX_LENGTH = 100

    private const val SPECIAL_CHARACTERS =
        "!@#\$%^&*()_+-=[]{};':\"\\|,.<>/?`~"

    // Kiểm tra độ dài mật khẩu.
    fun hasValidLength(password: String?): Boolean {
        return password != null &&
                password.length in MIN_LENGTH..MAX_LENGTH
    }

    // Kiểm tra chữ hoa.
    fun hasUpperCase(password: String?): Boolean {
        return password?.any { it in 'A'..'Z' } == true
    }

    // Kiểm tra chữ thường.
    fun hasLowerCase(password: String?): Boolean {
        return password?.any { it in 'a'..'z' } == true
    }

    // Kiểm tra chữ số.
    fun hasDigit(password: String?): Boolean {
        return password?.any { it in '0'..'9' } == true
    }

    // Kiểm tra ký tự đặc biệt.
    fun hasSpecialCharacter(password: String?): Boolean {
        return password?.any {
            it in SPECIAL_CHARACTERS
        } == true
    }

    // Kiểm tra toàn bộ điều kiện mật khẩu.
    fun isValid(password: String?): Boolean {
        return hasValidLength(password) &&
                hasUpperCase(password) &&
                hasLowerCase(password) &&
                hasDigit(password) &&
                hasSpecialCharacter(password)
    }

    // Trả về danh sách điều kiện chưa đáp ứng.
    fun getValidationErrors(password: String?): List<String> {

        if (password.isNullOrBlank()) {
            return listOf("Mật khẩu không được để trống.")
        }

        val errors = mutableListOf<String>()

        if (!hasValidLength(password)) {
            errors.add(
                "Mật khẩu phải từ $MIN_LENGTH đến $MAX_LENGTH ký tự."
            )
        }

        if (!hasUpperCase(password)) {
            errors.add("Mật khẩu phải có ít nhất một chữ hoa.")
        }

        if (!hasLowerCase(password)) {
            errors.add("Mật khẩu phải có ít nhất một chữ thường.")
        }

        if (!hasDigit(password)) {
            errors.add("Mật khẩu phải có ít nhất một chữ số.")
        }

        if (!hasSpecialCharacter(password)) {
            errors.add(
                "Mật khẩu phải có ít nhất một ký tự đặc biệt."
            )
        }

        return errors
    }
}