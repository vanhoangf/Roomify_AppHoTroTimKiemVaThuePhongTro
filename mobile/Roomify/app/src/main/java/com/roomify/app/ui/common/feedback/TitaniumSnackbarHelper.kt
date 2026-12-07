package com.roomify.app.ui.common.feedback

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Rect
import android.os.Build
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.ViewTreeObserver
import android.view.accessibility.AccessibilityManager
import android.widget.FrameLayout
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
import com.roomify.app.databinding.ViewStudentHudSnackbarBinding

/**
 * Snackbar HUD Inline dành cho Student và Auth.
 * Callback do màn hình gọi cung cấp; Helper không tự thay đổi nghiệp vụ.
 */
object TitaniumSnackbarHelper {

    const val DEFAULT_DURATION_MS = 3_000L
    const val INDEFINITE = -1L

    /**
     * Hiển thị một Snackbar trên mỗi Activity.
     * Có thể truyền anchor để tránh che một thanh thao tác riêng của màn hình.
     */
    fun show(
        activity: ComponentActivity,
        type: TitaniumFeedbackHelper.Type,
        message: CharSequence,
        actionLabel: CharSequence? = null,
        durationMs: Long = DEFAULT_DURATION_MS,
        anchor: View? = null,
        onAction: (() -> Unit)? = null
    ) {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            activity.runOnUiThread {
                show(activity, type, message, actionLabel, durationMs, anchor, onAction)
            }
            return
        }

        if (message.isBlank() || activity.isFinishing || activity.isDestroyed ||
            !activity.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
        ) return

        val host = activity.findViewById<FrameLayout>(android.R.id.content) ?: return
        if (!host.isAttachedToWindow) return

        // Thay thế Snackbar cũ, không gọi callback của thao tác cũ.
        (host.getTag(R.id.student_snackbar_active) as? ActiveSnackbar)?.dismiss()

        val binding = ViewStudentHudSnackbarBinding.inflate(activity.layoutInflater, host, false)
        val accent = ContextCompat.getColor(activity, type.color)
        binding.snackbarIcon.setImageResource(type.icon)
        binding.snackbarIcon.imageTintList = ColorStateList.valueOf(accent)
        binding.snackbarMessage.text = message
        binding.snackbarMessage.contentDescription = "${activity.getString(type.title)}: $message"
        binding.root.background = MaterialShapeDrawable(
            ShapeAppearanceModel.builder()
                .setAllCorners(CornerFamily.CUT, dp(activity, 6f).toFloat())
                .build()
        ).apply {
            fillColor = ColorStateList.valueOf(ContextCompat.getColor(activity, R.color.student_surface))
            setStroke(dp(activity, 1f).toFloat(), ContextCompat.getColor(activity, R.color.student_border))
        }

        val hasAction = !actionLabel.isNullOrBlank() && onAction != null
        binding.snackbarAction.visibility = if (hasAction) View.VISIBLE else View.GONE
        binding.snackbarAction.text = actionLabel

        val navigation = activity.findViewById<View>(R.id.studentNavigation)
        val active = ActiveSnackbar(activity, host, binding.root, anchor, navigation, binding.snackbarIcon)
        binding.snackbarClose.setOnClickListener { active.dismiss(animated = true) }
        binding.snackbarAction.setOnClickListener {
            // Đóng trước khi gọi callback; chống nhấn lặp và tránh giữ View cũ.
            if (hasAction && active.dismiss() &&
                activity.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED) &&
                !activity.isFinishing && !activity.isDestroyed
            ) onAction?.invoke()
        }

        val params = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
        )
        host.setTag(R.id.student_snackbar_active, active)
        host.addView(binding.root, params)
        activity.lifecycle.addObserver(active)
        active.start(accessibleDuration(activity, durationMs))
        TitaniumFeedbackMotionHelper.enter(binding.root, type, TitaniumFeedbackMotionHelper.Surface.SNACKBAR)
        TitaniumFeedbackMotionHelper.pulse(binding.snackbarIcon, type)
        TitaniumFeedbackMotionHelper.signal(binding.root, type)
    }

    /** Đóng Snackbar mà không thực hiện thao tác của người dùng. */
    fun dismiss(activity: ComponentActivity) {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            activity.runOnUiThread { dismiss(activity) }
            return
        }
        val host = activity.findViewById<FrameLayout>(android.R.id.content) ?: return
        (host.getTag(R.id.student_snackbar_active) as? ActiveSnackbar)?.dismiss()
    }

    private fun accessibleDuration(context: Context, durationMs: Long): Long {
        if (durationMs == INDEFINITE) return INDEFINITE
        val duration = durationMs.coerceIn(1_000L, 60_000L).toInt()
        val manager = context.getSystemService(AccessibilityManager::class.java)
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && manager != null) {
            manager.getRecommendedTimeoutMillis(
                duration,
                AccessibilityManager.FLAG_CONTENT_TEXT or
                    AccessibilityManager.FLAG_CONTENT_ICONS or
                    AccessibilityManager.FLAG_CONTENT_CONTROLS
            ).toLong()
        } else if (manager?.isTouchExplorationEnabled == true) {
            duration.toLong().coerceAtLeast(10_000L)
        } else duration.toLong()
    }

    private fun dp(context: Context, value: Float): Int =
        (value * context.resources.displayMetrics.density + 0.5f).toInt()

    /** Theo dõi vị trí thanh điều hướng, bàn phím và vòng đời Activity. */
    private class ActiveSnackbar(
        private val activity: ComponentActivity,
        private val host: FrameLayout,
        private val view: View,
        private val anchor: View?,
        private val navigation: View?,
        private val icon: View
    ) : DefaultLifecycleObserver, View.OnAttachStateChangeListener,
        ViewTreeObserver.OnGlobalLayoutListener {

        private var dismissed = false
        private val timeout = Runnable { dismiss(animated = true) }
        private var observer: ViewTreeObserver? = null

        fun start(durationMs: Long) {
            if (dismissed) return
            view.addOnAttachStateChangeListener(this)
            observer = host.viewTreeObserver.also { it.addOnGlobalLayoutListener(this) }
            updatePosition()
            if (durationMs != INDEFINITE) view.postDelayed(timeout, durationMs)
        }

        override fun onGlobalLayout() = updatePosition()

        private fun updatePosition() {
            if (dismissed || host.height <= 0 || host.width <= 0) return
            val location = IntArray(2)
            host.getLocationOnScreen(location)
            val hostBottom = location[1] + host.height
            val hostRight = location[0] + host.width
            val visible = Rect()
            host.getWindowVisibleDisplayFrame(visible)
            val rootInsets = ViewCompat.getRootWindowInsets(host)
            val bars = rootInsets?.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            val ime = rootInsets?.getInsets(WindowInsetsCompat.Type.ime())
            val decor = activity.window.decorView
            val decorLocation = IntArray(2)
            decor.getLocationOnScreen(decorLocation)
            val decorBottom = decorLocation[1] + decor.height
            val decorRight = decorLocation[0] + decor.width
            var safeBottom = minOf(hostBottom, visible.bottom,
                decorBottom - maxOf(bars?.bottom ?: 0, ime?.bottom ?: 0))
            // Nếu anchor hoặc Central Reactor đang hiển thị, đặt Snackbar phía trên.
            for (candidate in listOfNotNull(anchor, navigation)) {
                val bounds = Rect()
                if (candidate !== host && candidate.isShown &&
                    candidate.getGlobalVisibleRect(bounds)
                ) {
                    val anchorLocation = IntArray(2)
                    candidate.getLocationOnScreen(anchorLocation)
                    if (anchorLocation[1] in location[1] until safeBottom) {
                        safeBottom = anchorLocation[1]
                    }
                }
            }
            val margin = dp(activity, 12f)
            val left = margin + (maxOf(visible.left, decorLocation[0] + (bars?.left ?: 0)) - location[0]).coerceAtLeast(0)
            val right = margin + (hostRight - minOf(visible.right, decorRight - (bars?.right ?: 0))).coerceAtLeast(0)
            val bottom = margin + (hostBottom - safeBottom).coerceAtLeast(0)
            val params = view.layoutParams as FrameLayout.LayoutParams
            if (params.leftMargin != left || params.rightMargin != right || params.bottomMargin != bottom) {
                params.setMargins(left, 0, right, bottom)
                view.layoutParams = params
            }
            // Không ép Snackbar vào khoảng trống quá nhỏ khi bàn phím mở.
            val safeTop = maxOf(location[1], visible.top, decorLocation[1] + (bars?.top ?: 0))
            val availableHeight = safeBottom - safeTop - margin
            val fits = availableHeight > 0 && (view.height == 0 || view.height <= availableHeight)
            val visibility = if (fits) View.VISIBLE else View.INVISIBLE
            if (view.visibility != visibility) view.visibility = visibility
        }

        fun dismiss(removeView: Boolean = true, animated: Boolean = false): Boolean {
            val firstDismiss = !dismissed
            if (!firstDismiss && animated) return false
            dismissed = true
            view.removeCallbacks(timeout)
            TitaniumFeedbackMotionHelper.stop(icon)
            if (animated && removeView) {
                TitaniumFeedbackMotionHelper.exit(view, TitaniumFeedbackMotionHelper.Surface.SNACKBAR) {
                    dismiss()
                }
                return firstDismiss
            }
            TitaniumFeedbackMotionHelper.stop(view)
            view.removeOnAttachStateChangeListener(this)
            observer?.takeIf { it.isAlive }?.removeOnGlobalLayoutListener(this)
            if (host.viewTreeObserver.isAlive) host.viewTreeObserver.removeOnGlobalLayoutListener(this)
            observer = null
            activity.lifecycle.removeObserver(this)
            if (host.getTag(R.id.student_snackbar_active) === this) {
                host.setTag(R.id.student_snackbar_active, null)
            }
            if (removeView && view.parent === host) host.removeView(view)
            return firstDismiss
        }

        override fun onStop(owner: LifecycleOwner) { dismiss() }
        override fun onDestroy(owner: LifecycleOwner) { dismiss() }
        override fun onViewAttachedToWindow(v: View) = Unit
        override fun onViewDetachedFromWindow(v: View) { dismiss(removeView = false) }
    }
}
