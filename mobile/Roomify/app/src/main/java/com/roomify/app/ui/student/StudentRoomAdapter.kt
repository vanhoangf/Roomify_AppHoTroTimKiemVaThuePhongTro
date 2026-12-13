package com.roomify.app.ui.student

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.roomify.app.R
import com.roomify.app.data.remote.dto.rooms.RoomCardResponse
import com.roomify.app.databinding.ItemStudentRoomBinding
import java.text.NumberFormat
import java.util.Locale

class StudentRoomAdapter(
    private val horizontal: Boolean = false,
    private val onRoomClick: (RoomCardResponse) -> Unit = {}
) : ListAdapter<
    RoomCardResponse,
        StudentRoomAdapter.RoomViewHolder
>(ROOM_DIFF) {
    // Chỉ màn hình tìm kiếm bật chức năng so sánh.
    var onCompareClick: ((RoomCardResponse) -> Unit)? = null
    private var comparisonIds: Set<Long> = emptySet()

    fun updateComparisonSelection(ids: Set<Long>) {
        val oldIds = comparisonIds
        comparisonIds = ids.toSet()
        currentList.forEachIndexed { index, room ->
            if ((room.roomId in oldIds) != (room.roomId in comparisonIds)) {
                notifyItemChanged(index)
            }
        }
    }

    private val currencyFormatter = NumberFormat.getCurrencyInstance(
        Locale.forLanguageTag("vi-VN")
    )

    inner class RoomViewHolder(private val binding: ItemStudentRoomBinding) : RecyclerView.ViewHolder(
        binding.root
    ) {
        fun bind(room: RoomCardResponse) {
            // TÊN PHÒNG

            binding.tvRoomTitle.text = room.title

            // GIÁ THUÊ

            binding.tvRoomPrice.text = "${currencyFormatter.format(room.rentPrice)}/tháng"

            // DIỆN TÍCH

            val area = room.areaM2
                .stripTrailingZeros()
                .toPlainString()

            binding.tvRoomArea.text = "$area m²"

            // SỨC CHỨA

            binding.tvRoomOccupants.text = "Tối đa ${room.maxOccupants} người"

            // ĐỊA CHỈ

            val address = listOf(
                room.addressLine,
                room.wardName,
                room.provinceName
            )
                .filter {
                    it.isNotBlank()
                }
                    .joinToString(", ")

            val distance = room.distanceKm?.takeIf { it.isFinite() && it >= 0 }
            val addressText = address.ifBlank { "Địa chỉ đang cập nhật" }
            binding.tvRoomAddress.text = if (distance != null) {
                val formatted = NumberFormat.getNumberInstance(Locale.forLanguageTag("vi-VN"))
                    .apply { maximumFractionDigits = 2 }.format(distance)
                "$formatted km · $addressText"
            } else addressText

            // TRẠNG THÁI

            val status = room.availabilityStatus
                .uppercase(Locale.ROOT)

            val statusText = when (status) {
                "AVAILABLE" ->
                    "Còn trống"

                "RESERVED" ->
                    "Đã giữ chỗ"

                "RENTED" ->
                    "Đã cho thuê"

                else ->
                    "Đang cập nhật"
            }

            val statusColor = when (status) {
                "AVAILABLE" ->
                    R.color.student_success

                "RESERVED" ->
                    R.color.student_warning

                "RENTED" ->
                    R.color.student_error

                else ->
                    R.color.student_text_muted
            }

            binding.tvRoomStatus.text = statusText

            binding.tvRoomStatus
                .setTextColor(
                    ContextCompat.getColor(
                        binding.root.context,
                        statusColor
                    )
                )

            // HÌNH ẢNH

            val imageUrl = room.thumbnailUrl
            ?.trim()
            ?.takeIf {
                it.startsWith(
                    "https://"
                )
            }

            binding.ivRoom
                .contentDescription = "Ảnh phòng ${room.title}"

            Glide.with(binding.ivRoom)
                .load(imageUrl)
                .placeholder(
                    R.drawable
                        .student_room_placeholder
                )
                    .error(
                        R.drawable
                            .student_room_placeholder
                    )
                        .centerCrop()
                        .into(binding.ivRoom)
            // Trạng thái chọn được gán lại mỗi lần tái sử dụng Room Card.
            val selected = room.roomId in comparisonIds
            binding.btnCompareRoom.visibility = if (onCompareClick != null)
                android.view.View.VISIBLE else android.view.View.GONE
            binding.btnCompareRoom.setImageResource(if (selected) R.drawable.student_ic_search_checked else R.drawable.student_ic_search_compare)
            binding.btnCompareRoom.contentDescription = if (selected) "Bỏ chọn ${room.title}" else "So sánh ${room.title}"
            androidx.appcompat.widget.TooltipCompat.setTooltipText(binding.btnCompareRoom, binding.btnCompareRoom.contentDescription)
            binding.root.strokeColor = ContextCompat.getColor(binding.root.context, if (selected) R.color.student_primary else R.color.student_border)
            binding.btnCompareRoom.isSelected = selected
            binding.btnCompareRoom.setOnClickListener { onCompareClick?.invoke(room) }
            binding.root.setOnClickListener {
                onRoomClick(room)
            }
        }
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): RoomViewHolder {
        val binding = ItemStudentRoomBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )

        // =====================================
        // HOME: CARD NGANG 288dp
        // SEARCH: GIỮ MATCH_PARENT
        // =====================================

        if (horizontal) {
            val density = parent.resources
                .displayMetrics
                .density

            val cardWidth = (288 * density)
                .toInt()

            val cardSpacing = (12 * density)
                .toInt()

            binding.root.layoutParams = RecyclerView.LayoutParams(
                cardWidth,
                ViewGroup.LayoutParams
                    .WRAP_CONTENT
            ).apply {
                marginEnd = cardSpacing
            }
        }

        return RoomViewHolder(binding)
    }

    override fun onBindViewHolder(
        holder: RoomViewHolder,
        position: Int
    ) {
        holder.bind(
            getItem(position)
        )
    }

    companion object {
        private val ROOM_DIFF = object: DiffUtil.ItemCallback<
            RoomCardResponse
        >() {
            override fun areItemsTheSame(
                oldItem: RoomCardResponse,
                newItem: RoomCardResponse
            ): Boolean {
                return oldItem.roomId ==
                    newItem.roomId
            }

            override fun areContentsTheSame(
                oldItem: RoomCardResponse,
                newItem: RoomCardResponse
            ): Boolean {
                return oldItem ==
                    newItem
            }
        }
    }
}
