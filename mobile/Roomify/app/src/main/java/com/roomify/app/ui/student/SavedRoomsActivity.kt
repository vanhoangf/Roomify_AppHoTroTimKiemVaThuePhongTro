package com.roomify.app.ui.student

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.roomify.app.R
import com.roomify.app.data.remote.api.SavedRoomApi
import com.roomify.app.data.remote.common.ApiResult
import com.roomify.app.data.remote.dto.savedrooms.SavedRoomResponse
import com.roomify.app.data.remote.network.RetrofitClient
import com.roomify.app.data.repository.SavedRoomRepository
import com.roomify.app.databinding.ActivitySavedRoomsBinding
import com.roomify.app.ui.common.feedback.TitaniumDialogHelper
import com.roomify.app.ui.common.feedback.TitaniumFeedbackHelper
import kotlinx.coroutines.launch

class SavedRoomsActivity : AppCompatActivity() {
    // 01. THANH ĐIỀU HƯỚNG

    private fun setupBottomNavigation() {
        StudentBottomNavHelper.setup(
            activity = this,
            navigation = binding.bottomNavigation,
            selectedItemId = R.id.navSaved
        )
    }

    private lateinit var binding: ActivitySavedRoomsBinding
    private lateinit var repository: SavedRoomRepository
    private lateinit var adapter: SavedRoomsAdapter

    // 02. VÒNG ĐỜI ACTIVITY

    override fun onCreate(savedInstanceState: Bundle?) {
        setTheme(R.style.Theme_Roomify_Student)
        super.onCreate(savedInstanceState)

        binding = ActivitySavedRoomsBinding.inflate(layoutInflater)

        setContentView(binding.root)

        setupInsets()
        setupRepository()
        setupRecyclerView()
        setupListeners()
        setupBottomNavigation()

        loadSavedRooms()
    }

    override fun onResume() {
        super.onResume()

        if (
            ::repository.isInitialized &&
                ::binding.isInitialized
        ) {
            loadSavedRooms()
        }
    }

    // 03. VÙNG HIỂN THỊ AN TOÀN

    private fun setupInsets() {
        // Đồng bộ vùng hiển thị an toàn với Trang chủ Student.
        // Chỉ áp dụng khoảng cách thanh hệ thống trên layout gốc.
        ViewCompat.setOnApplyWindowInsetsListener(binding.savedRoomsRoot) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            val ime = insets.getInsets(WindowInsetsCompat.Type.ime())

            view.setPadding(
                bars.left,
                bars.top,
                bars.right,
                maxOf(bars.bottom, ime.bottom)
            )

            // Ẩn thanh điều hướng khi bàn phím xuất hiện.
            binding.bottomNavigation.root.isVisible =
                !insets.isVisible(WindowInsetsCompat.Type.ime())

            insets
        }

        ViewCompat.requestApplyInsets(binding.root)
    }

    // 04. KHỞI TẠO REPOSITORY

    private fun setupRepository() {
        RetrofitClient.initialize(applicationContext)

        repository = SavedRoomRepository(
            RetrofitClient.createService(SavedRoomApi::class.java)
        )
    }

    // 05. THIẾT LẬP DANH SÁCH

    private fun setupRecyclerView() {
        adapter = SavedRoomsAdapter(
            onDetail = {
                startActivity(
                    Intent(
                        this,
                        RoomDetailActivity::class.java
                    ).apply {
                        putExtra(
                            RoomDetailActivity.EXTRA_ROOM_ID,
                            it.roomId
                        )
                    }
                )
            },

            onRemove = {
                confirmRemove(it)
            }
        )

        binding.rvSavedRooms.apply {
            layoutManager = LinearLayoutManager(this@SavedRoomsActivity)

            adapter = this@SavedRoomsActivity.adapter
        }
    }

    // 06. XỬ LÝ SỰ KIỆN

    private fun setupListeners() {
        binding.btnRetry
            .setOnClickListener {
                loadSavedRooms()
            }
    }

    // 07. TẢI PHÒNG ĐÃ LƯU

    private fun loadSavedRooms() {
        binding.progressSavedRooms
            .isVisible = true

        binding.rvSavedRooms
            .isVisible = false

        binding.stateContainer
            .isVisible = false

        lifecycleScope.launch {
            when (
                val result = repository.getSavedRooms()
            ) {
                is ApiResult.Success -> {
                    val rooms = result.data.orEmpty()

                    binding.progressSavedRooms
                        .isVisible = false

                    adapter.submitList(rooms)

                    binding.tvCount.text = if (rooms.isEmpty()) {
                        "Bạn chưa lưu phòng nào"
                    } else {
                        "Bạn đã lưu ${rooms.size} phòng"
                    }

                    if (rooms.isEmpty()) {
                        binding.stateContainer
                            .isVisible = true

                        binding.tvStateMessage.text = "Bạn chưa lưu phòng nào."

                        binding.btnRetry
                            .isVisible = false

                    } else {
                        binding.rvSavedRooms
                            .isVisible = true
                    }
                }

                is ApiResult.Error -> {
                    binding.progressSavedRooms
                        .isVisible = false

                    binding.stateContainer
                        .isVisible = true

                    binding.btnRetry
                        .isVisible = true

                    binding.tvStateMessage.text = result.exception.message

                    binding.tvCount.text = "Không thể tải phòng đã lưu"
                }

                ApiResult.Loading ->
                    Unit
            }
        }
    }

    // 08. XÁC NHẬN BỎ LƯU

    private fun confirmRemove(room: SavedRoomResponse) {
        TitaniumDialogHelper.confirm(
            activity = this,
            title = "Bỏ lưu phòng?",
            message = "Bạn có muốn bỏ \"${room.title}\" khỏi danh sách đã lưu?",
            confirmLabel = "Bỏ lưu",
            cancelLabel = "Không",
            type = TitaniumFeedbackHelper.Type.WARNING,
            onConfirm = {
                removeRoom(room.roomId)
            }
        )
    }

    private fun removeRoom(roomId: Long) {
        lifecycleScope.launch {
            when (
                val result = repository.deleteSavedRoom(roomId)
            ) {
                is ApiResult.Success -> {
                    TitaniumFeedbackHelper.success(
                        activity = this@SavedRoomsActivity,
                        message = "Đã bỏ lưu phòng."
                    )

                    loadSavedRooms()
                }

                is ApiResult.Error -> {
                    TitaniumFeedbackHelper.error(
                        activity = this@SavedRoomsActivity,
                        message = result.exception.message
                    )
                }

                ApiResult.Loading ->
                    Unit
            }
        }
    }
}
