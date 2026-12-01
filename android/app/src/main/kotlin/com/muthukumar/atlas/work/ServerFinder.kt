package com.muthukumar.atlas.work

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import com.muthukumar.atlas.Session
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

/**
 * Finds the laptop server on Wi-Fi. The Mac announces Kiln's extraction server over Bonjour as
 * `_kiln._tcp` (Kiln's `scripts/advertise-on-lan.sh`); Atlas uses the same server, so it looks for
 * the same name. Ported from Kiln's ServerClient.discover.
 */
object ServerFinder {
    private const val TYPE = "_kiln._tcp"
    private const val PREFS = "server"
    private const val LAST_REACHED = "lastReached"

    /** Looks for the server for up to [timeoutMs]; returns its address (IPv4 only), or null. */
    suspend fun discover(ctx: Context, timeoutMs: Long = 6_000): String? {
        val nsd = ctx.getSystemService(Context.NSD_SERVICE) as? NsdManager ?: return null
        return withTimeoutOrNull(timeoutMs) {
            suspendCancellableCoroutine { cont ->
                val listener = object : NsdManager.DiscoveryListener {
                    override fun onDiscoveryStarted(serviceType: String) = Unit
                    override fun onDiscoveryStopped(serviceType: String) = Unit
                    override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) { if (cont.isActive) cont.resume(null) }
                    override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) = Unit
                    override fun onServiceLost(service: NsdServiceInfo) = Unit
                    override fun onServiceFound(service: NsdServiceInfo) {
                        @Suppress("DEPRECATION")
                        nsd.resolveService(service, object : NsdManager.ResolveListener {
                            override fun onResolveFailed(info: NsdServiceInfo, errorCode: Int) = Unit
                            override fun onServiceResolved(info: NsdServiceInfo) {
                                @Suppress("DEPRECATION")
                                val host = info.host?.hostAddress ?: return
                                if (':' in host) return
                                if (cont.isActive) cont.resume("http://$host:${info.port}")
                            }
                        })
                    }
                }
                runCatching { nsd.discoverServices(TYPE, NsdManager.PROTOCOL_DNS_SD, listener) }.onFailure { if (cont.isActive) cont.resume(null) }
                cont.invokeOnCancellation { runCatching { nsd.stopServiceDiscovery(listener) } }
            }
        }
    }

    /**
     * Makes sure Atlas has a reachable server: keeps the saved one if it answers, otherwise looks
     * on Wi-Fi and saves what it finds. Returns the working address, or null when away.
     */
    suspend fun ensure(ctx: Context, session: Session): String? {
        val saved = session.store.settings.value.serverUrl.trim()
        if (saved.isNotEmpty() && session.client.health(saved)) { reached(ctx); return saved }
        val found = discover(ctx) ?: return null
        if (!session.client.health(found)) return null
        if (found != saved) session.store.saveSettings(session.store.settings.value.copy(serverUrl = found))
        reached(ctx)
        return found
    }

    fun reached(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putLong(LAST_REACHED, System.currentTimeMillis()).apply()
    fun lastReached(ctx: Context): Long = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getLong(LAST_REACHED, 0L)
}
