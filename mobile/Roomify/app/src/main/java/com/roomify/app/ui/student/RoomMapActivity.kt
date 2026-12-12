package com.roomify.app.ui.student

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import com.roomify.app.R
import com.roomify.app.data.remote.api.RoomApi
import com.roomify.app.data.remote.common.ApiResult
import com.roomify.app.data.remote.dto.rooms.RoomCardResponse
import com.google.gson.Gson
import com.roomify.app.data.remote.network.RetrofitClient
import com.roomify.app.data.repository.RoomRepository
import com.roomify.app.databinding.ActivityRoomMapBinding
import java.text.NumberFormat
import java.util.Locale
import kotlinx.coroutines.launch
import org.maplibre.android.MapLibre
import org.maplibre.android.annotations.MarkerOptions
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap

class RoomMapActivity : AppCompatActivity() {
    companion object {
        const val EXTRA_ROOMS = "map_rooms"
        const val EXTRA_LATITUDE = "map_latitude"
        const val EXTRA_LONGITUDE = "map_longitude"
        const val EXTRA_RADIUS = "map_radius"
        private const val MAP_STYLE = "https://demotiles.maplibre.org/style.json"
    }

    private lateinit var binding: ActivityRoomMapBinding
    private lateinit var repository: RoomRepository
    private var maplibreMap: MapLibreMap? = null
    private var isLoading = false
    private val searchCenter: LatLng?
        get() {
            val lat = intent.getDoubleExtra(EXTRA_LATITUDE, Double.NaN)
            val lon = intent.getDoubleExtra(EXTRA_LONGITUDE, Double.NaN)
            return if (lat in -90.0..90.0 && lon in -180.0..180.0) LatLng(lat, lon) else null
        }
    private val radiusKm: Double
        get() = intent.getDoubleExtra(EXTRA_RADIUS, 5.0)


    /*
     * Marker của MapLibre không có tag như Google Marker,
     * nên map Marker.id -> RoomId.
     */
    private val markerRoomIds = mutableMapOf<Long, Long>()
    private val money = NumberFormat.getCurrencyInstance(
        Locale.forLanguageTag("vi-VN")
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        setTheme(R.style.Theme_Roomify_Student)
        super.onCreate(savedInstanceState)

        /*
         * Phải init MapLibre trước khi inflate MapView.
         * Không cần API key.
         */
        MapLibre.getInstance(this)

        binding = ActivityRoomMapBinding.inflate(layoutInflater)

        setContentView(binding.root)

        binding.mapView.onCreate(savedInstanceState)

        setupInsets()
        setupRepository()
        setupListeners()
        setupMap()
    }

    // 01. VÙNG HIỂN THỊ AN TOÀN

    private fun setupInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(binding.mapRoot) { view, insets ->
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

    // 02. KHỞI TẠO REPOSITORY

    private fun setupRepository() {
        RetrofitClient.initialize(applicationContext)

        repository = RoomRepository(
            RetrofitClient.createService(RoomApi::class.java)
        )
    }

    // 03. XỬ LÝ SỰ KIỆN

    private fun setupListeners() {
        binding.btnBack
            .setOnClickListener {
                finish()
            }

        binding.btnRetry
            .setOnClickListener {
                loadRooms()
            }
    }

    // 04. MAP

    private fun setupMap() {
        binding.mapView
            .getMapAsync { map ->
                maplibreMap = map

                configureMap(map)

                /*
                 * Đợi style tải xong rồi mới add marker.
                 */
                map.setStyle(MAP_STYLE) {
                    loadRooms()
                }
            }
    }

    private fun configureMap(map: MapLibreMap) {
        map.uiSettings.apply {
            isCompassEnabled = true

            isZoomGesturesEnabled = true

            isScrollGesturesEnabled = true

            isRotateGesturesEnabled = true

            isTiltGesturesEnabled = true

            isLogoEnabled = true

            isAttributionEnabled = true
        }

        map.setOnInfoWindowClickListener { marker ->
            val roomId = markerRoomIds[
                marker.id
            ]

            if (roomId != null) {
                openRoomDetail(roomId)

                true

            } else {
                false
            }
        }
    }

    // 05. TẢI DANH SÁCH PHÒNG

    private fun loadRooms() {
        if (isLoading) {
            return
        }

        val map = maplibreMap
            ?: return

        isLoading = true

        binding.progressMap.isVisible = true

        binding.stateCard.isVisible = false

        binding.tvRoomCount.text = "Đang tải phòng..."

        lifecycleScope.launch {
            try {
                // Dùng đúng danh sách đã tải ở màn hình tìm kiếm.
                val snapshot = intent.getStringExtra(EXTRA_ROOMS)
                if (snapshot != null) {
                    val rooms = Gson().fromJson(snapshot, Array<RoomCardResponse>::class.java)
                        ?.toList().orEmpty()
                    showRooms(map, rooms)
                    return@launch
                }
                // Mở từ trang chủ: giữ danh sách phòng mới nhất.
                when (
                    val result = repository.getNewestRooms(
                        page = 1,
                        pageSize = 20
                    )
                ) {
                    is ApiResult.Success -> {
                        val cards = result.data
                        ?.items
                            .orEmpty()

                        showRooms(map, cards)
                    }

                    is ApiResult.Error -> {
                        showError(result.exception.message)
                    }

                    ApiResult.Loading ->
                        Unit
                }

            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                showError("Không thể tải dữ liệu bản đồ. Vui lòng thử lại.")
            } finally {
                isLoading = false

                binding.progressMap.isVisible = false
            }
        }
    }

    // 06. HIỂN THỊ ĐIỂM ĐÁNH DẤU

    @Suppress("DEPRECATION")
    private fun showRooms(
        map: MapLibreMap,
        rooms: List<RoomCardResponse>
    ) {
        map.clear()

        markerRoomIds.clear()

        // Tâm GPS chỉ là điểm tìm kiếm, không phải vị trí theo dõi trực tiếp.
        searchCenter?.let { center ->
            map.addMarker(MarkerOptions().position(center)
                .title("Vị trí của tôi")
                .snippet("Tâm tìm kiếm · ${radiusKm.toInt()} km"))
        }
        val validRooms = rooms.filter {
            it.latitude != null && it.longitude != null &&
                it.latitude.toDouble() in -90.0..90.0 &&
                it.longitude.toDouble() in -180.0..180.0
        }

        binding.tvRoomCount.text = "${validRooms.size}/${rooms.size} phòng trên bản đồ" +
            if (searchCenter != null) " · ${radiusKm.toInt()} km" else ""

        if (validRooms.isEmpty()) {
            showEmptyMap(map)

            return
        }

        binding.stateCard.isVisible = false

        validRooms.forEach { room ->
            val position = LatLng(
                room.latitude!!.toDouble(),
                room.longitude!!.toDouble()
            )

            val marker = map.addMarker(
                MarkerOptions()
                    .position(position)
                    .title(room.title)
                    .snippet(
                        buildString {
                            append(
                                money.format(room.rentPrice)
                            )

                            append("/tháng")

                            if (
                                room.wardName
                                    .isNotBlank()
                            ) {
                                append(" • ")
                                append(room.wardName)
                            }

                            room.distanceKm?.let {
                                append(" • ${NumberFormat.getNumberInstance(Locale.forLanguageTag("vi-VN")).format(it)} km")
                            }
                            append("\nChạm để xem phòng")
                        }
                    )
            )

            markerRoomIds[
                marker.id
            ] = room.roomId
        }

        if (searchCenter != null) moveCameraToCenter(map) else moveCameraToRooms(map, validRooms)
    }

    // 07. ĐIỀU KHIỂN CAMERA

    private fun moveCameraToRooms(
        map: MapLibreMap,
        rooms: List<RoomCardResponse>
    ) {
        if (rooms.isEmpty()) {
            return
        }

        /*
         * Tính tâm trung bình của các phòng.
         * Với dữ liệu Roomify chủ yếu cùng khu vực,
         * cách này ổn định và đơn giản hơn bounds.
         */
        val averageLatitude = rooms.mapNotNull {
            it.latitude?.toDouble()
        }.average()

        val averageLongitude = rooms.mapNotNull {
            it.longitude?.toDouble()
        }.average()

        map.animateCamera(
            CameraUpdateFactory
                .newLatLngZoom(
                    LatLng(
                        averageLatitude,
                        averageLongitude
                    ),
                    13.0
                ),
            700
        )
    }

    private fun moveCameraToCenter(map: MapLibreMap) {
        val center = searchCenter ?: return
        // Zoom gần đúng theo bán kính, đủ dùng cho bản đồ tìm phòng.
        val zoom = (13.0 - kotlin.math.log2(radiusKm.coerceIn(1.0, 50.0) / 5.0))
            .coerceIn(9.0, 16.0)
        map.animateCamera(CameraUpdateFactory.newLatLngZoom(center, zoom), 700)
    }

    // 08. TRẠNG THÁI TRỐNG

    private fun showEmptyMap(map: MapLibreMap) {
        /*
         * Camera mặc định về Đà Nẵng.
         * Đây chỉ là camera fallback,
         * không phải vị trí hiện tại của người dùng.
         */
        if (searchCenter != null) {
            moveCameraToCenter(map)
        } else map.animateCamera(
            CameraUpdateFactory
                .newLatLngZoom(
                    LatLng(
                        16.0544,
                        108.2022
                    ),
                    11.5
                )
        )

        binding.stateCard.isVisible = true

        binding.btnRetry.isVisible = false

        binding.tvState.text = "Không có phòng phù hợp có tọa độ bản đồ."
    }

    // 09. XỬ LÝ LỖI

    private fun showError(message: String) {
        binding.stateCard.isVisible = true

        binding.btnRetry.isVisible = true

        binding.tvState.text = message

        binding.tvRoomCount.text = "Không thể tải dữ liệu phòng"
    }

    // 10. MỞ CHI TIẾT

    private fun openRoomDetail(roomId: Long) {
        startActivity(
            Intent(
                this,
                RoomDetailActivity::class.java
            ).apply {
                putExtra(
                    RoomDetailActivity.EXTRA_ROOM_ID,
                    roomId
                )
            }
        )
    }

    // 11. VÒNG ĐỜI MAPVIEW

    override fun onStart() {
        super.onStart()

        binding.mapView.onStart()
    }

    override fun onResume() {
        super.onResume()

        binding.mapView.onResume()
    }

    override fun onPause() {
        binding.mapView.onPause()

        super.onPause()
    }

    override fun onStop() {
        binding.mapView.onStop()

        super.onStop()
    }

    override fun onLowMemory() {
        super.onLowMemory()

        binding.mapView.onLowMemory()
    }

    override fun onDestroy() {
        binding.mapView.onDestroy()

        super.onDestroy()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)

        binding.mapView.onSaveInstanceState(outState)
    }
}
