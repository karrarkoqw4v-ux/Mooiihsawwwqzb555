package com.devicecare.app.game

import kotlinx.coroutines.flow.MutableStateFlow

data class BoostInfo(
    val active: Boolean = false,
    val pkg: String? = null,
    val gameSeen: Boolean = false,
    val tempC: Float = 0f,
    val killedApps: Int = 0,
    val freedBytes: Long = 0,
    val hz: Float = 0f,
    val vpn: Boolean = false,
    val dnd: Boolean = false,
    val liveHz: Float = 0f,
    val battery: Int = -1,
    val strongRuns: Int = 0,
    /** Apps the session guard stopped again after they tried to run in the background. */
    val blockedNotifs: Int = 0, val blocked: Int = 0,
    val lastBlocked: String = "",
    val hzLocked: Boolean = false,
    val cooling: Boolean = false,
    val pingMs: Int = -1,
    val headroom: Float = -1f,
    val notes: List<String> = emptyList(),
)

/** Live state of the focus session, shared between the service and the screens. */
object BoostState {
    val flow = MutableStateFlow(BoostInfo())
}
