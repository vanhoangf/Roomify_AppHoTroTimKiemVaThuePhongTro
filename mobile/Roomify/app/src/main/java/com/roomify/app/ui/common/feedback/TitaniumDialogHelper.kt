package com.roomify.app.ui.common.feedback

import android.app.Dialog
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.Window
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import com.google.android.material.shape.MaterialShapeDrawable
import com.google.android.material.shape.ShapeAppearanceModel
import com.roomify.app.R
import com.roomify.app.databinding.ViewStudentReactorDialogBinding

/**
 * Hộp thoại Reactor Shield dành cho Student và Auth.
 * Chỉ xác nhận ý định; nghiệp vụ do màn hình gọi chịu trách nhiệm.
 */
object TitaniumDialogHelper {

    fun confirm(
        activity: ComponentActivity,
        title: CharSequence,
        message: CharSequence,
        confirmLabel: CharSequence =
            activity.getString(R.string.student_dialog_confirm),
        cancelLabel: CharSequence =
            activity.getString(R.string.student_dialog_cancel),
        type: TitaniumFeedbackHelper.Type =
            TitaniumFeedbackHelper.Type.WARNING,
        onCancel: (() -> Unit)? = null,
        singleAction: Boolean = false,
        onConfirm: () -> Unit
    ) {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            activity.runOnUiThread {
                confirm(
                    activity = activity,
                    title = title,
                    message = message,
                    confirmLabel = confirmLabel,
                    cancelLabel = cancelLabel,
                    type = type,
                    onCancel = onCancel,
                    singleAction = singleAction,
                    onConfirm = onConfirm
                )
            }
            return
        }

        if (activity.isFinishing || activity.isDestroyed ||
            !activity.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        ) return

        val host = activity.findViewById<View>(android.R.id.content) ?: return
        if (!host.isAttachedToWindow) return

        // Thay thế hộp thoại cũ mà không thực hiện callback nghiệp vụ.
        (host.getTag(R.id.student_dialog_active) as? DialogSession)?.close()

        val binding = ViewStudentReactorDialogBinding.inflate(activity.layoutInflater)
        val accent = ContextCompat.getColor(activity, type.color)
        binding.dialogIcon.setImageResource(type.icon)
        binding.dialogIcon.imageTintList = ColorStateList.valueOf(accent)
        binding.dialogReactor.imageTintList = ColorStateList.valueOf(accent)
        binding.dialogTitle.text = title
        binding.dialogMessage.text = message
        binding.dialogConfirm.text = confirmLabel
        binding.dialogConfirm.setTextColor(accent)
        binding.dialogCancel.text = cancelLabel
        // Chế độ thông báo chỉ có một nút xác nhận.
        binding.dialogCancel.visibility =
            if (singleAction) {
                View.GONE
            } else {
                View.VISIBLE
            }

        binding.dialogConfirm.background = armor(activity, accent, (accent and 0x00FFFFFF) or 0x14000000, 6f)
        binding.dialogCancel.background = armor(
            activity,
            ContextCompat.getColor(activity, R.color.student_border),
            ContextCompat.getColor(activity, R.color.student_surface),
            6f
        )
        binding.dialogPanel.background = armor(
            activity,
            ContextCompat.getColor(activity, R.color.student_border),
            ContextCompat.getColor(activity, R.color.student_surface),
            16f
        )

        val dialog = Dialog(activity)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.setContentView(binding.root)
        dialog.setCancelable(!singleAction)
        dialog.setCanceledOnTouchOutside(false)
        dialog.window?.apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            setDimAmount(0.65f)
            setGravity(Gravity.CENTER)
        }

        val session = DialogSession(activity, host, dialog, binding.dialogPanel)
        host.setTag(R.id.student_dialog_active, session)
        activity.lifecycle.addObserver(session)
        binding.dialogCancel.setOnClickListener { session.finish(onCancel) }
        binding.dialogConfirm.setOnClickListener {
            session.finish(onConfirm, binding.dialogConfirm)
        }
        dialog.setOnCancelListener { session.finish(onCancel) }
        dialog.setOnDismissListener { session.close() }

        try {
            dialog.show()
            // Giới hạn chiều rộng trên tablet, để đủ khoảng trống ở màn hình nhỏ.
            val availableWidth = activity.resources.displayMetrics.widthPixels - dp(activity, 32f)
            val width = minOf(availableWidth, dp(activity, 420f)).coerceAtLeast(1)
            dialog.window?.setLayout(width, WindowManager.LayoutParams.WRAP_CONTENT)
            TitaniumFeedbackMotionHelper.enter(
                binding.dialogPanel, type, TitaniumFeedbackMotionHelper.Surface.DIALOG
            )
        } catch (_: WindowManager.BadTokenException) {
            // Activity có thể mất window trong lúc chuyển màn hình.
            session.close()
        }
    }

    /**
     * Hiển thị thông báo Titanium chỉ có một nút xác nhận.
     */
    fun notify(
        activity: ComponentActivity,
        title: CharSequence,
        message: CharSequence,
        confirmLabel: CharSequence = "Đồng ý",
        type: TitaniumFeedbackHelper.Type =
            TitaniumFeedbackHelper.Type.SUCCESS,
        onConfirm: () -> Unit
    ) {

        confirm(
            activity = activity,
            title = title,
            message = message,
            confirmLabel = confirmLabel,
            type = type,
            singleAction = true,
            onConfirm = onConfirm
        )
    }
    /** Đóng hộp thoại bằng chương trình, không chạy callback xác nhận hay hủy. */
    fun dismiss(activity: ComponentActivity) {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            activity.runOnUiThread { dismiss(activity) }
            return
        }
        val host = activity.findViewById<View>(android.R.id.content) ?: return
        (host.getTag(R.id.student_dialog_active) as? DialogSession)?.close()
    }

    private fun armor(
        activity: ComponentActivity,
        stroke: Int,
        fill: Int,
        radius: Float
    ): MaterialShapeDrawable {
        val shape = ShapeAppearanceModel.builder()
            .setAllCornerSizes(dp(activity, radius).toFloat())
            .build()
        return MaterialShapeDrawable(shape).apply {
            fillColor = ColorStateList.valueOf(fill)
            setStroke(dp(activity, 1f).toFloat(), stroke)
        }
    }

    private fun dp(activity: ComponentActivity, value: Float): Int =
        (value * activity.resources.displayMetrics.density + 0.5f).toInt()

    /** Mỗi phiên chỉ xử lý một lựa chọn và tự giải phóng khi Activity dừng. */
    private class DialogSession(
        private val activity: ComponentActivity,
        private val host: View,
        private val dialog: Dialog,
        private val panel: View
    ) : DefaultLifecycleObserver {
        private var closed = false

        fun finish(callback: (() -> Unit)?, confirmView: View? = null) {
            if (closed) return
            val canInvoke = !activity.isFinishing && !activity.isDestroyed &&
                activity.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
            if (canInvoke && confirmView != null) {
                TitaniumFeedbackMotionHelper.confirmTap(confirmView)
            }
            close()
            if (canInvoke) callback?.invoke()
        }

        fun close() {
            if (closed) return
            closed = true
            TitaniumFeedbackMotionHelper.stop(panel)
            activity.lifecycle.removeObserver(this)
            if (host.getTag(R.id.student_dialog_active) === this) {
                host.setTag(R.id.student_dialog_active, null)
            }
            dialog.setOnCancelListener(null)
            dialog.setOnDismissListener(null)
            if (dialog.isShowing) dialog.dismiss()
        }

        override fun onStop(owner: LifecycleOwner) = close()
        override fun onDestroy(owner: LifecycleOwner) = close()
    }
}
