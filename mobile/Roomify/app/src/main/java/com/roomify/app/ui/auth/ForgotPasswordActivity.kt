package com.roomify.app.ui.auth

import android.graphics.Color
import android.os.Bundle
import android.util.Patterns
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.widget.doAfterTextChanged
import com.roomify.app.R
import com.roomify.app.databinding.ActivityForgotPasswordBinding

/** Màn hình yêu cầu khôi phục mật khẩu, chờ kết nối Backend. */
class ForgotPasswordActivity : AppCompatActivity() {

    private lateinit var binding: ActivityForgotPasswordBinding

    companion object {
        const val EXTRA_EMAIL = "forgot_email"
    }

    // 01. Khởi tạo giao diện
    override fun onCreate(savedInstanceState: Bundle?) {
        setTheme(R.style.Theme_Roomify_Student)
        super.onCreate(savedInstanceState)
        // Giữ biểu tượng hệ thống màu sáng trên nền Titanium Core,
        // kể cả khi thiết bị đang sử dụng chế độ sáng.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        binding = ActivityForgotPasswordBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupInsets()
        binding.edtEmail.setText(intent.getStringExtra(EXTRA_EMAIL).orEmpty())
        binding.edtEmail.doAfterTextChanged {
            binding.tilEmail.error = null
            binding.tvStatus.text = ""
        }
        binding.btnBack.setOnClickListener { finish() }
        binding.btnSend.setOnClickListener { validateEmail() }
    }

    // 02. Xử lý vùng hệ thống và bàn phím
    private fun setupInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            val ime = insets.getInsets(WindowInsetsCompat.Type.ime())
            view.setPadding(bars.left, bars.top, bars.right, maxOf(bars.bottom, ime.bottom))
            insets
        }
        ViewCompat.requestApplyInsets(binding.root)
    }

    // 03. Kiểm tra email; không giả lập gửi thư thành công.
    private fun validateEmail() {
        val email = binding.edtEmail.text?.toString()?.trim().orEmpty()
        if (email.length > 255 || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.tilEmail.error = "Vui lòng nhập email hợp lệ."
            binding.edtEmail.requestFocus()
            return
        }

        binding.tvStatus.text = "Khôi phục mật khẩu đang được phát triển. Chưa có email nào được gửi."
        // TODO: Kết nối API yêu cầu khôi phục mật khẩu khi Backend hỗ trợ.
    }
}
