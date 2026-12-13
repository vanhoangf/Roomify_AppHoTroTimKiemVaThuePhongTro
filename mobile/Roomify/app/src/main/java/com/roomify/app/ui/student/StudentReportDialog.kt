package com.roomify.app.ui.student

import androidx.lifecycle.lifecycleScope
import androidx.core.view.isVisible
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.roomify.app.data.remote.api.ReportApi
import com.roomify.app.data.remote.common.ApiResult
import com.roomify.app.data.remote.dto.reports.CreateReportRequest
import com.roomify.app.data.remote.network.RetrofitClient
import com.roomify.app.data.repository.ReportRepository
import com.roomify.app.databinding.DialogStudentReportBinding
import com.roomify.app.ui.common.feedback.TitaniumFeedbackHelper
import kotlinx.coroutines.launch

object StudentReportDialog {
    fun show(activity: RoomDetailActivity, roomId: Long, roomTitle: String) {
        if (activity.isFinishing || activity.isDestroyed || roomId <= 0) return
        val binding = DialogStudentReportBinding.inflate(activity.layoutInflater)
        val dialog = BottomSheetDialog(activity)
        dialog.setContentView(binding.root)
        binding.tvReportRoom.text = roomTitle
        val repository = ReportRepository(RetrofitClient.createService(ReportApi::class.java))
        var sending = false
        binding.btnCancelReport.setOnClickListener { if (!sending) dialog.dismiss() }
        binding.btnSubmitReport.setOnClickListener {
            if (sending) return@setOnClickListener
            val selected = binding.reasonGroup.checkedRadioButtonId
            val reason = binding.reasonGroup.findViewById<android.widget.RadioButton>(selected)?.text?.toString()
            val description = binding.edtReportDescription.text?.toString()?.trim().orEmpty()
            if (reason.isNullOrBlank()) {
                binding.tvReportError.text = "Vui lòng chọn lý do báo cáo."
                binding.tvReportError.isVisible = true
                return@setOnClickListener
            }
            if (description.length > 2000) {
                binding.tilReportDescription.error = "Mô tả tối đa 2000 ký tự."
                return@setOnClickListener
            }
            // Chặn gửi lặp trong khi yêu cầu đang xử lý.
            sending = true
            binding.tvReportError.isVisible = false
            binding.tilReportDescription.error = null
            binding.btnSubmitReport.isEnabled = false
            binding.btnCancelReport.isEnabled = false
            binding.btnSubmitReport.text = "Đang gửi..."
            dialog.setCancelable(false)
            dialog.setCanceledOnTouchOutside(false)
            activity.lifecycleScope.launch {
                try {
                    when (val result = repository.createReport(roomId, CreateReportRequest(reason, description.takeIf { it.isNotBlank() }))) {
                        is ApiResult.Success -> {
                            dialog.dismiss()
                            TitaniumFeedbackHelper.success(activity, "Đã gửi báo cáo. Quản trị viên sẽ kiểm tra.")
                        }
                        is ApiResult.Error -> {
                            // Giữ nội dung để người dùng có thể thử lại.
                            binding.tvReportError.text = result.exception.message
                            binding.tvReportError.isVisible = true
                        }
                        ApiResult.Loading -> Unit
                    }
                } finally {
                    sending = false
                    binding.btnSubmitReport.isEnabled = true
                    binding.btnCancelReport.isEnabled = true
                    binding.btnSubmitReport.text = "Gửi báo cáo"
                    dialog.setCancelable(true)
                    dialog.setCanceledOnTouchOutside(true)
                }
            }
        }
        dialog.show()
        dialog.behavior.state = com.google.android.material.bottomsheet.BottomSheetBehavior.STATE_EXPANDED
    }
}
