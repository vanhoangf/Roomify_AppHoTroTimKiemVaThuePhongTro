package com.roomify.app.ui.common.feedback

import android.content.Context
import android.content.res.ColorStateList
import android.os.Build
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.accessibility.AccessibilityManager
import android.widget.FrameLayout
import androidx.annotation.ColorRes
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.activity.ComponentActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import com.google.android.material.shape.CornerFamily
import com.google.android.material.shape.MaterialShapeDrawable
import com.google.android.material.shape.ShapeAppearanceModel
import com.roomify.app.R
import com.roomify.app.databinding.ViewStudentFeedbackBannerBinding

/**
 * Phản hồi trong Activity dành cho Student và Auth.
 * Không thay đổi dữ liệu, điều hướng hoặc nghiệp vụ của màn hình gọi.
 */
object TitaniumFeedbackHelper {

    private const val DEFAULT_DURATION_MS = 3_000L

    enum class Type(
        @StringRes internal val title: Int,
        @ColorRes internal val color: Int,
        @DrawableRes internal val icon: Int
    ) {
        SUCCESS(R.string.student_feedback_success, R.color.student_success, R.drawable.student_ic_success),
        INFORMATION(R.string.student_feedback_information, R.color.student_secondary, R.drawable.student_feedback_ic_info),
        WARNING(R.string.student_feedback_warning, R.color.student_warning, R.drawable.student_ic_warning),
        ERROR(R.string.student_feedback_error, R.color.student_error, R.drawable.student_ic_error)
    }

    fun success(activity: ComponentActivity, message: CharSequence) =
        show(activity, Type.SUCCESS, message)

    fun info(activity: ComponentActivity, message: CharSequence) =
        show(activity, Type.INFORMATION, message)

    fun warning(activity: ComponentActivity, message: CharSequence) =
        show(activity, Type.WARNING, message)

    fun error(activity: ComponentActivity, message: CharSequence) =
        show(activity, Type.ERROR, message)

    /** Hiển thị tối đa một banner trong mỗi Activity, thay thế banner cũ. */
    fun show(
        activity: ComponentActivity,
        type: Type,
        message: CharSequence,
        durationMs: Long = DEFAULT_DURATION_MS
    ) {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            activity.runOnUiThread { show(activity, type, message, durationMs) }
            return
        }

        if (message.isBlank() || activity.isFinishing || activity.isDestroyed ||
            !activity.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
        ) return

        val host = activity.findViewById<FrameLayout>(android.R.id.content) ?: return
        if (!host.isAttachedToWindow) return

        (host.getTag(R.id.student_feedback_active) as? Banner)?.dismiss()

        val binding = ViewStudentFeedbackBannerBinding.inflate(activity.layoutInflater, host, false)
        val accent = ContextCompat.getColor(activity, type.color)
        binding.feedbackTitle.setText(type.title)
        binding.feedbackTitle.setTextColor(accent)
        binding.feedbackMessage.text = message
        binding.feedbackIcon.setImageResource(type.icon)
        binding.feedbackIcon.imageTintList = ColorStateList.valueOf(accent)
        binding.feedbackIcon.background = armor(activity, 6f, accent, (accent and 0x00FFFFFF) or 0x19000000)
        binding.feedbackAccent.setBackgroundColor(accent)
        binding.root.background = armor(
            activity, 10f, ContextCompat.getColor(activity, R.color.student_border),
            ContextCompat.getColor(activity, R.color.student_surface)
        )

        val params = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.TOP or Gravity.CENTER_HORIZONTAL
        )
        // Chỉ bù phần system bar chưa được content host xử lý.
        val insets = ViewCompat.getRootWindowInsets(host)?.getInsets(
            WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
        )
        val location = IntArray(2)
        host.getLocationInWindow(location)
        val windowWidth = activity.window.decorView.width
        val rightGap = (windowWidth - location[0] - host.width).coerceAtLeast(0)
        params.setMargins(
            dp(activity, 12f) + ((insets?.left ?: 0) - location[0]).coerceAtLeast(0),
            dp(activity, 12f) + ((insets?.top ?: 0) - location[1]).coerceAtLeast(0),
            dp(activity, 12f) + ((insets?.right ?: 0) - rightGap).coerceAtLeast(0),
            0
        )

        val banner = Banner(activity, host, binding.root, binding.feedbackIcon)
        host.setTag(R.id.student_feedback_active, banner)
        host.addView(binding.root, params)
        binding.feedbackClose.setOnClickListener { banner.dismiss(animated = true) }
        activity.lifecycle.addObserver(banner)
        TitaniumFeedbackMotionHelper.enter(binding.root, type, TitaniumFeedbackMotionHelper.Surface.BANNER)
        TitaniumFeedbackMotionHelper.pulse(binding.feedbackIcon, type)
        TitaniumFeedbackMotionHelper.signal(binding.root, type)
        banner.schedule(accessibleDuration(activity, durationMs))
    }

    /** Cho phép màn hình chủ động đóng banner mà không ảnh hưởng thao tác khác. */
    fun dismiss(activity: ComponentActivity) {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            activity.runOnUiThread { dismiss(activity) }
            return
        }
        val host = activity.findViewById<FrameLayout>(android.R.id.content) ?: return
        (host.getTag(R.id.student_feedback_active) as? Banner)?.dismiss()
    }

    private fun accessibleDuration(context: Context, durationMs: Long): Long {
        val duration = durationMs.coerceIn(1_000L, 60_000L).toInt()
        val manager = context.getSystemService(AccessibilityManager::class.java)
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && manager != null) {
            manager.getRecommendedTimeoutMillis(
                duration,
                AccessibilityManager.FLAG_CONTENT_TEXT or AccessibilityManager.FLAG_CONTENT_ICONS or
                    AccessibilityManager.FLAG_CONTENT_CONTROLS
            ).toLong()
        } else if (manager?.isTouchExplorationEnabled == true) {
            duration.toLong().coerceAtLeast(10_000L)
        } else duration.toLong()
    }

    private fun armor(context: Context, cut: Float, stroke: Int, fill: Int): MaterialShapeDrawable {
        val shape = ShapeAppearanceModel.builder()
            .setAllCorners(CornerFamily.CUT, dp(context, cut).toFloat())
            .build()
        return MaterialShapeDrawable(shape).apply {
            fillColor = ColorStateList.valueOf(fill)
            setStroke(dp(context, 1f).toFloat(), stroke)
        }
    }

    private fun dp(context: Context, value: Float): Int =
        (value * context.resources.displayMetrics.density + 0.5f).toInt()

    /** Callback và observer chỉ tồn tại trong vòng đời của banner. */
    private class Banner(
        private val activity: ComponentActivity,
        private val host: FrameLayout,
        private val view: View,
        private val icon: View
    ) : DefaultLifecycleObserver, View.OnAttachStateChangeListener {
        private var dismissed = false
        private val timeout = Runnable { dismiss(animated = true) }

        init { view.addOnAttachStateChangeListener(this) }

        fun schedule(durationMs: Long) {
            if (!dismissed) view.postDelayed(timeout, durationMs)
        }

        fun dismiss(removeView: Boolean = true, animated: Boolean = false) {
            if (dismissed && animated) return
            dismissed = true
            view.removeCallbacks(timeout)
            TitaniumFeedbackMotionHelper.stop(icon)
            if (animated && removeView) {
                TitaniumFeedbackMotionHelper.exit(view, TitaniumFeedbackMotionHelper.Surface.BANNER) {
                    dismiss()
                }
                return
            }
            TitaniumFeedbackMotionHelper.stop(view)
            view.removeOnAttachStateChangeListener(this)
            activity.lifecycle.removeObserver(this)
            if (host.getTag(R.id.student_feedback_active) === this) {
                host.setTag(R.id.student_feedback_active, null)
            }
            if (removeView && view.parent === host) host.removeView(view)
        }

        override fun onStop(owner: LifecycleOwner) = dismiss()
        override fun onDestroy(owner: LifecycleOwner) = dismiss()
        override fun onViewAttachedToWindow(v: View) = Unit
        override fun onViewDetachedFromWindow(v: View) = dismiss(removeView = false)
    }
}
