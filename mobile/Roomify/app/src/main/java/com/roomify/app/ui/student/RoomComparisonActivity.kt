package com.roomify.app.ui.student

import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import androidx.appcompat.widget.TooltipCompat
import com.roomify.app.R
import com.roomify.app.data.remote.api.RoomApi
import com.roomify.app.data.remote.common.ApiResult
import com.roomify.app.data.remote.dto.rooms.RoomDetailResponse
import com.roomify.app.data.remote.network.RetrofitClient
import com.roomify.app.data.repository.RoomRepository
import com.roomify.app.databinding.ActivityRoomComparisonBinding
import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** So sánh tối đa ba phòng, không lưu lịch sử và không thêm API. */
class RoomComparisonActivity : AppCompatActivity() {
    companion object {
        const val EXTRA_ROOM_IDS = "comparison_room_ids"
    }

    private lateinit var binding: ActivityRoomComparisonBinding
    private lateinit var repository: RoomRepository
    private val roomIds = mutableListOf<Long>()
    private val details = mutableMapOf<Long, RoomDetailResponse>()
    private val failedIds = mutableSetOf<Long>()
    private var loadJob: Job? = null
    private val money = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("vi-VN"))

    override fun onCreate(savedInstanceState: Bundle?) {
        setTheme(R.style.Theme_Roomify_Student)
        super.onCreate(savedInstanceState)
        binding = ActivityRoomComparisonBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }
        roomIds.addAll((savedInstanceState?.getLongArray(EXTRA_ROOM_IDS)
            ?: intent.getLongArrayExtra(EXTRA_ROOM_IDS))
            ?.filter { it > 0 }?.distinct()?.take(3).orEmpty())
        RetrofitClient.initialize(applicationContext)
        repository = RoomRepository(RetrofitClient.createService(RoomApi::class.java))
        binding.btnBackComparison.setOnClickListener { finish() }
        binding.btnAddComparison.setOnClickListener { finish() }
        binding.btnRetryComparison.setOnClickListener { loadRooms() }
        publishSelection()
        loadRooms()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putLongArray(EXTRA_ROOM_IDS, roomIds.toLongArray())
    }

    // Trả danh sách ID về màn hình tìm kiếm khi quay lại hoặc xóa phòng.
    private fun publishSelection() {
        setResult(RESULT_OK, Intent().putExtra(EXTRA_ROOM_IDS, roomIds.toLongArray()))
    }

    private fun loadRooms() {
        loadJob?.cancel()
        failedIds.clear()
        binding.progressComparison.isVisible = true
        renderTable()
        loadJob = lifecycleScope.launch {
            try {
                // Chỉ tối đa ba yêu cầu API chi tiết; không cần tải lại phòng đã có.
                for (id in roomIds.toList()) {
                    if (id in details) continue
                    try {
                        when (val result = repository.getRoomDetail(id)) {
                            is ApiResult.Success -> {
                                val detail = result.data
                                if (detail != null) details[id] = detail else failedIds.add(id)
                            }
                            else -> failedIds.add(id)
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        failedIds.add(id)
                    }
                }
            } finally {
                // Không cập nhật View của Activity đã bị hủy.
                if (!isFinishing && !isDestroyed) {
                    binding.progressComparison.isVisible = false
                    renderTable()
                }
            }
        }
    }

    private fun removeRoom(id: Long) {
        roomIds.remove(id)
        details.remove(id)
        failedIds.remove(id)
        publishSelection()
        renderTable()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
    private fun price(value: BigDecimal?): String = value?.let { money.format(it) } ?: "Chưa cập nhật"
    private fun text(value: String, heading: Boolean = false): TextView = TextView(this).apply {
        setTextAppearance(if (heading) R.style.TextAppearance_Student_CardTitle else R.style.TextAppearance_Student_Body)
        text = value
        setPadding(dp(10), dp(10), dp(10), dp(10))
        textSize = if (heading) 13f else 14f
        setLineSpacing(dp(3).toFloat(), 1f)
        gravity = Gravity.CENTER_VERTICAL
    }

    private fun newRow(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.TOP
        isBaselineAligned = false
        binding.comparisonTable.addView(this, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = dp(4) })
    }

    private fun cell(row: LinearLayout, width: Int, view: android.view.View) {
        row.addView(view, LinearLayout.LayoutParams(dp(width), ViewGroup.LayoutParams.MATCH_PARENT)
            .apply { marginEnd = dp(4) })
    }

    private val labelWidth = 96
    private val columnWidth: Int
        get() = maxOf(128, ((resources.displayMetrics.widthPixels / resources.displayMetrics.density).toInt() - 24 - labelWidth - 12) / 2)

    private fun section(label: String) {
        val heading = text(label, true).apply {
            setTextColor(ContextCompat.getColor(context, R.color.student_primary))
            setBackgroundColor(ContextCompat.getColor(context, R.color.student_surface))
        }
        binding.comparisonTable.addView(heading, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(12); bottomMargin = dp(4) })
    }

    // Nút icon nhỏ gọn, vẫn có vùng chạm 48dp và mô tả chức năng.
    private fun iconAction(icon: Int, label: String, tint: Int, onClick: () -> Unit): ImageButton = ImageButton(this).apply {
        layoutParams = LinearLayout.LayoutParams(dp(48), dp(48)).apply {
            marginStart = dp(2)
            marginEnd = dp(2)
        }
        setBackgroundResource(R.drawable.student_bg_header_action_ripple)
        setImageResource(icon)
        imageTintList = android.content.res.ColorStateList.valueOf(ContextCompat.getColor(context, tint))
        scaleType = ImageView.ScaleType.CENTER_INSIDE
        setPadding(dp(12), dp(12), dp(12), dp(12))
        contentDescription = label
        TooltipCompat.setTooltipText(this, label)
        setOnClickListener { onClick() }
    }

    // Mỗi tiêu chí nằm trên một hàng, cuộn ngang nếu ba cột không vừa màn hình.
    private fun renderTable() {
        binding.comparisonTable.removeAllViews()
        binding.tvComparisonCount.text = "ROOM COMPARISON · ${roomIds.size}/3 phòng"
        binding.btnAddComparison.text = if (roomIds.size < 3) "Thêm phòng (${roomIds.size}/3)" else "Quay lại tìm kiếm"
        binding.btnRetryComparison.isVisible = failedIds.isNotEmpty() && !binding.progressComparison.isVisible
        if (roomIds.isEmpty()) {
            binding.comparisonTable.addView(text("Hãy quay lại tìm kiếm và chọn ít nhất 2 phòng."))
            return
        }
        val header = newRow()
        cell(header, labelWidth, text("PHÒNG", true))
        roomIds.forEach { id ->
            val room = details[id]
            val column = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setBackgroundColor(ContextCompat.getColor(context, R.color.student_surface))
            }
            column.addView(text(room?.title ?: if (id in failedIds) "Không tải được phòng #$id" else "Đang tải phòng #$id", true).apply {
                minLines = 2
                maxLines = 2
                gravity = Gravity.CENTER
                setPadding(dp(8), dp(8), dp(8), dp(4))
                ellipsize = android.text.TextUtils.TruncateAt.END
            })
            // Chỉ hiển thị tên phòng và hai nút thao tác, không dùng ảnh.
            column.addView(LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
                )
                addView(iconAction(R.drawable.student_ic_compare_detail, "Xem chi tiết phòng", R.color.student_primary) {
                    startActivity(Intent(this@RoomComparisonActivity, RoomDetailActivity::class.java)
                        .putExtra(RoomDetailActivity.EXTRA_ROOM_ID, id))
                }.apply { isEnabled = room != null; alpha = if (isEnabled) 1f else 0.4f })
                addView(iconAction(R.drawable.student_ic_compare_remove, "Xóa phòng khỏi so sánh", R.color.student_error) {
                    removeRoom(id)
                }.apply { isEnabled = !binding.progressComparison.isVisible; alpha = if (isEnabled) 1f else 0.4f })
            })
            cell(header, columnWidth, column)
        }
        section("01 / THÔNG TIN CHÍNH")
        addRow("Giá thuê / tháng") { price(it.rentPrice) }
        addRow("Diện tích") { "${it.areaM2.stripTrailingZeros().toPlainString()} m²" }
        addRow("Tiền cọc") { price(it.depositAmount) }
        addRow("Sức chứa") { "${it.maxOccupants} người" }
        section("02 / CHI PHÍ")
        addRow("Điện") { price(it.electricityPrice) }
        addRow("Nước") { price(it.waterPrice) }
        addRow("Internet") { price(it.internetPrice) }
        addRow("Phí dịch vụ") { price(it.serviceFee) }
        addRow("Phí gửi xe") { price(it.parkingFee) }
        section("03 / VỊ TRÍ & TRẠNG THÁI")
        addRow("Loại khu trọ") { it.propertyTypeName }
        addRow("Địa chỉ") { listOf(it.addressLine, it.wardName, it.provinceName).filter { part -> part.isNotBlank() }.joinToString(", ") }
        addRow("Trạng thái") { when (it.availabilityStatus) {
            "AVAILABLE" -> "Còn trống"
            "RESERVED" -> "Đã giữ chỗ"
            "RENTED" -> "Đã cho thuê"
            else -> "Đang cập nhật"
        } }
        section("04 / TIỆN ÍCH")
        val amenities = roomIds.flatMap { details[it]?.amenities.orEmpty() }
            .distinctBy { it.amenityId }.sortedBy { it.amenityName }
        if (amenities.isEmpty()) {
            addRow("Tiện ích") { "Chưa có thông tin" }
        } else {
            amenities.forEach { amenity ->
                addRow(amenity.amenityName) { room ->
                    if (room.amenities.any { it.amenityId == amenity.amenityId }) "✓ Có" else "—"
                }
            }
        }
    }

    private fun addRow(label: String, value: (RoomDetailResponse) -> String) {
        val row = newRow()
        cell(row, labelWidth, text(label, true).apply {
            setTextColor(ContextCompat.getColor(context, R.color.student_text_secondary))
        })
        roomIds.forEach { id ->
            cell(row, columnWidth, text(details[id]?.let(value) ?: "—").apply {
                if (label == "Giá thuê / tháng") {
                    setTextColor(ContextCompat.getColor(context, R.color.student_primary))
                    setTypeface(typeface, android.graphics.Typeface.BOLD)
                }
                setBackgroundColor(ContextCompat.getColor(context, R.color.student_surface))
            })
        }
    }
}

