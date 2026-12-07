package com.roomify.app.ui.student

import android.animation.ValueAnimator
import android.app.Activity
import android.content.Intent
import android.os.Build
import android.view.View
import android.view.animation.DecelerateInterpolator
import com.roomify.app.R

/**
 * Quản lý hệ thống chuyển động dành riêng cho Student.
 *
 * Bao gồm: * - HUD Reveal.
 * - Reactor Pulse.
 * - HUD Shutter.
 * - Chuyển màn hình Slide và Fade.
 * - Kiểm tra cài đặt chuyển động của hệ thống.
 */
object StudentMotionHelper {
    // 01. KIỂM TRA CÀI ĐẶT CHUYỂN ĐỘNG

    /**
     * Kiểm tra hệ thống có cho phép animation không.
     */
    fun isMotionEnabled(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            ValueAnimator.areAnimatorsEnabled()
        } else {
            true
        }
    }

    // 02. HUD REVEAL

    /**
     * Hiển thị nội dung với hiệu ứng xuất hiện nhẹ.
     *
     * Không thay đổi dữ liệu hoặc trạng thái nghiệp vụ.
     */
    fun reveal(view: View) {
        // Dừng animation trước đó trên View
        view.animate().cancel()

        // Khôi phục trạng thái nếu animation bị tắt
        if (!isMotionEnabled()) {
            view.alpha = 1f
            view.translationY = 0f
            return
        }

        // Đọc khoảng dịch chuyển từ tài nguyên
        val distance = view.resources.getDimension(R.dimen.student_motion_reveal_distance)

        // Đọc thời lượng animation
        val duration = view.resources.getInteger(R.integer.student_motion_reveal).toLong()

        // Thiết lập trạng thái ban đầu
        view.alpha = 0f
        view.translationY = distance

        // Hiển thị nội dung
        view.animate()
            .alpha(1f)
            .translationY(0f)
            .setDuration(duration)
            .setInterpolator(DecelerateInterpolator())
            .start()
    }

    // 03. REACTOR PULSE

    /**
     * Phát một xung năng lượng duy nhất.
     *
     * Nên sử dụng cho lớp Glow phía sau Reactor,
     * không dùng trực tiếp trên nút đã có
     * StateListAnimator để tránh xung đột scale.
     */
    fun pulse(glowView: View) {
        glowView.animate().cancel()

        glowView.scaleX = 1f
        glowView.scaleY = 1f
        glowView.alpha = 0.92f

        if (!isMotionEnabled()) {
            return
        }

        val duration = glowView.resources.getInteger(R.integer.student_motion_pulse).toLong()

        glowView.scaleX = 0.78f
        glowView.scaleY = 0.78f
        glowView.alpha = 0.45f

        glowView.animate()
            .scaleX(1.08f)
            .scaleY(1.08f)
            .alpha(1f)
            .setDuration(duration)
            .setInterpolator(DecelerateInterpolator())
            .withEndAction {
                glowView.animate()
                    .scaleX(1f)
                    .scaleY(1f)
                    .alpha(0.92f)
                    .setDuration(120L)
                    .setInterpolator(DecelerateInterpolator())
                    .start()
            }
                .start()
    }

    // 04. HUD SHUTTER

    /**
     * Hiệu ứng mở bảng điều khiển.
     *
     * Chỉ sử dụng tại những panel nổi bật,
     * không áp dụng hàng loạt cho RecyclerView.
     */
    fun shutter(view: View) {
        view.animate().cancel()

        view.pivotY = 0f
        view.scaleY = 1f
        view.alpha = 1f

        if (!isMotionEnabled()) {
            return
        }

        val duration = view.resources.getInteger(R.integer.student_motion_shutter).toLong()

        view.scaleY = 0.92f
        view.alpha = 0.5f

        view.animate()
            .scaleY(1f)
            .alpha(1f)
            .setDuration(duration)
            .setInterpolator(DecelerateInterpolator())
            .start()
    }

    // 05. KHÔI PHỤC VIEW

    /**
     * Dừng animation và khôi phục trạng thái View.
     *
     * Hữu ích khi View được tái sử dụng.
     */
    fun reset(view: View) {
        view.animate().cancel()

        view.alpha = 1f
        view.scaleX = 1f
        view.scaleY = 1f
        view.translationX = 0f
        view.translationY = 0f

        view.pivotX = view.width / 2f
        view.pivotY = view.height / 2f
    }

    // 06. MỞ MÀN HÌNH CHI TIẾT

    /**
     * Mở Activity với hiệu ứng Slide.
     *
     * Intent vẫn do Activity gọi cung cấp,
     * không thay đổi dữ liệu truyền giữa màn hình.
     */
    @Suppress("DEPRECATION")
    fun openDetail(
        activity: Activity,
        intent: Intent
    ) {
        // Mở Activity đích
        activity.startActivity(intent)

        // Áp dụng chuyển động nếu được cho phép
        if (isMotionEnabled()) {
            activity.overridePendingTransition(
                R.anim.student_slide_enter,
                R.anim.student_slide_exit
            )

        } else {
            activity.overridePendingTransition(0, 0)
        }
    }

    // 07. MỞ MÀN HÌNH VỚI FADE

    @Suppress("DEPRECATION")
    fun openWithFade(
        activity: Activity,
        intent: Intent
    ) {
        activity.startActivity(intent)

        if (isMotionEnabled()) {
            activity.overridePendingTransition(
                R.anim.student_fade_enter,
                R.anim.student_fade_exit
            )

        } else {
            activity.overridePendingTransition(0, 0)
        }
    }

    // 08. ĐÓNG MÀN HÌNH CHI TIẾT

    /**
     * Chỉ gọi sau khi hoàn tất những kiểm tra
     * nghiệp vụ cần thiết trước khi đóng Activity.
     */
    @Suppress("DEPRECATION")
    fun closeDetail(activity: Activity) {
        activity.finish()

        if (isMotionEnabled()) {
            activity.overridePendingTransition(
                R.anim.student_slide_back_enter,
                R.anim.student_slide_back_exit
            )

        } else {
            activity.overridePendingTransition(0, 0)
        }
    }
}
