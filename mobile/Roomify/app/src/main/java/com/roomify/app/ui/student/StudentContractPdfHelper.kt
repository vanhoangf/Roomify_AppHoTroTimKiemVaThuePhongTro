package com.roomify.app.ui.student

import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.roomify.app.data.remote.dto.contracts.RentalContractResponse
import java.io.OutputStream
import java.text.NumberFormat
import java.util.Locale

/** Xuất bản sao thông tin hợp đồng; không tạo chữ ký hay thay thế bản gốc. */
object StudentContractPdfHelper {
    private const val WIDTH = 595
    private const val HEIGHT = 842
    private const val MARGIN = 44
    private const val CONTENT_WIDTH = WIDTH - 2 * MARGIN
    private const val BOTTOM = 776
    private val ink = Color.rgb(34, 35, 42)
    private val accent = Color.rgb(180, 78, 19)
    private val muted = Color.rgb(90, 90, 90)

    fun write(contract: RentalContractResponse, output: OutputStream) {
        val document = PdfDocument()
        val money = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("vi-VN"))
        val body = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ink
            textSize = 11.5f
            typeface = Typeface.create("sans-serif", Typeface.NORMAL)
        }
        val heading = TextPaint(body).apply {
            color = accent
            textSize = 13f
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
        }
        val small = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = muted
            textSize = 9f
            typeface = Typeface.create("sans-serif", Typeface.NORMAL)
        }
        var page: PdfDocument.Page? = null
        var pageNumber = 0
        var y = 0f

        fun finishPage() {
            val p = page ?: return
            p.canvas.drawLine(MARGIN.toFloat(), 790f, (WIDTH - MARGIN).toFloat(), 790f, heading)
            p.canvas.drawText("Bản sao thông tin • Không thay thế hợp đồng gốc đã ký", MARGIN.toFloat(), 807f, small)
            p.canvas.drawText("Trang $pageNumber", MARGIN.toFloat(), 821f, small)
            document.finishPage(p)
            page = null
        }
        fun newPage() {
            finishPage()
            pageNumber++
            val p = document.startPage(PdfDocument.PageInfo.Builder(WIDTH, HEIGHT, pageNumber).create())
            page = p
            p.canvas.drawColor(Color.WHITE)
            p.canvas.drawText("ROOMIFY", MARGIN.toFloat(), 38f, heading)
            p.canvas.drawText("RENTAL MANAGEMENT SYSTEM", MARGIN.toFloat(), 53f, small)
            p.canvas.drawLine(MARGIN.toFloat(), 65f, (WIDTH-MARGIN).toFloat(), 65f, heading)
            y = 82f
        }
        fun paragraph(text: String, paint: TextPaint = body, gap: Float = 7f) {
            // StaticLayout giữ dấu tiếng Việt, ngắt dòng và xuống trang theo từng dòng.
            val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, CONTENT_WIDTH)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setIncludePad(false)
                .setLineSpacing(3f, 1f)
                .build()
            var first = 0
            while (first < layout.lineCount) {
                if (y + layout.getLineTop(first + 1) - layout.getLineTop(first) > BOTTOM) newPage()
                var end = first + 1
                while (end < layout.lineCount && y + layout.getLineTop(end + 1) - layout.getLineTop(first) <= BOTTOM) end++
                val top = layout.getLineTop(first)
                val height = layout.getLineTop(end) - top
                val canvas = checkNotNull(page).canvas
                canvas.save()
                canvas.translate(MARGIN.toFloat(), y)
                canvas.clipRect(0f, 0f, CONTENT_WIDTH.toFloat(), height.toFloat())
                canvas.translate(0f, -top.toFloat())
                layout.draw(canvas)
                canvas.restore()
                y += height
                first = end
                if (first < layout.lineCount) newPage()
            }
            y += gap
        }
        fun section(title: String) {
            if (y + 55f > BOTTOM) newPage()
            y += 9f
            paragraph(title, heading, 8f)
        }
        fun date(value: String?): String {
            if (value.isNullOrBlank()) return "Chưa xác định"
            val parts = value.take(10).split("-")
            return if (parts.size == 3 && parts[0].length == 4) "${parts[2]}/${parts[1]}/${parts[0]}" else value
        }
        val status = when (contract.status.trim().uppercase(Locale.ROOT)) {
            "PENDING" -> "Chờ kích hoạt"
            "ACTIVE" -> "Đang hiệu lực"
            "COMPLETED" -> "Đã hoàn thành"
            "CANCELLED" -> "Đã hủy"
            else -> contract.status
        }
        try {
            newPage()
            val title = TextPaint(heading).apply { textSize = 19f; color = ink }
            paragraph("HỢP ĐỒNG THUÊ PHÒNG", title)
            paragraph("Mã hợp đồng: ${contract.contractCode}")
            paragraph("Trạng thái: $status")
            section("01 / THÔNG TIN CÁC BÊN")
            paragraph("Bên cho thuê: ${contract.landlordName}")
            paragraph("Bên thuê: ${contract.studentName}")
            paragraph("Số điện thoại sinh viên: ${contract.studentPhone?.takeIf { it.isNotBlank() } ?: "Chưa cập nhật"}")
            section("02 / THÔNG TIN PHÒNG THUÊ")
            paragraph("Phòng: ${contract.roomTitle}")
            paragraph("Khu trọ: ${contract.propertyName}")
            paragraph("Ngày bắt đầu: ${date(contract.startDate)}")
            paragraph("Ngày kết thúc: ${date(contract.endDate)}")
            section("03 / CHI PHÍ THUÊ PHÒNG")
            paragraph("Tiền thuê/tháng: ${money.format(contract.monthlyRent)}")
            paragraph("Tiền đặt cọc: ${money.format(contract.depositAmount)}")
            section("04 / ĐIỀU KHOẢN HỢP ĐỒNG")
            paragraph(contract.terms?.takeIf { it.isNotBlank() } ?: "Chưa có điều khoản bổ sung.")
            section("05 / THÔNG TIN BẢN SAO")
            paragraph("Ngày tạo hợp đồng: ${date(contract.createdAt)}")
            if (!contract.activatedAt.isNullOrBlank()) paragraph("Ngày kích hoạt: ${date(contract.activatedAt)}")
            if (!contract.completedAt.isNullOrBlank()) paragraph("Ngày hoàn thành: ${date(contract.completedAt)}")
            if (!contract.cancelledAt.isNullOrBlank()) paragraph("Ngày hủy: ${date(contract.cancelledAt)}")
            paragraph("Tài liệu được xuất từ dữ liệu hiện tại của Roomify, không phải bản hợp đồng gốc có chữ ký.")
            finishPage()
            document.writeTo(output)
        } finally {
            try { finishPage() } finally { document.close() }
        }
    }
}
