package com.example.bulchat.locConnection
import android.content.Context
import android.net.nsd.NsdManager
import java.util.UUID
import android.net.nsd.NsdServiceInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class DiscoveryEngine(context: Context,private val userName: String) {

    private val nsdManager = context.getSystemService(Context.NSD_SERVICE) as NsdManager
    private val serviceType = "_bulchat._tcp."
    private val servicePort = 8888
    private val deviceId = UUID.randomUUID().toString()
    private var registrationListener: NsdManager.RegistrationListener? = null
    private var discoveryListener: NsdManager.DiscoveryListener? = null
    private val _nearbyUsers = MutableStateFlow<List<NearbyUser>>(emptyList())
    val nearbyUsers: StateFlow<List<NearbyUser>> = _nearbyUsers

    fun createService(): NsdServiceInfo {
        return NsdServiceInfo().apply {
            serviceName = "BulChat-$deviceId"
            serviceType = this@DiscoveryEngine.serviceType
            port = servicePort
            setAttribute("id", deviceId)
            setAttribute("name", userName)
        }
    }

    private fun startAdvertising() {

        val service = createService()

        val listener = object : NsdManager.RegistrationListener {

            override fun onServiceRegistered(
                serviceInfo: NsdServiceInfo
            ) {
                println("BulChat advertising started!")
            }

            override fun onRegistrationFailed(
                serviceInfo: NsdServiceInfo,
                errorCode: Int
            ) {
                println("Advertising failed: $errorCode")
            }

            override fun onServiceUnregistered(
                serviceInfo: NsdServiceInfo
            ) {
                println("BulChat advertising stopped")
            }

            override fun onUnregistrationFailed(
                serviceInfo: NsdServiceInfo,
                errorCode: Int
            ) {
                println("Stopping advertising failed: $errorCode")
            }
        }

        registrationListener = listener

        nsdManager.registerService(
            service,
            NsdManager.PROTOCOL_DNS_SD,
            listener
        )
    }

    private fun startDiscovery() {

        val listener = object : NsdManager.DiscoveryListener {

            override fun onDiscoveryStarted(serviceType: String) {
                println("BulChat discovery started")
            }

            override fun onServiceFound(serviceInfo: NsdServiceInfo) {

                if (serviceInfo.serviceName == "BulChat-$deviceId") {
                    return
                }

                resolveDevice(serviceInfo)
            }

            override fun onServiceLost(serviceInfo: NsdServiceInfo) {
                println("Device lost: ${serviceInfo.serviceName}")

                // The service name identifies the lost device
                // We will remove it after resolving its ID.
                resolveLostDevice(serviceInfo)
            }

            override fun onDiscoveryStopped(serviceType: String) {
                println("Discovery stopped")
            }

            override fun onStartDiscoveryFailed(
                serviceType: String,
                errorCode: Int
            ) {
                println("Discovery failed: $errorCode")
            }

            override fun onStopDiscoveryFailed(
                serviceType: String,
                errorCode: Int
            ) {
                println("Stopping discovery failed: $errorCode")
            }
        }

        discoveryListener = listener

        nsdManager.discoverServices(
            this@DiscoveryEngine.serviceType,
            NsdManager.PROTOCOL_DNS_SD,
            listener
        )
    }

    private fun resolveDevice(service: NsdServiceInfo) {

        nsdManager.resolveService(
            service,
            object : NsdManager.ResolveListener {

                override fun onResolveFailed(
                    serviceInfo: NsdServiceInfo,
                    errorCode: Int
                ) {
                    println("Could not resolve device: $errorCode")
                }

                override fun onServiceResolved(serviceInfo: NsdServiceInfo) {

                    val id = serviceInfo.attributes["id"]
                        ?.toString(Charsets.UTF_8) ?: return

                    // Ignore this phone
                    if (id == deviceId) return

                    val name = serviceInfo.attributes["name"]
                        ?.toString(Charsets.UTF_8) ?: "Unknown"

                    val ipAddress = serviceInfo.host.hostAddress ?: return

                    val user = NearbyUser(
                        id = id,
                        name = name,
                        ipAddress = ipAddress,
                        port = serviceInfo.port
                    )

                    addNearbyUser(user)
                }
            }
        )
    }
    private fun addNearbyUser(user: NearbyUser) {
        val currentUsers = _nearbyUsers.value

        if (currentUsers.none { it.id == user.id }) {
            _nearbyUsers.value = currentUsers + user
        }
    }
    private fun removeNearbyUser(userId: String) {
        _nearbyUsers.value =
            _nearbyUsers.value.filterNot { it.id == userId }
    }


    @Suppress("DEPRECATION")
    private fun resolveLostDevice(service: NsdServiceInfo) {
        nsdManager.resolveService(
            service,
            object : NsdManager.ResolveListener {

                override fun onResolveFailed(
                    serviceInfo: NsdServiceInfo,
                    errorCode: Int
                ) {
                    println("Could not resolve lost device: $errorCode")
                }

                override fun onServiceResolved(
                    serviceInfo: NsdServiceInfo
                ) {
                    val id = serviceInfo.attributes["id"]
                        ?.toString(Charsets.UTF_8) ?: return

                    removeNearbyUser(id)
                }
            }
        )
    }

    fun start() {
        startAdvertising()
        startDiscovery()
    }

    fun stop() {

        discoveryListener?.let {
            nsdManager.stopServiceDiscovery(it)
            discoveryListener = null
        }

        registrationListener?.let {
            nsdManager.unregisterService(it)
            registrationListener = null
        }

        _nearbyUsers.value = emptyList()

        println("BulChat discovery stopped")
    }


}