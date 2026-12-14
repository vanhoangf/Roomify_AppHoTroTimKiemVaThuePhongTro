package com.roomify.app.ui.auth

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.widget.doAfterTextChanged
import com.roomify.app.databinding.ActivityChangePasswordBinding
import com.roomify.app.extensions.getPasswordErrors
import com.roomify.app.extensions.isStrongPassword
import com.roomify.app.helpers.PasswordStrengthHelper
import com.roomify.app.R
import androidx.lifecycle.lifecycleScope
import com.roomify.app.data.local.TokenManager
import com.roomify.app.data.local.TokenManagerSessionStore
import com.roomify.app.data.remote.api.AuthApi
import com.roomify.app.data.remote.common.ApiResult
import com.roomify.app.data.remote.dto.auth.ChangePasswordRequest
import com.roomify.app.data.remote.network.RetrofitClient
import com.roomify.app.data.repository.AuthRepository
import com.roomify.app.ui.common.feedback.TitaniumFeedbackHelper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import android.content.Intent
import com.roomify.app.MainActivity
import androidx.activity.OnBackPressedCallback
import androidx.lifecycle.Lifecycle
import com.roomify.app.ui.common.feedback.TitaniumDialogHelper
import androidx.core.view.isVisible


class ChangePasswordActivity : AppCompatActivity() {
    companion object {

        const val EXTRA_FORCE_CHANGE_PASSWORD =
            "force_change_password"

        const val EXTRA_SOURCE_LANDLORD = "source_landlord"
    }

    private var isForcedMode = false

    private lateinit var binding: ActivityChangePasswordBinding

    private lateinit var repository: AuthRepository

    private var sessionCleared = false
    private var isLoading = false
    private var passwordChanged = false
    override fun onCreate(savedInstanceState: Bundle?) {

        val fromLandlord = intent.getBooleanExtra(EXTRA_SOURCE_LANDLORD, false)
        setTheme(
            if (fromLandlord) R.style.Theme_Roomify_Landlord
            else R.style.Theme_Roomify_Student
        )

        super.onCreate(savedInstanceState)

        binding =
            ActivityChangePasswordBinding.inflate(layoutInflater)

        setContentView(binding.root)

        // Xác định chế độ đổi mật khẩu.
        isForcedMode = intent.getBooleanExtra(
            EXTRA_FORCE_CHANGE_PASSWORD,
            false
        )

        applyWindowInsets()
        setupRepository()
        setupPasswordMode()
        if (fromLandlord && !isForcedMode) {
            binding.tvScreenSubtitle.text = "LANDLORD / ACCOUNT SECURITY"
        }
        setupListeners()
        setupPasswordStrength()
        setupBackNavigation()
    }

    // ==================================================
    // THIẾT LẬP SỰ KIỆN
    // ==================================================

    private fun setupListeners() {

        binding.btnBack.setOnClickListener {

            if (!isLoading &&
                !passwordChanged &&
                !isForcedMode
            ) {
                finish()
            }
        }

        binding.btnChangePassword.setOnClickListener {

            if (isLoading || passwordChanged) {
                return@setOnClickListener
            }

            if (!validateForm()) {
                return@setOnClickListener
            }

            changePassword()
        }

        binding.btnForcedLogout.setOnClickListener {

            if (!isLoading && !passwordChanged) {
                confirmForcedLogout()
            }
        }
    }

    // ==================================================
    // KIỂM TRA MẬT KHẨU THEO THỜI GIAN THỰC
    // ==================================================

    private fun setupPasswordStrength() {

        PasswordStrengthHelper.update(
            binding.passwordStrength,
            binding.edtNewPassword.text?.toString()
        )

        // Xóa lỗi khi nhập lại mật khẩu hiện tại.
        binding.edtCurrentPassword.doAfterTextChanged {
            binding.tilCurrentPassword.error = null
        }

        // Cập nhật các điều kiện mật khẩu mới.
        binding.edtNewPassword.doAfterTextChanged { editable ->

            PasswordStrengthHelper.update(
                binding.passwordStrength,
                editable?.toString()
            )

            binding.tilNewPassword.error = null

            validatePasswordConfirmation()
        }

        // Kiểm tra mật khẩu xác nhận ngay khi nhập.
        binding.edtConfirmPassword.doAfterTextChanged {

            validatePasswordConfirmation()
        }
    }

    private fun validatePasswordConfirmation() {

        val newPassword =
            binding.edtNewPassword.text?.toString().orEmpty()

        val confirmPassword =
            binding.edtConfirmPassword.text?.toString().orEmpty()

        binding.tilConfirmPassword.error = when {

            confirmPassword.isEmpty() -> null

            confirmPassword != newPassword ->
                "Mật khẩu nhập lại không khớp."

            else -> null
        }
    }

    // ==================================================
    // KIỂM TRA DỮ LIỆU BIỂU MẪU
    // ==================================================

    private fun validateForm(): Boolean {

        val currentPassword =
            binding.edtCurrentPassword.text?.toString().orEmpty()

        val newPassword =
            binding.edtNewPassword.text?.toString().orEmpty()

        val confirmPassword =
            binding.edtConfirmPassword.text?.toString().orEmpty()

        // Xóa thông báo lỗi trước đó.
        binding.tilCurrentPassword.error = null
        binding.tilNewPassword.error = null
        binding.tilConfirmPassword.error = null

        // Kiểm tra mật khẩu hiện tại.
        if (currentPassword.isBlank()) {

            binding.tilCurrentPassword.error =
                "Vui lòng nhập mật khẩu hiện tại."

            binding.edtCurrentPassword.requestFocus()

            return false
        }

        // Kiểm tra chính sách mật khẩu mới.
        if (!newPassword.isStrongPassword()) {

            binding.tilNewPassword.error =
                newPassword.getPasswordErrors().firstOrNull()
                    ?: "Mật khẩu chưa đáp ứng yêu cầu bảo mật."

            binding.edtNewPassword.requestFocus()

            return false
        }

        // Không cho phép sử dụng lại mật khẩu cũ.
        if (newPassword == currentPassword) {

            binding.tilNewPassword.error =
                "Mật khẩu mới phải khác mật khẩu hiện tại."

            binding.edtNewPassword.requestFocus()

            return false
        }

        // Kiểm tra mật khẩu xác nhận.
        if (confirmPassword != newPassword) {

            binding.tilConfirmPassword.error =
                "Mật khẩu nhập lại không khớp."

            binding.edtConfirmPassword.requestFocus()

            return false
        }

        return true
    }

    // ==================================================
    // XỬ LÝ SYSTEM BAR
    // ==================================================

    private fun applyWindowInsets() {

        val root = binding.root

        val left = root.paddingLeft
        val top = root.paddingTop
        val right = root.paddingRight
        val bottom = root.paddingBottom

        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->

            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars()
            )

            view.setPadding(
                left + bars.left,
                top + bars.top,
                right + bars.right,
                bottom + bars.bottom
            )

            insets
        }

        ViewCompat.requestApplyInsets(root)
    }
    // ==================================================
    // KHỞI TẠO REPOSITORY
    // ==================================================

    private fun setupRepository() {

        RetrofitClient.initialize(applicationContext)

        val tokenManager = TokenManager(applicationContext)

        repository = AuthRepository(
            authApi = RetrofitClient.createService(
                AuthApi::class.java
            ),
            sessionStore = TokenManagerSessionStore(
                tokenManager
            )
        )
    }
    // ==================================================
// ĐỔI MẬT KHẨU
// ==================================================

    private fun changePassword() {

        val request = ChangePasswordRequest(
            currentPassword =
                binding.edtCurrentPassword.text.toString(),

            newPassword =
                binding.edtNewPassword.text.toString(),

            confirmPassword =
                binding.edtConfirmPassword.text.toString()
        )

        setLoading(true)

        lifecycleScope.launch {

            try {

                when (val result = repository.changePassword(request)) {

                    is ApiResult.Success -> {

                        // Không cho phép gửi lại yêu cầu
                        // sau khi Backend đã đổi mật khẩu.
                        passwordChanged = true

                        handlePasswordChanged()
                    }

                    is ApiResult.Error -> {

                        handleChangePasswordError(
                            result.exception.errorCode,
                            result.exception.message
                        )
                    }

                    ApiResult.Loading -> Unit
                }

            } catch (e: CancellationException) {

                throw e

            } catch (e: Exception) {

                TitaniumFeedbackHelper.error(
                    this@ChangePasswordActivity,
                    "Không thể hoàn tất yêu cầu. Vui lòng thử lại."
                )

            } finally {

                setLoading(false)
            }
        }
    }

// ==================================================
// XỬ LÝ LỖI
// ==================================================

    private fun handleChangePasswordError(
        errorCode: String?,
        message: String
    ) {

        when (errorCode) {

            "INVALID_CURRENT_PASSWORD" -> {

                binding.tilCurrentPassword.error =
                    "Mật khẩu hiện tại không chính xác."

                binding.edtCurrentPassword.requestFocus()
            }

            "WEAK_PASSWORD",
            "PASSWORD_UNCHANGED" -> {

                binding.tilNewPassword.error = message

                binding.edtNewPassword.requestFocus()
            }

            "PASSWORD_CONFIRMATION_MISMATCH" -> {

                binding.tilConfirmPassword.error =
                    "Mật khẩu xác nhận không khớp."

                binding.edtConfirmPassword.requestFocus()
            }

            else -> {

                TitaniumFeedbackHelper.error(
                    this,
                    message
                )
            }
        }
    }

// ==================================================
// TRẠNG THÁI LOADING
// ==================================================

    private fun setLoading(loading: Boolean) {

        isLoading = loading

        val canEdit =
            !loading && !passwordChanged

        binding.btnChangePassword.isEnabled = canEdit
        binding.edtCurrentPassword.isEnabled = canEdit
        binding.edtNewPassword.isEnabled = canEdit
        binding.edtConfirmPassword.isEnabled = canEdit
        binding.btnBack.isEnabled = canEdit
        binding.btnForcedLogout.isEnabled = canEdit

        binding.btnChangePassword.text = when {

            passwordChanged ->
                "ĐÃ ĐỔI MẬT KHẨU"

            loading ->
                "ĐANG XỬ LÝ..."

            isForcedMode ->
                "THIẾT LẬP MẬT KHẨU MỚI"

            else ->
                "XÁC NHẬN ĐỔI MẬT KHẨU"
        }
    }
    // ==================================================
    // XỬ LÝ ĐỔI MẬT KHẨU THÀNH CÔNG
    // ==================================================

    private suspend fun handlePasswordChanged() {

        try {

            // Backend đã thu hồi toàn bộ phiên đăng nhập.
            // Chỉ cần xóa phiên trên thiết bị.
            repository.clearLocalSession()

            sessionCleared = true

            // Xóa dữ liệu mật khẩu khỏi giao diện.
            binding.edtCurrentPassword.text?.clear()
            binding.edtNewPassword.text?.clear()
            binding.edtConfirmPassword.text?.clear()

            showPasswordChangedDialog()

        } catch (e: CancellationException) {

            throw e

        } catch (e: Exception) {

            sessionCleared = false

            showSessionClearErrorDialog()
        }
    }

    private fun showPasswordChangedDialog() {

        TitaniumDialogHelper.notify(
            activity = this,
            title = "Đổi mật khẩu thành công",
            message = "Phiên đăng nhập cũ đã hết hiệu lực. " +
                    "Vui lòng đăng nhập lại bằng mật khẩu mới.",
            confirmLabel = "Đăng nhập",
            type = TitaniumFeedbackHelper.Type.SUCCESS,
            onConfirm = {

                navigateToLogin()
            }
        )
    }

    private fun showSessionClearErrorDialog() {

        TitaniumDialogHelper.notify(
            activity = this,
            title = "Mật khẩu đã được thay đổi",
            message = "Chưa thể xóa phiên đăng nhập trên thiết bị. " +
                    "Vui lòng thử lại.",
            confirmLabel = "Thử lại",
            type = TitaniumFeedbackHelper.Type.ERROR,
            onConfirm = {

                lifecycleScope.launch {

                    setLoading(true)

                    try {

                        handlePasswordChanged()

                    } finally {

                        setLoading(false)
                    }
                }
            }
        )
    }

// ==================================================
// QUAY VỀ MÀN HÌNH ĐĂNG NHẬP
// ==================================================

    private fun navigateToLogin() {

        val intent = Intent(
            this,
            MainActivity::class.java
        ).apply {

            flags =
                Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TASK
        }

        startActivity(intent)

        finish()
    }
    override fun onResume() {

        super.onResume()

        if (passwordChanged && !isLoading) {

            binding.root.post {

                if (
                    !isFinishing &&
                    !isDestroyed &&
                    lifecycle.currentState.isAtLeast(
                        Lifecycle.State.RESUMED
                    )
                ) {

                    if (sessionCleared) {

                        showPasswordChangedDialog()

                    } else {

                        showSessionClearErrorDialog()
                    }
                }
            }
        }
    }
    // ==================================================
// KIỂM SOÁT ĐIỀU HƯỚNG QUAY LẠI
// ==================================================

    private fun setupBackNavigation() {

        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {

                override fun handleOnBackPressed() {

                    when {

                        isLoading -> Unit

                        passwordChanged && sessionCleared ->
                            navigateToLogin()

                        passwordChanged ->
                            showSessionClearErrorDialog()

                        isForcedMode ->
                            confirmForcedLogout()

                        else ->
                            finish()
                    }
                }
            }
        )
    }
    // ==================================================
// THIẾT LẬP CHẾ ĐỘ ĐỔI MẬT KHẨU
// ==================================================

    private fun setupPasswordMode() {

        binding.forcedPasswordNotice.isVisible =
            isForcedMode

        binding.btnForcedLogout.isVisible =
            isForcedMode

        binding.btnBack.isVisible =
            !isForcedMode

        if (isForcedMode) {

            binding.tvScreenTitle.text =
                "THIẾT LẬP MẬT KHẨU"

            binding.tvScreenSubtitle.text =
                "MANDATORY SECURITY UPDATE"

            binding.tilCurrentPassword.hint =
                "Mật khẩu tạm thời"

            binding.btnChangePassword.text =
                "THIẾT LẬP MẬT KHẨU MỚI"
        }
    }

    // ==================================================
// ĐĂNG XUẤT TRONG CHẾ ĐỘ BẮT BUỘC
// ==================================================

    private fun confirmForcedLogout() {

        TitaniumDialogHelper.confirm(
            activity = this,
            title = "Đăng xuất",
            message = "Bạn chưa hoàn tất việc thiết lập mật khẩu mới. " +
                    "Bạn có muốn đăng xuất không?",
            confirmLabel = "Đăng xuất",
            cancelLabel = "Tiếp tục",
            type = TitaniumFeedbackHelper.Type.WARNING,
            onConfirm = {

                performForcedLogout()
            }
        )
    }

    private fun performForcedLogout() {

        if (isLoading || passwordChanged) {
            return
        }

        setLoading(true)

        lifecycleScope.launch {

            try {

                // Thu hồi phiên trên Backend và xóa phiên cục bộ.
                repository.logout()

                val session =
                    TokenManager(applicationContext).getSession()

                val stillHasTokens =
                    !session.accessToken.isNullOrBlank() ||
                            !session.refreshToken.isNullOrBlank()

                if (stillHasTokens) {

                    TitaniumFeedbackHelper.error(
                        this@ChangePasswordActivity,
                        "Không thể xóa phiên đăng nhập. Vui lòng thử lại."
                    )

                    return@launch
                }

                navigateToLogin()

            } catch (e: CancellationException) {

                throw e

            } catch (e: Exception) {

                TitaniumFeedbackHelper.error(
                    this@ChangePasswordActivity,
                    "Không thể hoàn tất đăng xuất."
                )

            } finally {

                setLoading(false)
            }
        }
    }
}