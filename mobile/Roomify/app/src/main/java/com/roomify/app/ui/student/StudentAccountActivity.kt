package com.roomify.app.ui.student

import android.content.Intent
import com.roomify.app.BuildConfig
import com.roomify.app.ui.common.feedback.TitaniumDialogHelper
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.roomify.app.R
import com.roomify.app.data.remote.api.UserApi
import com.roomify.app.data.remote.common.ApiResult
import com.roomify.app.data.remote.dto.users.UserMeResponse
import com.roomify.app.data.remote.network.RetrofitClient
import com.roomify.app.data.repository.UserRepository
import com.roomify.app.databinding.ActivityStudentAccountBinding
import com.roomify.app.ui.common.LogoutHandler
import com.roomify.app.ui.common.feedback.TitaniumFeedbackHelper
import kotlinx.coroutines.launch
import com.roomify.app.ui.auth.ChangePasswordActivity

class StudentAccountActivity : AppCompatActivity() {
    private lateinit var binding: ActivityStudentAccountBinding

    private lateinit var repository: UserRepository

    private var isLoading = false

    override fun onCreate(savedInstanceState: Bundle?) {
        setTheme(R.style.Theme_Roomify_Student)
        super.onCreate(savedInstanceState)

        binding = ActivityStudentAccountBinding.inflate(layoutInflater)

        setContentView(binding.root)

        setupInsets()
        setupRepository()
        setupBottomNavigation()
        setupListeners()

        loadProfile()
    }

    override fun onResume() {
        super.onResume()

        /*
         * Khi quay lại từ Edit Profile,
         * tự tải dữ liệu mới.
         */
        if (::repository.isInitialized) {
            loadProfile()
        }
    }

    // XỬ LÝ VÙNG HIỂN THỊ

    private fun setupInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(binding.accountRoot) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            val ime = insets.getInsets(WindowInsetsCompat.Type.ime())

            view.setPadding(bars.left, bars.top, bars.right, maxOf(bars.bottom, ime.bottom))
            binding.bottomNavigation.root.isVisible = !insets.isVisible(WindowInsetsCompat.Type.ime())

            insets
        }

        ViewCompat.requestApplyInsets(binding.root)
    }

    // KHỞI TẠO REPOSITORY

    private fun setupRepository() {
        RetrofitClient.initialize(applicationContext)

        repository =
            UserRepository(
                RetrofitClient.createService(
                    UserApi::class.java
                )
            )
    }

    // ĐIỀU HƯỚNG

    private fun setupBottomNavigation() {
        StudentBottomNavHelper.setup(
            activity = this,
            navigation = binding.bottomNavigation,
            selectedItemId = R.id.navAccount
        )
    }

    // XỬ LÝ SỰ KIỆN

    private fun setupListeners() {
        // Lưu lựa chọn phản hồi rung trên thiết bị, không gửi lên Backend.
        binding.switchStudentHaptic.isChecked = StudentHapticHelper.isEnabled(this)
        binding.switchStudentHaptic.setOnCheckedChangeListener { button, enabled ->
            StudentHapticHelper.setEnabled(this, enabled)
            if (enabled) StudentHapticHelper.tap(button)
        }

        binding.btnStudentGuide.setOnClickListener {
            showSupport("Hướng dẫn sử dụng", """
                1. Tìm phòng theo giá, khu vực hoặc vị trí trường học.
                2. Mở chi tiết phòng để lưu, liên hệ hoặc đặt lịch xem.
                3. Gửi yêu cầu thuê và theo dõi trong Tài khoản.
                4. Kiểm tra hợp đồng và gửi minh chứng thanh toán.
            """.trimIndent())
        }
        binding.btnStudentFaq.setOnClickListener {
            showSupport("Câu hỏi thường gặp", """
                Xác minh sinh viên: lưu trường, MSSV và gửi ảnh thẻ trong Chỉnh sửa hồ sơ.

                Thanh toán: gửi ảnh chuyển khoản và chờ chủ trọ xác nhận.

                Phòng có dấu hiệu vi phạm: dùng icon báo cáo tại Chi tiết phòng.
            """.trimIndent())
        }
        binding.btnStudentSupport.setOnClickListener {
            showSupport("Trợ giúp và hỗ trợ", """
                Vấn đề về phòng hoặc thanh toán: liên hệ chủ trọ qua Tin nhắn.

                Vấn đề về phòng vi phạm: dùng chức năng Báo cáo phòng.

                Lỗi ứng dụng hoặc tài khoản: liên hệ nhóm quản trị Roomify qua kênh hỗ trợ của dự án. Không gửi mật khẩu hoặc mã xác thực.
            """.trimIndent())
        }
        binding.btnStudentAbout.setOnClickListener {
            showSupport("Giới thiệu Roomify", "Roomify • Phiên bản ${BuildConfig.VERSION_NAME}\n\nỨng dụng hỗ trợ sinh viên tìm kiếm và thuê phòng trọ, quản lý lịch hẹn, hợp đồng và thanh toán.")
        }

        binding.btnRetry.setOnClickListener {
            loadProfile()
        }

        binding.btnEditProfile.setOnClickListener {
            startActivity(Intent(this, EditStudentProfileActivity::class.java))
        }

        binding.btnAppointments.setOnClickListener {
            startActivity(Intent(this, MyAppointmentsActivity::class.java))
        }

        binding.btnRentalRequests.setOnClickListener {
            startActivity(Intent(this, MyRentalRequestsActivity::class.java))
        }

        binding.btnContracts.setOnClickListener {
            startActivity(Intent(this, MyContractsActivity::class.java))
        }

        binding.btnPayments.setOnClickListener {
            startActivity(Intent(this, MyPaymentsActivity::class.java))
        }

        binding.btnMessages.setOnClickListener {
            startActivity(Intent(this, ConversationsActivity::class.java))
        }

        binding.btnNotifications.setOnClickListener {
            startActivity(Intent(this, NotificationsActivity::class.java))
        }

        // Điều hướng đến màn hình đổi mật khẩu.
        binding.btnChangePassword.setOnClickListener {
            startActivity(
                Intent(
                    this,
                    ChangePasswordActivity::class.java
                )
            )
        }

        binding.btnLogout.setOnClickListener {
            LogoutHandler.logout(
                activity = this,
                logoutButton = binding.btnLogout,
                onErrorFeedback = { message ->
                    TitaniumFeedbackHelper.error(this, message)
                }
            )
        }
    }

    private fun showSupport(title: String, message: String) {
        TitaniumDialogHelper.notify(
            activity = this,
            title = title,
            message = message,
            type = TitaniumFeedbackHelper.Type.INFORMATION,
            onConfirm = {}
        )
    }

    // TẢI HỒ SƠ

    private fun loadProfile() {
        if (isLoading) {
            return
        }

        isLoading = true

        binding.progressAccount.isVisible = true

        binding.scrollContent.isVisible = false

        binding.errorContainer.isVisible = false

        lifecycleScope.launch {
            try {
                when (
                    val result = repository.getMe()
                ) {
                    is ApiResult.Success -> {
                        val user = result.data

                        if (user == null) {
                            showError("Không nhận được thông tin tài khoản.")

                            return@launch
                        }

                        if (
                            !user.role.equals(
                                "STUDENT",
                                ignoreCase = true
                            )
                        ) {
                            showError("Tài khoản hiện tại không phải sinh viên.")

                            return@launch
                        }

                        showProfile(user)
                    }

                    is ApiResult.Error -> {
                        showError(result.exception.message)
                    }

                    ApiResult.Loading ->
                        Unit
                }
            } finally {
                isLoading = false
            }
        }
    }

    // HIỂN THỊ HỒ SƠ

    private fun showProfile(user: UserMeResponse) {
        binding.progressAccount.isVisible = false

        binding.errorContainer.isVisible = false

        binding.scrollContent.isVisible = true

        val student = user.studentProfile

        val fullName = user.fullName
                .takeIf {
                    it.isNotBlank()
                }
                ?: "Sinh viên Roomify"

        val phone = user.phone
                ?.takeIf {
                    it.isNotBlank()
                }
                ?: "Chưa cập nhật"

        val university = student
                ?.universityName
                ?.takeIf {
                    it.isNotBlank()
                }
                ?: "Chưa cập nhật"

        val studentCode = student
                ?.studentCode
                ?.takeIf {
                    it.isNotBlank()
                }
                ?: "Chưa cập nhật"

        binding.tvFullName.text = fullName

        binding.tvEmail.text = user.email

        binding.tvProfileUniversity.text = university

        binding.tvPhone.text = phone

        binding.tvUniversity.text = university

        binding.tvStudentCode.text = studentCode

        showVerification(
            student?.isVerified == true
        )

        Glide.with(binding.ivAvatar)
            .load(user.avatarUrl)
            .placeholder(R.drawable.roomify_logo)
            .error(R.drawable.roomify_logo)
            .circleCrop()
            .into(binding.ivAvatar)
    }

    // TRẠNG THÁI XÁC MINH

    private fun showVerification(verified: Boolean) {
        binding.chipVerification.text =
            if (verified) {
                "✓ Sinh viên đã xác minh"
            } else {
                "Chưa xác minh sinh viên"
            }

        binding.chipVerification.setTextColor(
            ContextCompat.getColor(
                this,
                if (verified) {
                    R.color.student_success
                } else {
                    R.color.student_text_secondary
                }
            )
        )
    }

    // XỬ LÝ LỖI

    private fun showError(message: String) {
        binding.progressAccount.isVisible = false

        binding.scrollContent.isVisible = false

        binding.errorContainer.isVisible = true

        binding.tvError.text = message
    }
}
