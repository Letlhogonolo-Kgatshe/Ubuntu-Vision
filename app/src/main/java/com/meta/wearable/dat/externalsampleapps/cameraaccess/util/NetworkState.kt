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

    private val _online = kotlinx.coroutines.flow.MutableStateFlow(true)
    /** Working (validated) internet right now; drives the "Offline" labels (offline test, 30 Nov). */
    val online: kotlinx.coroutines.flow.StateFlow<Boolean> = _online

    private fun validated(cm: ConnectivityManager): Boolean {
        val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    fun init(context: Context) {
        val cm = context.getSystemService(ConnectivityManager::class.java) ?: return
        onMobileData = cm.isActiveNetworkMetered
        _online.value = validated(cm)
        runCatching {
            cm.registerDefaultNetworkCallback(object : ConnectivityManager.NetworkCallback() {
                override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
                    onMobileData = !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
                    _online.value = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                        caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
                }
                override fun onLost(network: Network) {
                    onMobileData = cm.isActiveNetworkMetered
                    // The default network is gone. activeNetwork can still name it for a moment, which left this true in
                    // airplane mode (1 Dec); the next network reports itself through onCapabilitiesChanged.
                    _online.value = false
                }
            })
        }
    }

    /**
     * Data saver rule (TODO_NEXT §7): on when switched on, or automatically on mobile data when that switch is on.
     * Pure, unit-tested.
     */
    fun dataSaverActive(manual: Boolean, autoOnMobile: Boolean, onMobileData: Boolean): Boolean =
        manual || (autoOnMobile && onMobileData)

    /** The three choices on Settings > Offline & data, stored as the two switches above (no migration needed). */
    enum class SaverMode(val label: String) { ON_MOBILE("On mobile data"), ALWAYS("Always"), NEVER("Never") }

    fun modeOf(manual: Boolean, autoOnMobile: Boolean): SaverMode = when {
        manual -> SaverMode.ALWAYS
        autoOnMobile -> SaverMode.ON_MOBILE
        else -> SaverMode.NEVER
    }

    /** (manual, autoOnMobile) for a choice. */
    fun switchesFor(mode: SaverMode): Pair<Boolean, Boolean> = when (mode) {
        SaverMode.ALWAYS -> true to true
        SaverMode.ON_MOBILE -> false to true
        SaverMode.NEVER -> false to false
    }
}
