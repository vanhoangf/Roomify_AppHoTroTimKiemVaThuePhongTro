package com.roomify.app.ui.landlord.notification

import android.graphics.Typeface
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.roomify.app.data.remote.dto.notifications.NotificationResponse
import com.roomify.app.databinding.ItemLandlordNotificationBinding
import java.time.Instant
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

class LandlordNotificationsAdapter(
    private val onClick:
        (NotificationResponse) -> Unit
) : ListAdapter<
        NotificationResponse,
        LandlordNotificationsAdapter.ViewHolder
        >(DIFF) {

    private val zone =
        ZoneId.of("Asia/Ho_Chi_Minh")

    inner class ViewHolder(
        private val binding:
        ItemLandlordNotificationBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        // Ánh xạ dữ liệu vào giao diện từng phần tử.
        fun bind(
            item: NotificationResponse
        ) {

            binding.tvTitle.text = item.title

            binding.tvMessage.text = item.message

            binding.tvTime.text = formatDateTime(item.createdAt)

            binding.chipUnread.visibility =
                if (item.isRead) {
                    View.GONE
                } else {
                    View.VISIBLE
                }

            binding.tvTitle.setTypeface(
                binding.tvTitle.typeface,
                if (item.isRead) {
                    Typeface.NORMAL
                } else {
                    Typeface.BOLD
                }
            )

            binding.root
                .setOnClickListener {

                    onClick(item)
                }
        }
    }

    private fun formatDateTime(value: String): String {
        val formatter =
            DateTimeFormatter.ofPattern(
                "dd/MM/yyyy • HH:mm"
            )

        return runCatching {

            Instant.parse(value)
                .atZone(zone)
                .format(formatter)

        }.recoverCatching {

            OffsetDateTime.parse(value)
                .atZoneSameInstant(zone)
                .format(formatter)

        }.recoverCatching {

            LocalDateTime.parse(value)
                .atZone(ZoneId.of("UTC"))
                .withZoneSameInstant(zone)
                .format(formatter)

        }.getOrElse {

            value
        }
    }

    // 01. Vòng đời và khởi tạo giao diện
    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): ViewHolder {

        return ViewHolder(
            ItemLandlordNotificationBinding.inflate(
                LayoutInflater.from(parent.context),
                parent,
                false
            )
        )
    }

    override fun onBindViewHolder(
        holder: ViewHolder,
        position: Int
    ) {

        holder.bind(
            getItem(position)
        )
    }

    companion object {

        private val DIFF =
            object :
                DiffUtil.ItemCallback<
                        NotificationResponse
                        >() {

                override fun areItemsTheSame(
                    oldItem: NotificationResponse,
                    newItem: NotificationResponse
                ) =
                    oldItem.notificationId ==
                            newItem.notificationId

                override fun areContentsTheSame(
                    oldItem: NotificationResponse,
                    newItem: NotificationResponse
                ) =
                    oldItem == newItem
            }
    }
}
