package com.meta.wearable.dat.externalsampleapps.cameraaccess.util

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities

/**
 * Whether the phone is on mobile data right now (Android calls it a "metered" network: mobile data, or a Wi-Fi
 * hotspot the user marked as metered). Kept up to date by a network callback, so it's cheap to read per camera frame.
 */
object NetworkState {
    @Volatile var onMobileData: Boolean = false
        private set

    fun init(context: Context) {
        val cm = context.getSystemService(ConnectivityManager::class.java) ?: return
        onMobileData = cm.isActiveNetworkMetered
        runCatching {
            cm.registerDefaultNetworkCallback(object : ConnectivityManager.NetworkCallback() {
                override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
                    onMobileData = !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
                }
                override fun onLost(network: Network) { onMobileData = cm.isActiveNetworkMetered }
            })
        }
    }

    /**
     * Data saver rule (TODO_NEXT §7): on when switched on, or automatically on mobile data when that switch is on.
     * Pure, unit-tested.
     */
    fun dataSaverActive(manual: Boolean, autoOnMobile: Boolean, onMobileData: Boolean): Boolean =
        manual || (autoOnMobile && onMobileData)
}
