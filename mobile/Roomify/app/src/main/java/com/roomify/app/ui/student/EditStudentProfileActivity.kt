package com.roomify.app.ui.student

import android.os.Bundle
import android.net.Uri
import androidx.activity.result.contract.ActivityResultContracts
import com.bumptech.glide.Glide
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.CancellationException
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.MultipartBody
import java.io.ByteArrayOutputStream
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import com.roomify.app.R
import com.roomify.app.data.remote.api.CatalogApi
import com.roomify.app.data.remote.api.UserApi
import com.roomify.app.data.remote.common.ApiResult
import com.roomify.app.data.remote.dto.catalog.UniversityResponse
import com.roomify.app.data.remote.dto.users.StudentProfileResponse
import com.roomify.app.data.remote.dto.users.UpdateStudentProfileRequest
import com.roomify.app.data.remote.dto.users.UpdateUserRequest
import com.roomify.app.data.remote.network.RetrofitClient
import com.roomify.app.data.repository.CatalogRepository
import com.roomify.app.data.repository.UserRepository
import com.roomify.app.databinding.ActivityEditStudentProfileBinding
import com.roomify.app.ui.common.feedback.TitaniumFeedbackHelper
import kotlinx.coroutines.launch

class EditStudentProfileActivity : AppCompatActivity() {
    private lateinit var binding: ActivityEditStudentProfileBinding

    private lateinit var userRepository: UserRepository

    private lateinit var catalogRepository: CatalogRepository

    private var universities:
            List<UniversityResponse> =
        emptyList()

    private var selectedUniversityId:
            Long? = null

    private var isSaving = false
    private var isUploadingAvatar = false
    private var avatarUrl: String? = null
    private var studentProfile: StudentProfileResponse? = null
    private var isUploadingCard = false

    private val cardPicker = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null && !isSaving && !isUploadingAvatar && !isUploadingCard &&
            binding.scrollContent.isVisible && canSubmitCard()) uploadStudentCard(uri)
    }

    // Chọn ảnh bằng trình chọn hệ thống, không cần quyền đọc bộ nhớ.
    private val avatarPicker = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null && !isSaving && !isUploadingAvatar && !isUploadingCard &&
            binding.scrollContent.isVisible) {
            uploadAvatar(uri)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        setTheme(R.style.Theme_Roomify_Student)
        super.onCreate(savedInstanceState)

        binding = ActivityEditStudentProfileBinding.inflate(layoutInflater)

        setContentView(binding.root)

        setupInsets()
        setupRepositories()
        setupListeners()

        loadData()
    }

    // XỬ LÝ VÙNG HIỂN THỊ

    private fun setupInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(binding.editProfileRoot) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            val ime = insets.getInsets(WindowInsetsCompat.Type.ime())

            view.setPadding(bars.left, bars.top, bars.right, maxOf(bars.bottom, ime.bottom))

            insets
        }

        ViewCompat.requestApplyInsets(binding.root)
    }

    // KHỞI TẠO REPOSITORY

    private fun setupRepositories() {
        RetrofitClient.initialize(applicationContext)

        userRepository =
            UserRepository(
                RetrofitClient.createService(
                    UserApi::class.java
                )
            )

        catalogRepository =
            CatalogRepository(
                RetrofitClient.createService(
                    CatalogApi::class.java
                )
            )
    }

    // XỬ LÝ SỰ KIỆN

    private fun setupListeners() {
        binding.btnChangeAvatar.setOnClickListener {
            if (!isSaving && !isUploadingAvatar && !isUploadingCard) avatarPicker.launch("image/*")
        }

        binding.btnStudentCard.setOnClickListener {
            if (!isSaving && !isUploadingAvatar && !isUploadingCard && canSubmitCard()) {
                cardPicker.launch("image/*")
            }
        }
        binding.btnBack.setOnClickListener {
            if (!isUploadingCard) finish()
        }

        binding.btnSave.setOnClickListener {
            saveProfile()
        }

        binding.actUniversity
            .setOnItemClickListener {
                    _,
                    _,
                    position,
                    _ ->

                selectedUniversityId = universities
                        .getOrNull(position)
                        ?.universityId

                binding.tilUniversity.error = null
            }
    }

    // TẢI DỮ LIỆU

    private fun loadData() {
        binding.progressProfile.isVisible = true

        binding.scrollContent.isVisible = false

        binding.btnSave.isEnabled = false

        lifecycleScope.launch {
            val userResult = userRepository.getMe()

            val universityResult = catalogRepository.getUniversities()

            if (
                userResult !is ApiResult.Success
            ) {
                showLoadError(
                    if (
                        userResult is ApiResult.Error
                    ) {
                        userResult.exception.message
                    } else {
                        "Không thể tải hồ sơ."
                    }
                )

                return@launch
            }

            if (
                universityResult !is ApiResult.Success
            ) {
                showLoadError(
                    if (
                        universityResult is ApiResult.Error
                    ) {
                        universityResult.exception.message
                    } else {
                        "Không thể tải danh sách trường đại học."
                    }
                )

                return@launch
            }

            val user = userResult.data

            if (user == null) {
                showLoadError("Không nhận được thông tin hồ sơ.")

                return@launch
            }

            universities =
                universityResult.data.orEmpty()

            setupUniversityDropdown()

            avatarUrl = user.avatarUrl
            showAvatar(avatarUrl)
            binding.edtFullName.setText(user.fullName)

            binding.edtPhone.setText(
                user.phone.orEmpty()
            )

            val student = user.studentProfile
            studentProfile = student
            renderVerification()

            binding.edtStudentCode.setText(
                student
                    ?.studentCode
                    .orEmpty()
            )

            selectedUniversityId =
                student?.universityId

            binding.actUniversity.setText(
                student
                    ?.universityName
                    .orEmpty(),
                false
            )

            binding.progressProfile.isVisible = false

            binding.scrollContent.isVisible = true

            binding.btnSave.isEnabled = true
        }
    }

    private fun setupUniversityDropdown() {
        val names = universities.map {
                it.universityName
            }

        binding.actUniversity.setAdapter(
            ArrayAdapter(
                this,
                android.R.layout
                    .simple_dropdown_item_1line,
                names
            )
        )
    }

    private fun showLoadError(message: String) {
        binding.progressProfile.isVisible = false

        binding.btnSave.isEnabled = false

        TitaniumFeedbackHelper.error(
            activity = this,
            message = message
        )
    }

    // LƯU HỒ SƠ

    private fun saveProfile() {
        if (isSaving || isUploadingAvatar || isUploadingCard) {
            return
        }

        clearErrors()

        val fullName = binding.edtFullName.text
                ?.toString()
                ?.trim()
                .orEmpty()

        val phone = binding.edtPhone.text
                ?.toString()
                ?.trim()
                .orEmpty()

        val studentCode = binding.edtStudentCode.text
                ?.toString()
                ?.trim()
                .orEmpty()

        if (fullName.isBlank()) {
            binding.tilFullName.error = "Vui lòng nhập họ và tên."

            return
        }

        if (fullName.length > 150) {
            binding.tilFullName.error = "Họ tên không được vượt quá 150 ký tự."

            return
        }

        if (phone.length > 20) {
            binding.tilPhone.error = "Số điện thoại không được vượt quá 20 ký tự."

            return
        }

        if (studentCode.length > 50) {
            binding.tilStudentCode.error = "Mã sinh viên không được vượt quá 50 ký tự."

            return
        }

        /*
         * Nếu người dùng nhập chữ vào trường nhưng không
         * thực sự chọn một University từ dropdown.
         */
        if (
            binding.actUniversity.text
                ?.toString()
                ?.isNotBlank() == true &&
            selectedUniversityId == null
        ) {
            binding.tilUniversity.error = "Vui lòng chọn trường từ danh sách."

            return
        }

        updateProfile(
            fullName = fullName,
            phone = phone,
            studentCode = studentCode
        )
    }

    private fun updateProfile(
        fullName: String,
        phone: String,
        studentCode: String
    ) {
        isSaving = true
        binding.btnChangeAvatar.isEnabled = false
        binding.btnStudentCard.isEnabled = false

        binding.btnSave.isEnabled = false

        binding.btnSave.text = "Đang lưu..."

        lifecycleScope.launch {
            try {
                // UPDATE COMMON USER

                val userResult = userRepository.updateMe(
                        UpdateUserRequest(
                            fullName = fullName,
                            phone =
                                phone.takeIf {
                                    it.isNotBlank()
                                }
                        )
                    )

                if (
                    userResult is ApiResult.Error
                ) {
                    TitaniumFeedbackHelper.error(
                        activity = this@EditStudentProfileActivity,
                        message = userResult.exception.message
                    )

                    return@launch
                }

                // UPDATE STUDENT PROFILE

                val studentResult = userRepository
                        .updateStudentProfile(
                            UpdateStudentProfileRequest(
                                universityId = selectedUniversityId,

                                studentCode =
                                    studentCode.takeIf {
                                        it.isNotBlank()
                                    }
                            )
                        )

                when (studentResult) {
                    is ApiResult.Success -> {
                        Toast.makeText(
                            this@EditStudentProfileActivity,
                            "Đã cập nhật hồ sơ.",
                            Toast.LENGTH_SHORT
                        ).show()

                        finish()
                    }

                    is ApiResult.Error -> {
                        TitaniumFeedbackHelper.error(
                            activity = this@EditStudentProfileActivity,
                            message = studentResult.exception.message
                        )
                    }

                    ApiResult.Loading ->
                        Unit
                }
            } finally {
                isSaving = false
                binding.btnChangeAvatar.isEnabled = true
                renderVerification()

                binding.btnSave.isEnabled = true

                binding.btnSave.text = "Lưu thay đổi"
            }
        }
    }

    // Ảnh đại diện được lưu riêng ngay sau khi chọn ảnh thành công.
    private fun showAvatar(model: Any?) {
        Glide.with(binding.ivProfileAvatar)
            .load(model)
            .placeholder(R.drawable.roomify_logo)
            .error(R.drawable.roomify_logo)
            .circleCrop()
            .into(binding.ivProfileAvatar)
    }

    private fun uploadAvatar(uri: Uri) {
        isUploadingAvatar = true
        binding.btnChangeAvatar.isEnabled = false
        binding.btnStudentCard.isEnabled = false
        binding.btnSave.isEnabled = false
        binding.tvAvatarStatus.text = "Đang tải ảnh lên..."

        lifecycleScope.launch {
            var saved = false
            try {
                val part = withContext(Dispatchers.IO) {
                    createAvatarPart(uri)
                }
                showAvatar(uri)
                when (val result = userRepository.updateAvatar(part)) {
                    is ApiResult.Success -> {
                        val url = result.data?.avatarUrl
                        if (url.isNullOrBlank()) {
                            TitaniumFeedbackHelper.error(
                                this@EditStudentProfileActivity,
                                "Không nhận được ảnh đại diện mới.")
                        } else {
                            avatarUrl = url
                            saved = true
                            TitaniumFeedbackHelper.success(
                                this@EditStudentProfileActivity,
                                "Đã cập nhật ảnh đại diện.")
                        }
                    }
                    is ApiResult.Error -> TitaniumFeedbackHelper.error(
                        this@EditStudentProfileActivity, result.exception.message)
                    ApiResult.Loading -> Unit
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: IllegalArgumentException) {
                TitaniumFeedbackHelper.error(this@EditStudentProfileActivity,
                    e.message ?: "Ảnh không hợp lệ.")
            } catch (_: Exception) {
                TitaniumFeedbackHelper.error(this@EditStudentProfileActivity,
                    "Không thể tải ảnh lên. Vui lòng thử lại.")
            } finally {
                isUploadingAvatar = false
                if (!isDestroyed && !isFinishing) {
                    showAvatar(avatarUrl)
                    binding.tvAvatarStatus.text = if (saved)
                        "Đã lưu ảnh đại diện" else "JPG, PNG · Tối đa 5 MB"
                    binding.btnChangeAvatar.isEnabled = true
                renderVerification()
                    binding.btnSave.isEnabled = true
                }
                isUploadingAvatar = false
            }
        }
    }

    // Đọc tối đa 5 MB; kiểm tra chữ ký ảnh và tạo multipart đúng tên file.
    private fun createAvatarPart(uri: Uri): MultipartBody.Part {
        val limit = 5 * 1024 * 1024
        val bytes = contentResolver.openInputStream(uri)?.use { input ->
            val output = ByteArrayOutputStream()
            val buffer = ByteArray(8192)
            var total = 0
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                total += count
                require(total <= limit) { "Ảnh không được vượt quá 5 MB." }
                output.write(buffer, 0, count)
            }
            output.toByteArray()
        } ?: throw IllegalArgumentException("Không thể đọc ảnh đã chọn.")
        val jpeg = bytes.size >= 3 && bytes[0] == 0xFF.toByte() &&
            bytes[1] == 0xD8.toByte() && bytes[2] == 0xFF.toByte()
        val pngHeader = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)
        val png = bytes.size >= 8 && bytes.copyOfRange(0, 8).contentEquals(pngHeader)
        require(jpeg || png) { "Chỉ hỗ trợ ảnh JPG và PNG." }
        val mime = if (jpeg) "image/jpeg" else "image/png"
        val name = if (jpeg) "avatar.jpg" else "avatar.png"
        return MultipartBody.Part.createFormData("file", name,
            bytes.toRequestBody(mime.toMediaType()))
    }

    // Minh chứng luôn gắn với thông tin sinh viên đã lưu trên máy chủ.
    private fun canSubmitCard(): Boolean {
        val profile = studentProfile ?: return false
        if (profile.isVerified) return false
        val code = binding.edtStudentCode.text?.toString()?.trim().orEmpty()
        if (profile.universityId == null || profile.studentCode.isNullOrBlank() ||
            selectedUniversityId != profile.universityId || code != profile.studentCode) {
            TitaniumFeedbackHelper.error(this,
                "Vui lòng lưu trường đại học và mã sinh viên trước, sau đó mở lại hồ sơ.")
            return false
        }
        return true
    }

    private fun renderVerification() {
        val profile = studentProfile
        val verified = profile?.isVerified == true
        val pending = !verified && !profile?.studentCardUrl.isNullOrBlank() &&
            profile?.universityId != null && !profile?.studentCode.isNullOrBlank()
        binding.tvVerificationStatus.text = when {
            verified -> "Đã xác minh sinh viên"
            pending -> "Chờ quản trị viên xác minh"
            else -> "Chưa xác minh sinh viên"
        }
        binding.btnStudentCard.text = if (pending) "Gửi lại ảnh thẻ" else "Gửi ảnh thẻ sinh viên"
        binding.btnStudentCard.isVisible = !verified
        binding.btnStudentCard.isEnabled = profile != null && !verified &&
            !isSaving && !isUploadingAvatar && !isUploadingCard
    }

    private fun uploadStudentCard(uri: Uri) {
        isUploadingCard = true
        binding.btnSave.isEnabled = false
        binding.btnChangeAvatar.isEnabled = false
        binding.btnStudentCard.isEnabled = false
        binding.tvVerificationStatus.text = "Đang gửi minh chứng..."
        lifecycleScope.launch {
            try {
                // Dùng chung kiểm tra định dạng, giới hạn và multipart của Avatar.
                val part = withContext(Dispatchers.IO) { createAvatarPart(uri) }
                when (val result = userRepository.uploadStudentCard(part)) {
                    is ApiResult.Success -> {
                        val profile = result.data
                        if (profile == null || profile.studentCardUrl.isNullOrBlank()) {
                            TitaniumFeedbackHelper.error(this@EditStudentProfileActivity,
                                "Không nhận được kết quả gửi minh chứng.")
                        } else {
                            studentProfile = profile
                            TitaniumFeedbackHelper.success(this@EditStudentProfileActivity,
                                "Đã gửi minh chứng. Vui lòng chờ Admin xác minh.")
                        }
                    }
                    is ApiResult.Error -> TitaniumFeedbackHelper.error(
                        this@EditStudentProfileActivity, result.exception.message)
                    ApiResult.Loading -> Unit
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: IllegalArgumentException) {
                TitaniumFeedbackHelper.error(this@EditStudentProfileActivity,
                    e.message ?: "Ảnh không hợp lệ.")
            } catch (_: Exception) {
                TitaniumFeedbackHelper.error(this@EditStudentProfileActivity,
                    "Không thể gửi minh chứng. Vui lòng thử lại.")
            } finally {
                isUploadingCard = false
                if (!isDestroyed && !isFinishing) {
                    binding.btnSave.isEnabled = true
                    binding.btnChangeAvatar.isEnabled = true
                    renderVerification()
                }
            }
        }
    }

    private fun clearErrors() {
        binding.tilFullName.error = null

        binding.tilPhone.error = null

        binding.tilUniversity.error = null

        binding.tilStudentCode.error = null
    }
}
