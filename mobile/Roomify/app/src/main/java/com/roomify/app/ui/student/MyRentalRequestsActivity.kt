package com.roomify.app.ui.student

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.roomify.app.R
import com.roomify.app.data.remote.api.RentalRequestApi
import com.roomify.app.data.remote.common.ApiResult
import com.roomify.app.data.remote.dto.rentals.RentalRequestResponse
import com.roomify.app.data.remote.network.RetrofitClient
import com.roomify.app.data.repository.RentalRequestRepository
import com.roomify.app.databinding.ActivityMyRentalRequestsBinding
import com.roomify.app.ui.common.feedback.TitaniumDialogHelper
import com.roomify.app.ui.common.feedback.TitaniumFeedbackHelper
import kotlinx.coroutines.launch

/**
 * Theo dõi yêu cầu thuê và hủy yêu cầu theo trạng thái hiện có.
 */
class MyRentalRequestsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMyRentalRequestsBinding
    private lateinit var repository: RentalRequestRepository
    private lateinit var adapter: MyRentalRequestsAdapter
    override fun onCreate(savedInstanceState: Bundle?) {
        setTheme(R.style.Theme_Roomify_Student)
        super.onCreate(savedInstanceState)

        binding =
            ActivityMyRentalRequestsBinding
                .inflate(layoutInflater)

        setContentView(binding.root)

        setupInsets()
        setupRepository()
        setupRecyclerView()
        setupListeners()

        loadRequests()
    }

    // Chỉ hiển thị phản hồi một lần sau khi màn hình đích đã sẵn sàng.
    override fun onResume() {
        super.onResume()
        if (intent.getBooleanExtra("roomify.student.feedback.submitted", false)) {
            intent.removeExtra("roomify.student.feedback.submitted")
            TitaniumFeedbackHelper.success(this, "Đã gửi yêu cầu thuê phòng.")
        }
    }

    private fun setupInsets() {

        ViewCompat
            .setOnApplyWindowInsetsListener(binding.myRentalRequestsRoot) { view, insets ->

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

        repository =
            RentalRequestRepository(
                RetrofitClient.createService(
                    RentalRequestApi::class.java
                )
            )
    }

    private fun setupRecyclerView() {

        adapter =
            MyRentalRequestsAdapter {

                confirmCancel(it)
            }

        binding.rvRentalRequests.apply {

            layoutManager =
                LinearLayoutManager(
                    this@MyRentalRequestsActivity
                )

            adapter =
                this@MyRentalRequestsActivity
                    .adapter
        }
    }

    private fun setupListeners() {
        binding.btnMyContracts
            .setOnClickListener {

                startActivity(
                    Intent(
                        this,
                        MyContractsActivity::class.java
                    )
                )
            }

        binding.btnBack
            .setOnClickListener {
                finish()
            }

        binding.btnRetry
            .setOnClickListener {
                loadRequests()
            }
    }

    private fun loadRequests() {

        showLoading()

        lifecycleScope.launch {

            when (
                val result =
                    repository
                        .getMyRentalRequests(
                            page = 1,
                            pageSize = 20
                        )
            ) {

                is ApiResult.Success -> {

                    val data = result.data

                    val items =
                        data?.items.orEmpty()

                    adapter.submitList(items)

                    binding.progressRequests
                        .isVisible =
                        false

                    binding.tvRequestCount.text =
                        "Bạn có ${data?.totalCount ?: items.size} yêu cầu thuê"

                    if (
                        items.isEmpty()
                    ) {

                        showEmpty()

                    } else {

                        binding.rvRentalRequests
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
        item: RentalRequestResponse
    ) {

        TitaniumDialogHelper.confirm(
            activity = this,
            title = "Hủy yêu cầu thuê?",
            message = "Bạn có chắc muốn hủy yêu cầu thuê \"${item.roomTitle}\"?",
            confirmLabel = "Hủy yêu cầu",
            cancelLabel = "Không",
            type = TitaniumFeedbackHelper.Type.WARNING,
            onConfirm = {
                cancelRequest(item.rentalRequestId)
            }
        )
    }

    private fun cancelRequest(
        requestId: Long
    ) {

        lifecycleScope.launch {

            when (
                val result =
                    repository.cancel(requestId)
            ) {

                is ApiResult.Success -> {

                    TitaniumFeedbackHelper.success(
                        activity = this@MyRentalRequestsActivity,
                        message = "Đã hủy yêu cầu thuê."
                    )

                    loadRequests()
                }

                is ApiResult.Error -> {

                    TitaniumFeedbackHelper.error(
                        activity = this@MyRentalRequestsActivity,
                        message = result.exception.message
                    )
                }

                ApiResult.Loading ->
                    Unit
            }
        }
    }

    private fun showLoading() {

        binding.progressRequests
            .isVisible = true

        binding.rvRentalRequests
            .isVisible = false

        binding.stateContainer
            .isVisible = false
    }

    private fun showEmpty() {

        binding.progressRequests
            .isVisible = false

        binding.rvRentalRequests
            .isVisible = false

        binding.stateContainer
            .isVisible = true

        binding.btnRetry
            .isVisible = false

        binding.tvRequestCount.text =
            "Chưa có yêu cầu thuê"
    }

    private fun showError(
        message: String
    ) {

        binding.progressRequests
            .isVisible = false

        binding.rvRentalRequests
            .isVisible = false

        binding.stateContainer
            .isVisible = true

        binding.btnRetry
            .isVisible = true

        binding.tvStateMessage.text =
            message

        binding.tvRequestCount.text =
            "Không thể tải yêu cầu thuê"
    }
}
