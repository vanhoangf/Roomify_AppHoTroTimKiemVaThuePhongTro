package com.roomify.app.ui.student

import androidx.annotation.StringRes
import com.roomify.app.R

/** Năm lựa chọn ST-05, ánh xạ đúng hợp đồng SortBy của Backend. */
enum class StudentRoomSort(val key: String, @StringRes val label: Int) {
    NEWEST("newest", R.string.student_sort_newest),
    PRICE_ASC("price_asc", R.string.student_sort_price_asc),
    PRICE_DESC("price_desc", R.string.student_sort_price_desc),
    DISTANCE("distance", R.string.student_sort_distance),
    AREA_DESC("area_desc", R.string.student_sort_area_desc);

    companion object {
        // Backend mặc định lọc quanh trường trong bán kính 5 km.
        const val DISTANCE_RADIUS_KM = 5.0

        fun fromKey(key: String?): StudentRoomSort = values().firstOrNull { it.key == key } ?: NEWEST
    }
}
