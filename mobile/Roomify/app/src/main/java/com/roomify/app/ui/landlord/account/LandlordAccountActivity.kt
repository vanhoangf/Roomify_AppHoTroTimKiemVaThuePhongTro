package com.roomify.app.ui.landlord.account

import android.content.Intent
import android.net.Uri
import android.os.Bundle

import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope

import com.bumptech.glide.Glide
import com.roomify.app.R
import com.roomify.app.ui.auth.ChangePasswordActivity
import com.roomify.app.data.remote.api.LandlordContactSettingsApi
import com.roomify.app.data.remote.api.UserApi
import com.roomify.app.data.remote.common.ApiResult
import com.roomify.app.data.remote.dto.users.UserMeResponse
import com.roomify.app.data.remote.network.RetrofitClient
import com.roomify.app.data.repository.LandlordContactSettingsRepository
import com.roomify.app.data.repository.UserRepository
import com.roomify.app.databinding.ActivityLandlordAccountBinding
import com.roomify.app.ui.common.LogoutHandler
import com.roomify.app.ui.common.RoleSessionGuard
import com.roomify.app.ui.common.feedback.TitaniumFeedbackHelper
import com.roomify.app.ui.landlord.LandlordBottomNavHelper
import com.roomify.app.ui.landlord.LandlordHomeActivity
import com.roomify.app.ui.landlord.contract.LandlordContractsActivity
import com.roomify.app.ui.landlord.message.LandlordConversationsActivity
import com.roomify.app.ui.landlord.notification.LandlordNotificationsActivity
import com.roomify.app.ui.landlord.payment.LandlordPaymentsActivity
import com.roomify.app.ui.landlord.property.LandlordPropertiesActivity
import com.roomify.app.ui.landlord.rental.LandlordRentalRequestsActivity

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

class LandlordAccountActivity :
    AppCompatActivity() {

    private lateinit var binding:
            ActivityLandlordAccountBinding

    private lateinit var repository:
            UserRepository

    private lateinit var contactSettingsRepository: LandlordContactSettingsRepository
    private var isContactSettingsBusy = false
    private var contactSettingsLoaded = false
    private var confirmedPhoneContact = false

    private var isLoading =
        false

    private var identityDocumentUrl:
            String? =
        null

    override fun onCreate(
        savedInstanceState: Bundle?
    ) {
        super.onCreate(
            savedInstanceState
        )

        binding =
            ActivityLandlordAccountBinding.inflate(
                layoutInflater
            )

        setContentView(
            binding.root
        )

        setupInsets()
        setupRepository()
        setupContactSettings()
        setupActions()
        setupBottomNavigation()
    }

    private fun setupInsets() {

        ViewCompat.setOnApplyWindowInsetsListener(
            binding.landlordAccountRoot
        ) { view, insets ->

            val bars =
                insets.getInsets(
                    WindowInsetsCompat.Type.systemBars()
                )

            view.setPadding(
                bars.left,
                bars.top,
                bars.right,
                bars.bottom
            )

            insets
        }
    }

    private fun setupRepository() {

        RetrofitClient.initialize(
            applicationContext
        )

        repository =
            UserRepository(
                RetrofitClient.createService(
                    UserApi::class.java
                )
            )
        contactSettingsRepository = LandlordContactSettingsRepository(
            RetrofitClient.createService(LandlordContactSettingsApi::class.java)
        )
    }

    private fun setupContactSettings() {
        binding.switchAllowPhoneContact.isEnabled = false
        binding.switchAllowPhoneContact.setOnCheckedChangeListener { _, checked ->
            // Tránh gửi PUT trong lúc hiển thị trạng thái nhận từ backend.
            if (!contactSettingsLoaded || isContactSettingsBusy ||
                checked == confirmedPhoneContact) return@setOnCheckedChangeListener
            saveContactSettings(checked)
        }
        loadContactSettings()
    }

    private fun loadContactSettings() {
        if (isContactSettingsBusy) return
        isContactSettingsBusy = true
        contactSettingsLoaded = false
        binding.switchAllowPhoneContact.isEnabled = false
        binding.tvPhoneContactStatus.text = "Đang tải quyền chia sẻ..."
        lifecycleScope.launch {
            try {
                when (val result = contactSettingsRepository.get()) {
                    is ApiResult.Success -> {
                        val response = result.data
                        if (response != null) {
                            confirmedPhoneContact = response.allowPhoneContact
                            binding.switchAllowPhoneContact.isChecked = confirmedPhoneContact
                            contactSettingsLoaded = true
                            binding.tvPhoneContactStatus.text = "Sinh viên chỉ thấy số điện thoại khi bạn bật quyền này."
                        } else {
                            binding.tvPhoneContactStatus.text = "Không tải được cài đặt. Chạm để thử lại."
                        }
                    }
                    is ApiResult.Error -> {
                        binding.tvPhoneContactStatus.text = "Không tải được cài đặt. Chạm để thử lại."
                    }
                    ApiResult.Loading -> Unit
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                binding.tvPhoneContactStatus.text = "Không tải được cài đặt. Chạm để thử lại."
            } finally {
                isContactSettingsBusy = false
                binding.switchAllowPhoneContact.isEnabled = contactSettingsLoaded
            }
        }
    }

    private fun saveContactSettings(allow: Boolean) {
        if (isContactSettingsBusy || !contactSettingsLoaded) return
        isContactSettingsBusy = true
        binding.switchAllowPhoneContact.isEnabled = false
        binding.tvPhoneContactStatus.text = "Đang lưu cài đặt..."
        lifecycleScope.launch {
            var saved = false
            try {
                when (val result = contactSettingsRepository.update(allow)) {
                    is ApiResult.Success -> {
                        val response = result.data
                        if (response != null) {
                            confirmedPhoneContact = response.allowPhoneContact
                            saved = true
                            TitaniumFeedbackHelper.success(
                                this@LandlordAccountActivity,
                                "Đã cập nhật quyền chia sẻ số điện thoại."
                            )
                        }
                    }
                    is ApiResult.Error -> TitaniumFeedbackHelper.error(
                        this@LandlordAccountActivity,
                        result.exception.message ?: "Không thể cập nhật quyền chia sẻ."
                    )
                    ApiResult.Loading -> Unit
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                TitaniumFeedbackHelper.error(
                    this@LandlordAccountActivity,
                    e.message ?: "Không thể cập nhật quyền chia sẻ."
                )
            } finally {
                // Nếu API lỗi, khôi phục đúng giá trị đã xác nhận từ server.
                binding.switchAllowPhoneContact.isChecked = confirmedPhoneContact
                binding.tvPhoneContactStatus.text = if (saved)
                    "Sinh viên chỉ thấy số điện thoại khi bạn bật quyền này."
                else "Không lưu được. Kiểm tra kết nối rồi thử lại."
                isContactSettingsBusy = false
                binding.switchAllowPhoneContact.isEnabled = true
            }
        }
    }

    private fun setupActions() {

        binding.tvPhoneContactStatus.setOnClickListener {
            if (!contactSettingsLoaded) loadContactSettings()
        }

        binding.btnRetry
            .setOnClickListener {

                loadProfile()
            }

        binding.btnEditProfile
            .setOnClickListener {

                startActivity(
                    Intent(
                        this,
                        LandlordEditProfileActivity::class.java
                    )
                )
            }

        binding.btnContracts
            .setOnClickListener {

                startActivity(
                    Intent(
                        this,
                        LandlordContractsActivity::class.java
                    )
                )
            }

        binding.btnPayments
            .setOnClickListener {

                startActivity(
                    Intent(
                        this,
                        LandlordPaymentsActivity::class.java
                    )
                )
            }

        binding.btnLandlordChangePassword.setOnClickListener {
            // Dùng chung luồng bảo mật đã có, chỉ thay giao diện theo vai trò Landlord.
            startActivity(
                Intent(this, ChangePasswordActivity::class.java).apply {
                    putExtra(ChangePasswordActivity.EXTRA_SOURCE_LANDLORD, true)
                }
            )
        }

        binding.btnNotifications.setOnClickListener {
            startActivity(Intent(this, LandlordNotificationsActivity::class.java))
        }

        binding.btnMessages
            .setOnClickListener {

                startActivity(
                    Intent(
                        this,
                        LandlordConversationsActivity::class.java
                    )
                )
            }

        binding.btnIdentityDocument
            .setOnClickListener {

                openIdentityDocument()
            }

        binding.btnLogout
            .setOnClickListener {

                LogoutHandler.logout(
                    activity =
                        this,
                    logoutButton =
                        binding.btnLogout
                )
            }
    }

    private fun setupBottomNavigation() {
        // Sử dụng đúng Central Reactor đã triển khai ở Dashboard.
        LandlordBottomNavHelper.setup(
            activity = this,
            nav = binding.landlordNavigation,
            selectedItemId = R.id.navLandlordAccount
        )
    }

    private fun loadProfile() {

        if (isLoading) {
            return
        }

        isLoading =
            true

        binding.progressAccount.isVisible =
            true

        binding.scrollContent.isVisible =
            false

        binding.errorContainer.isVisible =
            false

        lifecycleScope.launch {

            try {

                when (
                    val result =
                        repository.getMe()
                ) {

                    is ApiResult.Success -> {

                        val user =
                            result.data

                        if (user == null) {

                            showError(
                                "Không nhận được thông tin tài khoản."
                            )

                            return@launch
                        }

                        if (
                            !user.role.equals(
                                "LANDLORD",
                                ignoreCase = true
                            )
                        ) {

                            showError(
                                "Tài khoản hiện tại không phải chủ trọ."
                            )

                            return@launch
                        }

                        showProfile(
                            user
                        )
                    }

                    is ApiResult.Error -> {

                        showError(
                            result.exception.message
                                ?: "Không thể tải tài khoản."
                        )
                    }

                    ApiResult.Loading ->
                        Unit
                }

            } catch (
                e: CancellationException
            ) {

                throw e

            } catch (
                e: Exception
            ) {

                showError(
                    e.message
                        ?: "Không thể tải tài khoản."
                )

            } finally {

                isLoading =
                    false
            }
        }
    }

    private fun showProfile(
        user: UserMeResponse
    ) {

        val landlord =
            user.landlordProfile

        binding.progressAccount.isVisible =
            false

        binding.errorContainer.isVisible =
            false

        binding.scrollContent.isVisible =
            true

        binding.tvFullName.text =
            user.fullName
                .takeIf {
                    it.isNotBlank()
                }
                ?: "Chủ trọ Roomify"

        binding.tvEmail.text =
            user.email

        binding.tvPhone.text =
            user.phone
                ?.takeIf {
                    it.isNotBlank()
                }
                ?: "Chưa cập nhật"

        binding.tvIdentityNumber.text =
            landlord
                ?.identityNumber
                ?.takeIf {
                    it.isNotBlank()
                }
                ?: "Chưa cập nhật"

        binding.tvAccountStatus.text =
            when (
                user.status.uppercase()
            ) {

                "ACTIVE" ->
                    "Đang hoạt động"

                "LOCKED" ->
                    "Đã khóa"

                else ->
                    user.status
            }

        binding.tvVerifiedAt.text =
            landlord
                ?.verifiedAt
                ?.take(10)
                ?.let {
                    formatDate(
                        it
                    )
                }
                ?: "Chưa xác minh"

        showVerification(
            landlord?.isVerified == true
        )

        identityDocumentUrl =
            landlord
                ?.identityDocumentUrl
                ?.trim()
                ?.takeIf {
                    it.isNotBlank()
                }

        binding.btnIdentityDocument.isVisible =
            identityDocumentUrl != null

        Glide.with(
            binding.ivAvatar
        )
            .load(
                user.avatarUrl
            )
            .placeholder(
                R.drawable.roomify_logo
            )
            .error(
                R.drawable.roomify_logo
            )
            .circleCrop()
            .into(
                binding.ivAvatar
            )
    }

    private fun showVerification(
        verified: Boolean
    ) {

        binding.chipVerification.text =
            if (verified) {

                "✓ Chủ trọ đã xác minh"

            } else {

                "Chưa xác minh chủ trọ"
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

    private fun openIdentityDocument() {

        val url =
            identityDocumentUrl
                ?: return

        try {

            startActivity(
                Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse(
                        url
                    )
                )
            )

        } catch (
            _: Exception
        ) {

            TitaniumFeedbackHelper.error(
                activity = this,
                message = "Không thể mở giấy tờ xác minh."
            )
        }
    }

    private fun formatDate(
        value: String
    ): String {

        val parts =
            value.split(
                "-"
            )

        return if (
            parts.size == 3
        ) {

            "${parts[2]}/${parts[1]}/${parts[0]}"

        } else {

            value
        }
    }

    private fun showError(
        message: String
    ) {

        binding.progressAccount.isVisible =
            false

        binding.scrollContent.isVisible =
            false

        binding.errorContainer.isVisible =
            true

        binding.tvError.text =
            message
    }

    override fun onResume() {
        super.onResume()

        if (
            ::repository.isInitialized
        ) {

            loadProfile()
        }
    }

    override fun onStart() {
        super.onStart()

        RoleSessionGuard.verify(
            activity =
                this,
            expectedRole =
                "LANDLORD",
            onNetworkError = { message ->

                TitaniumFeedbackHelper.error(
                    activity = this,
                    message = message
                )
            }
        )
    }
}