package com.example.util

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged

class NetworkMonitor(context: Context) {
  private val connectivityManager =
    context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager

  fun isCurrentlyConnected(): Boolean {
    val cm = connectivityManager ?: return true
    return runCatching {
      val network = cm.activeNetwork ?: return@runCatching false
      val caps = cm.getNetworkCapabilities(network) ?: return@runCatching false
      caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }.getOrDefault(true)
  }

  val isOnline: Flow<Boolean> = callbackFlow {
    trySend(isCurrentlyConnected())
    val cm = connectivityManager
    if (cm == null) {
      awaitClose { }
      return@callbackFlow
    }
    val callback = object : ConnectivityManager.NetworkCallback() {
      override fun onAvailable(network: Network) {
        trySend(true)
      }

      override fun onLost(network: Network) {
        trySend(isCurrentlyConnected())
      }

      override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
        trySend(caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET))
      }
    }
    val request = NetworkRequest.Builder()
      .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
      .build()
    runCatching { cm.registerNetworkCallback(request, callback) }
    awaitClose { runCatching { cm.unregisterNetworkCallback(callback) } }
  }.distinctUntilChanged()
}
