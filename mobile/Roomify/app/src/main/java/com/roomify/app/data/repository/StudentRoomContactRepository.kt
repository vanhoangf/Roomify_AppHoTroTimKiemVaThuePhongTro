package com.roomify.app.data.repository

import com.roomify.app.data.remote.api.StudentRoomContactApi
import com.roomify.app.data.remote.common.safeApiCall

class StudentRoomContactRepository(
    private val api: StudentRoomContactApi
) {
    suspend fun getContact(roomId: Long) = safeApiCall {
        api.getContact(roomId)
    }
}
