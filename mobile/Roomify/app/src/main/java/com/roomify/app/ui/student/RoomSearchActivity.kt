package com.roomify.app.ui.student

import android.content.Intent
import com.google.gson.Gson
import com.roomify.app.data.remote.dto.rooms.RoomCardResponse
import com.roomify.app.ui.common.location.LocationHelper
import android.content.res.Configuration
import android.os.Bundle
import android.view.inputmethod.EditorInfo
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.roomify.app.R
import com.roomify.app.data.remote.api.CatalogApi
import com.roomify.app.data.remote.api.RoomApi
import com.roomify.app.data.remote.common.ApiResult
import com.roomify.app.data.remote.network.RetrofitClient
import com.roomify.app.data.repository.CatalogRepository
import com.roomify.app.data.repository.RoomRepository
import com.roomify.app.ui.common.feedback.TitaniumFeedbackHelper
import com.roomify.app.databinding.ActivityRoomSearchBinding
import java.math.BigDecimal
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class RoomSearchActivity : AppCompatActivity() {
    companion object {
        const val EXTRA_KEYWORD = "extra_keyword"

        // Cho phép Trang chủ mở trực tiếp luồng bộ lọc hiện có.
        const val EXTRA_OPEN_FILTER = "extra_open_filter"
    }

    private lateinit var binding: ActivityRoomSearchBinding
    private lateinit var roomRepository: RoomRepository
    private val roomAdapter by lazy {
        StudentRoomAdapter(
            onRoomClick = { room ->
                openRoomDetail(room.roomId)
            }
        )
    }

    // Danh sách chỉ tồn tại trong phiên tìm kiếm hiện tại.
    private val comparisonIds = linkedSetOf<Long>()
    private val comparisonLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            comparisonIds.clear()
            comparisonIds.addAll(result.data?.getLongArrayExtra(RoomComparisonActivity.EXTRA_ROOM_IDS)
                ?.filter { it > 0 }?.distinct()?.take(3).orEmpty())
            updateComparisonButton()
        }
    }

    private fun toggleComparison(roomId: Long) {
        if (!comparisonIds.remove(roomId)) {
            if (comparisonIds.size >= 3) {
                TitaniumFeedbackHelper.warning(this, "Chỉ được so sánh tối đa 3 phòng.")
                return
            }
            comparisonIds.add(roomId)
        }
        updateComparisonButton()
    }

    private fun updateComparisonButton() {
        roomAdapter.updateComparisonSelection(comparisonIds)
        binding.compareBar.isVisible = comparisonIds.isNotEmpty()
        binding.tvCompareCount.text = "Đã chọn ${comparisonIds.size}/3"
        binding.btnOpenComparison.isEnabled = comparisonIds.size >= 2
    }

    private var mapRooms: List<RoomCardResponse> = emptyList()
    private var searchJob: Job? = null
    private var searchVersion = 0
    private var roomSort = StudentRoomSort.NEWEST
    private var sortUniversityId: Long? = null
    private var sortUniversityName: String? = null
    private var sortSheet: StudentRoomSortSheet? = null
    private var scrollHelper: StudentRoomSearchScrollHelper? = null


    // 01. TRẠNG THÁI BỘ LỌC

    private var filterProvinceId: Int? = null
    private var filterWardId: Int? = null
    private var filterPropertyTypeId: Int? = null
    private var filterMinPrice: Long? = null
    private var filterMaxPrice: Long? = null
    private var filterMinArea: BigDecimal? = null
    private var filterMaxArea: BigDecimal? = null
    private var filterAmenityIds: List<Int> = emptyList()
    private var filterLatitude: Double? = null
    private var filterLongitude: Double? = null
    private var filterRadiusKm = 5.0

    private val hasGpsFilter: Boolean
        get() = filterLatitude != null && filterLongitude != null

    // 02. KẾT QUẢ BỘ LỌC

    private val filterLauncher = registerForActivityResult(
        ActivityResultContracts
            .StartActivityForResult()
    ) { result ->
        if (
            result.resultCode !=
                RESULT_OK
        ) {
            return@registerForActivityResult
        }

        val data = result.data
            ?: return@registerForActivityResult

        readFilterResult(data)

        updateSortButton()
        updateFilterButton()

        scheduleSearch(immediate = true)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        setTheme(R.style.Theme_Roomify_Student)
        super.onCreate(savedInstanceState)

        binding = ActivityRoomSearchBinding.inflate(layoutInflater)

        setContentView(binding.root)

        applyWindowInsets()

        setupRepository()
        setupRecyclerView()
        setupListeners()
        setupBottomNavigation()
        comparisonIds.addAll(savedInstanceState?.getLongArray("comparison_ids")
            ?.filter { it > 0 }?.distinct()?.take(3).orEmpty())
        roomAdapter.onCompareClick = { room -> toggleComparison(room.roomId) }
        updateComparisonButton()

        // Khôi phục tiêu chí sắp xếp sau khi Activity được tạo lại.
        roomSort = StudentRoomSort.fromKey(savedInstanceState?.getString("room_sort"))
        sortUniversityId = savedInstanceState?.getLong("sort_university_id")?.takeIf { it > 0 }
        sortUniversityName = savedInstanceState?.getString("sort_university_name")
        restoreSearchFilters(savedInstanceState)
        if (roomSort == StudentRoomSort.DISTANCE && sortUniversityId == null && !hasGpsFilter) {
            roomSort = StudentRoomSort.NEWEST
        }
        updateSortButton()

        val initialKeyword = savedInstanceState?.getString("search_keyword")
            ?: intent.getStringExtra(EXTRA_KEYWORD).orEmpty()

        binding.edtKeyword.setText(initialKeyword)

        updateFilterButton()

        scheduleSearch(immediate = true)

        // Chỉ mở một lần khi Activity được tạo từ nút Bộ lọc Trang chủ.
        if (savedInstanceState == null && intent.getBooleanExtra(EXTRA_OPEN_FILTER, false)) {
            intent.removeExtra(EXTRA_OPEN_FILTER)
            openFilter()
        }
    }

    // 03. VÙNG HIỂN THỊ AN TOÀN

    private fun applyWindowInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(binding.roomSearchRoot) { view, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars()
            )

            view.setPadding(
                bars.left,
                bars.top,
                bars.right,
                bars.bottom
            )

            insets
        }
    }

    // 04. KHỞI TẠO REPOSITORY

    private fun setupRepository() {
        RetrofitClient.initialize(applicationContext)

        val api = RetrofitClient.createService(RoomApi::class.java)

        roomRepository = RoomRepository(api)
    }

    // 05. THIẾT LẬP DANH SÁCH

    private fun setupRecyclerView() {
        binding.rvSearchRooms.apply {
            layoutManager = LinearLayoutManager(this@RoomSearchActivity)

            adapter = roomAdapter

            setHasFixedSize(false)
        }

        // Chỉ đổi bố cục ngang; giao diện dọc giữ nguyên XML và Adapter.
        if (resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE) {
            scrollHelper = StudentRoomSearchScrollHelper(binding, roomAdapter)
        }
    }

    // Ở chế độ ngang, RecyclerView còn chứa công cụ tìm kiếm và trạng thái.
    // Không ẩn cả RecyclerView khi đang tải, không có kết quả hoặc có lỗi.
    private fun setRoomResultsVisible(visible: Boolean) {
        val helper = scrollHelper
        if (helper != null) {
            helper.setRoomsVisible(visible)
        } else {
            binding.rvSearchRooms.isVisible = visible
        }
    }

    private fun openRoomDetail(roomId: Long) {
        val intent = Intent(
            this,
            RoomDetailActivity::class.java
        )

        intent.putExtra(
            RoomDetailActivity.EXTRA_ROOM_ID,
            roomId
        )

        startActivity(intent)
    }

    // 06. XỬ LÝ SỰ KIỆN

    private fun android.view.View.tooltipTextCompat(label: String) {
        androidx.appcompat.widget.TooltipCompat.setTooltipText(this, label)
    }

    private fun setupListeners() {
        binding.btnSearch.tooltipTextCompat("Tìm kiếm")
        binding.btnSearchMap.tooltipTextCompat("Bản đồ")
        binding.btnClearComparison.setOnClickListener {
            comparisonIds.clear()
            updateComparisonButton()
        }
        binding.btnOpenComparison.setOnClickListener {
            if (comparisonIds.size >= 2) {
                comparisonLauncher.launch(Intent(this, RoomComparisonActivity::class.java).apply {
                    putExtra(RoomComparisonActivity.EXTRA_ROOM_IDS, comparisonIds.toLongArray())
                })
            }
        }

        binding.btnSearchMap.setOnClickListener {
            hideKeyboard()
            startActivity(Intent(this, RoomMapActivity::class.java).apply {
                putExtra(RoomMapActivity.EXTRA_ROOMS, Gson().toJson(mapRooms))
                if (hasGpsFilter && LocationHelper.hasPermission(this@RoomSearchActivity)) {
                    putExtra(RoomMapActivity.EXTRA_LATITUDE, filterLatitude!!)
                    putExtra(RoomMapActivity.EXTRA_LONGITUDE, filterLongitude!!)
                    putExtra(RoomMapActivity.EXTRA_RADIUS, filterRadiusKm)
                }
            })
        }

        binding.edtKeyword
            .doAfterTextChanged {
                scheduleSearch(immediate = false)
            }

        binding.btnSearch
            .setOnClickListener {
                hideKeyboard()

                scheduleSearch(immediate = true)
            }

        binding.btnFilter
            .setOnClickListener {
                openFilter()
            }

        binding.btnSort.setOnClickListener {
            hideKeyboard()
            openSortSheet()
        }

        binding.edtKeyword
            .setOnEditorActionListener {
                _, actionId, _ ->
                    if (
                        actionId ==
                            EditorInfo
                                .IME_ACTION_SEARCH
                    ) {
                        hideKeyboard()

                        scheduleSearch(immediate = true)

                        true

                    } else {
                        false
                    }
            }

        binding.btnRetry
            .setOnClickListener {
                scheduleSearch(immediate = true)
            }
    }

    // 06B. SẮP XẾP PHÒNG — ST-05

    private fun openSortSheet() {
        sortSheet?.dismiss()
        sortSheet = StudentRoomSortSheet(
            activity = this,
            catalogRepository = CatalogRepository(
                RetrofitClient.createService(CatalogApi::class.java)
            ),
            currentSort = roomSort,
            currentUniversityId = sortUniversityId,
            onApply = { sort, university ->
                roomSort = sort
                sortUniversityId = university?.universityId
                sortUniversityName = university?.universityName
                // Chọn trường đại học thì bỏ tâm GPS để không gửi hai tâm tìm kiếm.
                if (sort == StudentRoomSort.DISTANCE && university != null) {
                    filterLatitude = null
                    filterLongitude = null
                }
                updateFilterButton()
                updateSortButton()
                scheduleSearch(immediate = true)
            }
        ).also { it.show() }
    }

    private fun updateSortButton() {
        val label = getString(roomSort.label)
        binding.btnSort.contentDescription = getString(R.string.student_sort_button, label)
        binding.btnSort.tooltipTextCompat(binding.btnSort.contentDescription.toString())
        binding.tvSortLocation.isVisible = true
        binding.tvSortLocation.text = if (hasGpsFilter) {
            "Quanh vị trí của tôi · ${filterRadiusKm.toInt()} km"
        } else if (roomSort == StudentRoomSort.DISTANCE) {
            getString(R.string.student_sort_location_summary, sortUniversityName.orEmpty())
        } else {
            label
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putLongArray("comparison_ids", comparisonIds.toLongArray())
        outState.putString("room_sort", roomSort.key)
        outState.putLong("sort_university_id", sortUniversityId ?: -1L)
        outState.putString("sort_university_name", sortUniversityName)
        outState.putString("search_keyword", binding.edtKeyword.text?.toString())
        filterProvinceId?.let { outState.putInt("sort_filter_province", it) }
        filterWardId?.let { outState.putInt("sort_filter_ward", it) }
        filterPropertyTypeId?.let { outState.putInt("sort_filter_type", it) }
        filterMinPrice?.let { outState.putLong("sort_filter_min_price", it) }
        filterMaxPrice?.let { outState.putLong("sort_filter_max_price", it) }
        outState.putString("sort_filter_min_area", filterMinArea?.toPlainString())
        outState.putString("sort_filter_max_area", filterMaxArea?.toPlainString())
        outState.putIntArray("sort_filter_amenities", filterAmenityIds.toIntArray())
        filterLatitude?.let { outState.putDouble(RoomFilterActivity.EXTRA_LATITUDE, it) }
        filterLongitude?.let { outState.putDouble(RoomFilterActivity.EXTRA_LONGITUDE, it) }
        outState.putDouble(RoomFilterActivity.EXTRA_RADIUS_KM, filterRadiusKm)
    }

    private fun restoreSearchFilters(state: Bundle?) {
        if (state == null) return
        filterProvinceId = state.getInt("sort_filter_province").takeIf { state.containsKey("sort_filter_province") }
        filterWardId = state.getInt("sort_filter_ward").takeIf { state.containsKey("sort_filter_ward") }
        filterPropertyTypeId = state.getInt("sort_filter_type").takeIf { state.containsKey("sort_filter_type") }
        filterMinPrice = state.getLong("sort_filter_min_price").takeIf { state.containsKey("sort_filter_min_price") }
        filterMaxPrice = state.getLong("sort_filter_max_price").takeIf { state.containsKey("sort_filter_max_price") }
        filterMinArea = state.getString("sort_filter_min_area")?.toBigDecimalOrNull()
        filterMaxArea = state.getString("sort_filter_max_area")?.toBigDecimalOrNull()
        filterAmenityIds = state.getIntArray("sort_filter_amenities")?.toList().orEmpty()
        if (LocationHelper.hasPermission(this) &&
            state.containsKey(RoomFilterActivity.EXTRA_LATITUDE) &&
            state.containsKey(RoomFilterActivity.EXTRA_LONGITUDE)) {
            filterLatitude = state.getDouble(RoomFilterActivity.EXTRA_LATITUDE)
            filterLongitude = state.getDouble(RoomFilterActivity.EXTRA_LONGITUDE)
            filterRadiusKm = state.getDouble(RoomFilterActivity.EXTRA_RADIUS_KM, 5.0)
        }
    }

    override fun onDestroy() {
        sortSheet?.dismiss()
        sortSheet = null
        super.onDestroy()
    }

    // 07. MỞ BỘ LỌC

    private fun openFilter() {
        val intent = Intent(
            this,
            RoomFilterActivity::class.java
        )

        filterProvinceId?.let {
            intent.putExtra(
                RoomFilterActivity
                    .EXTRA_PROVINCE_ID,
                it
            )
        }

        filterWardId?.let {
            intent.putExtra(
                RoomFilterActivity
                    .EXTRA_WARD_ID,
                it
            )
        }

        filterPropertyTypeId?.let {
            intent.putExtra(
                RoomFilterActivity
                    .EXTRA_PROPERTY_TYPE_ID,
                it
            )
        }

        filterMinPrice?.let {
            intent.putExtra(
                RoomFilterActivity
                    .EXTRA_MIN_PRICE,
                it
            )
        }

        filterMaxPrice?.let {
            intent.putExtra(
                RoomFilterActivity
                    .EXTRA_MAX_PRICE,
                it
            )
        }

        filterMinArea?.let {
            intent.putExtra(
                RoomFilterActivity
                    .EXTRA_MIN_AREA,
                it.toPlainString()
            )
        }

        filterMaxArea?.let {
            intent.putExtra(
                RoomFilterActivity
                    .EXTRA_MAX_AREA,
                it.toPlainString()
            )
        }

        intent.putExtra(
            RoomFilterActivity
                .EXTRA_AMENITY_IDS,
            filterAmenityIds
                .toIntArray()
        )

        filterLatitude?.let { intent.putExtra(RoomFilterActivity.EXTRA_LATITUDE, it) }
        filterLongitude?.let { intent.putExtra(RoomFilterActivity.EXTRA_LONGITUDE, it) }
        intent.putExtra(RoomFilterActivity.EXTRA_RADIUS_KM, filterRadiusKm)

        filterLauncher.launch(intent)
    }

    // 08. ĐỌC KẾT QUẢ BỘ LỌC

    private fun readFilterResult(data: Intent) {
        val hadGps = hasGpsFilter
        filterLatitude = data.getDoubleExtra(RoomFilterActivity.EXTRA_LATITUDE, Double.NaN)
            .takeIf { it.isFinite() && it in -90.0..90.0 }
        filterLongitude = data.getDoubleExtra(RoomFilterActivity.EXTRA_LONGITUDE, Double.NaN)
            .takeIf { it.isFinite() && it in -180.0..180.0 }
        if (!hasGpsFilter || !LocationHelper.hasPermission(this)) {
            filterLatitude = null
            filterLongitude = null
        }
        filterRadiusKm = data.getDoubleExtra(RoomFilterActivity.EXTRA_RADIUS_KM, 5.0)
            .takeIf { it in listOf(1.0, 2.0, 3.0, 5.0, 10.0, 20.0) } ?: 5.0

        if (hasGpsFilter && !hadGps) {
            roomSort = StudentRoomSort.DISTANCE
            sortUniversityId = null
            sortUniversityName = null
        } else if (!hasGpsFilter && roomSort == StudentRoomSort.DISTANCE && sortUniversityId == null) {
            roomSort = StudentRoomSort.NEWEST
        }

        filterProvinceId = data.getIntExtraOrNull(
            RoomFilterActivity
                .EXTRA_PROVINCE_ID
        )

        filterWardId = data.getIntExtraOrNull(
            RoomFilterActivity
                .EXTRA_WARD_ID
        )

        filterPropertyTypeId = data.getIntExtraOrNull(
            RoomFilterActivity
                .EXTRA_PROPERTY_TYPE_ID
        )

        filterMinPrice = data.getLongExtraOrNull(
            RoomFilterActivity
                .EXTRA_MIN_PRICE
        )

        filterMaxPrice = data.getLongExtraOrNull(
            RoomFilterActivity
                .EXTRA_MAX_PRICE
        )

        filterMinArea = data.getStringExtra(
            RoomFilterActivity
                .EXTRA_MIN_AREA
        )?.toBigDecimalOrNull()

        filterMaxArea = data.getStringExtra(
            RoomFilterActivity
                .EXTRA_MAX_AREA
        )?.toBigDecimalOrNull()

        filterAmenityIds = data.getIntArrayExtra(
            RoomFilterActivity
                .EXTRA_AMENITY_IDS
        )
        ?.toList()
            .orEmpty()
    }

    // 09. NÚT BỘ LỌC

    private fun updateFilterButton() {
        val count = activeFilterCount()

        binding.btnFilter.contentDescription = if (count == 0) "Bộ lọc" else "Bộ lọc ($count)"
        binding.btnFilter.tooltipTextCompat(binding.btnFilter.contentDescription.toString())
        binding.btnFilter.alpha = if (count > 0) 1f else 0.75f
    }

    private fun activeFilterCount(): Int {
        var count = 0

        if (filterProvinceId != null)
        count++

        if (filterWardId != null)
        count++

        if (filterPropertyTypeId != null)
        count++

        if (filterMinPrice != null)
        count++

        if (filterMaxPrice != null)
        count++

        if (filterMinArea != null)
        count++

        if (filterMaxArea != null)
        count++

        if (filterAmenityIds.isNotEmpty())
        count++

        if (hasGpsFilter) count++

        return count
    }

    // 10. THANH ĐIỀU HƯỚNG

    private fun setupBottomNavigation() {
        StudentBottomNavHelper.setup(
            activity = this,
            navigation = binding.bottomNavigation,
            selectedItemId = R.id.navSearch
        )
    }

    // 11. BÀN PHÍM

    private fun hideKeyboard() {
        ViewCompat
            .getWindowInsetsController(binding.edtKeyword)
        ?.hide(
            WindowInsetsCompat
                .Type.ime()
        )

        binding.edtKeyword
            .clearFocus()
    }

    // 12. TÌM KIẾM

    private fun scheduleSearch(immediate: Boolean = false) {
        binding.btnSearchMap.isEnabled = false
        mapRooms = emptyList()
        searchJob?.cancel()

        val version = ++searchVersion

        val keyword = binding.edtKeyword.text
        ?.toString()
        ?.trim()
            .orEmpty()

        searchJob = lifecycleScope.launch {
            if (!immediate) {
                delay(450L)
            }

            loadRooms(
                keyword,
                version
            )
        }
    }

    // 13. TẢI DANH SÁCH PHÒNG

    private suspend fun loadRooms(
        keyword: String,
        version: Int
    ) {
        showLoading()

        try {
            val result = roomRepository.searchRooms(

                keyword = keyword.ifBlank {
                    null
                },

                provinceId = filterProvinceId,

                wardId = filterWardId,

                propertyTypeId = filterPropertyTypeId,

                minPrice = filterMinPrice,

                maxPrice = filterMaxPrice,

                minArea = filterMinArea,

                maxArea = filterMaxArea,

                amenityIds = filterAmenityIds,

                page = 1,

                pageSize = 20,
                sortBy = roomSort.key,
                universityId = sortUniversityId.takeIf {
                    !hasGpsFilter && roomSort == StudentRoomSort.DISTANCE
                },
                radiusKm = if (hasGpsFilter) filterRadiusKm else
                    StudentRoomSort.DISTANCE_RADIUS_KM.takeIf { roomSort == StudentRoomSort.DISTANCE },
                latitude = filterLatitude.takeIf { hasGpsFilter },
                longitude = filterLongitude.takeIf { hasGpsFilter }
            )

            if (
                version !=
                    searchVersion
            ) {
                return
            }

            when (result) {
                is ApiResult.Success -> {
                    val rooms = result.data
                    ?.items
                        .orEmpty()

                    mapRooms = rooms
                    binding.btnSearchMap.isEnabled = true

                    val totalCount = result.data
                    ?.totalCount
                        ?: rooms.size

                    if (scrollHelper != null) {
                        // Chỉ gắn kết quả mới sau khi ListAdapter cập nhật xong.
                        roomAdapter.submitList(rooms) {
                            if (version == searchVersion && !isFinishing && !isDestroyed) {
                                setRoomResultsVisible(rooms.isNotEmpty())
                            }
                        }
                    } else {
                        roomAdapter.submitList(rooms)
                    }

                    binding.tvResultCount.text = "Hiển thị " +
                    "${rooms.size}/" +
                    "$totalCount phòng"

                    if (rooms.isEmpty()) {
                        setRoomResultsVisible(false)

                        binding.stateContainer
                            .isVisible = true

                        binding.btnRetry
                            .isVisible = false

                        binding.tvStateMessage.text = when {
                            hasGpsFilter ->
                                "Không tìm thấy phòng phù hợp trong bán kính ${filterRadiusKm.toInt()} km."

                            activeFilterCount() >
                            0 ->
                                "Không tìm thấy phòng phù hợp với bộ lọc."

                            keyword.isNotBlank() ->
                                "Không tìm thấy phòng phù hợp với \"$keyword\"."

                            else ->
                                "Hiện chưa có phòng được đăng công khai."
                        }

                    } else {
                        if (scrollHelper == null) {
                            setRoomResultsVisible(true)
                        }

                        binding.stateContainer
                            .isVisible = false
                    }
                }

                is ApiResult.Error -> {
                    val locationError = roomSort == StudentRoomSort.DISTANCE &&
                        result.exception.errorCode in setOf(
                            "UNIVERSITY_LOCATION_UNAVAILABLE", "UNIVERSITY_NOT_FOUND", "UNIVERSITY_REQUIRED"
                        )
                    if (locationError) {
                        val message = "Không thể sắp xếp theo trường này. Vui lòng chọn trường khác hoặc kiểu sắp xếp khác."
                        showError(message)
                        TitaniumFeedbackHelper.warning(this, message)
                    } else {
                        showError(
                            "Không thể tải danh sách phòng.\n" +
                                "Vui lòng kiểm tra kết nối và thử lại."
                        )
                    }
                }

                ApiResult.Loading -> Unit
            }

        } catch (e: CancellationException) {
            throw e

        } catch (_: Exception) {
            if (
                version ==
                    searchVersion
            ) {
                showError(
                    "Đã xảy ra lỗi khi tìm phòng.\n" +
                    "Vui lòng thử lại."
                )
            }

        } finally {
            if (
                version ==
                    searchVersion
            ) {
                binding.progressSearch
                    .isVisible = false
            }
        }
    }

    // 14. TRẠNG THÁI GIAO DIỆN

    private fun showLoading() {
        binding.progressSearch
            .isVisible = true

        setRoomResultsVisible(false)

        binding.stateContainer
            .isVisible = false

        binding.tvResultCount.text = "Đang tìm phòng..."
    }

    private fun showError(message: String) {
        roomAdapter
            .submitList(
                emptyList()
            )

        setRoomResultsVisible(false)

        binding.stateContainer
            .isVisible = true

        binding.btnRetry
            .isVisible = true

        binding.tvStateMessage.text = message

        binding.tvResultCount.text = "Không thể tải kết quả"
    }

    // 15. HÀM HỖ TRỢ INTENT

    private fun Intent.getIntExtraOrNull(key: String): Int? {
        return if (hasExtra(key)) {
            getIntExtra(
                key,
                0
            )

        } else {
            null
        }
    }

    private fun Intent.getLongExtraOrNull(key: String): Long? {
        return if (hasExtra(key)) {
            getLongExtra(
                key,
                0L
            )

        } else {
            null
        }
    }
}
