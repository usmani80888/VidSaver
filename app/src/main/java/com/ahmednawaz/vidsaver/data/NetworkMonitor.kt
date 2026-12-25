package com.ahmednawaz.vidsaver.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Observes real device network state to enforce Wi-Fi-only download rules
 * and automatically resume waiting tasks when Wi-Fi connects.
 */
class NetworkMonitor(context: Context) {

    private val cm = context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager

    private val _isOnWifi = MutableStateFlow(checkIsOnWifi())
    val isOnWifi: StateFlow<Boolean> = _isOnWifi.asStateFlow()

    private val callback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            _isOnWifi.value = checkIsOnWifi()
        }

        override fun onLost(network: Network) {
            _isOnWifi.value = checkIsOnWifi()
        }

        override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
            _isOnWifi.value = checkIsOnWifi()
        }
    }

    init {
        runCatching {
            cm?.registerDefaultNetworkCallback(callback)
        }
    }

    fun refresh(): Boolean {
        val current = checkIsOnWifi()
        _isOnWifi.value = current
        return current
    }

    private fun checkIsOnWifi(): Boolean {
        val manager = cm ?: return false
        val active = manager.activeNetwork ?: return false
        val caps = manager.getNetworkCapabilities(active) ?: return false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) ||
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
    }
}
