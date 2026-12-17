package com.devicecare.app.ui

import android.content.Context
import android.net.VpnService
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.devicecare.app.core.Perm
import com.devicecare.app.core.Perms

/** Live permission status; re-reads whenever the app comes back from a system screen. */
@Stable
class PermState(private val ctx: Context, private val forced: Set<Perm>? = null) {
    var version by mutableIntStateOf(0)
    var requester: (Perm) -> Unit = {}

    fun granted(p: Perm): Boolean {
        @Suppress("UNUSED_EXPRESSION") version
        return forced?.contains(p) ?: Perms.granted(ctx, p)
    }

    fun missing(list: Collection<Perm>): List<Perm> = list.filter { !granted(it) }
    fun request(p: Perm) = requester(p)
}

@Composable
fun rememberPermState(): PermState {
    val ctx = LocalContext.current
    val state = remember { PermState(ctx) }
    val runtime = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { state.version++ }
    val vpn = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { state.version++ }
    state.requester = { p ->
        val rt = Perms.runtimePermissions(p)
        if (rt != null) {
            runtime.launch(rt)
        } else if (p == Perm.VPN) {
            val i = VpnService.prepare(ctx)
            if (i != null) vpn.launch(i) else state.version++
        } else {
            Perms.settingsIntent(ctx, p)?.let { ctx.startActivity(it) }
        }
    }
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val obs = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_RESUME) state.version++ }
        owner.lifecycle.addObserver(obs)
        onDispose { owner.lifecycle.removeObserver(obs) }
    }
    return state
}
