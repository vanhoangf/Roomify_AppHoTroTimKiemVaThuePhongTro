package com.roomify.app.ui.student

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.content.res.ColorStateList
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.google.android.material.chip.Chip
import com.roomify.app.R
import com.roomify.app.data.remote.api.MessagingApi
import com.roomify.app.data.remote.api.RoomApi
import com.roomify.app.data.remote.api.StudentRoomContactApi
import com.roomify.app.data.remote.api.SavedRoomApi
import com.roomify.app.data.remote.common.ApiResult
import com.roomify.app.data.remote.dto.rooms.RoomDetailResponse
import com.roomify.app.data.remote.network.RetrofitClient
import com.roomify.app.data.repository.MessagingRepository
import com.roomify.app.data.repository.RoomRepository
import com.roomify.app.data.repository.StudentRoomContactRepository
import com.roomify.app.data.repository.SavedRoomRepository
import com.roomify.app.databinding.ActivityRoomDetailBinding
import com.roomify.app.ui.common.feedback.TitaniumFeedbackHelper
import com.roomify.app.ui.common.feedback.TitaniumDialogHelper
import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

class RoomDetailActivity : AppCompatActivity() {
    companion object {
        const val EXTRA_ROOM_ID = "extra_room_id"
    }

    private fun showSavedState(isSaved: Boolean) {
        binding.btnSaveRoom.apply {
            text = ""

            contentDescription = if (isSaved) {
                "Bỏ lưu phòng"
            } else {
                "Lưu phòng"
            }

            setIconResource(
                if (isSaved) {
                    R.drawable.student_ic_heart
                } else {
                    R.drawable.student_ic_heart_outline
                }
            )

            iconTint = ColorStateList.valueOf(
                ContextCompat.getColor(
                    this@RoomDetailActivity,
                    if (isSaved) {
                        R.color.student_primary
                    } else {
                        R.color.student_primary
                    }
                )
            )
        }
    }

    // 01. MỞ THƯ VIỆN ẢNH
    private fun openGallery() {
        if (
            currentImageUrls.isEmpty()
        ) {
            TitaniumFeedbackHelper.info(
                activity = this,
                message = "Phòng này chưa có ảnh."
            )

            return
        }

        val intent = Intent(
            this,
            RoomGalleryActivity::class.java
        )

        intent.putStringArrayListExtra(
            RoomGalleryActivity
                .EXTRA_IMAGE_URLS,
            ArrayList(currentImageUrls)
        )

        intent.putExtra(
            RoomGalleryActivity
                .EXTRA_START_POSITION,
            0
        )

        startActivity(intent)
    }

    private lateinit var binding: ActivityRoomDetailBinding
    private lateinit var roomRepository: RoomRepository
    private lateinit var contactRepository: StudentRoomContactRepository
    private var isLoadingContact = false
    private lateinit var savedRoomRepository: SavedRoomRepository
    private var isRoomSaved = false
    private var isSavingRoom = false
    private var roomId = -1L
    private var currentRoom: RoomDetailResponse? = null
    private var currentImageUrls: List<String> = emptyList()

    private val moneyFormatter = NumberFormat.getCurrencyInstance(
        Locale.forLanguageTag("vi-VN")
    )

    // 02. VÙNG HIỂN THỊ AN TOÀN

    private fun setupWindowInsets() {
        val root = binding.roomDetailRoot

        val left = root.paddingLeft

        val top = root.paddingTop

        val right = root.paddingRight

        val bottom = root.paddingBottom

        ViewCompat
            .setOnApplyWindowInsetsListener(root) { view, insets ->
                val bars = insets.getInsets(
                    WindowInsetsCompat
                        .Type.systemBars()
                )

                view.setPadding(
                    left + bars.left,
                    top + bars.top,
                    right + bars.right,
                    bottom + bars.bottom
                )

                insets
            }
    }

    // 03. KHỞI TẠO REPOSITORY

    private lateinit var messagingRepository: MessagingRepository
    private fun setupRepository() {
        messagingRepository = MessagingRepository(
            RetrofitClient.createService(MessagingApi::class.java)
        )

        RetrofitClient.initialize(applicationContext)

        val api = RetrofitClient.createService(RoomApi::class.java)

        roomRepository = RoomRepository(api)
        contactRepository = StudentRoomContactRepository(
            RetrofitClient.createService(StudentRoomContactApi::class.java)
        )

        savedRoomRepository = SavedRoomRepository(
            RetrofitClient.createService(SavedRoomApi::class.java)
        )
    }

    // 04. XỬ LÝ SỰ KIỆN

    private fun openViewingAppointment() {
        val room = currentRoom
            ?: return

        if (
            !room.availabilityStatus.equals(
                "AVAILABLE",
                ignoreCase = true
            )
        ) {
            return
        }

        val intent = Intent(
            this,
            ViewingAppointmentActivity::class.java
        )

        intent.putExtra(
            ViewingAppointmentActivity
                .EXTRA_ROOM_ID,
            room.roomId
        )

        intent.putExtra(
            ViewingAppointmentActivity
                .EXTRA_ROOM_TITLE,
            room.title
        )

        intent.putExtra(
            ViewingAppointmentActivity
                .EXTRA_PROPERTY_NAME,
            room.propertyName
        )

        startActivity(intent)
    }

    private fun openRentalRequest() {
        val room = currentRoom
            ?: return

        if (
            !room.availabilityStatus.equals(
                "AVAILABLE",
                ignoreCase = true
            )
        ) {
            return
        }

        val intent = android.content.Intent(
            this,
            RentalRequestActivity::class.java
        )

        intent.putExtra(
            RentalRequestActivity.EXTRA_ROOM_ID,
            room.roomId
        )

        intent.putExtra(
            RentalRequestActivity.EXTRA_ROOM_TITLE,
            room.title
        )

        intent.putExtra(
            RentalRequestActivity.EXTRA_PROPERTY_NAME,
            room.propertyName
        )

        startActivity(intent)
    }

    private fun openConversation() {
        val room = currentRoom
            ?: return

        binding.btnMessage.isEnabled = false

        lifecycleScope.launch {
            try {
                when (
                    val result = messagingRepository
                        .getOrCreateConversation(room.roomId)
                ) {
                    is ApiResult.Success -> {
                        val conversation = result.data
                            ?: return@launch

                        startActivity(
                            Intent(
                                this@RoomDetailActivity,
                                ChatActivity::class.java
                            ).apply {
                                putExtra(
                                    ChatActivity.EXTRA_CONVERSATION_ID,
                                    conversation.conversationId
                                )
                            }
                        )
                    }

                    is ApiResult.Error -> {
                        TitaniumFeedbackHelper.error(
                            activity = this@RoomDetailActivity,
                            message = result.exception.message
                        )
                    }

                    ApiResult.Loading ->
                        Unit
                }

            } finally {
                binding.btnMessage.isEnabled = true
            }
        }
    }

    // Liên hệ chủ trọ: lấy số đã được cho phép chia sẻ từ API Student.
    private fun requestLandlordContact() {
        val room = currentRoom ?: return
        if (isLoadingContact) return

        isLoadingContact = true
        binding.btnCall.isEnabled = false

        lifecycleScope.launch {
            try {
                when (val result = contactRepository.getContact(room.roomId)) {
                    is ApiResult.Success -> {
                        val phone = result.data?.phone?.trim()
                        if (phone == null || !Regex("[+]?[0-9]{8,15}").matches(phone)) {
                            TitaniumFeedbackHelper.info(
                                activity = this@RoomDetailActivity,
                                message = "Chủ trọ chưa cung cấp số liên hệ. Bạn có thể nhắn tin."
                            )
                        } else if (currentRoom?.roomId == room.roomId) {
                            TitaniumDialogHelper.confirm(
                                activity = this@RoomDetailActivity,
                                title = "Gọi điện cho chủ trọ?",
                                message = "Bạn muốn liên hệ chủ trọ của ${room.propertyName}?\n\nSố điện thoại: $phone",
                                confirmLabel = "GỌI ĐIỆN",
                                cancelLabel = "QUAY LẠI",
                                type = TitaniumFeedbackHelper.Type.INFORMATION,
                                onConfirm = { openLandlordDialer(phone) }
                            )
                        }
                    }
                    is ApiResult.Error -> TitaniumFeedbackHelper.error(
                        activity = this@RoomDetailActivity,
                        message = "Không thể tải số liên hệ. Vui lòng thử lại hoặc nhắn tin."
                    )
                    ApiResult.Loading -> Unit
                }
            } finally {
                isLoadingContact = false
                binding.btnCall.isEnabled = currentRoom != null
            }
        }
    }

    // ACTION_DIAL chỉ mở trình quay số, không tự thực hiện cuộc gọi.
    private fun openLandlordDialer(phone: String) {
        try {
            startActivity(Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", phone, null)))
        } catch (_: ActivityNotFoundException) {
            TitaniumFeedbackHelper.warning(
                activity = this,
                message = "Thiết bị không có ứng dụng gọi điện."
            )
        } catch (_: SecurityException) {
            TitaniumFeedbackHelper.warning(
                activity = this,
                message = "Không thể mở ứng dụng gọi điện trên thiết bị này."
            )
        }
    }

    private fun setupListeners() {
        binding.btnReportRoom.isEnabled = false
        binding.btnReportRoom.setOnClickListener {
            currentRoom?.let { room ->
                StudentReportDialog.show(this, room.roomId, room.title)
            }
        }

        binding.btnCall.isEnabled = false
        binding.btnCall.setOnClickListener { requestLandlordContact() }

        binding.btnMessage
            .setOnClickListener {
                openConversation()
            }

        binding.btnSaveRoom
            .setOnClickListener {
                toggleSavedRoom()
            }

        binding.btnRentalRequest
            .setOnClickListener {
                openRentalRequest()
            }
        binding.btnViewingAppointment
            .setOnClickListener {
                openViewingAppointment()
            }

        binding.btnBack
            .setOnClickListener {
                finish()
            }

        binding.btnRetry
            .setOnClickListener {
                loadRoomDetail()
            }

        binding.ivRoomImage
            .setOnClickListener {
                openGallery()
            }

        binding.tvImageCount
            .setOnClickListener {
                openGallery()
            }
    }

    // 05. TẢI CHI TIẾT PHÒNG

    private fun loadRoomDetail() {
        showLoading()

        lifecycleScope.launch {
            try {
                when (
                    val result = roomRepository
                        .getRoomDetail(roomId)
                ) {
                    is ApiResult.Success -> {
                        val room = result.data

                        if (room == null) {
                            showError("Không tìm thấy thông tin phòng.")

                        } else {
                            showRoom(room)
                        }
                    }

                    is ApiResult.Error -> {
                        showError(
                            "Không thể tải chi tiết phòng.\n" +
                            "Vui lòng thử lại."
                        )
                    }

                    ApiResult.Loading -> Unit
                }

            } catch (e: CancellationException) {
                throw e

            } catch (_: Exception) {
                showError("Đã xảy ra lỗi khi tải chi tiết phòng.")
            }
        }
    }

    // 06. HIỂN THỊ THÔNG TIN PHÒNG

    private fun checkSavedState() {
        lifecycleScope.launch {
            when (
                val result = savedRoomRepository
                    .getSavedRooms()
            ) {
                is ApiResult.Success -> {
                    isRoomSaved = result.data
                        .orEmpty()
                        .any {
                            it.roomId ==
                                roomId
                        }

                    updateSaveButton()
                }

                is ApiResult.Error -> {
                    isRoomSaved = false

                    updateSaveButton()
                }

                ApiResult.Loading ->
                    Unit
            }
        }
    }

    private fun toggleSavedRoom() {
        if (isSavingRoom) {
            return
        }

        val room = currentRoom
            ?: return

        isSavingRoom = true

        binding.btnSaveRoom
            .isEnabled = false

        lifecycleScope.launch {
            try {
                if (isRoomSaved) {
                    when (
                        val result = savedRoomRepository
                            .deleteSavedRoom(room.roomId)
                    ) {
                        is ApiResult.Success -> {
                            isRoomSaved = false

                            TitaniumFeedbackHelper.success(
                                activity = this@RoomDetailActivity,
                                message = "Đã bỏ lưu phòng."
                            )
                        }

                        is ApiResult.Error -> {
                            TitaniumFeedbackHelper.error(
                                activity = this@RoomDetailActivity,
                                message = result.exception.message
                            )
                        }

                        ApiResult.Loading ->
                            Unit
                    }

                } else {
                    when (
                        val result = savedRoomRepository
                            .saveRoom(room.roomId)
                    ) {
                        is ApiResult.Success -> {
                            isRoomSaved = true

                            TitaniumFeedbackHelper.success(
                                activity = this@RoomDetailActivity,
                                message = "Đã lưu phòng."
                            )
                        }

                        is ApiResult.Error -> {
                            TitaniumFeedbackHelper.error(
                                activity = this@RoomDetailActivity,
                                message = result.exception.message
                            )
                        }

                        ApiResult.Loading ->
                            Unit
                    }
                }

            } finally {
                isSavingRoom = false

                updateSaveButton()
            }
        }
    }

    private fun updateSaveButton() {
        binding.btnSaveRoom
            .isEnabled = !isSavingRoom

        showSavedState(isRoomSaved)
    }

    private fun showRoom(room: RoomDetailResponse) {
        currentRoom = room
        binding.btnReportRoom.isEnabled = true

        binding.progressDetail
            .isVisible = false

        binding.errorContainer
            .isVisible = false

        binding.scrollContent
            .isVisible = true

        // HÌNH ẢNH

        currentImageUrls = room.images
            .mapNotNull { image ->
                val url = image.imageUrl
                    .trim()

                url.takeIf {
                    it.startsWith(
                        "https://"
                    ) ||
                        it.startsWith(
                            "http://"
                        )
                }
            }

        val primaryImage = currentImageUrls
            .firstOrNull()

        Glide.with(binding.ivRoomImage)
            .load(primaryImage)
            .placeholder(R.drawable.student_room_placeholder)
            .error(R.drawable.student_room_placeholder)
            .centerCrop()
            .into(binding.ivRoomImage)

        binding.tvImageCount.text = when (currentImageUrls.size) {
            0 ->
                "Chưa có ảnh"

            1 ->
                "1 ảnh"

            else ->
                "${currentImageUrls.size} ảnh"
        }

        // NỘI DUNG CHÍNH

        binding.tvRoomTitle.text = room.title

        binding.tvRoomPrice.text = "${formatMoney(room.rentPrice)}/tháng"

        binding.tvAddress.text = listOf(
            room.addressLine,
            room.wardName,
            room.provinceName
        )
            .filter {
                it.isNotBlank()
            }
                .joinToString(
                    ", "
                )

        showStatus(room.availabilityStatus)

        // THÔNG TIN TÓM TẮT

        binding.tvArea.text = "${room.areaM2
            .stripTrailingZeros()
            .toPlainString()} m²"

        binding.tvOccupants.text = "${room.maxOccupants} người"

        binding.tvPropertyType.text = room.propertyTypeName

        // MÔ TẢ

        binding.tvDescription.text = room.description
        ?.trim()
        ?.takeIf {
            it.isNotBlank()
        }
            ?: "Chủ trọ chưa thêm mô tả cho phòng này."

        // CHI PHÍ

        binding.tvDeposit.text = formatMoneyOrUpdating(room.depositAmount)

        binding.tvElectricity.text = formatMoneyOrUpdating(room.electricityPrice)

        binding.tvWater.text = formatMoneyOrUpdating(room.waterPrice)

        binding.tvInternet.text = formatMoneyOrUpdating(room.internetPrice)

        binding.tvServiceFee.text = formatMoneyOrUpdating(room.serviceFee)

        binding.tvParkingFee.text = formatMoneyOrUpdating(room.parkingFee)

        // TIỆN ÍCH

        showAmenities(room)

        // KHU TRỌ

        binding.tvPropertyName.text = room.propertyName

        binding.tvPropertyDescription.text = room.propertyDescription
        ?.trim()
        ?.takeIf {
            it.isNotBlank()
        }
            ?: "Chưa có mô tả khu trọ."

        binding.tvVerified.text = if (room.landlordIsVerified) {
            "✓ Chủ trọ đã được xác minh"

        } else {
            "Chủ trọ chưa được xác minh"
        }

        binding.tvVerified
            .setTextColor(
                ContextCompat.getColor(
                    this,
                    if (room.landlordIsVerified) {
                        R.color.student_success
                    } else {
                        R.color.student_text_muted
                    }
                )
            )

        binding.tvViewCount.text = "${room.viewCount} lượt xem"

        /*
         * CTA nghiệp vụ sẽ nối ở bước riêng.
         * Không bật button giả khi chưa có workflow.
         */

        binding.btnCall.isEnabled = !isLoadingContact

        binding.btnMessage.isEnabled = true

        binding.btnViewingAppointment
            .isEnabled = room.availabilityStatus.equals(
                "AVAILABLE",
                ignoreCase = true
            )

        binding.btnRentalRequest
            .isEnabled = room.availabilityStatus.equals(
                "AVAILABLE",
                ignoreCase = true
            )
        checkSavedState()
    }

    // 07. TRẠNG THÁI

    private fun showStatus(status: String) {
        val normalized = status.uppercase(Locale.ROOT)

        val text = when (normalized) {
            "AVAILABLE" ->
                "Còn trống"

            "RESERVED" ->
                "Đã giữ chỗ"

            "RENTED" ->
                "Đã cho thuê"

            else ->
                "Đang cập nhật"
        }

        val color = when (normalized) {
            "AVAILABLE" ->
                R.color.student_success

            "RENTED" ->
                R.color.student_error

            else ->
                R.color.student_text_muted
        }

        binding.chipRoomStatus.text = text

        binding.chipRoomStatus
            .setTextColor(
                ContextCompat.getColor(
                    this,
                    color
                )
            )
    }

    // 08. TIỆN ÍCH

    private fun showAmenities(room: RoomDetailResponse) {
        binding.chipGroupAmenities
            .removeAllViews()

        if (
            room.amenities.isEmpty()
        ) {
            val chip = Chip(this).apply {
                setTextColor(ContextCompat.getColor(this@RoomDetailActivity, R.color.student_text_primary))
                setChipBackgroundColorResource(R.color.student_surface_elevated)

                id = View.generateViewId()

                text = "Chưa cập nhật tiện ích"

                isCheckable = false

                isClickable = false
            }

            binding.chipGroupAmenities
                .addView(chip)

            return
        }

        room.amenities
            .forEach { amenity ->
                val chip = Chip(this).apply {
                    setTextColor(ContextCompat.getColor(this@RoomDetailActivity, R.color.student_text_primary))
                    setChipBackgroundColorResource(R.color.student_surface_elevated)

                    id = View.generateViewId()

                    text = amenity.amenityName

                    isCheckable = false

                    isClickable = false

                    setChipBackgroundColorResource(R.color.student_surface_elevated)
                }

                binding.chipGroupAmenities
                    .addView(chip)
            }
    }

    // 09. ĐỊNH DẠNG TIỀN

    private fun formatMoney(value: BigDecimal): String {
        return moneyFormatter
            .format(value)
    }

    private fun formatMoneyOrUpdating(value: BigDecimal?): String {
        return value?.let {
            moneyFormatter
                .format(it)

        } ?: "Chưa cập nhật"
    }

    // 10. TRẠNG THÁI GIAO DIỆN

    private fun showLoading() {
        binding.btnReportRoom.isEnabled = false

        binding.progressDetail
            .isVisible = true

        binding.scrollContent
            .isVisible = false

        binding.errorContainer
            .isVisible = false
    }

    private fun showError(message: String) {
        binding.btnReportRoom.isEnabled = false

        binding.progressDetail
            .isVisible = false

        binding.scrollContent
            .isVisible = false

        binding.errorContainer
            .isVisible = true

        binding.tvError.text = message
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        setTheme(R.style.Theme_Roomify_Student)
        super.onCreate(savedInstanceState)

        binding = ActivityRoomDetailBinding
            .inflate(layoutInflater)

        setContentView(binding.root)

        setupWindowInsets()
        setupRepository()
        setupListeners()

        roomId = intent.getLongExtra(
            EXTRA_ROOM_ID,
            -1L
        )

        if (roomId <= 0) {
            showError("Không tìm thấy phòng.")

            return
        }

        loadRoomDetail()
    }
}
