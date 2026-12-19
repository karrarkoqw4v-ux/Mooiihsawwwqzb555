package com.devicecare.app.game

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.os.Build
import com.devicecare.app.engine.KnownGames

data class GameApp(val pkg: String, val label: String, val detected: Boolean)

/** Finds installed games (only games, as asked) and lets the user add any other app by hand. */
object GameRepo {
    @Suppress("DEPRECATION")
    private fun launchable(ctx: Context): List<Pair<String, ApplicationInfo>> {
        val pm = ctx.packageManager
        val i = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return pm.queryIntentActivities(i, 0)
            .map { it.activityInfo.applicationInfo }
            .filter { it.packageName != ctx.packageName }
            .distinctBy { it.packageName }
            .map { it.packageName to it }
    }

    @Suppress("DEPRECATION")
    private fun isGame(ai: ApplicationInfo): Boolean =
        (Build.VERSION.SDK_INT >= 26 && ai.category == ApplicationInfo.CATEGORY_GAME) ||
            (ai.flags and ApplicationInfo.FLAG_IS_GAME) != 0 ||
            ai.packageName in KnownGames.PACKAGES

    fun games(ctx: Context, extra: Set<String>): List<GameApp> {
        val pm = ctx.packageManager
        return launchable(ctx)
            .filter { (p, ai) -> isGame(ai) || p in extra }
            .map { (p, ai) -> GameApp(p, pm.getApplicationLabel(ai).toString(), isGame(ai)) }
            .sortedBy { it.label.lowercase() }
    }

    /** Every launchable non-game app, for the "add a game manually" picker. */
    fun others(ctx: Context, extra: Set<String>): List<GameApp> {
        val pm = ctx.packageManager
        return launchable(ctx)
            .filter { (p, ai) -> !isGame(ai) && p !in extra }
            .map { (p, ai) -> GameApp(p, pm.getApplicationLabel(ai).toString(), false) }
            .sortedBy { it.label.lowercase() }
    }

    fun launchIntent(ctx: Context, pkg: String): Intent? =
        ctx.packageManager.getLaunchIntentForPackage(pkg)?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
}
