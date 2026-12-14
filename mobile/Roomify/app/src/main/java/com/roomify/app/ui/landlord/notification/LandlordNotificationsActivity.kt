package com.roomify.app.ui.landlord.notification

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.roomify.app.R
import com.roomify.app.data.remote.api.NotificationApi
import com.roomify.app.data.remote.common.ApiResult
import com.roomify.app.data.remote.dto.notifications.NotificationResponse
import com.roomify.app.data.remote.network.RetrofitClient
import com.roomify.app.data.repository.NotificationRepository
import com.roomify.app.databinding.ActivityLandlordNotificationsBinding
import com.roomify.app.ui.common.feedback.TitaniumFeedbackHelper
import com.roomify.app.ui.landlord.message.LandlordChatActivity
import kotlinx.coroutines.launch
import java.util.Locale

/** Thông báo của tài khoản Landlord: dùng nguyên API/Repository đang có. */
class LandlordNotificationsActivity : AppCompatActivity() {
    private lateinit var binding: ActivityLandlordNotificationsBinding
    private lateinit var repository: NotificationRepository
    private lateinit var adapter: LandlordNotificationsAdapter
    private var openingNotification = false
    private var readingAll = false

    override fun onCreate(savedInstanceState: Bundle?) {
        setTheme(R.style.Theme_Roomify_Landlord)
        super.onCreate(savedInstanceState)
        binding = ActivityLandlordNotificationsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(binding.landlordNotificationsRoot) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }
        ViewCompat.requestApplyInsets(binding.root)

        RetrofitClient.initialize(applicationContext)
        repository = NotificationRepository(RetrofitClient.createService(NotificationApi::class.java))
        adapter = LandlordNotificationsAdapter(::openNotification)
        binding.rvNotifications.layoutManager = LinearLayoutManager(this)
        binding.rvNotifications.adapter = adapter
        binding.btnBack.setOnClickListener { finish() }
        binding.btnRetry.setOnClickListener { loadNotifications() }
        binding.btnReadAll.setOnClickListener { markAllRead() }
    }

    override fun onResume() {
        super.onResume()
        // Cập nhật trạng thái đã đọc sau khi quay lại màn hình.
        if (::repository.isInitialized && ::adapter.isInitialized) {
            loadNotifications()
        }
    }

    private fun loadNotifications() {
        binding.progress.isVisible = true
        binding.stateContainer.isVisible = false
        binding.rvNotifications.isVisible = false
        lifecycleScope.launch {
            when (val result = repository.getNotifications()) {
                is ApiResult.Success -> {
                    val data = result.data
                    val items = data?.items.orEmpty()
                    adapter.submitList(items)
                    val unread = data?.unreadCount ?: 0
                    binding.tvUnreadCount.text = if (unread == 0) "Không có thông báo chưa đọc" else "$unread thông báo chưa đọc"
                    binding.btnReadAll.isEnabled = unread > 0 && !readingAll
                    binding.progress.isVisible = false
                    binding.stateContainer.isVisible = items.isEmpty()
                    binding.rvNotifications.isVisible = items.isNotEmpty()
                    binding.tvState.text = "Bạn chưa có thông báo nào."
                    binding.btnRetry.isVisible = false
                }
                is ApiResult.Error -> {
                    binding.progress.isVisible = false
                    binding.stateContainer.isVisible = true
                    binding.btnRetry.isVisible = true
                    binding.tvState.text = result.exception.message ?: "Không tải được thông báo."
                }
                ApiResult.Loading -> Unit
            }
        }
    }

    private fun openNotification(item: NotificationResponse) {
        if (openingNotification) return
        if (item.isRead) {
            openRelatedScreen(item)
            return
        }
        openingNotification = true
        lifecycleScope.launch {
            try {
                when (val result = repository.markAsRead(item.notificationId)) {
                    is ApiResult.Success -> {
                        loadNotifications()
                        openRelatedScreen(result.data ?: item)
                    }
                    is ApiResult.Error -> TitaniumFeedbackHelper.error(
                        activity = this@LandlordNotificationsActivity,
                        message = result.exception.message ?: "Không đánh dấu được thông báo."
                    )
                    ApiResult.Loading -> Unit
                }
            } finally {
                openingNotification = false
            }
        }
    }

    private fun openRelatedScreen(item: NotificationResponse) {
        val type = item.relatedEntityType?.trim()?.uppercase(Locale.ROOT)
        val id = item.relatedEntityId
        if (type == "CONVERSATION" && id != null && id > 0) {
            startActivity(Intent(this, LandlordChatActivity::class.java)
                .putExtra(LandlordChatActivity.EXTRA_CONVERSATION_ID, id))
        } else {
            // Backend chưa có điểm đến Landlord khác, không điều hướng nhầm sang Student.
            TitaniumFeedbackHelper.info(this, "Thông báo này không có màn hình liên quan.")
        }
    }

    private fun markAllRead() {
        if (readingAll) return
        readingAll = true
        binding.btnReadAll.isEnabled = false
        lifecycleScope.launch {
            try {
                when (val result = repository.markAllAsRead()) {
                    is ApiResult.Success -> {
                        TitaniumFeedbackHelper.success(this@LandlordNotificationsActivity, "Đã đánh dấu tất cả là đã đọc.")
                        loadNotifications()
                    }
                    is ApiResult.Error -> TitaniumFeedbackHelper.error(
                        activity = this@LandlordNotificationsActivity,
                        message = result.exception.message ?: "Không cập nhật được thông báo."
                    )
                    ApiResult.Loading -> Unit
                }
            } finally {
                readingAll = false
            }
        }
    }
}
