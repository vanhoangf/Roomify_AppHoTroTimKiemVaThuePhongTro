package com.roomify.app.ui.student

import android.app.Activity
import android.content.Intent
import android.content.res.ColorStateList
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.roomify.app.R
import com.roomify.app.databinding.ViewStudentReactorNavigationBinding

/**
 * Quản lý điều hướng giữa các màn hình chính của Student.
 *
 * Hỗ trợ hai hệ thống:
 * 1. BottomNavigationView hiện tại.
 * 2. Central Reactor Navigation mới.
 *
 * Giữ nguyên cơ chế điều hướng để không ảnh hưởng
 * đến các màn hình chưa được thiết kế lại.
 */
object StudentBottomNavHelper {

    // 01. BOTTOM NAVIGATION HIỆN TẠI

    /**
     * Thiết lập thanh điều hướng Material cũ.
     *
     * Tiếp tục sử dụng cho các Activity chưa
     * chuyển sang giao diện Central Reactor.
     */
    fun setup(
        activity: Activity,
        bottomNavigation: BottomNavigationView,
        selectedItemId: Int
    ) {

        // Bật toàn bộ năm tab Student
        val navigationItems = intArrayOf(
            R.id.navHome,
            R.id.navSearch,
            R.id.navSaved,
            R.id.navMessages,
            R.id.navAccount
        )

        navigationItems.forEach { itemId ->
            bottomNavigation.menu
                .findItem(itemId)
                ?.isEnabled = true
        }

        // Đánh dấu tab hiện tại
        bottomNavigation.selectedItemId = selectedItemId

        // Xử lý khi chọn tab
        bottomNavigation.setOnItemSelectedListener { item ->

            // Không mở lại Activity hiện tại
            if (item.itemId == selectedItemId) {
                return@setOnItemSelectedListener true
            }

            // Điều hướng sang Activity tương ứng
            navigate(
                activity = activity,
                targetItemId = item.itemId
            )

            // Giữ trạng thái tab của Activity hiện tại
            false
        }
    }

    // 02. CENTRAL REACTOR NAVIGATION

    /**
     * Thiết lập thanh điều hướng Titanium Core.
     *
     * Sử dụng ViewBinding thay vì findViewById.
     */
    fun setup(
        activity: Activity,
        navigation: ViewStudentReactorNavigationBinding,
        selectedItemId: Int
    ) {

        // Cập nhật trạng thái giao diện
        updateSelectedTab(
            activity = activity,
            navigation = navigation,
            selectedItemId = selectedItemId
        )

        // Tab Trang chủ
        // Tab Trang chủ
        navigation.tabStudentHome.setOnClickListener {

            if (selectedItemId != R.id.navHome) {
                StudentHapticHelper.tap(it)
            }

            navigateIfNeeded(
                activity,
                selectedItemId,
                R.id.navHome
            )
        }

// Tab Yêu thích
        navigation.tabStudentSaved.setOnClickListener {

            if (selectedItemId != R.id.navSaved) {
                StudentHapticHelper.tap(it)
            }

            navigateIfNeeded(
                activity,
                selectedItemId,
                R.id.navSaved
            )
        }

// Tab Tin nhắn
        navigation.tabStudentMessages.setOnClickListener {

            if (selectedItemId != R.id.navMessages) {
                StudentHapticHelper.tap(it)
            }

            navigateIfNeeded(
                activity,
                selectedItemId,
                R.id.navMessages
            )
        }

// Tab Tài khoản
        navigation.tabStudentAccount.setOnClickListener {

            if (selectedItemId != R.id.navAccount) {
                StudentHapticHelper.tap(it)
            }

            navigateIfNeeded(
                activity,
                selectedItemId,
                R.id.navAccount
            )
        }

        // Tab Yêu thích
        navigation.tabStudentSaved.setOnClickListener {

            navigateIfNeeded(
                activity,
                selectedItemId,
                R.id.navSaved
            )
        }

        // Khu vực Tìm phòng
        navigation.tabStudentSearch.setOnClickListener {

            // Phản hồi khi nhấn khu vực tìm phòng
            StudentHapticHelper.tap(it)

            StudentMotionHelper.pulse(
                navigation.studentReactorGlow
            )

            navigateIfNeeded(
                activity,
                selectedItemId,
                R.id.navSearch
            )
        }

        // Nút Central Energy Reactor
        navigation.btnStudentReactor.setOnClickListener {

            // Phản hồi xúc giác
            StudentHapticHelper.tap(it)

            // Phát xung năng lượng trên lớp Glow
            StudentMotionHelper.pulse(
                navigation.studentReactorGlow
            )

            // Điều hướng theo cơ chế hiện tại
            navigateIfNeeded(
                activity,
                selectedItemId,
                R.id.navSearch
            )
        }

        // Tab Tin nhắn
        navigation.tabStudentMessages.setOnClickListener {

            navigateIfNeeded(
                activity,
                selectedItemId,
                R.id.navMessages
            )
        }

        // Tab Tài khoản
        navigation.tabStudentAccount.setOnClickListener {

            navigateIfNeeded(
                activity,
                selectedItemId,
                R.id.navAccount
            )
        }
    }

    // 03. CẬP NHẬT TRẠNG THÁI TAB

    /**
     * Hiển thị màu sắc và chỉ báo tab hiện tại.
     */
    private fun updateSelectedTab(
        activity: Activity,
        navigation: ViewStudentReactorNavigationBinding,
        selectedItemId: Int
    ) {

        // Trang chủ
        updateNormalTab(
            activity = activity,
            tab = navigation.tabStudentHome,
            icon = navigation.imgStudentNavHome,
            label = navigation.txtStudentNavHome,
            indicator = navigation.indicatorStudentHome,
            isSelected = selectedItemId == R.id.navHome
        )

        // Yêu thích
        updateNormalTab(
            activity = activity,
            tab = navigation.tabStudentSaved,
            icon = navigation.imgStudentNavSaved,
            label = navigation.txtStudentNavSaved,
            indicator = navigation.indicatorStudentSaved,
            isSelected = selectedItemId == R.id.navSaved
        )

        // Tin nhắn
        updateNormalTab(
            activity = activity,
            tab = navigation.tabStudentMessages,
            icon = navigation.imgStudentNavMessages,
            label = navigation.txtStudentNavMessages,
            indicator = navigation.indicatorStudentMessages,
            isSelected = selectedItemId == R.id.navMessages
        )

        // Tài khoản
        updateNormalTab(
            activity = activity,
            tab = navigation.tabStudentAccount,
            icon = navigation.imgStudentNavAccount,
            label = navigation.txtStudentNavAccount,
            indicator = navigation.indicatorStudentAccount,
            isSelected = selectedItemId == R.id.navAccount
        )

        // Central Reactor luôn giữ màu năng lượng
        val isSearchSelected =
            selectedItemId == R.id.navSearch

        navigation.tabStudentSearch.isSelected =
            isSearchSelected

        navigation.txtStudentNavSearch.setTextColor(
            ContextCompat.getColor(
                activity,
                R.color.student_primary
            )
        )

        navigation.indicatorStudentSearch.visibility =
            if (isSearchSelected) {
                View.VISIBLE
            } else {
                View.INVISIBLE
            }
    }

    // 04. CẬP NHẬT TAB THÔNG THƯỜNG

    /**
     * Tab được chọn sử dụng màu Energy Orange.
     * Tab còn lại sử dụng màu Titanium Silver.
     */
    private fun updateNormalTab(
        activity: Activity,
        tab: View,
        icon: ImageView,
        label: TextView,
        indicator: View,
        isSelected: Boolean
    ) {

        // Cập nhật trạng thái View
        tab.isSelected = isSelected

        // Xác định màu theo trạng thái
        val colorRes = if (isSelected) {
            R.color.student_primary
        } else {
            R.color.student_secondary
        }

        val color = ContextCompat.getColor(
            activity,
            colorRes
        )

        // Thay đổi màu Icon
        icon.imageTintList =
            ColorStateList.valueOf(color)

        // Thay đổi màu văn bản
        label.setTextColor(color)

        // Hiển thị chỉ báo tab
        indicator.visibility =
            if (isSelected) {
                View.VISIBLE
            } else {
                View.INVISIBLE
            }
    }

    // 05. KIỂM TRA TAB TRƯỚC KHI ĐIỀU HƯỚNG

    /**
     * Không thực hiện điều hướng nếu người dùng
     * nhấn lại tab đang hoạt động.
     */
    private fun navigateIfNeeded(
        activity: Activity,
        selectedItemId: Int,
        targetItemId: Int
    ) {

        if (selectedItemId == targetItemId) {
            return
        }

        navigate(
            activity = activity,
            targetItemId = targetItemId
        )
    }

    // 06. CƠ CHẾ ĐIỀU HƯỚNG DÙNG CHUNG

    /**
     * Điều hướng giữa các Activity Student.
     *
     * Giữ FLAG_ACTIVITY_REORDER_TO_FRONT
     * để tận dụng Activity đã tồn tại.
     */
    @Suppress("DEPRECATION")
    private fun navigate(
        activity: Activity,
        targetItemId: Int
    ) {

        // Xác định Activity đích
        val intent = when (targetItemId) {

            R.id.navHome ->
                Intent(
                    activity,
                    StudentHomeActivity::class.java
                )

            R.id.navSearch ->
                Intent(
                    activity,
                    RoomSearchActivity::class.java
                )

            R.id.navSaved ->
                Intent(
                    activity,
                    SavedRoomsActivity::class.java
                )

            R.id.navMessages ->
                Intent(
                    activity,
                    ConversationsActivity::class.java
                )

            R.id.navAccount ->
                Intent(
                    activity,
                    StudentAccountActivity::class.java
                )

            else -> null
        } ?: return

        // Đưa Activity đã tồn tại lên trước
        intent.addFlags(
            Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
        )

        // Mở Activity đích
        activity.startActivity(intent)

        // Giữ cách chuyển tab hiện tại
        activity.overridePendingTransition(
            0,
            0
        )
    }
}
