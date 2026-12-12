package com.roomify.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.util.Patterns
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.lifecycleScope
import com.roomify.app.data.local.TokenManager
import com.roomify.app.data.local.TokenManagerSessionStore
import com.roomify.app.data.local.UserSession
import com.roomify.app.data.remote.api.AuthApi
import com.roomify.app.data.remote.common.ApiResult
import com.roomify.app.data.remote.network.RetrofitClient
import com.roomify.app.data.repository.AuthRepository
import com.roomify.app.databinding.ActivityMainBinding
import com.roomify.app.ui.auth.ForgotPasswordActivity
import com.roomify.app.ui.auth.RegisterActivity
import com.roomify.app.ui.common.RoleRouter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private val registerLauncher =
        registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) { result ->

            if (result.resultCode == RESULT_OK) {

                val email = result.data
                    ?.getStringExtra("registered_email")

                if (!email.isNullOrBlank()) {

                    binding.edtEmail.setText(email)
                    binding.edtPassword.setText("")

                    binding.tvStatus.text =
                        "Đăng ký thành công. Hãy đăng nhập để tiếp tục."
                }
            }
        }

    // ============================================================
// XÁC MINH PHIÊN VÀ ĐIỀU HƯỚNG TÀI KHOẢN
// ============================================================

    private suspend fun verifySessionAndRoute() {

        val result = authRepository.getMe()

        when (result) {

            is ApiResult.Success -> {

                val user = result.data

                // Không điều hướng nếu Backend trả dữ liệu không đầy đủ.
                if (user == null ||
                    user.mustChangePassword == null
                ) {

                    binding.tvStatus.text =
                        "Không thể xác minh trạng thái bảo mật tài khoản."

                    return
                }

                val role = user.role

                val isSupportedRole =
                    role.equals("STUDENT", ignoreCase = true) ||
                            role.equals("LANDLORD", ignoreCase = true)

                // ADMIN chỉ sử dụng hệ thống Web.
                if (!isSupportedRole) {

                    tokenManager.clearSession()

                    renderSession(
                        tokenManager.getSession()
                    )

                    binding.tvStatus.text =
                        "Tài khoản này không hỗ trợ đăng nhập " +
                                "trên ứng dụng Android."

                    return
                }

                // Ưu tiên xử lý mật khẩu tạm trước khi mở Home.
                if (user.mustChangePassword == true) {

                    RoleRouter.openForcedPasswordChange(this)

                    return
                }

                // Điều hướng bình thường theo vai trò.
                if (RoleRouter.openHome(this, role)) {

                    Log.d(
                        TAG,
                        "ROLE ROUTING SUCCESS | role=$role"
                    )

                } else {

                    tokenManager.clearSession()

                    renderSession(
                        tokenManager.getSession()
                    )

                    binding.tvStatus.text =
                        "Không thể điều hướng tài khoản."
                }
            }

            is ApiResult.Error -> {

                val errorCode =
                    result.exception.errorCode

                val httpStatus =
                    result.exception.httpStatus

                if (
                    httpStatus == 401 ||
                    errorCode == "TEMPORARY_PASSWORD_EXPIRED"
                ) {

                    // Xóa phiên đã hết hạn hoặc bị thu hồi.
                    tokenManager.clearSession()

                    renderSession(
                        tokenManager.getSession()
                    )

                    binding.tvStatus.text =
                        if (
                            errorCode ==
                            "TEMPORARY_PASSWORD_EXPIRED"
                        ) {

                            "Mật khẩu tạm thời đã hết hạn. " +
                                    "Vui lòng liên hệ quản trị viên."

                        } else {

                            "Phiên đăng nhập không còn hợp lệ. " +
                                    "Vui lòng đăng nhập lại."
                        }

                } else {

                    // Không mở Home nếu chưa xác minh được phiên.
                    binding.tvStatus.text =
                        "Không thể xác minh phiên đăng nhập: " +
                                result.exception.message
                }
            }

            ApiResult.Loading -> Unit
        }
    }

    private lateinit var binding: ActivityMainBinding

    private lateinit var tokenManager: TokenManager
    private lateinit var authRepository: AuthRepository

    private var hasSession = false
    private var isBusy = false

    private var pendingNetworkAction: (() -> Unit)? = null

    companion object {
        private const val TAG = "RoomifyAuth"
    }

    // ============================================================
    // 1. QUYỀN MẠNG CỤC BỘ - ANDROID 17
    // ============================================================

    private val permissionLauncher =
        registerForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { granted ->

            val action = pendingNetworkAction
            pendingNetworkAction = null

            if (granted) {
                Log.d(TAG, "ACCESS_LOCAL_NETWORK granted")
                action?.invoke()
            } else {
                binding.tvStatus.text =
                    "Chưa được cấp quyền truy cập mạng cục bộ."
            }
        }

    // ============================================================
    // 2. KHỞI TẠO MÀN HÌNH
    // ============================================================

    override fun onCreate(savedInstanceState: Bundle?) {
        // Áp dụng Titanium Core riêng cho màn hình xác thực.
        setTheme(R.style.Theme_Roomify_Student)
        super.onCreate(savedInstanceState)

        // Giữ biểu tượng hệ thống màu sáng trên nền Titanium Core,
        // kể cả khi thiết bị đang sử dụng chế độ sáng.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Chỉ hiển thị trạng thái xác thực khi có nội dung cần thông báo.
        binding.tvStatus.doAfterTextChanged { text ->
            binding.tvStatus.isVisible = !text.isNullOrBlank()
        }

        binding.edtEmail.doAfterTextChanged {
            binding.tilLoginEmail.error = null
            binding.tvStatus.text = ""
        }

        binding.edtPassword.doAfterTextChanged {
            binding.tilLoginPassword.error = null
            binding.tvStatus.text = ""
        }

        binding.tvRegister.setOnClickListener {

            val intent = Intent(
                this,
                RegisterActivity::class.java
            )

            registerLauncher.launch(intent)
        }

        ViewCompat.setOnApplyWindowInsetsListener(
            binding.root
        ) { view, insets ->

            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars()
            )

            view.setPadding(
                bars.left,
                bars.top,
                bars.right,
                maxOf(bars.bottom, insets.getInsets(WindowInsetsCompat.Type.ime()).bottom)
            )

            insets
        }

        // Khởi tạo networking
        RetrofitClient.initialize(applicationContext)

        // TokenManager dùng chung DataStore
        tokenManager = TokenManager(applicationContext)

        // Kết nối AuthRepository
        authRepository = AuthRepository(
            authApi = RetrofitClient.createService(
                AuthApi::class.java
            ),
            sessionStore = TokenManagerSessionStore(
                tokenManager
            )
        )

        // Nút đăng nhập
        binding.btnLogin.setOnClickListener {

            val email = binding.edtEmail.text
                ?.toString()?.trim().orEmpty()

            val password = binding.edtPassword.text
                ?.toString().orEmpty()

            binding.tilLoginEmail.error = null
            binding.tilLoginPassword.error = null

            if (
                email.isBlank() ||
                !Patterns.EMAIL_ADDRESS.matcher(email).matches()
            ) {
                binding.tilLoginEmail.error =
                    "Vui lòng nhập email hợp lệ."

                binding.edtEmail.requestFocus()
                return@setOnClickListener
            }

            if (password.isBlank()) {
                binding.tilLoginPassword.error =
                    "Vui lòng nhập mật khẩu."

                binding.edtPassword.requestFocus()
                return@setOnClickListener
            }

            // Gửi yêu cầu đăng nhập qua AuthRepository.

            withLocalNetworkPermission {
                login()
            }
        }

        // Google Sign-In sẽ được tích hợp sau, chưa tạo phiên đăng nhập.
        binding.btnGoogle.setOnClickListener {
            binding.tvStatus.text = "Đăng nhập Google đang được phát triển."
        }

        // Mở màn hình khôi phục và chuyển email đã nhập (nếu có).
        binding.tvForgotPassword.setOnClickListener {
            val intent = Intent(this, ForgotPasswordActivity::class.java).apply {
                putExtra(ForgotPasswordActivity.EXTRA_EMAIL, binding.edtEmail.text?.toString())
            }
            startActivity(intent)
        }

        // Nút xem session local
        binding.btnSession.setOnClickListener {
            checkSession()
        }

        // Nút kiểm tra JWT
        binding.btnMe.setOnClickListener {
            withLocalNetworkPermission {
                getMe()
            }
        }

        updateButtons()
        loadStoredSession()
    }

    // ============================================================
    // 3. KIỂM TRA QUYỀN MẠNG CỤC BỘ
    // ============================================================

    private fun withLocalNetworkPermission(
        action: () -> Unit
    ) {

        val needsPermission =
            BuildConfig.DEBUG &&
                    Build.VERSION.SDK_INT >= 37 &&
                    ContextCompat.checkSelfPermission(
                        this,
                        Manifest.permission.ACCESS_LOCAL_NETWORK
                    ) != PackageManager.PERMISSION_GRANTED

        if (needsPermission) {

            pendingNetworkAction = action

            permissionLauncher.launch(
                Manifest.permission.ACCESS_LOCAL_NETWORK
            )

        } else {
            action()
        }
    }

    // ============================================================
    // 4. ĐĂNG NHẬP
    // ============================================================

    private fun login() {

        val email = binding.edtEmail.text
            .toString()
            .trim()

        val password = binding.edtPassword.text
            .toString()

        if (email.isBlank() || password.isBlank()) {
            binding.tvStatus.text =
                "Vui lòng nhập Email và mật khẩu."
            return
        }

        setBusy(true)

        binding.tvStatus.text = "Đang đăng nhập..."

        lifecycleScope.launch {

            try {

                val result = authRepository.login(
                    email = email,
                    password = password
                )

                when (result) {

                    is ApiResult.Success -> {

                        val session = tokenManager.getSession()

                        renderSession(session)

                        binding.edtPassword.text?.clear()

                        binding.tvStatus.text =
                            "Đăng nhập thành công. Đang xác minh tài khoản..."

                        Log.d(
                            TAG,
                            "LOGIN SUCCESS | " +
                                    "saved=${session.hasStoredSession} | " +
                                    "role=${session.role}"
                        )

                        // Kiểm tra JWT trên backend và mở Home.
                        verifySessionAndRoute()
                    }

                    is ApiResult.Error -> {

                        binding.tvStatus.text =
                            "Đăng nhập thất bại: " +
                                    result.exception.message

                        Log.e(
                            TAG,
                            "LOGIN ERROR | " +
                                    "HTTP=${result.exception.httpStatus} | " +
                                    "code=${result.exception.errorCode}"
                        )
                    }

                    ApiResult.Loading -> Unit
                }

            } catch (e: CancellationException) {
                throw e

            } catch (e: Exception) {

                binding.tvStatus.text =
                    "Lỗi khi đăng nhập: ${e.message}"

                Log.e(TAG, "Login unexpected error", e)

            } finally {
                setBusy(false)
            }
        }
    }

    // ============================================================
    // 5. READ STORED SESSION
    // ============================================================

    private fun loadStoredSession() {

        lifecycleScope.launch {

            try {

                val session = tokenManager.getSession()

                renderSession(session)

                if (!session.hasStoredSession) {

                    // Chưa đăng nhập là trạng thái bình thường, không cần thông báo.
                    binding.tvStatus.text = ""

                    return@launch
                }

                binding.tvStatus.text =
                    "Đang kiểm tra phiên đăng nhập đã lưu..."

                // Bước 2.8 đã có phương thức kiểm tra
                // ACCESS_LOCAL_NETWORK trước khi gọi API.
                withLocalNetworkPermission {

                    setBusy(true)

                    lifecycleScope.launch {

                        try {

                            verifySessionAndRoute()

                        } catch (e: CancellationException) {

                            throw e

                        } catch (e: Exception) {

                            binding.tvStatus.text =
                                "Lỗi kiểm tra session: ${e.message}"

                        } finally {

                            setBusy(false)
                        }
                    }
                }

            } catch (e: CancellationException) {

                throw e

            } catch (e: Exception) {

                binding.tvStatus.text =
                    "Không thể đọc session: ${e.message}"
            }
        }
    }

    private fun checkSession() {

        lifecycleScope.launch {

            try {

                val session = tokenManager.getSession()

                renderSession(session)

                binding.tvStatus.text =
                    if (session.hasStoredSession) {
                        "Session đã được lưu trong DataStore."
                    } else {
                        "Chưa có session trong DataStore."
                    }

                Log.d(
                    TAG,
                    "SESSION | stored=${session.hasStoredSession} | " +
                            "role=${session.role}"
                )

            } catch (e: CancellationException) {
                throw e

            } catch (e: Exception) {

                binding.tvStatus.text =
                    "Lỗi đọc session: ${e.message}"
            }
        }
    }

    // ============================================================
    // 6. GET CURRENT USER WITH JWT
    // ============================================================

    private fun getMe() {

        setBusy(true)

        binding.tvStatus.text =
            "Đang gọi GET /api/auth/me..."

        lifecycleScope.launch {

            try {

                val result = authRepository.getMe()

                when (result) {

                    is ApiResult.Success -> {

                        val user = result.data

                        if (user == null) {

                            binding.tvStatus.text =
                                "API trả thành công nhưng không có dữ liệu."

                        } else {

                            binding.tvStatus.text =
                                "GET /api/auth/me thành công! " +
                                        "HTTP ${result.statusCode}"

                            binding.tvUser.text = """
                                User ID: ${user.userId}
                                Họ tên: ${user.fullName}
                                Email: ${user.email}
                                Role: ${user.role}
                            """.trimIndent()

                            Log.d(
                                TAG,
                                "GET ME SUCCESS | " +
                                        "HTTP=${result.statusCode} | " +
                                        "role=${user.role}"
                            )
                        }
                    }

                    is ApiResult.Error -> {

                        binding.tvStatus.text =
                            "GET /auth/me thất bại: " +
                                    result.exception.message

                        Log.e(
                            TAG,
                            "GET ME ERROR | " +
                                    "HTTP=${result.exception.httpStatus} | " +
                                    "code=${result.exception.errorCode}"
                        )
                    }

                    ApiResult.Loading -> Unit
                }

                // Kiểm tra lại session sau request
                val session = tokenManager.getSession()
                hasSession = session.hasStoredSession

            } catch (e: CancellationException) {
                throw e

            } catch (e: Exception) {

                binding.tvStatus.text =
                    "Lỗi gọi API: ${e.message}"

                Log.e(TAG, "GetMe unexpected error", e)

            } finally {
                setBusy(false)
            }
        }
    }

    // ============================================================
    // 7. DISPLAY SESSION INFORMATION
    // ============================================================

    private fun renderSession(session: UserSession) {

        hasSession = session.hasStoredSession

        if (session.hasStoredSession) {

            binding.tvUser.text = """
                User ID: ${session.userId}
                Họ tên: ${session.fullName}
                Email: ${session.email}
                Role: ${session.role}
                Status: ${session.status}
                Access Token: Đã lưu
                Refresh Token: Đã lưu
            """.trimIndent()

        } else {

            binding.tvUser.text =
                "Chưa có thông tin đăng nhập."
        }

        updateButtons()
    }

    // ============================================================
    // 8. TRẠNG THÁI NÚT
    // ============================================================

    private fun setBusy(value: Boolean) {
        isBusy = value
        updateButtons()
    }

    private fun updateButtons() {

        binding.btnLogin.isEnabled = !isBusy
        binding.btnGoogle.isEnabled = !isBusy
        binding.tvForgotPassword.isEnabled = !isBusy

        binding.btnSession.isEnabled = !isBusy

        binding.btnMe.isEnabled =
            !isBusy && hasSession
    }
}
