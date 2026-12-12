package com.roomify.app.ui.common.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.CancellationSignal
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

/** Lấy vị trí một lần, không theo dõi vị trí dưới nền. */
object LocationHelper {
    fun hasPermission(context: Context): Boolean =
        hasFinePermission(context) || ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

    private fun hasFinePermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission")
    suspend fun getCurrentLocation(context: Context): Location? {
        if (!hasPermission(context)) return null

        val manager = context.getSystemService(Context.LOCATION_SERVICE)
            as? LocationManager ?: return null

        // Chấp nhận quyền vị trí gần đúng; GPS chỉ dùng khi có quyền chính xác.
        val providers = buildList {
            if (hasFinePermission(context)) add(LocationManager.GPS_PROVIDER)
            add(LocationManager.NETWORK_PROVIDER)
        }

        for (provider in providers) {
            try {
                if (!manager.isProviderEnabled(provider)) continue

                val location = withTimeoutOrNull(10_000L) {
                    suspendCancellableCoroutine<Location?> { continuation ->
                        val signal = CancellationSignal()
                        continuation.invokeOnCancellation { signal.cancel() }

                        LocationManagerCompat.getCurrentLocation(
                            manager, provider, signal,
                            ContextCompat.getMainExecutor(context)
                        ) { result ->
                            if (continuation.isActive) continuation.resume(result)
                        }
                    }
                }
                if (location != null) return location
            } catch (_: SecurityException) {
                return null
            } catch (_: IllegalArgumentException) {
                // Thiết bị không hỗ trợ provider này, thử provider còn lại.
            }
        }
        return null
    }
}
