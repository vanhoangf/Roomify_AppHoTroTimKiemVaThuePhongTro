package com.roomify.app.data.local

import com.roomify.app.data.remote.dto.auth.LoginResponse

interface AuthSessionStore {

    suspend fun saveSession(response: LoginResponse)

    suspend fun updateTokens(response: LoginResponse)

    suspend fun getRefreshToken(): String?

    suspend fun clearSession()

    // Đọc toàn bộ thông tin phiên hiện tại.
    suspend fun getSession(): UserSession

    // Cập nhật phiên an toàn trong cùng transaction.
    suspend fun updateSessionIfUnchanged(
        expectedAccessToken: String,
        expectedRefreshToken: String,
        response: LoginResponse
    ): Boolean

    // Chỉ xóa phiên nếu token vẫn còn khớp.
    suspend fun clearSessionIfUnchanged(
        expectedAccessToken: String,
        expectedRefreshToken: String
    ): Boolean
}

// ============================================================
// KẾT NỐI SESSION STORE VỚI TOKEN MANAGER
// ============================================================

class TokenManagerSessionStore(
    private val tokenManager: TokenManager
) : AuthSessionStore {

    override suspend fun saveSession(
        response: LoginResponse
    ) {
        tokenManager.saveSession(response)
    }

    override suspend fun updateTokens(
        response: LoginResponse
    ) {
        tokenManager.updateTokens(response)
    }

    override suspend fun getRefreshToken(): String? {

        return tokenManager.getRefreshToken()
    }

    override suspend fun clearSession() {

        tokenManager.clearSession()
    }

    override suspend fun getSession(): UserSession {

        return tokenManager.getSession()
    }

    override suspend fun updateSessionIfUnchanged(
        expectedAccessToken: String,
        expectedRefreshToken: String,
        response: LoginResponse
    ): Boolean {

        return tokenManager.updateSessionIfUnchanged(
            expectedAccessToken = expectedAccessToken,
            expectedRefreshToken = expectedRefreshToken,
            response = response
        )
    }

    override suspend fun clearSessionIfUnchanged(
        expectedAccessToken: String,
        expectedRefreshToken: String
    ): Boolean {

        return tokenManager.clearSessionIfUnchanged(
            expectedAccessToken = expectedAccessToken,
            expectedRefreshToken = expectedRefreshToken
        )
    }
}