
package com.roomify.app.ui.common

import android.app.Activity
import android.content.Intent

import com.roomify.app.ui.student.StudentHomeActivity
import com.roomify.app.ui.landlord.LandlordHomeActivity

import java.util.Locale
import com.roomify.app.MainActivity
import com.roomify.app.ui.auth.ChangePasswordActivity

object RoleRouter {
    // ============================================================
    // ĐIỀU HƯỚNG BẮT BUỘC ĐỔI MẬT KHẨU
    // ============================================================

    fun openForcedPasswordChange(
        activity: Activity
    ) {

        val intent = Intent(
            activity,
            ChangePasswordActivity::class.java
        ).apply {

            putExtra(
                ChangePasswordActivity.EXTRA_FORCE_CHANGE_PASSWORD,
                true
            )

            flags =
                Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TASK
        }

        activity.startActivity(intent)
        activity.finish()
    }

    // ============================================================
    // QUAY VỀ MÀN HÌNH ĐĂNG NHẬP
    // ============================================================

    fun openLogin(
        activity: Activity
    ) {

        val intent = Intent(
            activity,
            MainActivity::class.java
        ).apply {

            flags =
                Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TASK
        }

        activity.startActivity(intent)
        activity.finish()
    }

    fun openHome(
        activity: Activity,
        role: String?
    ): Boolean {

        val destination = when (
            role?.trim()?.uppercase(Locale.ROOT)
        ) {

            "STUDENT" -> StudentHomeActivity::class.java

            "LANDLORD" -> LandlordHomeActivity::class.java

            else -> null
        }

        if (destination == null) {
            return false
        }

        val intent = Intent(
            activity,
            destination
        ).apply {

            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TASK
        }

        activity.startActivity(intent)

        return true
    }
}
