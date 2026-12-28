
package com.warchess.reborn.network

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * LAN discovery via Android NsdManager (mDNS/Bonjour-compatible).
 * - Host calls [register] to advertise the service.
 * - Client calls [discover] and observes [services].
 */
class LanDiscovery(context: Context) {

    private val nsdManager = context.getSystemService(Context.NSD_SERVICE) as NsdManager
    private var registrationListener: NsdManager.RegistrationListener? = null
    private var discoveryListener: NsdManager.DiscoveryListener? = null
    private var resolveListener: NsdManager.ResolveListener? = null

    private val _services = MutableStateFlow<List<DiscoveredService>>(emptyList())
    val services: StateFlow<List<DiscoveredService>> = _services

    data class DiscoveredService(
        val name: String,
        val host: String,
        val port: Int
    )

    fun register(serviceName: String, port: Int) {
        val info = NsdServiceInfo().apply {
            this.serviceName = serviceName
            this.serviceType = NetworkProtocol.SERVICE_TYPE
            this.port = port
        }
        val listener = object : NsdManager.RegistrationListener {
            override fun onServiceRegistered(i: NsdServiceInfo) {
                Log.i(TAG, "Registered: ${i.serviceName}")
            }
            override fun onRegistrationFailed(i: NsdServiceInfo, err: Int) {
                Log.e(TAG, "Register failed: $err")
            }
            override fun onServiceUnregistered(i: NsdServiceInfo) {}
            override fun onUnregistrationFailed(i: NsdServiceInfo, err: Int) {}
        }
        registrationListener = listener
        nsdManager.registerService(info, NsdManager.PROTOCOL_DNS_SD, listener)
    }

    fun unregister() {
        registrationListener?.let {
            try { nsdManager.unregisterService(it) } catch (_: Exception) {}
        }
        registrationListener = null
    }

    fun discover() {
        if (discoveryListener != null) return
        val listener = object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(type: String) { Log.i(TAG, "Discovery started") }
            override fun onServiceFound(info: NsdServiceInfo) { resolve(info) }
            override fun onServiceLost(info: NsdServiceInfo) {
                _services.value = _services.value.filterNot { it.name == info.serviceName }
            }
            override fun onDiscoveryStopped(type: String) { Log.i(TAG, "Discovery stopped") }
            override fun onStartDiscoveryFailed(type: String, err: Int) {
                Log.e(TAG, "Discovery failed: $err")
                try { nsdManager.stopServiceDiscovery(this) } catch (_: Exception) {}
            }
            override fun onStopDiscoveryFailed(type: String, err: Int) {
                Log.e(TAG, "Stop discovery failed: $err")
            }
        }
        discoveryListener = listener
        try {
            nsdManager.discoverServices(NetworkProtocol.SERVICE_TYPE,
                NsdManager.PROTOCOL_DNS_SD, listener)
        } catch (e: Exception) { Log.e(TAG, "discover", e) }
    }

    fun stopDiscovery() {
        discoveryListener?.let {
            try { nsdManager.stopServiceDiscovery(it) } catch (_: Exception) {}
        }
        discoveryListener = null
    }

    private fun resolve(info: NsdServiceInfo) {
        val listener = object : NsdManager.ResolveListener {
            override fun onResolveFailed(i: NsdServiceInfo, err: Int) {
                Log.e(TAG, "Resolve failed: $err")
            }
            override fun onServiceResolved(i: NsdServiceInfo) {
                val host = i.host?.hostAddress ?: return
                val svc = DiscoveredService(i.serviceName, host, i.port)
                _services.value = (_services.value + svc).distinctBy { it.name }
            }
        }
        resolveListener = listener
        try { nsdManager.resolveService(info, listener) } catch (e: Exception) {
            Log.e(TAG, "resolve", e)
        }
    }

    companion object { private const val TAG = "LanDiscovery" }
}
