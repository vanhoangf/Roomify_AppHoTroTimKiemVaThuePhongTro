package com.roomify.app.ui.student

import android.os.Bundle
import android.graphics.BitmapFactory
import androidx.activity.result.contract.ActivityResultContracts
import com.bumptech.glide.Glide
import okhttp3.MultipartBody
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.CancellationException
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import com.roomify.app.R
import com.roomify.app.data.remote.api.PaymentApi
import com.roomify.app.data.remote.common.ApiResult
import com.roomify.app.data.remote.dto.payments.PaymentResponse
import com.roomify.app.data.remote.dto.payments.SubmitPaymentRequest
import com.roomify.app.data.remote.network.RetrofitClient
import com.roomify.app.data.repository.PaymentRepository
import com.roomify.app.databinding.ActivityPaymentDetailBinding
import com.roomify.app.ui.common.feedback.TitaniumDialogHelper
import com.roomify.app.ui.common.feedback.TitaniumFeedbackHelper
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

class PaymentDetailActivity : AppCompatActivity() {

    companion object {

        const val EXTRA_PAYMENT_ID =
            "extra_payment_id"
    }

    private lateinit var binding: ActivityPaymentDetailBinding

    private lateinit var repository: PaymentRepository

    private var paymentId =
        -1L

    private var currentPayment:
            PaymentResponse? =
        null

    private var isSubmitting =
        false

    private var selectedFile: MultipartBody.Part? = null
    private var selecting = false
    private val picker = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null && canSubmit()) {
            selecting = true
            setLoadingActions(true)
            lifecycleScope.launch {
                try {
                    val bytes = withContext(Dispatchers.IO) {
                        contentResolver.openInputStream(uri)?.use { input ->
                            val output = java.io.ByteArrayOutputStream()
                            val buffer = ByteArray(8192)
                            while (true) {
                                val n = input.read(buffer)
                                if (n < 0) break
                                if (output.size() + n > 5 * 1024 * 1024) error("Ảnh vượt quá 5 MB.")
                                output.write(buffer, 0, n)
                            }
                            output.toByteArray()
                        } ?: error("Không thể đọc ảnh.")
                    }
                    val png = bytes.size >= 8 && bytes.take(8).map { it.toInt() and 255 } == listOf(137,80,78,71,13,10,26,10)
                    val jpg = bytes.size >= 3 && bytes.take(3).map { it.toInt() and 255 } == listOf(255,216,255)
                    require(png || jpg) { "Chỉ hỗ trợ JPG hoặc PNG." }
                    val mime = if (png) "image/png" else "image/jpeg"
                    selectedFile = MultipartBody.Part.createFormData("file", if (png) "proof.png" else "proof.jpg", bytes.toRequestBody(mime.toMediaType()))
                    Glide.with(this@PaymentDetailActivity).load(bytes).into(binding.ivProof)
                    binding.ivProof.isVisible = true
                    binding.tvProofInfo.text = "Đã chọn ảnh minh chứng"
                } catch (e: CancellationException) { throw e }
                catch (e: Exception) { TitaniumFeedbackHelper.error(this@PaymentDetailActivity, e.message ?: "Không thể chọn ảnh.") }
                finally { selecting = false; setLoadingActions(false) }
            }
        }
    }

    private fun canSubmit(): Boolean = currentPayment?.let {
        it.status.equals("PENDING", true) && it.paymentMethod.isNullOrBlank() && it.proofImageUrl.isNullOrBlank()
    } == true

    private val money =
        NumberFormat.getCurrencyInstance(
            Locale.forLanguageTag("vi-VN")
        )

    private val paymentMethods =
        listOf(
            "Chuyển khoản ngân hàng",
            "Tiền mặt",
            "Khác"
        )

    override fun onCreate(savedInstanceState: Bundle?) {
        setTheme(R.style.Theme_Roomify_Student)
        super.onCreate(savedInstanceState)

        binding = ActivityPaymentDetailBinding.inflate(layoutInflater)

        setContentView(binding.root)

        paymentId =
            intent.getLongExtra(
                EXTRA_PAYMENT_ID,
                -1L
            )

        setupInsets()
        setupRepository()
        setupPaymentMethods()
        setupListeners()

        loadPayment()
    }

    private fun setupInsets() {
        ViewCompat
            .setOnApplyWindowInsetsListener(binding.paymentDetailRoot) { view, insets ->

                val bars =
                    insets.getInsets(
                        WindowInsetsCompat
                            .Type.systemBars()
                    )

                // Tính cả vùng bàn phím để giữ thanh thao tác trong màn hình.
                val ime = insets.getInsets(WindowInsetsCompat.Type.ime())

                view.setPadding(
                    bars.left,
                    bars.top,
                    bars.right,
                    maxOf(bars.bottom, ime.bottom)
                )

                insets
            }
    }

    private fun setupRepository() {
        RetrofitClient.initialize(applicationContext)

        repository =
            PaymentRepository(
                RetrofitClient.createService(PaymentApi::class.java)
            )
    }

    private fun setupPaymentMethods() {
        binding.actPaymentMethod
            .setAdapter(
                ArrayAdapter(
                    this,
                    android.R.layout
                        .simple_dropdown_item_1line,
                    paymentMethods
                )
            )
    }

    private fun setupListeners() {
        binding.btnChooseProof.setOnClickListener { if (canSubmit() && !isSubmitting && !selecting) picker.launch("image/*") }
        binding.btnRemoveProof.setOnClickListener {
            selectedFile = null
            Glide.with(this).clear(binding.ivProof)
            binding.ivProof.isVisible = false
            binding.tvProofInfo.text = "JPG, PNG · Tối đa 5 MB"
        }
        binding.btnViewProof.setOnClickListener { loadSavedProof() }

        binding.btnBack
            .setOnClickListener {
                finish()
            }

        binding.btnSubmit
            .setOnClickListener {
                submitPayment()
            }

        binding.btnCancel
            .setOnClickListener {
                confirmCancel()
            }
    }

    private fun loadPayment() {
        if (paymentId <= 0L) {

            Toast.makeText(
                this,
                "Không tìm thấy khoản thanh toán.",
                Toast.LENGTH_SHORT
            ).show()

            finish()
            return
        }

        binding.progressDetail
            .isVisible = true

        binding.scrollContent
            .isVisible = false

        binding.actionContainer
            .isVisible = false

        lifecycleScope.launch {

            when (
                val result = repository.getDetail(paymentId)
            ) {

                is ApiResult.Success -> {

                    val payment = result.data

                    if (payment == null) {

                        Toast.makeText(
                            this@PaymentDetailActivity,
                            "Không nhận được dữ liệu thanh toán.",
                            Toast.LENGTH_LONG
                        ).show()

                        finish()
                        return@launch
                    }

                    showPayment(payment)
                }

                is ApiResult.Error -> {

                    binding.progressDetail
                        .isVisible = false

                    Toast.makeText(
                        this@PaymentDetailActivity,
                        result.exception.message,
                        Toast.LENGTH_LONG
                    ).show()

                    finish()
                }

                ApiResult.Loading -> Unit
            }
        }
    }

    private fun showPayment(payment: PaymentResponse) {
        currentPayment = payment
        selectedFile = null
        Glide.with(this).clear(binding.ivProof)
        binding.ivProof.isVisible = false
        binding.btnViewProof.isVisible = !payment.proofImageUrl.isNullOrBlank()
        binding.tvProofInfo.text = if (payment.proofImageUrl.isNullOrBlank()) "JPG, PNG · Tối đa 5 MB" else "Đã gửi minh chứng"

        binding.progressDetail
            .isVisible = false

        binding.scrollContent
            .isVisible = true

        binding.tvPaymentType.text =
            getPaymentTypeText(payment.paymentType)

        binding.tvAmount.text =
            money.format(payment.amount)

        binding.tvRoomTitle.text =
            payment.roomTitle

        binding.tvContractCode.text =
            "Hợp đồng: ${payment.contractCode}"

        binding.tvDueDate.text =
            payment.dueDate?.let {

                "Hạn thanh toán: ${formatDate(it)}"

            } ?: "Không có hạn thanh toán"

        showStatus(payment.status)

        fillPaymentInformation(payment)

        showConfirmationInformation(payment)

        showActions(payment.status)
    }

    private fun fillPaymentInformation(payment: PaymentResponse) {
        binding.actPaymentMethod
            .setText(
                when (
                    payment.paymentMethod
                        ?.uppercase(Locale.ROOT)
                ) {

                    "BANK_TRANSFER" ->
                        "Chuyển khoản ngân hàng"

                    "CASH" ->
                        "Tiền mặt"

                    "OTHER" ->
                        "Khác"

                    else ->
                        ""
                },
                false
            )

        binding.edtTransactionReference
            .setText(
                payment.transactionReference
                    .orEmpty()
            )


        binding.edtNote
            .setText(
                payment.note
                    .orEmpty()
            )
    }

    private fun showStatus(statusValue: String) {
        val status = statusValue.uppercase(Locale.ROOT)

        binding.chipStatus.text =
            when (status) {

                "PENDING" ->
                    if (canSubmit()) "Chờ thanh toán" else "Chờ chủ trọ xác nhận"

                "PAID" ->
                    "Đã thanh toán"

                "FAILED" ->
                    "Bị từ chối"

                "CANCELLED" ->
                    "Đã hủy"

                else ->
                    status
            }

        val colorRes =
            when (status) {

                "PAID" ->
                    R.color.student_success

                "FAILED",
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

    private fun showActions(statusValue: String) {
        val isPending =
            statusValue.equals(
                "PENDING",
                ignoreCase = true
            )

        binding.actionContainer
            .isVisible =
            isPending

        binding.btnSubmit.isVisible = canSubmit()
        setFormEnabled(canSubmit())
    }

    private fun setFormEnabled(enabled: Boolean) {
        binding.actPaymentMethod
            .isEnabled =
            enabled

        binding.edtTransactionReference
            .isEnabled =
            enabled

        binding.btnChooseProof.isVisible = canSubmit()
        binding.btnRemoveProof.isVisible = canSubmit()
        binding.btnChooseProof.isEnabled = enabled
        binding.btnRemoveProof.isEnabled = enabled

        binding.edtNote
            .isEnabled =
            enabled
    }

    private fun showConfirmationInformation(payment: PaymentResponse) {
        if (
            payment.confirmedAt.isNullOrBlank() &&
            payment.confirmedByUserName.isNullOrBlank() &&
            payment.paidAt.isNullOrBlank()
        ) {

            binding.tvConfirmationInfo
                .visibility =
                View.GONE

            return
        }

        binding.tvConfirmationInfo
            .visibility =
            View.VISIBLE

        binding.tvConfirmationInfo.text =
            buildString {

                payment.confirmedByUserName
                    ?.takeIf {
                        it.isNotBlank()
                    }
                    ?.let {

                        append(
                            "Xác nhận bởi: $it"
                        )
                    }

                payment.paidAt
                    ?.takeIf {
                        it.isNotBlank()
                    }
                    ?.let {

                        if (isNotEmpty()) {
                            append("\n")
                        }

                        append(
                            "Thanh toán đã được xác nhận."
                        )
                    }
            }
    }

    private fun submitPayment() {
        if (isSubmitting || selecting || !canSubmit()) {
            return
        }

        binding.tilPaymentMethod.error =
            null

        val paymentMethodText = binding.actPaymentMethod.text
                ?.toString()
                ?.trim()
                .orEmpty()

        val paymentMethod =
            when (paymentMethodText) {

                "Chuyển khoản ngân hàng" ->
                    "BANK_TRANSFER"

                "Tiền mặt" ->
                    "CASH"

                "Khác" ->
                    "OTHER"

                else ->
                    null
            }

        if (paymentMethod == null) {

            binding.tilPaymentMethod.error =
                "Vui lòng chọn phương thức thanh toán."

            return
        }

        val transactionReference = binding.edtTransactionReference
                .text
                ?.toString()
                ?.trim()
                ?.takeIf {
                    it.isNotBlank()
                }

        if (paymentMethod == "BANK_TRANSFER" && selectedFile == null) {
            TitaniumFeedbackHelper.warning(this, "Vui lòng chọn ảnh minh chứng chuyển khoản.")
            return
        }

        val note = binding.edtNote
                .text
                ?.toString()
                ?.trim()
                ?.takeIf {
                    it.isNotBlank()
                }

        val request =
            SubmitPaymentRequest(
                paymentMethod =
                    paymentMethod,

                transactionReference =
                    transactionReference,

                proofImageUrl =
                    null,

                note = note
            )

        sendPayment(request)
    }

    private fun sendPayment(request: SubmitPaymentRequest) {
        isSubmitting = true

        setLoadingActions(true)

        lifecycleScope.launch {

            try {

                when (
                    val result =
                        repository.submitEvidence(
                            paymentId,
                            request, selectedFile
                        )
                ) {

                    is ApiResult.Success -> {

                        TitaniumFeedbackHelper.success(
                            activity = this@PaymentDetailActivity,
                            message = "Đã gửi thông tin thanh toán."
                        )

                        result.data
                            ?.let {
                                showPayment(it)
                            }
                    }

                    is ApiResult.Error -> {

                        TitaniumFeedbackHelper.error(
                            activity = this@PaymentDetailActivity,
                            message = result.exception.message
                        )
                    }

                    ApiResult.Loading ->
                        Unit
                }

            } finally {

                isSubmitting = false

                setLoadingActions(false)
            }
        }
    }

    private fun confirmCancel() {
        TitaniumDialogHelper.confirm(
            activity = this,
            title = "Hủy khoản thanh toán?",
            message = "Bạn có chắc muốn hủy khoản thanh toán này?",
            confirmLabel = "Hủy",
            cancelLabel = "Không",
            type = TitaniumFeedbackHelper.Type.WARNING,
            onConfirm = {
                cancelPayment()
            }
        )
    }

    private fun cancelPayment() {
        setLoadingActions(true)

        lifecycleScope.launch {

            try {

                when (
                    val result = repository.cancel(paymentId)
                ) {

                    is ApiResult.Success -> {

                        TitaniumFeedbackHelper.success(
                            activity = this@PaymentDetailActivity,
                            message = "Đã hủy khoản thanh toán."
                        )

                        result.data
                            ?.let {
                                showPayment(it)
                            }
                    }

                    is ApiResult.Error -> {

                        TitaniumFeedbackHelper.error(
                            activity = this@PaymentDetailActivity,
                            message = result.exception.message
                        )
                    }

                    ApiResult.Loading ->
                        Unit
                }

            } finally {

                setLoadingActions(false)
            }
        }
    }

    private fun loadSavedProof() {
        val payment = currentPayment ?: return
        val path = payment.proofImageUrl ?: return
        val prefix = "/api/payments/${payment.paymentId}/evidence/"
        val name = path.removePrefix(prefix)
        if (!path.startsWith(prefix) || !Regex("[0-9a-fA-F]{32}\\.(jpg|png)").matches(name)) {
            TitaniumFeedbackHelper.info(this, "Minh chứng cũ không hỗ trợ xem riêng tư trong ứng dụng.")
            return
        }
        binding.btnViewProof.isEnabled = false
        lifecycleScope.launch {
            try {
                val response = repository.getEvidence(payment.paymentId, name)
                if (!response.isSuccessful) {
                    response.errorBody()?.close()
                    error("Không thể tải minh chứng.")
                }
                val bytes = withContext(Dispatchers.IO) { response.body()?.use { it.bytes() } ?: error("Ảnh không tồn tại.") }
                if (currentPayment?.proofImageUrl == path) {
                    Glide.with(this@PaymentDetailActivity).load(bytes).into(binding.ivProof)
                    binding.ivProof.isVisible = true
                }
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) { TitaniumFeedbackHelper.error(this@PaymentDetailActivity, "Không thể tải minh chứng.") }
            finally { binding.btnViewProof.isEnabled = true }
        }
    }

    private fun setLoadingActions(loading: Boolean) {
        setFormEnabled(!loading && canSubmit())
        binding.btnSubmit
            .isEnabled =
            !loading && canSubmit()

        binding.btnCancel
            .isEnabled =
            !loading

        binding.btnSubmit.text =
            if (loading) {
                "Đang xử lý..."
            } else {
                "Gửi thông tin thanh toán"
            }
    }

    private fun getPaymentTypeText(type: String): String {
        return when (
            type.uppercase(Locale.ROOT)
        ) {

            "DEPOSIT" ->
                "Tiền cọc"

            "RENT" ->
                "Tiền thuê"

            "UTILITY" ->
                "Điện nước / Tiện ích"

            "OTHER" ->
                "Khoản khác"

            else ->
                type
        }
    }

    private fun formatDate(value: String?): String {
        if (value.isNullOrBlank()) {
            return "Không có"
        }

        return runCatching {

            LocalDate.parse(value).format(
                DateTimeFormatter.ofPattern(
                    "dd/MM/yyyy"
                )
            )

        }.getOrElse {
            value
        }
    }
}
