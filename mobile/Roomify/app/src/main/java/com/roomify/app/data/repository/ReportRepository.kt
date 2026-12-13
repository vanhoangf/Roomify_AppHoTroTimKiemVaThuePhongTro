package com.roomify.app.data.repository

import com.roomify.app.data.remote.api.ReportApi
import com.roomify.app.data.remote.common.safeApiCall
import com.roomify.app.data.remote.dto.reports.CreateReportRequest

class ReportRepository(private val api: ReportApi) {
    suspend fun createReport(roomId: Long, request: CreateReportRequest) =
        safeApiCall { api.createReport(roomId, request) }
}
