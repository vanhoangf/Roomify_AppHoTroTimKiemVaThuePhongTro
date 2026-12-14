package com.roomify.app.ui.landlord

import android.content.Intent
import android.os.Bundle

import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope

import com.roomify.app.R
import com.roomify.app.data.local.TokenManager
import com.roomify.app.databinding.ActivityLandlordHomeBinding
import com.roomify.app.ui.common.RoleSessionGuard
import com.roomify.app.ui.common.feedback.TitaniumFeedbackHelper
import com.roomify.app.ui.landlord.appointment.LandlordViewingAppointmentsActivity
import com.roomify.app.ui.landlord.contract.LandlordContractsActivity
import com.roomify.app.ui.landlord.message.LandlordConversationsActivity
import com.roomify.app.ui.landlord.property.LandlordPropertiesActivity
import com.roomify.app.ui.landlord.rental.LandlordRentalRequestsActivity
import com.roomify.app.ui.landlord.account.LandlordAccountActivity
import com.roomify.app.ui.landlord.notification.LandlordNotificationsActivity

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

class LandlordHomeActivity :
    AppCompatActivity() {

    private lateinit var binding:
            ActivityLandlordHomeBinding

    override fun onCreate(
        savedInstanceState: Bundle?
    ) {
        // Chỉ áp dụng Titanium Core cho Dashboard Landlord; không tác động Theme toàn ứng dụng.
        setTheme(R.style.Theme_Roomify_Landlord)

        super.onCreate(
            savedInstanceState
        )

        binding =
            ActivityLandlordHomeBinding.inflate(
                layoutInflater
            )

        setContentView(
            binding.root
        )

        setupInsets()
        setupNavigation()
        setupActions()
        loadLandlordName()
    }

    // ========================================================
    // INSETS
    // ========================================================

    private fun setupInsets() {

        ViewCompat.setOnApplyWindowInsetsListener(
            binding.landlordHomeRoot
        ) { view, insets ->

            val bars =
                insets.getInsets(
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

    // ========================================================
    // BOTTOM NAVIGATION
    // ========================================================

    private fun setupNavigation() {
        // Cùng 5 tab của Landlord, thay BottomNavigationView bằng Central Reactor.
        LandlordBottomNavHelper.setup(
            activity = this,
            nav = binding.landlordNavigation,
            selectedItemId = R.id.navLandlordHome
        )
    }

    // ========================================================
    // DASHBOARD ACTIONS
    // ========================================================

    private fun setupActions() {

        // ----------------------------------------------------
        // RENTAL REQUESTS
        // ----------------------------------------------------

        binding.cardRentalRequests
            .setOnClickListener {

                startActivity(
                    Intent(
                        this,
                        LandlordRentalRequestsActivity::class.java
                    )
                )
            }

        // ----------------------------------------------------
        // CONTRACTS & PAYMENTS
        // ----------------------------------------------------

        binding.cardContractsPayments
            .setOnClickListener {

                startActivity(
                    Intent(
                        this,
                        LandlordContractsActivity::class.java
                    )
                )
            }

        // ----------------------------------------------------
        // NOTIFICATIONS: nút chuông Tactical Header
        // ----------------------------------------------------

        binding.btnLandlordHeaderNotification.setOnClickListener {
            startActivity(
                Intent(this, LandlordNotificationsActivity::class.java)
            )
        }

        // ----------------------------------------------------
        // VIEWING APPOINTMENTS
        // ----------------------------------------------------

        binding.cardAppointments
            .setOnClickListener {

                startActivity(
                    Intent(
                        this,
                        LandlordViewingAppointmentsActivity::class.java
                    )
                )
            }

        // ----------------------------------------------------
        // PROPERTY MANAGEMENT
        // Dashboard -> Khu trọ
        // ----------------------------------------------------

        binding.cardProperties
            .setOnClickListener {

                startActivity(
                    Intent(
                        this,
                        LandlordPropertiesActivity::class.java
                    )
                )
            }

        // ----------------------------------------------------
        // ROOM MANAGEMENT
        // Dashboard -> Phòng trọ
        // -> chọn khu trọ
        // -> danh sách phòng
        // ----------------------------------------------------

        binding.cardRooms
            .setOnClickListener {

                startActivity(
                    Intent(
                        this,
                        LandlordPropertiesActivity::class.java
                    ).apply {

                        putExtra(
                            LandlordPropertiesActivity
                                .EXTRA_SELECT_FOR_ROOMS,
                            true
                        )
                    }
                )
            }
    }

    // ========================================================
    // LANDLORD NAME
    // ========================================================

    private fun loadLandlordName() {

        lifecycleScope.launch {

            try {

                val session =
                    TokenManager(
                        applicationContext
                    ).getSession()

                val fullName =
                    session.fullName
                        ?.trim()
                        ?.takeIf {
                            it.isNotBlank()
                        }

                binding.tvWelcome.text =
                    if (
                        fullName != null
                    ) {

                        "Xin chào, $fullName!"

                    } else {

                        "Xin chào, Chủ trọ!"
                    }

            } catch (
                e: CancellationException
            ) {

                throw e

            } catch (
                _: Exception
            ) {

                binding.tvWelcome.text =
                    "Xin chào, Chủ trọ!"
            }
        }
    }

    // ========================================================
    // SESSION GUARD
    // ========================================================

    override fun onStart() {
        super.onStart()

        RoleSessionGuard.verify(
            activity =
                this,
            expectedRole =
                "LANDLORD",
            onNetworkError = { message ->

                TitaniumFeedbackHelper.error(
                    activity = this,
                    message = message
                )
            }
        )
    }
}
