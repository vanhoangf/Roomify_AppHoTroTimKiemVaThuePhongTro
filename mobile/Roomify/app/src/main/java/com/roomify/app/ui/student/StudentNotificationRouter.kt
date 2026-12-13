package com.roomify.app.ui.student

import android.content.Intent
import androidx.appcompat.app.AppCompatActivity
import com.roomify.app.data.remote.dto.notifications.NotificationResponse
import com.roomify.app.ui.common.feedback.TitaniumFeedbackHelper
import java.util.Locale

// Chỉ mở các Activity nội bộ đã được hỗ trợ, không mở URL tùy ý.
object StudentNotificationRouter {
    fun open(activity: AppCompatActivity, notification: NotificationResponse) {
        val id = notification.relatedEntityId
        val type = notification.relatedEntityType?.trim()?.uppercase(Locale.ROOT)
        if (id == null || id <= 0) {
            TitaniumFeedbackHelper.info(activity, "Thông báo không có liên kết chi tiết.")
            return
        }
        val intent = when (type) {
            "CONVERSATION" -> Intent(activity, ChatActivity::class.java)
                .putExtra(ChatActivity.EXTRA_CONVERSATION_ID, id)
            "ROOM" -> Intent(activity, RoomDetailActivity::class.java)
                .putExtra(RoomDetailActivity.EXTRA_ROOM_ID, id)
            // Màn hình đặt lịch là form tạo mới; mở danh sách lịch hiện có.
            "VIEWING_APPOINTMENT" -> Intent(activity, MyAppointmentsActivity::class.java)
            "RENTAL_REQUEST" -> Intent(activity, MyRentalRequestsActivity::class.java)
            "RENTAL_CONTRACT" -> Intent(activity, ContractDetailActivity::class.java)
                .putExtra(ContractDetailActivity.EXTRA_CONTRACT_ID, id)
            "PAYMENT" -> Intent(activity, PaymentDetailActivity::class.java)
                .putExtra(PaymentDetailActivity.EXTRA_PAYMENT_ID, id)
            "STUDENT_PROFILE" -> Intent(activity, StudentAccountActivity::class.java)
            else -> null
        }
        if (intent == null) {
            TitaniumFeedbackHelper.info(activity, "Thông báo không có màn hình liên quan.")
            return
        }
        try {
            activity.startActivity(intent)
        } catch (_: android.content.ActivityNotFoundException) {
            TitaniumFeedbackHelper.error(activity, "Không thể mở màn hình liên quan.")
        }
    }
}
