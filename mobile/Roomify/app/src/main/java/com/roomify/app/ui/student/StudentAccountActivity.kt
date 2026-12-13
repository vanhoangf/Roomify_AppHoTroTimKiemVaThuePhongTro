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

        // Hướng dẫn ngắn gọn đúng với vòng đời tìm và thuê phòng của Student.
        binding.btnStudentGuide.setOnClickListener {
            showSupport("Hướng dẫn sử dụng", """
                1. TÌM PHÒNG: Tại Trang chủ hoặc Tìm kiếm, nhập từ khóa, chọn bộ lọc và cách sắp xếp. Bạn có thể xem vị trí phòng trên bản đồ.

                2. XEM PHÒNG: Mở chi tiết để xem ảnh, giá thuê, tiện ích và đánh giá. Nhấn biểu tượng trái tim để lưu phòng yêu thích.

                3. ĐẶT LỊCH: Chọn Đặt lịch xem phòng, gửi thời gian phù hợp và theo dõi phản hồi trong Tài khoản → Lịch xem phòng.

                4. THUÊ PHÒNG: Gửi yêu cầu thuê từ trang chi tiết phòng. Theo dõi kết quả ở Tài khoản → Yêu cầu thuê phòng.

                5. HỢP ĐỒNG: Khi chủ trọ tạo hợp đồng, mở Tài khoản → Hợp đồng của tôi để đọc thông tin và lưu bản PDF.

                6. THANH TOÁN: Vào Tài khoản → Thanh toán. Với chuyển khoản, đính kèm ảnh minh chứng và chờ chủ trọ xác nhận.
            """.trimIndent())
        }
        binding.btnStudentFaq.setOnClickListener {
            showSupport("Câu hỏi thường gặp", """
                1. Làm sao biết lịch xem phòng được chấp nhận?
                Mở Lịch xem phòng hoặc Thông báo để xem trạng thái và lịch được chủ trọ xác nhận hay đề xuất lại.

                2. Gửi yêu cầu thuê rồi có được thuê ngay không?
                Chưa. Bạn cần chờ chủ trọ chấp nhận và tạo hợp đồng thuê phòng.

                3. Làm sao xác minh tài khoản sinh viên?
                Vào Chỉnh sửa hồ sơ, cập nhật trường, mã sinh viên và tải ảnh thẻ sinh viên. Quản trị viên sẽ xem xét hồ sơ.

                4. Gửi ảnh chuyển khoản có nghĩa là đã thanh toán chưa?
                Chưa. Khoản thanh toán chỉ chuyển sang Đã thanh toán khi chủ trọ xác nhận.

                5. Tôi có thể tìm lại hợp đồng ở đâu?
                Vào Tài khoản → Hợp đồng của tôi để xem và xuất PDF.

                6. Gặp tin đăng không đúng sự thật thì làm gì?
                Mở chi tiết phòng, chọn Báo cáo và nêu rõ lý do để quản trị viên xem xét.
            """.trimIndent())
        }
        binding.btnStudentSupport.setOnClickListener {
            showSupport("Trợ giúp và hỗ trợ", """
                KHÔNG TẢI ĐƯỢC DỮ LIỆU
                Kiểm tra kết nối mạng, thử tải lại màn hình hoặc đăng nhập lại nếu phiên đã hết hạn.

                CẦN HỎI VỀ PHÒNG, LỊCH HẸN HAY HỢP ĐỒNG
                Sử dụng Tin nhắn trong Roomify để trao đổi trực tiếp với chủ trọ liên quan.

                THANH TOÁN CHƯA ĐƯỢC XÁC NHẬN
                Kiểm tra trạng thái và minh chứng ở mục Thanh toán, sau đó liên hệ chủ trọ qua Tin nhắn để đối chiếu.

                NGHI NGỜ TIN ĐĂNG VI PHẠM
                Chọn Báo cáo tại Chi tiết phòng và mô tả vấn đề. Không gửi thông tin cá nhân nhạy cảm trong nội dung báo cáo.

                VẤN ĐỀ TÀI KHOẢN
                Kiểm tra thông tin hồ sơ và dùng Đổi mật khẩu khi cần. Không chia sẻ mật khẩu hoặc mã xác thực cho bất kỳ ai.
            """.trimIndent())
        }
        binding.btnStudentAbout.setOnClickListener {
            showSupport(
                "Giới thiệu Roomify",
                """
                    ROOMIFY — PHIÊN BẢN ${BuildConfig.VERSION_NAME}

                    Roomify là ứng dụng hỗ trợ sinh viên tìm kiếm và thuê phòng trọ, giúp kết nối sinh viên với chủ trọ trên cùng một nền tảng.

                    CHỨC NĂNG CHÍNH
                    • Tìm kiếm, lọc, xem bản đồ và lưu phòng yêu thích.
                    • Đặt lịch xem phòng, gửi và theo dõi yêu cầu thuê.
                    • Xem hợp đồng, lưu PDF và theo dõi thanh toán.
                    • Trao đổi với chủ trọ, nhận thông báo và báo cáo tin đăng.

                    Roomify hỗ trợ quản lý thông tin thuê phòng; việc xem phòng, thỏa thuận và xác nhận giao dịch vẫn cần được thực hiện với chủ trọ.
                """.trimIndent()
            )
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
