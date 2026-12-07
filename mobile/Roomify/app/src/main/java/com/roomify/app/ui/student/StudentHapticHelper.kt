package com.roomify.app.ui.student

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View

/**
 * Quản lý phản hồi xúc giác dành riêng cho Student.
 *
 * Sử dụng Haptic Feedback của hệ thống Android,
 * không yêu cầu quyền Vibrator bổ sung.
 */
object StudentHapticHelper {

    // 01. PHẢN HỒI KHI NHẤN

    /**
     * Sử dụng cho điều hướng hoặc thao tác chọn.
     */
    fun tap(view: View) {

        val feedbackType = if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP
        ) {
            HapticFeedbackConstants.CLOCK_TICK
        } else {
            HapticFeedbackConstants.VIRTUAL_KEY
        }

        perform(view, feedbackType)
    }

    // 02. PHẢN HỒI XÁC NHẬN

    /**
     * Chỉ gọi khi thao tác thực sự thành công.
     */
    fun confirm(view: View) {

        val feedbackType = if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.R
        ) {
            HapticFeedbackConstants.CONFIRM
        } else {
            HapticFeedbackConstants.VIRTUAL_KEY
        }

        perform(view, feedbackType)
    }

    // 03. PHẢN HỒI LỖI

    /**
     * Sử dụng khi thao tác cần phản hồi lỗi rõ ràng.
     */
    fun reject(view: View) {

        val feedbackType = if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.R
        ) {
            HapticFeedbackConstants.REJECT
        } else {
            HapticFeedbackConstants.LONG_PRESS
        }

        perform(view, feedbackType)
    }

    // 04. PHẢN HỒI NHẤN GIỮ

    fun longPress(view: View) {

        perform(
            view,
            HapticFeedbackConstants.LONG_PRESS
        )
    }

    // 05. THỰC HIỆN PHẢN HỒI

    /**
     * Không bỏ qua cài đặt xúc giác của hệ thống.
     */
    private fun perform(
        view: View,
        feedbackType: Int
    ) {

        // Không phản hồi nếu View chưa sẵn sàng
        if (!view.isAttachedToWindow) {
            return
        }

        if (!view.isEnabled) {
            return
        }

        if (!view.isHapticFeedbackEnabled) {
            return
        }

        // Để Android tự xử lý thiết lập của thiết bị
        view.performHapticFeedback(feedbackType)
    }
}
