package com.roomify.app.ui.common.feedback

import android.view.View
import android.view.animation.DecelerateInterpolator
import com.roomify.app.ui.student.StudentHapticHelper
import com.roomify.app.ui.student.StudentMotionHelper

/** Điều phối chuyển động và xúc giác cho Feedback, không xử lý nghiệp vụ. */
internal object TitaniumFeedbackMotionHelper {

    // Điểm mở rộng cho SettingsActivity ở giai đoạn 10.10.
    var animationEnabled: Boolean = true
    var hapticEnabled: Boolean = true

    enum class Surface { BANNER, SNACKBAR, DIALOG }

    fun enter(view: View, type: TitaniumFeedbackHelper.Type, surface: Surface) {
        StudentMotionHelper.reset(view)
        if (!animationEnabled || !StudentMotionHelper.isMotionEnabled()) return

        val density = view.resources.displayMetrics.density
        val duration = when (surface) {
            Surface.BANNER -> 280L
            Surface.SNACKBAR -> 250L
            Surface.DIALOG -> 300L
        }
        view.alpha = 0f
        if (surface == Surface.DIALOG) {
            view.scaleX = 0.94f
            view.scaleY = 0.94f
        } else if (type != TitaniumFeedbackHelper.Type.INFORMATION) {
            view.translationY = 12f * density *
                (if (surface == Surface.BANNER) -1f else 1f)
        }
        view.animate()
            .alpha(1f)
            .translationY(0f)
            .scaleX(1f)
            .scaleY(1f)
            .setDuration(duration)
            .setInterpolator(DecelerateInterpolator())
            .start()
    }

    /** Một xung nhẹ trên icon, không làm thay đổi vị trí nút thao tác. */
    fun pulse(icon: View, type: TitaniumFeedbackHelper.Type) {
        if (!animationEnabled || !StudentMotionHelper.isMotionEnabled()) return
        if (type != TitaniumFeedbackHelper.Type.WARNING &&
            type != TitaniumFeedbackHelper.Type.ERROR
        ) return

        icon.animate().cancel()
        icon.scaleX = 0.94f
        icon.scaleY = 0.94f
        icon.animate()
            .scaleX(1.06f)
            .scaleY(1.06f)
            .setDuration(175L)
            .setInterpolator(DecelerateInterpolator())
            .withEndAction {
                if (icon.isAttachedToWindow) {
                    icon.animate().scaleX(1f).scaleY(1f).setDuration(175L).start()
                }
            }
            .start()
    }

    fun signal(view: View, type: TitaniumFeedbackHelper.Type) {
        if (!hapticEnabled) return
        when (type) {
            TitaniumFeedbackHelper.Type.SUCCESS -> StudentHapticHelper.confirm(view)
            TitaniumFeedbackHelper.Type.INFORMATION -> Unit
            TitaniumFeedbackHelper.Type.WARNING -> StudentHapticHelper.longPress(view)
            TitaniumFeedbackHelper.Type.ERROR -> StudentHapticHelper.reject(view)
        }
    }

    /** Xác nhận ý định, không báo thành công trước khi nghiệp vụ hoàn tất. */
    fun confirmTap(view: View) {
        if (hapticEnabled) StudentHapticHelper.tap(view)
    }

    fun exit(view: View, surface: Surface, onEnd: () -> Unit) {
        view.animate().withEndAction(null).cancel()
        if (!animationEnabled || !StudentMotionHelper.isMotionEnabled() ||
            !view.isAttachedToWindow || !view.isShown
        ) {
            onEnd()
            return
        }
        val distance = 8f * view.resources.displayMetrics.density
        view.animate()
            .alpha(0f)
            .translationY(if (surface == Surface.BANNER) -distance else distance)
            .setDuration(180L)
            .setInterpolator(DecelerateInterpolator())
            .withEndAction { onEnd() }
            .start()
    }

    /** Hủy cả animation đang chạy lẫn callback cuối animation. */
    fun stop(view: View) {
        view.animate().withEndAction(null).cancel()
    }
}
