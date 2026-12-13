package com.roomify.app.data.remote.api

import com.roomify.app.data.remote.dto.reports.CreateReportRequest
import com.roomify.app.data.remote.dto.reports.ReportResponse
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Path

interface ReportApi {
    @POST("api/rooms/{roomId}/reports")
    suspend fun createReport(
        @Path("roomId") roomId: Long,
        @Body request: CreateReportRequest
    ): Response<ReportResponse>
}
