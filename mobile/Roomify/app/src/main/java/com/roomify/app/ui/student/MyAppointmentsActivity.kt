package com.roomify.app.ui.student

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.roomify.app.R
import com.roomify.app.data.remote.api.ViewingAppointmentApi
import com.roomify.app.data.remote.common.ApiResult
import com.roomify.app.data.remote.dto.appointments.ViewingAppointmentResponse
import com.roomify.app.data.remote.network.RetrofitClient
import com.roomify.app.data.repository.ViewingAppointmentRepository
import com.roomify.app.databinding.ActivityMyAppointmentsBinding
import com.roomify.app.ui.common.feedback.TitaniumDialogHelper
import com.roomify.app.ui.common.feedback.TitaniumFeedbackHelper
import kotlinx.coroutines.launch

/**
 * Hiển thị lịch xem, hủy lịch và chấp nhận giờ đề xuất.
 */
class MyAppointmentsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMyAppointmentsBinding
    private lateinit var repository: ViewingAppointmentRepository
    private lateinit var adapter: MyAppointmentsAdapter
    private var actionRunning = false

    override fun onCreate(savedInstanceState: Bundle?) {
        setTheme(R.style.Theme_Roomify_Student)
        super.onCreate(savedInstanceState)

        binding =
            ActivityMyAppointmentsBinding
                .inflate(layoutInflater)

        setContentView(binding.root)

        setupInsets()
        setupRepository()
        setupRecyclerView()
        setupListeners()

        loadAppointments()
    }

    // Chỉ hiển thị phản hồi một lần sau khi màn hình đích đã sẵn sàng.
    override fun onResume() {
        super.onResume()
        if (intent.getBooleanExtra("roomify.student.feedback.submitted", false)) {
            intent.removeExtra("roomify.student.feedback.submitted")
            TitaniumFeedbackHelper.success(this, "Đã gửi yêu cầu đặt lịch xem phòng.")
        }
    }

    private fun setupInsets() {

        val root = binding.myAppointmentsRoot

        ViewCompat
            .setOnApplyWindowInsetsListener(root) { view, insets ->

                val bars =
                    insets.getInsets(
                        WindowInsetsCompat
                            .Type.systemBars()
                    )

                view.setPadding(
                    bars.left,
                    bars.top,
                    bars.right,
                    bars.bottom
                )

                insets
            }
    }

    private fun setupRepository() {

        RetrofitClient.initialize(applicationContext)

        val api =
            RetrofitClient.createService(
                ViewingAppointmentApi::class.java
            )

        repository =
            ViewingAppointmentRepository(api)
    }

    private fun setupRecyclerView() {

        adapter =
            MyAppointmentsAdapter(

                onCancel = {
                    confirmCancel(it)
                },

                onAcceptProposal = {
                    confirmAcceptProposal(it)
                }
            )

        binding.rvAppointments.apply {

            layoutManager =
                LinearLayoutManager(
                    this@MyAppointmentsActivity
                )

            adapter =
                this@MyAppointmentsActivity
                    .adapter
        }
    }

    private fun setupListeners() {

        binding.btnBack
            .setOnClickListener {

                finish()
            }

        binding.btnRetry
            .setOnClickListener {

                loadAppointments()
            }
    }

    private fun loadAppointments() {

        showLoading()

        lifecycleScope.launch {

            when (
                val result =
                    repository
                        .getMyAppointments(
                            page = 1,
                            pageSize = 20
                        )
            ) {

                is ApiResult.Success -> {

                    val data = result.data

                    val items =
                        data?.items
                            .orEmpty()

                    adapter.submitList(items)

                    binding.progressAppointments
                        .isVisible =
                        false

                    binding.tvAppointmentCount.text =
                        "Bạn có ${data?.totalCount ?: items.size} lịch hẹn"

                    if (
                        items.isEmpty()
                    ) {

                        showEmpty()

                    } else {

                        binding.rvAppointments
                            .isVisible =
                            true

                        binding.stateContainer
                            .isVisible =
                            false
                    }
                }

                is ApiResult.Error -> {

                    showError(result.exception.message)
                }

                ApiResult.Loading ->
                    Unit
            }
        }
    }

    private fun confirmCancel(
        item: ViewingAppointmentResponse
    ) {

        TitaniumDialogHelper.confirm(
            activity = this,
            title = "Hủy lịch xem phòng?",
            message = "Bạn có chắc muốn hủy lịch xem \"${item.roomTitle}\"?",
            confirmLabel = "Hủy lịch",
            cancelLabel = "Không",
            type = TitaniumFeedbackHelper.Type.WARNING,
            onConfirm = {
                cancelAppointment(item.appointmentId)
            }
        )
    }

    private fun cancelAppointment(
        appointmentId: Long
    ) {

        if (actionRunning) {
            return
        }

        actionRunning = true

        binding.progressAppointments
            .isVisible = true

        lifecycleScope.launch {

            when (
                val result =
                    repository.cancel(appointmentId)
            ) {

                is ApiResult.Success -> {

                    TitaniumFeedbackHelper.success(
                        activity = this@MyAppointmentsActivity,
                        message = "Đã hủy lịch xem phòng."
                    )

                    actionRunning =
                        false

                    loadAppointments()
                }

                is ApiResult.Error -> {

                    actionRunning =
                        false

                    binding.progressAppointments
                        .isVisible = false

                    showToast(result.exception.message)
                }

                ApiResult.Loading ->
                    Unit
            }
        }
    }

    private fun confirmAcceptProposal(
        item: ViewingAppointmentResponse
    ) {

        TitaniumDialogHelper.confirm(
            activity = this,
            title = "Chấp nhận giờ mới?",
            message = "Xác nhận sử dụng thời gian mới do chủ trọ đề xuất?",
            confirmLabel = "Chấp nhận",
            cancelLabel = "Để sau",
            type = TitaniumFeedbackHelper.Type.INFORMATION,
            onConfirm = {
                acceptProposal(item.appointmentId)
            }
        )
    }

    private fun acceptProposal(
        appointmentId: Long
    ) {

        if (actionRunning) {
            return
        }

        actionRunning = true

        binding.progressAppointments
            .isVisible = true

        lifecycleScope.launch {

            when (
                val result =
                    repository
                        .acceptProposal(appointmentId)
            ) {

                is ApiResult.Success -> {

                    TitaniumFeedbackHelper.success(
                        activity = this@MyAppointmentsActivity,
                        message = "Đã chấp nhận giờ xem mới."
                    )

                    actionRunning =
                        false

                    loadAppointments()
                }

                is ApiResult.Error -> {

                    actionRunning =
                        false

                    binding.progressAppointments
                        .isVisible = false

                    showToast(result.exception.message)
                }

                ApiResult.Loading ->
                    Unit
            }
        }
    }

    private fun showLoading() {

        binding.progressAppointments
            .isVisible =
            true

        binding.rvAppointments
            .isVisible =
            false

        binding.stateContainer
            .isVisible =
            false

        binding.tvAppointmentCount.text =
            "Đang tải lịch hẹn..."
    }

    private fun showEmpty() {

        binding.progressAppointments
            .isVisible =
            false

        binding.rvAppointments
            .isVisible =
            false

        binding.stateContainer
            .isVisible =
            true

        binding.btnRetry
            .isVisible =
            false

        binding.tvStateMessage.text =
            "Bạn chưa có lịch hẹn xem phòng."
    }

    private fun showError(
        message: String
    ) {

        binding.progressAppointments
            .isVisible =
            false

        binding.rvAppointments
            .isVisible =
            false

        binding.stateContainer
            .isVisible =
            true

        binding.btnRetry
            .isVisible =
            true

        binding.tvStateMessage.text =
            message

        binding.tvAppointmentCount.text =
            "Không thể tải lịch hẹn"
    }

    private fun showToast(
        message: String
    ) {

        TitaniumFeedbackHelper.error(
            activity = this,
            message = message
        )
    }
}
