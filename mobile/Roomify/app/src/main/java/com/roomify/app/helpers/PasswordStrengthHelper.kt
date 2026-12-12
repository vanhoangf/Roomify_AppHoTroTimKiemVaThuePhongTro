package com.roomify.app.helpers

import android.widget.TextView
import androidx.core.content.ContextCompat
import com.roomify.app.R
import com.roomify.app.databinding.ItemPasswordStrengthBinding

/**
 * Quản lý giao diện kiểm tra mật khẩu theo Titanium Core.
 *
 * Tái sử dụng cho màn hình đăng ký, đổi mật khẩu
 * và bắt buộc đổi mật khẩu sau khi được cấp lại.
 */
object PasswordStrengthHelper {

    private const val TOTAL_RULES = 5

    private const val SUCCESS_COLOR = 0xFF79D9AC.toInt()

    /**
     * Cập nhật giao diện dựa trên mật khẩu hiện tại.
     */
    fun update(
        binding: ItemPasswordStrengthBinding,
        password: String?
    ) {
        val context = binding.root.context

        val primaryColor = ContextCompat.getColor(
            context,
            R.color.student_primary
        )

        val secondaryColor = ContextCompat.getColor(
            context,
            R.color.student_text_secondary
        )

        // Kiểm tra các điều kiện bằng Validator dùng chung.
        val validLength =
            PasswordValidator.hasValidLength(password)

        val hasUpperCase =
            PasswordValidator.hasUpperCase(password)

        val hasLowerCase =
            PasswordValidator.hasLowerCase(password)

        val hasDigit =
            PasswordValidator.hasDigit(password)

        val hasSpecialCharacter =
            PasswordValidator.hasSpecialCharacter(password)

        // Tính số điều kiện đã đáp ứng.
        val score = listOf(
            validLength,
            hasUpperCase,
            hasLowerCase,
            hasDigit,
            hasSpecialCharacter
        ).count { it }

        val isValid = score == TOTAL_RULES

        // Cập nhật từng điều kiện mật khẩu.
        updateRule(
            binding.tvRuleLength,
            "Từ 8 đến 100 ký tự",
            validLength,
            secondaryColor
        )

        updateRule(
            binding.tvRuleUpperCase,
            "Ít nhất một chữ hoa",
            hasUpperCase,
            secondaryColor
        )

        updateRule(
            binding.tvRuleLowerCase,
            "Ít nhất một chữ thường",
            hasLowerCase,
            secondaryColor
        )

        updateRule(
            binding.tvRuleDigit,
            "Ít nhất một chữ số",
            hasDigit,
            secondaryColor
        )

        updateRule(
            binding.tvRuleSpecialCharacter,
            "Ít nhất một ký tự đặc biệt",
            hasSpecialCharacter,
            secondaryColor
        )

        // Cập nhật điểm và thanh tiến độ.
        val indicatorColor = if (isValid) {
            SUCCESS_COLOR
        } else {
            primaryColor
        }

        binding.tvPasswordScore.apply {
            text = "$score/$TOTAL_RULES"
            setTextColor(indicatorColor)
        }

        binding.progressPasswordStrength.apply {
            max = TOTAL_RULES
            setIndicatorColor(indicatorColor)
            setProgressCompat(score, true)
        }

        // Cập nhật trạng thái tổng thể.
        binding.tvPasswordStrengthStatus.apply {
            text = when {
                password.isNullOrEmpty() ->
                    "Vui lòng nhập mật khẩu"

                isValid ->
                    "Mật khẩu đạt yêu cầu"

                else ->
                    "Mật khẩu chưa đạt yêu cầu"
            }

            setTextColor(
                if (isValid) {
                    SUCCESS_COLOR
                } else {
                    secondaryColor
                }
            )
        }
    }

    /**
     * Cập nhật dấu tích và màu sắc của một điều kiện.
     */
    private fun updateRule(
        textView: TextView,
        label: String,
        isValid: Boolean,
        secondaryColor: Int
    ) {
        textView.text = if (isValid) {
            "✓  $label"
        } else {
            "○  $label"
        }

        textView.setTextColor(
            if (isValid) {
                SUCCESS_COLOR
            } else {
                secondaryColor
            }
        )
    }
}