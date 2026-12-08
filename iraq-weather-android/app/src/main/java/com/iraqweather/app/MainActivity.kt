package com.iraqweather.app

import android.graphics.*
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.core.view.WindowCompat
import kotlinx.coroutines.*

const val DW = 760f

/** قسم مرسوم بإحداثيات التصميم (عرض 760) ويتحجّم لعرض الشاشة. */
@Composable
fun Section(designH: Float, st: AppState, modifier: Modifier = Modifier, draw: Canvas.(Hits) -> Unit) {
    val hits = remember { Hits() }
    var wPx by remember { mutableFloatStateOf(1f) }
    val density = LocalDensity.current
    val scale = wPx / DW
    Box(modifier.fillMaxWidth().height(with(density) { (designH * scale).toDp() })
        .onSizeChanged { wPx = it.width.toFloat().coerceAtLeast(1f) }
        .pointerInput(scale) { detectTapGestures { o -> hits.tap(o.x / scale, o.y / scale) } }
        .drawBehind {
            st.t   // اقرأ الساعة ليُعاد الرسم كل إطار
            hits.clear()
            drawIntoCanvas { cv -> val n = cv.nativeCanvas; n.save(); n.scale(scale, scale); n.draw(hits); n.restore() }
        })
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, true)
        Fonts.regular = resources.getFont(R.font.tajawal_regular)
        Fonts.bold = resources.getFont(R.font.tajawal_bold)
        val st = AppState(applicationContext)
        setContent { App(st) }
    }
}

@Composable
fun App(st: AppState) {
    LaunchedEffect(Unit) {                         // ساعة الحركة
        var t0 = 0L
        while (true) withFrameNanos { n -> if (t0 == 0L) t0 = n; st.t = (n - t0) / 1e9f }
    }
    LaunchedEffect(Unit) { st.terrain = withContext(Dispatchers.Default) { Terrain.build() } }
    LaunchedEffect(st.tab, st.sel) { if (st.tab == "stats") st.loadHistory() }
    LaunchedEffect(st.tab) { if (st.tab == "radar" && st.radarState != "live") st.loadRadar() }
    LaunchedEffect(st.radarPlaying) {
        while (st.radarPlaying) { delay(650); st.radar?.let { st.radarIdx = (st.radarIdx + 1) % it.times.size } }
    }
    LaunchedEffect(st.refreshMin) {                // جلب أولي ثم تحديث دوري
        st.refresh()
        while (st.refreshMin > 0) { delay(st.refreshMin * 60_000L); st.refresh() }
    }
    Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Brush.verticalGradient(
        listOf(Color(0xFF050E1E), Color(0xFF081E38), Color(0xFF061224))))) {
        Column(Modifier.fillMaxSize().systemBarsPadding()) {
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                Section(112f, st) { h -> drawHeader(st, h) }
                Section(36f, st) { _ -> drawStatus(st) }
                when (st.tab) {
                    "map" -> {
                        Section(770f, st) { h -> drawMap(st, h) }
                        Section(112f, st) { h -> drawLayerBar(st, h) }
                        Section(340f, st) { h -> drawCurrent(st, h) }
                        Section(200f, st) { _ -> drawHourly(st) }
                        Section(200f, st) { _ -> drawDaily(st) }
                    }
                    "forecast" -> Section(FORECAST_H, st) { _ -> drawForecast(st) }
                    "alerts" -> Section(alertsHeight(st), st) { _ -> drawAlerts(st) }
                    "stats" -> Section(STATS_H, st) { _ -> drawStats(st) }
                    else -> {
                        Section(RADAR_MAP_H, st) { _ -> drawRadarMap(st) }
                        Section(RADAR_CARD_H, st) { h -> drawRadarCard(st, h) }
                    }
                }
            }
            Section(116f, st) { h -> drawNav(st, h) }
        }
        Section(70f, st, Modifier.systemBarsPadding().padding(top = 120.dp)) { _ -> drawToast(st) }
        if (st.showSearch) SearchOverlay(st)
        if (st.showSettings) Section(1400f, st, Modifier.systemBarsPadding()) { h -> drawSettings(st, h) }
    }
}
