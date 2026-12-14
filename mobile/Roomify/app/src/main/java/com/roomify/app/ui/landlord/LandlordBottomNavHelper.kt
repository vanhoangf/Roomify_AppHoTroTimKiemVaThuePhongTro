package com.roomify.app.ui.landlord

import android.app.Activity
import android.content.Intent
import android.content.res.ColorStateList
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.roomify.app.R
import com.roomify.app.databinding.ViewLandlordReactorNavigationBinding
import com.roomify.app.ui.landlord.account.LandlordAccountActivity
import com.roomify.app.ui.landlord.message.LandlordConversationsActivity
import com.roomify.app.ui.landlord.property.LandlordPropertiesActivity
import com.roomify.app.ui.landlord.rental.LandlordRentalRequestsActivity
import com.roomify.app.ui.student.StudentHapticHelper
import com.roomify.app.ui.student.StudentMotionHelper

/**
 * Central Reactor dành riêng Landlord.
 * Tận dụng tài nguyên/hiệu ứng Titanium Core mà không sửa phần Student.
 * Các màn hình Landlord chưa nâng cấp tiếp tục giữ điều hướng cũ.
 */
object LandlordBottomNavHelper {

    fun setup(
        activity: Activity,
        nav: ViewLandlordReactorNavigationBinding,
        selectedItemId: Int
    ) {
        updateTab(activity, nav.tabLandlordHome, nav.imgLandlordNavHome,
            nav.txtLandlordNavHome, nav.indicatorLandlordHome,
            selectedItemId == R.id.navLandlordHome)

        updateTab(activity, nav.tabLandlordProperties, nav.imgLandlordNavProperties,
            nav.txtLandlordNavProperties, nav.indicatorLandlordProperties,
            selectedItemId == R.id.navLandlordProperties)

        updateTab(activity, nav.tabLandlordMessages, nav.imgLandlordNavMessages,
            nav.txtLandlordNavMessages, nav.indicatorLandlordMessages,
            selectedItemId == R.id.navLandlordMessages)

        updateTab(activity, nav.tabLandlordAccount, nav.imgLandlordNavAccount,
            nav.txtLandlordNavAccount, nav.indicatorLandlordAccount,
            selectedItemId == R.id.navLandlordAccount)

        val selectedRequests = selectedItemId == R.id.navLandlordRequests
        nav.tabLandlordRequests.isSelected = selectedRequests
        nav.indicatorLandlordRequests.visibility =
            if (selectedRequests) View.VISIBLE else View.INVISIBLE

        // Không mở lặp Activity nếu nhấn lại chính tab đang hiển thị.
        nav.tabLandlordHome.setOnClickListener {
            onTabPressed(activity, it, selectedItemId, R.id.navLandlordHome)
        }
        nav.tabLandlordProperties.setOnClickListener {
            onTabPressed(activity, it, selectedItemId, R.id.navLandlordProperties)
        }
        nav.tabLandlordMessages.setOnClickListener {
            onTabPressed(activity, it, selectedItemId, R.id.navLandlordMessages)
        }
        nav.tabLandlordAccount.setOnClickListener {
            onTabPressed(activity, it, selectedItemId, R.id.navLandlordAccount)
        }
        nav.tabLandlordRequests.setOnClickListener {
            onRequestPressed(activity, it, nav, selectedItemId)
        }
        nav.btnLandlordReactor.setOnClickListener {
            onRequestPressed(activity, it, nav, selectedItemId)
        }
    }

    private fun onTabPressed(
        activity: Activity,
        view: View,
        selectedItemId: Int,
        targetItemId: Int
    ) {
        if (selectedItemId == targetItemId) return
        StudentHapticHelper.tap(view)
        navigate(activity, targetItemId)
    }

    private fun onRequestPressed(
        activity: Activity,
        view: View,
        nav: ViewLandlordReactorNavigationBinding,
        selectedItemId: Int
    ) {
        if (selectedItemId == R.id.navLandlordRequests) return
        StudentHapticHelper.tap(view)
        StudentMotionHelper.pulse(nav.landlordReactorGlow)
        navigate(activity, R.id.navLandlordRequests)
    }

    private fun updateTab(
        activity: Activity,
        tab: View,
        icon: ImageView,
        label: TextView,
        indicator: View,
        active: Boolean
    ) {
        tab.isSelected = active
        val color = ContextCompat.getColor(activity,
            if (active) R.color.student_primary else R.color.student_secondary)
        icon.imageTintList = ColorStateList.valueOf(color)
        label.setTextColor(color)
        indicator.visibility = if (active) View.VISIBLE else View.INVISIBLE
    }

    private fun navigate(activity: Activity, targetItemId: Int) {
        val destination = when (targetItemId) {
            R.id.navLandlordHome -> LandlordHomeActivity::class.java
            R.id.navLandlordProperties -> LandlordPropertiesActivity::class.java
            R.id.navLandlordRequests -> LandlordRentalRequestsActivity::class.java
            R.id.navLandlordMessages -> LandlordConversationsActivity::class.java
            R.id.navLandlordAccount -> LandlordAccountActivity::class.java
            else -> return
        }

        // Đưa màn hình đã tồn tại lên trước khi có thể, tránh mở trùng không cần thiết.
        val intent = Intent(activity, destination).apply {
            addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
        }
        activity.startActivity(intent)
    }
}
