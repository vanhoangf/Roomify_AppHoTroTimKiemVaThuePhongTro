package com.roomify.app.data.remote.dto.reports

import com.google.gson.annotations.SerializedName

data class CreateReportRequest(
    @SerializedName("reason") val reason: String,
    @SerializedName("description") val description: String?
)

data class ReportResponse(
    @SerializedName("reportId") val reportId: Long,
    @SerializedName("roomId") val roomId: Long,
    @SerializedName("status") val status: String
)
