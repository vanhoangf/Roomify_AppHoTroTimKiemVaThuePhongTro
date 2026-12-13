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
import com.roomify.app.databinding.ItemStudentHomeRoomBinding
import java.text.NumberFormat
import java.util.Locale

/** Adapter riêng cho Trang chủ Student. */
class StudentHomeRoomAdapter(
    private val onRoomClick: (RoomCardResponse) -> Unit,
    private val onFavoriteClick: (Long) -> Unit
) : ListAdapter<RoomCardResponse, StudentHomeRoomAdapter.Holder>(DIFF) {
    private val currency = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("vi-VN"))
    private var savedIds: Set<Long>? = null
    private var busyIds: Set<Long> = emptySet()

    // 01. CẬP NHẬT TRẠNG THÁI YÊU THÍCH

    fun updateFavorites(ids: Set<Long>?, busy: Set<Long>) {
        if (savedIds == ids && busyIds == busy) return
        savedIds = ids?.toSet()
        busyIds = busy.toSet()
        notifyItemRangeChanged(0, itemCount, FAVORITE_PAYLOAD)
    }

    // 02. HIỂN THỊ THÔNG TIN PHÒNG

    inner class Holder(
        private val binding: ItemStudentHomeRoomBinding
    ) : RecyclerView.ViewHolder(binding.root) {
        fun bind(room: RoomCardResponse) {
            binding.tvRoomTitle.text = room.title

            binding.tvRoomPrice.text = currency.format(room.rentPrice)

            binding.tvRoomAddress.text = listOf(
                room.addressLine,
                room.wardName,
                room.provinceName
            )
                .filter { it.isNotBlank() }
                .joinToString(", ")
                .ifBlank { "Địa chỉ đang cập nhật" }

            binding.tvRoomArea.text = "${room.areaM2.stripTrailingZeros().toPlainString()} m²"

            binding.tvRoomOccupants.text = "${room.maxOccupants} người"

            val (statusText, colorRes) = when (room.availabilityStatus.uppercase(Locale.ROOT)) {
                "AVAILABLE" -> "● CÒN TRỐNG" to R.color.student_success
                "RESERVED" -> "● ĐÃ GIỮ CHỖ" to R.color.student_warning
                "RENTED" -> "● ĐÃ CHO THUÊ" to R.color.student_error
                else -> "● ĐANG CẬP NHẬT" to R.color.student_text_muted
            }

            binding.tvRoomStatus.text = statusText
            binding.tvRoomStatus.setTextColor(
                ContextCompat.getColor(binding.root.context, colorRes)
            )

            val imageUrl = room.thumbnailUrl
            ?.trim()
            ?.takeIf { it.startsWith("https://") }

            binding.ivRoom.contentDescription = "Ảnh phòng ${room.title}"

            Glide.with(binding.ivRoom)
                .load(imageUrl)
                .placeholder(R.drawable.student_room_placeholder)
                .error(R.drawable.student_room_placeholder)
                .centerCrop()
                .into(binding.ivRoom)

            binding.root.setOnClickListener {
                onRoomClick(room)
            }

            bindFavorite(room)
        }

        fun bindFavorite(room: RoomCardResponse) {
            val known = savedIds != null
            val saved = savedIds?.contains(room.roomId) == true

            binding.btnFavorite.setImageResource(
                if (saved) {
                    R.drawable.student_ic_heart
                } else {
                    R.drawable.student_ic_heart_outline
                }
            )

            binding.btnFavorite.imageTintList = ContextCompat.getColorStateList(
                binding.root.context,
                if (saved) R.color.student_primary
                else R.color.student_icon_tint
            )

            binding.btnFavorite.isEnabled = known && room.roomId !in busyIds

            binding.btnFavorite.contentDescription = when {
                !known -> "Chưa tải được trạng thái yêu thích"
                saved -> "Bỏ lưu ${room.title}"
                else -> "Lưu ${room.title}"
            }

            binding.btnFavorite.setOnClickListener {
                onFavoriteClick(room.roomId)
            }
        }
    }

    // 03. KHỞI TẠO VIEW HOLDER

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): Holder {
        val binding = ItemStudentHomeRoomBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        // Chừa một phần thẻ kế tiếp để gợi ý vuốt ngang.
        val density = parent.resources.displayMetrics.density
        val availableWidth = (parent.width - parent.paddingLeft - parent.paddingRight)
            .takeIf { it > 0 }
            ?: (parent.resources.displayMetrics.widthPixels - (32 * density).toInt())
        binding.root.layoutParams = RecyclerView.LayoutParams(
            (availableWidth * 0.82f).toInt().coerceAtMost((320 * density).toInt()),
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply {
            marginEnd = (12 * density).toInt()
            topMargin = (8 * density).toInt()
        }
        return Holder(binding)
    }

    override fun onBindViewHolder(
        holder: Holder,
        position: Int
    ) {
        holder.bind(getItem(position))
    }

    override fun onBindViewHolder(
        holder: Holder,
        position: Int,
        payloads: MutableList<Any>
    ) {
        if (
            payloads.isNotEmpty() &&
                payloads.all { it == FAVORITE_PAYLOAD }
        ) {
            holder.bindFavorite(getItem(position))
        } else {
            super.onBindViewHolder(holder, position, payloads)
        }
    }

    // 04. SO SÁNH DỮ LIỆU

    companion object {
        private const val FAVORITE_PAYLOAD = "favorite"

        private val DIFF = object : DiffUtil.ItemCallback<RoomCardResponse>() {
            override fun areItemsTheSame(
                oldItem: RoomCardResponse,
                newItem: RoomCardResponse
            ): Boolean {
                return oldItem.roomId == newItem.roomId
            }

            override fun areContentsTheSame(
                oldItem: RoomCardResponse,
                newItem: RoomCardResponse
            ): Boolean {
                return oldItem == newItem
            }
        }
    }
}
