package com.roomify.app.ui.auth

import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import com.roomify.app.R
import com.roomify.app.databinding.ActivityForgotPasswordBinding

/**
 * Hướng dẫn người dùng khôi phục mật khẩu
 * thông qua quản trị viên Roomify.
 */
class ForgotPasswordActivity : AppCompatActivity() {

    private lateinit var binding: ActivityForgotPasswordBinding

    companion object {

        const val EXTRA_EMAIL = "forgot_email"
    }

    // ==================================================
    // 01. KHỞI TẠO GIAO DIỆN
    // ==================================================

    override fun onCreate(savedInstanceState: Bundle?) {

        setTheme(R.style.Theme_Roomify_Student)

        super.onCreate(savedInstanceState)

        enableEdgeToEdge(
            statusBarStyle =
                SystemBarStyle.dark(Color.TRANSPARENT),

            navigationBarStyle =
                SystemBarStyle.dark(Color.TRANSPARENT)
        )

        binding =
            ActivityForgotPasswordBinding.inflate(layoutInflater)

        setContentView(binding.root)

        setupInsets()
        setupRecoveryInformation()
        setupListeners()
    }

    // ==================================================
    // 02. THÔNG TIN KHÔI PHỤC TÀI KHOẢN
    // ==================================================

    private fun setupRecoveryInformation() {

        // Nhận email từ màn hình đăng nhập.
        val email = intent
            .getStringExtra(EXTRA_EMAIL)
            ?.trim()
            .orEmpty()

        // Chỉ hiển thị email khi người dùng đã nhập.
        binding.tvRecoveryEmail.isVisible =
            email.isNotBlank()

        if (email.isNotBlank()) {

            binding.tvRecoveryEmail.text =
                "Email tài khoản: $email"
        }
    }

    // ==================================================
    // 03. XỬ LÝ SỰ KIỆN
    // ==================================================

    private fun setupListeners() {

        binding.btnBack.setOnClickListener {

            finish()
        }
    }

    // ==================================================
    // 04. XỬ LÝ VÙNG HIỂN THỊ HỆ THỐNG
    // ==================================================

    private fun setupInsets() {

        ViewCompat.setOnApplyWindowInsetsListener(
            binding.root
        ) { view, insets ->

            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars()
            )

            val ime = insets.getInsets(
                WindowInsetsCompat.Type.ime()
            )

            view.setPadding(
                bars.left,
                bars.top,
                bars.right,
                maxOf(bars.bottom, ime.bottom)
            )

            insets
        }

        ViewCompat.requestApplyInsets(binding.root)
    }
}