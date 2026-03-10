package co.swissguard.vpn.service

import android.content.Intent
import android.net.VpnService
import com.wireguard.android.backend.GoBackend
import com.wireguard.config.Config
import com.wireguard.crypto.Key
import java.io.BufferedReader
import java.io.StringReader

/**
 * VPN Tunnel Service using WireGuard's Android library.
 *
 * Setup:
 * 1. Add wireguard-android dependency to build.gradle:
 *    implementation 'com.wireguard.android:tunnel:1.1.1'
 * 2. Add VPN permission in AndroidManifest.xml:
 *    <service android:name=".service.VpnTunnelService"
 *             android:permission="android.permission.BIND_VPN_SERVICE">
 *      <intent-filter>
 *        <action android:name="android.net.VpnService" />
 *      </intent-filter>
 *    </service>
 */
class VpnTunnelService {

    companion object {
        private var backend: GoBackend? = null
        private var currentTunnel: WgTunnel? = null

        fun init(service: VpnService) {
            if (backend == null) {
                backend = GoBackend(service)
            }
        }

        /**
         * Parse WireGuard config string and activate the tunnel.
         * Call VpnService.prepare(context) first to get VPN permission.
         */
        fun connect(configString: String) {
            val config = Config.parse(BufferedReader(StringReader(configString)))
            val tunnel = WgTunnel("SwissGuard")
            backend?.setState(tunnel, com.wireguard.android.backend.Tunnel.State.UP, config)
            currentTunnel = tunnel
        }

        fun disconnect() {
            currentTunnel?.let { tunnel ->
                backend?.setState(tunnel, com.wireguard.android.backend.Tunnel.State.DOWN, null)
            }
            currentTunnel = null
        }

        fun isConnected(): Boolean {
            return currentTunnel?.let { tunnel ->
                backend?.getState(tunnel) == com.wireguard.android.backend.Tunnel.State.UP
            } ?: false
        }
    }

    class WgTunnel(private val tunnelName: String) : com.wireguard.android.backend.Tunnel {
        override fun getName(): String = tunnelName
        override fun onStateChange(newState: com.wireguard.android.backend.Tunnel.State) {}
    }
}
