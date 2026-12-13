package com.roomify.app.ui.student

import android.content.res.ColorStateList
import android.view.View
import androidx.core.content.ContextCompat
import com.roomify.app.R
import com.roomify.app.databinding.ViewStudentSystemStateBinding

/**
 * Quản lý trạng thái hiển thị dành riêng cho Student.
 *
 * Bao gồm:
 * - Loading State.
 * - Content State.
 * - Empty State.
 * - Offline State.
 * - Error State.
 *
 * Helper chỉ cập nhật giao diện.
 * Activity chịu trách nhiệm gọi API và xử lý nghiệp vụ.
 */
object StudentStateHelper {

    // 01. HIỂN THỊ TRẠNG THÁI ĐANG TẢI

    /**
     * Hiển thị trạng thái đang tải dữ liệu.
     */
    fun showLoading(
        binding: ViewStudentSystemStateBinding,
        title: String? = null,
        description: String? = null
    ) {

        val context = binding.root.context

        render(
            binding = binding,
            state = StudentUiState.LOADING,
            label = context.getString(
                R.string.student_state_loading_label
            ),
            title = title ?: context.getString(
                R.string.student_state_loading_title
            ),
            description = description ?: context.getString(
                R.string.student_state_loading_description
            ),
            iconRes = null,
            colorRes = R.color.student_primary
        )
    }

    // 02. HIỂN THỊ TRẠNG THÁI KHÔNG DỮ LIỆU

    /**
     * Sử dụng khi tải dữ liệu thành công
     * nhưng danh sách kết quả đang rỗng.
     */
    fun showEmpty(
        binding: ViewStudentSystemStateBinding,
        title: String? = null,
        description: String? = null,
        iconRes: Int = R.drawable.student_ic_empty,
        actionText: String? = null,
        actionIconRes: Int = R.drawable.student_ic_search,
        onAction: (() -> Unit)? = null
    ) {

        val context = binding.root.context

        render(
            binding = binding,
            state = StudentUiState.EMPTY,
            label = context.getString(
                R.string.student_state_empty_label
            ),
            title = title ?: context.getString(
                R.string.student_state_empty_title
            ),
            description = description ?: context.getString(
                R.string.student_state_empty_description
            ),
            iconRes = iconRes,
            colorRes = R.color.student_secondary,
            actionText = actionText,
            actionIconRes = actionIconRes,
            onAction = onAction
        )
    }

    // 03. HIỂN THỊ TRẠNG THÁI MẤT KẾT NỐI

    /**
     * Sử dụng khi xác định được lỗi kết nối mạng.
     */
    fun showOffline(
        binding: ViewStudentSystemStateBinding,
        description: String? = null,
        onRetry: (() -> Unit)? = null
    ) {

        val context = binding.root.context

        render(
            binding = binding,
            state = StudentUiState.OFFLINE,
            label = context.getString(
                R.string.student_state_offline_label
            ),
            title = context.getString(
                R.string.student_state_offline_title
            ),
            description = description ?: context.getString(
                R.string.student_state_offline_description
            ),
            iconRes = R.drawable.student_ic_offline,
            colorRes = R.color.student_error,
            actionText = context.getString(
                R.string.student_state_retry
            ),
            actionIconRes = R.drawable.student_ic_refresh,
            onAction = onRetry
        )
    }

    // 04. HIỂN THỊ TRẠNG THÁI LỖI

    /**
     * Sử dụng khi quá trình tải hoặc xử lý
     * dữ liệu xảy ra lỗi.
     */
    fun showError(
        binding: ViewStudentSystemStateBinding,
        title: String? = null,
        description: String? = null,
        onRetry: (() -> Unit)? = null
    ) {

        val context = binding.root.context

        render(
            binding = binding,
            state = StudentUiState.ERROR,
            label = context.getString(
                R.string.student_state_error_label
            ),
            title = title ?: context.getString(
                R.string.student_state_error_title
            ),
            description = description ?: context.getString(
                R.string.student_state_error_description
            ),
            iconRes = R.drawable.student_ic_warning,
            colorRes = R.color.student_warning,
            actionText = context.getString(
                R.string.student_state_retry
            ),
            actionIconRes = R.drawable.student_ic_refresh,
            onAction = onRetry
        )
    }

    // 05. HIỂN THỊ NỘI DUNG BÌNH THƯỜNG

    /**
     * Ẩn System State khi dữ liệu đã sẵn sàng.
     *
     * Activity tự quyết định việc hiển thị
     * RecyclerView hoặc khu vực nội dung chính.
     */
    fun showContent(
        binding: ViewStudentSystemStateBinding
    ) {

        // Dừng hiệu ứng đang chạy trên khung trạng thái
        StudentMotionHelper.reset(binding.root)

        // Ẩn ProgressBar
        binding.progressStudentState.visibility =
            View.GONE

        // Ẩn toàn bộ khung trạng thái
        binding.root.visibility = View.GONE

        // Xóa listener cũ
        binding.btnStudentStateAction
            .setOnClickListener(null)

        // Ẩn nút hành động
        binding.btnStudentStateAction.visibility =
            View.GONE
    }

    // 06. CẬP NHẬT GIAO DIỆN TRẠNG THÁI

    /**
     * Phương thức dùng chung để cập nhật
     * các thành phần của System State.
     */
    private fun render(
        binding: ViewStudentSystemStateBinding,
        state: StudentUiState,
        label: String,
        title: String,
        description: String,
        iconRes: Int?,
        colorRes: Int,
        actionText: String? = null,
        actionIconRes: Int? = null,
        onAction: (() -> Unit)? = null
    ) {

        val context = binding.root.context

        // Kiểm tra trạng thái hiển thị trước đó
        val wasHidden =
            binding.root.visibility != View.VISIBLE

        // Lấy màu theo trạng thái
        val color = ContextCompat.getColor(
            context,
            colorRes
        )

        // 01. Hiển thị khung trạng thái

        binding.root.visibility = View.VISIBLE

        // 02. Cập nhật nhãn kỹ thuật

        binding.txtStudentStateLabel.text = label

        binding.txtStudentStateLabel
            .setTextColor(color)

        // 03. Cập nhật nội dung

        binding.txtStudentStateTitle.text = title

        binding.txtStudentStateDescription.text =
            description

        // 04. Cập nhật Loading và Icon

        val isLoading =
            state == StudentUiState.LOADING

        binding.progressStudentState.visibility =
            if (isLoading) {
                View.VISIBLE
            } else {
                View.GONE
            }

        binding.imgStudentStateIcon.visibility =
            if (!isLoading && iconRes != null) {
                View.VISIBLE
            } else {
                View.GONE
            }

        if (iconRes != null) {

            binding.imgStudentStateIcon
                .setImageResource(iconRes)

            binding.imgStudentStateIcon.imageTintList =
                ColorStateList.valueOf(color)
        }

        // 05. Xóa hành động của trạng thái cũ

        binding.btnStudentStateAction
            .setOnClickListener(null)

        // 06. Cập nhật nút hành động

        val hasAction =
            !actionText.isNullOrBlank() &&
                    onAction != null &&
                    !isLoading

        if (hasAction) {

            binding.btnStudentStateAction.visibility =
                View.VISIBLE

            binding.btnStudentStateAction.text =
                actionText

            binding.btnStudentStateAction.isEnabled =
                true

            if (actionIconRes != null) {

                binding.btnStudentStateAction
                    .setIconResource(actionIconRes)

            } else {

                binding.btnStudentStateAction.icon =
                    null
            }

            binding.btnStudentStateAction
                .setOnClickListener { view ->

                    // Phản hồi xúc giác khi thao tác
                    StudentHapticHelper.tap(view)

                    // Thực hiện hành động do Activity cung cấp
                    onAction?.invoke()
                }

        } else {

            binding.btnStudentStateAction.visibility =
                View.GONE
        }

        // 07. Hiệu ứng HUD Reveal

        if (wasHidden && !isLoading) {

            StudentMotionHelper.reveal(
                binding.root
            )

        } else {

            StudentMotionHelper.reset(
                binding.root
            )
        }
    }
}
