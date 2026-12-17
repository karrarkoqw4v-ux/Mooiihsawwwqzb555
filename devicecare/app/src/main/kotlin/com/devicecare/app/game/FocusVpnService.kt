package com.devicecare.app.game

import android.content.Context
import android.content.Intent
import android.net.VpnService
import android.os.ParcelFileDescriptor
import java.io.FileInputStream

/**
 * A local "black hole" VPN. Every app routed into it loses its internet, while the apps listed
 * as exempt (the game, this app, optionally Google services) keep their normal connection.
 * Nothing is forwarded or inspected: packets are read and thrown away. Stopping it restores the
 * network for everyone immediately.
 */
class FocusVpnService : VpnService() {
    private var tun: ParcelFileDescriptor? = null
    private var reader: Thread? = null

    override fun onCreate() {
        super.onCreate()
        instance = this
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            shutdown()
            stopSelf()
            return START_NOT_STICKY
        }
        val exempt = intent?.getStringArrayExtra(EXTRA_EXEMPT)?.toSet() ?: emptySet()
        establishTunnel(exempt)
        return START_NOT_STICKY
    }

    private fun establishTunnel(exempt: Set<String>) {
        shutdown()
        try {
            val b = Builder()
                .setSession("DeviceCare Focus")
                .setMtu(1500)
                .addAddress("10.255.255.1", 32)
                .addAddress("fd00:dc:dc:dc::1", 128)
                .addRoute("0.0.0.0", 0)
                .addRoute("::", 0)
                .setBlocking(true)
            (exempt + packageName).forEach {
                try { b.addDisallowedApplication(it) } catch (e: Exception) { /* not installed */ }
            }
            val fd = b.establish()
            if (fd == null) {
                publish(false)
                return
            }
            tun = fd
            publish(true)
            reader = Thread {
                val input = FileInputStream(fd.fileDescriptor)
                val buf = ByteArray(32 * 1024)
                try {
                    while (!Thread.currentThread().isInterrupted && input.read(buf) >= 0) {
                        // drop every packet
                    }
                } catch (e: Exception) {
                    // tunnel closed
                }
            }.apply { isDaemon = true; start() }
        } catch (e: Exception) {
            publish(false)
        }
    }

    private fun publish(on: Boolean) {
        BoostState.flow.value = BoostState.flow.value.copy(vpn = on)
    }

    private fun shutdown() {
        reader?.interrupt()
        reader = null
        try { tun?.close() } catch (e: Exception) { }
        tun = null
        publish(false)
    }

    override fun onRevoke() {
        shutdown()
        stopSelf()
    }

    override fun onDestroy() {
        shutdown()
        if (instance === this) instance = null
        super.onDestroy()
    }

    companion object {
        const val ACTION_STOP = "com.devicecare.app.VPN_STOP"
        const val EXTRA_EXEMPT = "exempt"

        @Volatile private var instance: FocusVpnService? = null

        fun start(ctx: Context, exempt: Set<String>) {
            ctx.startService(Intent(ctx, FocusVpnService::class.java).putExtra(EXTRA_EXEMPT, exempt.toTypedArray()))
        }

        /** Stops the tunnel directly when it is running; otherwise nothing needs stopping. */
        fun stop(ctx: Context) {
            val running = instance
            if (running != null) {
                running.shutdown()
                running.stopSelf()
            }
        }
    }
}
