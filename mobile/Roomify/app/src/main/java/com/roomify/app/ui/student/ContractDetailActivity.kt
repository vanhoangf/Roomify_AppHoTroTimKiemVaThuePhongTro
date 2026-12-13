package com.roomify.app.ui.student

import androidx.activity.result.contract.ActivityResultContracts
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.CancellationException
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.annotation.RequiresApi
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import com.roomify.app.R
import com.roomify.app.data.remote.api.RentalContractApi
import com.roomify.app.data.remote.common.ApiResult
import com.roomify.app.data.remote.dto.contracts.RentalContractResponse
import com.roomify.app.data.remote.network.RetrofitClient
import com.roomify.app.data.repository.RentalContractRepository
import com.roomify.app.databinding.ActivityContractDetailBinding
import com.roomify.app.ui.common.feedback.TitaniumDialogHelper
import com.roomify.app.ui.common.feedback.TitaniumFeedbackHelper
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

class ContractDetailActivity : AppCompatActivity() {

    companion object {

        const val EXTRA_CONTRACT_ID =
            "extra_contract_id"
    }

    private lateinit var binding: ActivityContractDetailBinding

    private lateinit var repository: RentalContractRepository

    private var contractId =
        -1L

    private var currentContract:
            RentalContractResponse? =
        null

    private var isExporting = false

    // Chọn nơi lưu bằng Storage Access Framework, không cần quyền bộ nhớ.
    private val savePdf = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            val contract = currentContract
            if (contract != null) exportPdf(uri, contract)
            else TitaniumFeedbackHelper.warning(this, "Vui lòng tải lại hợp đồng rồi thử lại.")
        }
    }

    private fun exportPdf(uri: Uri, contract: RentalContractResponse) {
        if (isExporting) return
        isExporting = true
        binding.btnExportPdf.isEnabled = false
        lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val output = contentResolver.openOutputStream(uri, "wt")
                        ?: error("Không thể mở file đích.")
                    output.use { StudentContractPdfHelper.write(contract, it) }
                }
                TitaniumFeedbackHelper.success(this@ContractDetailActivity, "Đã lưu bản sao hợp đồng PDF.")
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                TitaniumFeedbackHelper.error(this@ContractDetailActivity, "Không thể lưu PDF. Vui lòng thử lại.")
            } finally {
                isExporting = false
                binding.btnExportPdf.isEnabled = currentContract != null && binding.btnContractFile.isEnabled
            }
        }
    }

    private val money =
        NumberFormat.getCurrencyInstance(
            Locale.forLanguageTag("vi-VN")
        )

    @RequiresApi(Build.VERSION_CODES.O)
    override fun onCreate(savedInstanceState: Bundle?) {
        // Áp dụng giao diện Titanium Core dành riêng cho Student.
        setTheme(R.style.Theme_Roomify_Student)

        super.onCreate(savedInstanceState)

        binding = ActivityContractDetailBinding
                .inflate(layoutInflater)

        setContentView(binding.root)

        contractId =
            intent.getLongExtra(
                EXTRA_CONTRACT_ID,
                -1L
            )

        setupInsets()
        setupRepository()
        setupListeners()

        loadDetail()
    }

    // SYSTEM BAR

    private fun setupInsets() {
        ViewCompat
            .setOnApplyWindowInsetsListener(binding.contractDetailRoot) { view, insets ->

                val bars =
                    insets.getInsets(
                        WindowInsetsCompat
                            .Type
                            .systemBars()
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

    // KHỞI TẠO REPOSITORY

    private fun setupRepository() {
        RetrofitClient.initialize(applicationContext)

        repository =
            RentalContractRepository(
                RetrofitClient.createService(RentalContractApi::class.java)
            )
    }

    // SỰ KIỆN GIAO DIỆN

    @RequiresApi(Build.VERSION_CODES.O)
    private fun setupListeners() {
        binding.btnReview
            .setOnClickListener {

                val contract = currentContract
                        ?: return@setOnClickListener

                startActivity(
                    Intent(
                        this,
                        CreateReviewActivity::class.java
                    ).apply {

                        putExtra(
                            CreateReviewActivity.EXTRA_CONTRACT_ID,
                            contract.contractId
                        )

                        putExtra(
                            CreateReviewActivity.EXTRA_ROOM_TITLE,
                            contract.roomTitle

           )
                    }
                )
            }

        // Back
        binding.btnBack
            .setOnClickListener {

                finish()
            }

        // Activate contract
        binding.btnActivate
            .setOnClickListener {

                confirmActivate()
            }

        // Cancel contract
        binding.btnCancel
            .setOnClickListener {

                confirmCancel()
            }

        // Contract file
        binding.btnContractFile
            .setOnClickListener {

                openContractFile()
            }

        binding.btnExportPdf.setOnClickListener {
            val contract = currentContract ?: return@setOnClickListener
            if (isExporting) return@setOnClickListener
            val code = contract.contractCode.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(80)
            try {
                savePdf.launch("Roomify_${contract.contractId}_${code}.pdf")
            } catch (_: Exception) {
                TitaniumFeedbackHelper.error(this, "Không thể mở trình chọn vị trí lưu.")
            }
        }

        // Payments
        binding.btnPayments
            .setOnClickListener {

                startActivity(
                    Intent(
                        this,
                        MyPaymentsActivity::class.java
                    )
                )
            }
    }

    // TẢI CHI TIẾT

    @RequiresApi(Build.VERSION_CODES.O)
    private fun loadDetail() {
        if (contractId <= 0L) {

            Toast.makeText(
                this,
                "Không tìm thấy hợp đồng.",
                Toast.LENGTH_SHORT
            ).show()

            finish()
            return
        }

        binding.progressDetail
            .isVisible =
            true

        binding.scrollContent
            .isVisible =
            false

        lifecycleScope.launch {

            when (
                val result = repository.getDetail(contractId)
            ) {

                is ApiResult.Success -> {

                    val contract = result.data

                    if (contract == null) {

                        Toast.makeText(
                            this@ContractDetailActivity,
                            "Không nhận được dữ liệu hợp đồng.",
                            Toast.LENGTH_LONG
                        ).show()

                        finish()
                        return@launch
                    }

                    showContract(contract)
                }

                is ApiResult.Error -> {

                    binding.progressDetail
                        .isVisible =
                        false

                    Toast.makeText(
                        this@ContractDetailActivity,
                        result.exception.message,
                        Toast.LENGTH_LONG
                    ).show()

                    finish()
                }

                ApiResult.Loading -> {
                    // Không cần xử lý
                }
            }
        }
    }

    // SHOW CONTRACT

    @RequiresApi(Build.VERSION_CODES.O)
    private fun showContract(contract: RentalContractResponse) {
        currentContract = contract
        binding.btnExportPdf.isEnabled = !isExporting

        binding.progressDetail
            .isVisible =
            false

        binding.scrollContent
            .isVisible =
            true

        // Contract code
        binding.tvContractCode.text =
            contract.contractCode

        // Room
        binding.tvRoomTitle.text =
            contract.roomTitle

        binding.tvPropertyName.text =
            contract.propertyName

        // Terms
        binding.tvTerms.text =
            contract.terms
                ?.takeIf {
                    it.isNotBlank()
                }
                ?: "Chưa có điều khoản bổ sung."

        // Main contract information
        binding.tvContractInfo.text =
            buildString {

                append(
                    "Chủ trọ: "
                )

                append(contract.landlordName)

                append("\n")

                append(
                    "Sinh viên: "
                )

                append(contract.studentName)

                append("\n\n")

                append(
                    "Ngày bắt đầu: "
                )

                append(
                    formatDate(contract.startDate)
                )

                append("\n")

                append(
                    "Ngày kết thúc: "
                )

                append(
                    formatDate(contract.endDate)
                )

                append("\n\n")

                append(
                    "Tiền thuê: "
                )

                append(
                    money.format(contract.monthlyRent)
                )

                append(
                    "/tháng"
                )

                append("\n")

                append(
                    "Tiền cọc: "
                )

                append(
                    money.format(contract.depositAmount)
                )
            }

        showStatus(contract)

        showActions(contract)

        showContractFileButton(contract)
        val normalizedStatus = contract.status
                .trim()
                .uppercase(Locale.ROOT)

        binding.btnReview.visibility =
            if (
                normalizedStatus == "ACTIVE" ||
                normalizedStatus == "COMPLETED"
            ) {
                View.VISIBLE
            } else {
                View.GONE
            }
    }

    // TRẠNG THÁI

    private fun showStatus(contract: RentalContractResponse) {
        val status = contract.status
                .uppercase(Locale.ROOT)

        binding.chipStatus.text =
            when (status) {

                "PENDING" ->
                    "Chờ kích hoạt"

                "ACTIVE" ->
                    "Đang hiệu lực"

                "COMPLETED" ->
                    "Đã hoàn thành"

                "CANCELLED" ->
                    "Đã hủy"

                else ->
                    status
            }

        val colorRes =
            when (status) {

                "ACTIVE",
                "COMPLETED" ->
                    R.color.student_success

                "CANCELLED" ->
                    R.color.student_error

                else ->
                    R.color.student_warning
            }

        binding.chipStatus
            .setTextColor(
                ContextCompat.getColor(
                    this,
                    colorRes
                )
            )
    }

    // HIỂN THỊ THAO TÁC

    private fun showActions(contract: RentalContractResponse) {
        val status = contract.status
                .trim()
                .uppercase(Locale.ROOT)

        // Review nằm trong phần scroll
        binding.btnReview.visibility =
            if (
                status == "ACTIVE" ||
                status == "COMPLETED"
            ) {
                View.VISIBLE
            } else {
                View.GONE
            }

        // Payment luôn có thể mở để xem danh sách
        binding.btnPayments.visibility =
            View.VISIBLE

        // Chỉ PENDING mới kích hoạt
        binding.btnActivate.visibility =
            if (status == "PENDING") {
                View.VISIBLE
            } else {
                View.GONE
            }

        // PENDING hoặc ACTIVE mới được hủy
        binding.btnCancel.visibility =
            if (
                status == "PENDING" ||
                status == "ACTIVE"
            ) {
                View.VISIBLE
            } else {
                View.GONE
            }

        // Thanh action dưới chỉ phục vụ Activate / Cancel
        binding.actionContainer.visibility =
            if (
                status == "PENDING" ||
                status == "ACTIVE"
            ) {
                View.VISIBLE
            } else {
                View.GONE
            }
    }

    // CONTRACT FILE

    private fun showContractFileButton(contract: RentalContractResponse) {
        binding.btnContractFile.visibility =
            if (
                contract.contractFileUrl
                    .isNullOrBlank()
            ) {

                View.GONE

            } else {

                View.VISIBLE
            }
    }

    private fun openContractFile() {
        val url = currentContract
                ?.contractFileUrl
                ?.trim()
                ?.takeIf {
                    it.isNotBlank()
                }
                ?: return

        try {

            startActivity(
                Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse(url)
                )
            )

        } catch (
            exception: Exception
        ) {

            TitaniumFeedbackHelper.error(
                activity = this,
                message = "Không thể mở file hợp đồng."
            )
        }
    }

    // ACTIVATE

    @RequiresApi(Build.VERSION_CODES.O)
    private fun confirmActivate() {
        TitaniumDialogHelper.confirm(
            activity = this,
            title = "Kích hoạt hợp đồng?",
            message = "Sau khi kích hoạt, phòng sẽ được ghi nhận là đã thuê.",
            confirmLabel = "Kích hoạt",
            cancelLabel = "Để sau",
            type = TitaniumFeedbackHelper.Type.INFORMATION,
            onConfirm = {
                activate()
            }
        )
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun activate() {
        setActionLoading(true)

        lifecycleScope.launch {

            try {

                when (
                    val result = repository.activate(contractId)
                ) {

                    is ApiResult.Success -> {

                        TitaniumFeedbackHelper.success(
                            activity = this@ContractDetailActivity,
                            message = "Hợp đồng đã được kích hoạt."
                        )

                        result.data
                            ?.let {

                                showContract(it)
                            }
                    }

                    is ApiResult.Error -> {

                        TitaniumFeedbackHelper.error(
                            activity = this@ContractDetailActivity,
                            message = result.exception.message
                        )
                    }

                    ApiResult.Loading -> {
                        // Không cần xử lý
                    }
                }

            } finally {

                setActionLoading(false)
            }
        }
    }

    // CANCEL

    @RequiresApi(Build.VERSION_CODES.O)
    private fun confirmCancel() {
        TitaniumDialogHelper.confirm(
            activity = this,
            title = "Hủy hợp đồng?",
            message = "Bạn có chắc muốn hủy hợp đồng này?",
            confirmLabel = "Hủy hợp đồng",
            cancelLabel = "Không",
            type = TitaniumFeedbackHelper.Type.WARNING,
            onConfirm = {
                cancel()
            }
        )
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun cancel() {
        setActionLoading(true)

        lifecycleScope.launch {

            try {

                when (
                    val result = repository.cancel(contractId)
                ) {

                    is ApiResult.Success -> {

                        TitaniumFeedbackHelper.success(
                            activity = this@ContractDetailActivity,
                            message = "Đã hủy hợp đồng."
                        )

                        result.data
                            ?.let {

                                showContract(it)
                            }
                    }

                    is ApiResult.Error -> {

                        TitaniumFeedbackHelper.error(
                            activity = this@ContractDetailActivity,
                            message = result.exception.message
                        )
                    }

                    ApiResult.Loading -> {
                        // Không cần xử lý
                    }
                }

            } finally {

                setActionLoading(false)
            }
        }
    }

    // ACTION LOADING

    private fun setActionLoading(loading: Boolean) {
        binding.btnExportPdf.isEnabled = !loading && !isExporting && currentContract != null
        binding.btnActivate
            .isEnabled =
            !loading

        binding.btnCancel
            .isEnabled =
            !loading

        binding.btnPayments
            .isEnabled =
            !loading

        binding.btnContractFile
            .isEnabled =
            !loading
    }

    // DATE FORMAT

    @RequiresApi(Build.VERSION_CODES.O)
    private fun formatDate(value: String?): String {
        if (
            value.isNullOrBlank()
        ) {

            return "Chưa xác định"
        }

        return runCatching {

            LocalDate
                .parse(value)
                .format(
                    DateTimeFormatter
                        .ofPattern(
                            "dd/MM/yyyy"
                        )
                )

        }.getOrElse {

            value
        }
    }
}
