package com.roomify.app.ui.student

import android.content.Intent
import android.os.Bundle
import android.view.inputmethod.EditorInfo
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.roomify.app.R
import com.roomify.app.data.remote.api.RoomApi
import com.roomify.app.data.remote.api.SavedRoomApi
import com.roomify.app.data.remote.common.ApiResult
import com.roomify.app.data.remote.network.RetrofitClient
import com.roomify.app.data.repository.RoomRepository
import com.roomify.app.data.repository.SavedRoomRepository
import com.roomify.app.databinding.ActivityStudentHomeBinding
import com.roomify.app.ui.common.RoleSessionGuard
import com.roomify.app.ui.common.feedback.TitaniumFeedbackHelper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class StudentHomeActivity : AppCompatActivity() {
    private lateinit var binding: ActivityStudentHomeBinding
    private lateinit var roomRepository: RoomRepository
    private lateinit var savedRepository: SavedRoomRepository
    private var isLoadingRooms = false
    private var hasRooms = false
    private var savedIds: Set<Long>? = null
    private val busyIds = mutableSetOf<Long>()
    private var loadingFavorites = false
    private var refreshFavoritesPending = false
    private val roomAdapter by lazy {
        StudentHomeRoomAdapter(onRoomClick = { openRoomDetail(it.roomId) }, onFavoriteClick = ::toggleFavorite)
    }

    // 01. VÒNG ĐỜI ACTIVITY

    override fun onCreate(savedInstanceState: Bundle?) {
        // Theme riêng chỉ áp dụng cho Trang chủ.
        setTheme(R.style.Theme_Roomify_Student)
        super.onCreate(savedInstanceState)
        binding = ActivityStudentHomeBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setupInsets()
        RetrofitClient.initialize(applicationContext)
        roomRepository = RoomRepository(RetrofitClient.createService(RoomApi::class.java))
        savedRepository = SavedRoomRepository(RetrofitClient.createService(SavedRoomApi::class.java))
        // Trang chủ cuộn dọc, danh sách phòng cuộn ngang độc lập.
        binding.rvRooms.layoutManager = LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        binding.rvRooms.adapter = roomAdapter
        binding.rvRooms.isNestedScrollingEnabled = false
        binding.rvRooms.setHasFixedSize(false)
        setupActions()
        loadNewestRooms()
        startAutoRefreshRooms()
        if (savedInstanceState == null) StudentMotionHelper.reveal(binding.cardSearch)
    }

    // 02. VÙNG HIỂN THỊ AN TOÀN

    private fun setupInsets() {
        // Chỉ cộng inset một lần trên root; không thay padding navigation.
        ViewCompat.setOnApplyWindowInsetsListener(binding.studentHomeRoot) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            val ime = insets.getInsets(WindowInsetsCompat.Type.ime())
            view.setPadding(bars.left, bars.top, bars.right, maxOf(bars.bottom, ime.bottom))
            binding.studentNavigation.root.isVisible = !insets.isVisible(WindowInsetsCompat.Type.ime())
            insets
        }
        ViewCompat.requestApplyInsets(binding.root)
    }

    // 03. XỬ LÝ SỰ KIỆN

    private fun setupActions() {
        StudentBottomNavHelper.setup(this, binding.studentNavigation, R.id.navHome)
        binding.studentHeader.btnStudentHeaderNotification.setOnClickListener {
            StudentMotionHelper.openDetail(this, Intent(this, NotificationsActivity::class.java))
        }
        binding.btnHomeSearch.setOnClickListener { openRoomSearch(binding.edtHomeKeyword.text.toString().trim()) }
        binding.edtHomeKeyword.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                openRoomSearch(binding.edtHomeKeyword.text.toString().trim())
                true
            } else false
        }
        binding.btnSeeAllRooms.setOnClickListener { openRoomSearch() }
        binding.btnQuickFilter.setOnClickListener { openRoomSearch(binding.edtHomeKeyword.text.toString().trim(), true) }
        binding.btnQuickMap.setOnClickListener { openMap() }
        binding.btnRoomMap.setOnClickListener { openMap() }
        binding.btnQuickAppointments.setOnClickListener {
            StudentMotionHelper.openDetail(this, Intent(this, MyAppointmentsActivity::class.java))
        }
        binding.btnRefreshRooms.setOnClickListener { loadNewestRooms(); refreshFavorites() }
    }

    // 04. ĐIỀU HƯỚNG TÌM PHÒNG

    private fun openRoomSearch(keyword: String = "", openFilter: Boolean = false) {
        // Luồng tìm kiếm cũ nhận từ khóa qua Intent.
        StudentMotionHelper.openDetail(this, Intent(this, RoomSearchActivity::class.java).apply {
            putExtra(RoomSearchActivity.EXTRA_KEYWORD, keyword)
            putExtra(RoomSearchActivity.EXTRA_OPEN_FILTER, openFilter)
        })
    }

    private fun openMap() = StudentMotionHelper.openDetail(this, Intent(this, RoomMapActivity::class.java))
    private fun openRoomDetail(roomId: Long) = StudentMotionHelper.openDetail(this,
        Intent(this, RoomDetailActivity::class.java).apply { putExtra(RoomDetailActivity.EXTRA_ROOM_ID, roomId) })

    // Giữ API newest rooms, page 1, pageSize 6 và dữ liệu cũ khi tải lỗi.
    // 05. TẢI PHÒNG MỚI ĐĂNG

    private fun loadNewestRooms(showSpinner: Boolean = true) {
        if (isLoadingRooms) return
        isLoadingRooms = true
        binding.btnRefreshRooms.isEnabled = false
        if (showSpinner && !hasRooms) {
            StudentStateHelper.showContent(binding.studentSystemState)
            binding.homeSkeleton.isVisible = true
        }
        lifecycleScope.launch {
            try {
                when (val result = roomRepository.getNewestRooms(page = 1, pageSize = 6)) {
                    is ApiResult.Success -> {
                        val rooms = result.data?.items.orEmpty()
                        hasRooms = rooms.isNotEmpty()
                        roomAdapter.submitList(rooms)
                        binding.tvConnectionWarning.isVisible = false
                        binding.rvRooms.isVisible = hasRooms
                        if (hasRooms) StudentStateHelper.showContent(binding.studentSystemState)
                        else StudentStateHelper.showEmpty(binding.studentSystemState,
                            title = "Chưa có phòng mới đăng",
                            description = "Hiện chưa có phòng được đăng công khai.",
                            actionText = getString(R.string.student_state_explore), onAction = { openRoomSearch() })
                    }
                    is ApiResult.Error -> showRoomsError("Không thể tải danh sách phòng. Vui lòng thử lại.",
                        result.exception.errorCode == "NETWORK_ERROR")
                    ApiResult.Loading -> Unit
                }
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) { showRoomsError("Đã xảy ra lỗi khi tải danh sách phòng.", false) }
            finally {
                isLoadingRooms = false
                binding.homeSkeleton.isVisible = false
                binding.btnRefreshRooms.isEnabled = true
            }
        }
    }

    private fun showRoomsError(message: String, offline: Boolean) {
        binding.rvRooms.isVisible = hasRooms
        if (hasRooms) {
            StudentStateHelper.showContent(binding.studentSystemState)
            binding.tvConnectionWarning.text = "$message\nĐang hiển thị dữ liệu đã tải trước đó."
            binding.tvConnectionWarning.isVisible = true
        } else {
            binding.tvConnectionWarning.isVisible = false
            if (offline) StudentStateHelper.showOffline(binding.studentSystemState, onRetry = { loadNewestRooms() })
            else StudentStateHelper.showError(binding.studentSystemState, description = message, onRetry = { loadNewestRooms() })
        }
    }

    // Đồng bộ trạng thái yêu thích khi quay lại từ màn hình chi tiết.
    // 06. ĐỒNG BỘ PHÒNG YÊU THÍCH

    private fun refreshFavorites() {
        if (loadingFavorites || busyIds.isNotEmpty()) { refreshFavoritesPending = true; return }
        loadingFavorites = true
        roomAdapter.updateFavorites(null, busyIds)
        lifecycleScope.launch {
            try {
                savedIds = when (val result = savedRepository.getSavedRooms()) {
                    is ApiResult.Success -> result.data.orEmpty().map { it.roomId }.toSet()
                    else -> null
                }
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) { savedIds = null }
            finally {
                loadingFavorites = false
                roomAdapter.updateFavorites(savedIds, busyIds)
                runPendingFavoriteRefresh()
            }
        }
    }

    // 07. LƯU VÀ BỎ LƯU PHÒNG

    private fun toggleFavorite(roomId: Long) {
        val known = savedIds ?: return
        if (loadingFavorites || !busyIds.add(roomId)) return
        roomAdapter.updateFavorites(known, busyIds)
        lifecycleScope.launch {
            try {
                val wasSaved = roomId in known
                val result = if (wasSaved) savedRepository.deleteSavedRoom(roomId) else savedRepository.saveRoom(roomId)
                when (result) {
                    is ApiResult.Success -> {
                        val current = savedIds.orEmpty()
                        savedIds = if (wasSaved) current - roomId else current + roomId
                        TitaniumFeedbackHelper.success(
                            activity = this@StudentHomeActivity,
                            message = if (wasSaved) "Đã bỏ lưu phòng." else "Đã lưu phòng."
                        )
                    }
                    is ApiResult.Error -> {
                        TitaniumFeedbackHelper.error(
                            activity = this@StudentHomeActivity,
                            message = result.exception.message
                        )
                        refreshFavoritesPending = true
                    }
                    ApiResult.Loading -> Unit
                }
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) {
                TitaniumFeedbackHelper.error(
                    activity = this@StudentHomeActivity,
                    message = "Không thể cập nhật phòng yêu thích."
                )
                refreshFavoritesPending = true
            } finally {
                busyIds.remove(roomId)
                roomAdapter.updateFavorites(savedIds, busyIds)
                runPendingFavoriteRefresh()
            }
        }
    }

    private fun runPendingFavoriteRefresh() {
        if (refreshFavoritesPending && !loadingFavorites && busyIds.isEmpty() && !isFinishing && !isDestroyed) {
            refreshFavoritesPending = false
            refreshFavorites()
        }
    }

    // 08. TỰ ĐỘNG LÀM MỚI

    private fun startAutoRefreshRooms() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                while (true) { delay(15_000L); loadNewestRooms(showSpinner = false) }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refreshFavorites()
    }

    override fun onStart() {
        super.onStart()
        RoleSessionGuard.verify(activity = this, expectedRole = "STUDENT", onNetworkError = { message ->
            TitaniumFeedbackHelper.error(
                activity = this,
                message = message
            )
        })
    }
}
