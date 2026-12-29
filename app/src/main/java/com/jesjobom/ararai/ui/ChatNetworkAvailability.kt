package com.jesjobom.ararai.ui

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities

internal class ChatNetworkAvailability(context: Context) {
    private val connectivity = context.getSystemService(ConnectivityManager::class.java)

    @Volatile
    var hasValidatedInternet: Boolean = false
        private set

    private val callback = object : ConnectivityManager.NetworkCallback() {
        private var defaultNetwork: Network? = null

        override fun onAvailable(network: Network) {
            defaultNetwork = network
            hasValidatedInternet = false
        }

        override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
            if (network == defaultNetwork) {
                hasValidatedInternet = capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                    capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
            }
        }

        override fun onLost(network: Network) {
            if (network == defaultNetwork) {
                defaultNetwork = null
                hasValidatedInternet = false
            }
        }
    }

    fun start() {
        // Android reports the current default network after registration, even if it was already connected.
        connectivity?.registerDefaultNetworkCallback(callback)
    }

    fun close() {
        connectivity?.unregisterNetworkCallback(callback)
    }
}
