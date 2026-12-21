package com.jusoor.app

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.*
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap

class LangInfo(val code: String, val name: String)

/** UI language: strings in the app are written in Arabic; other languages are translated on demand and cached on the device. */
object Lang {
    val ALL = listOf(
        LangInfo("ar", "العربية"), LangInfo("en", "English"), LangInfo("fr", "Français"), LangInfo("de", "Deutsch"), LangInfo("es", "Español"),
        LangInfo("it", "Italiano"), LangInfo("pt", "Português"), LangInfo("ru", "Русский"), LangInfo("tr", "Türkçe"), LangInfo("fa", "فارسی"),
        LangInfo("ur", "اردو"), LangInfo("iw", "עברית"), LangInfo("ku", "کوردی"), LangInfo("ps", "پښتو"), LangInfo("sd", "سنڌي"),
        LangInfo("nl", "Nederlands"), LangInfo("pl", "Polski"), LangInfo("uk", "Українська"), LangInfo("ro", "Română"), LangInfo("el", "Ελληνικά"),
        LangInfo("cs", "Čeština"), LangInfo("sv", "Svenska"), LangInfo("da", "Dansk"), LangInfo("fi", "Suomi"), LangInfo("no", "Norsk"),
        LangInfo("hu", "Magyar"), LangInfo("bg", "Български"), LangInfo("sr", "Српски"), LangInfo("hr", "Hrvatski"), LangInfo("sk", "Slovenčina"),
        LangInfo("sl", "Slovenščina"), LangInfo("lt", "Lietuvių"), LangInfo("lv", "Latviešu"), LangInfo("et", "Eesti"), LangInfo("is", "Íslenska"),
        LangInfo("ga", "Gaeilge"), LangInfo("mt", "Malti"), LangInfo("sq", "Shqip"), LangInfo("mk", "Македонски"), LangInfo("bs", "Bosanski"),
        LangInfo("be", "Беларуская"), LangInfo("ka", "ქართული"), LangInfo("hy", "Հայերեն"), LangInfo("az", "Azərbaycanca"), LangInfo("kk", "Қазақша"),
        LangInfo("uz", "Oʻzbekcha"), LangInfo("ky", "Кыргызча"), LangInfo("tg", "Тоҷикӣ"), LangInfo("mn", "Монгол"), LangInfo("ca", "Català"),
        LangInfo("eu", "Euskara"), LangInfo("gl", "Galego"), LangInfo("cy", "Cymraeg"), LangInfo("lb", "Lëtzebuergesch"), LangInfo("af", "Afrikaans"),
        LangInfo("sw", "Kiswahili"), LangInfo("am", "አማርኛ"), LangInfo("so", "Soomaali"), LangInfo("ha", "Hausa"), LangInfo("yo", "Yorùbá"),
        LangInfo("zu", "isiZulu"), LangInfo("hi", "हिन्दी"), LangInfo("bn", "বাংলা"), LangInfo("ta", "தமிழ்"), LangInfo("te", "తెలుగు"),
        LangInfo("ml", "മലയാളം"), LangInfo("kn", "ಕನ್ನಡ"), LangInfo("mr", "मराठी"), LangInfo("gu", "ગુજરાતી"), LangInfo("pa", "ਪੰਜਾਬੀ"),
        LangInfo("ne", "नेपाली"), LangInfo("si", "සිංහල"), LangInfo("my", "မြန်မာ"), LangInfo("km", "ខ្មែរ"), LangInfo("lo", "ລາວ"),
        LangInfo("th", "ไทย"), LangInfo("vi", "Tiếng Việt"), LangInfo("id", "Bahasa Indonesia"), LangInfo("ms", "Bahasa Melayu"), LangInfo("tl", "Filipino"),
        LangInfo("zh-CN", "简体中文"), LangInfo("zh-TW", "繁體中文"), LangInfo("ja", "日本語"), LangInfo("ko", "한국어"),
    )
    private val RTL = setOf("ar", "fa", "ur", "iw", "ku", "ps", "sd")

    var cur by mutableStateOf("ar")
    val rtl get() = cur in RTL
    val name get() = ALL.firstOrNull { it.code == cur }?.name ?: "العربية"
    private val cache = mutableStateMapOf<String, String>()
    private val pending = ConcurrentHashMap<String, Boolean>()
    private var dirty = false
    private var worker: Job? = null

    private fun prefs() = Store.ctx.getSharedPreferences("jusoor_lang", 0)
    private fun file(c: String) = File(Store.ctx.filesDir, "tr_$c.json")

    fun init() {
        cur = prefs().getString("lang", "ar") ?: "ar"
        load()
    }

    fun set(code: String) {
        flush(); cur = code; prefs().edit().putString("lang", code).apply()
        pending.clear(); cache.clear(); load()
    }

    private fun load() {
        if (cur == "ar") return
        try { val f = file(cur); if (f.exists()) { val j = JSONObject(f.readText()); j.keys().forEach { cache[it] = j.getString(it) } } } catch (_: Throwable) {}
    }

    private fun flush() {
        if (!dirty || cur == "ar") return
        dirty = false
        try { val j = JSONObject(); cache.forEach { (k, v) -> j.put(k, v) }; file(cur).writeText(j.toString()) } catch (_: Throwable) {}
    }

    private fun isArabic(s: String): Boolean { for (c in s) if (c in '\u0600'..'\u06FF') return true; return false }

    /** Returns the text to display for [t] in the current language. */
    fun tr(t: String): String {
        if (cur == "ar" || t.length > 160 || !isArabic(t)) return t
        val v = cache[t]
        if (v != null) return v
        if (pending.putIfAbsent(t, true) == null) kick()
        return t
    }

    private fun kick() {
        if (worker?.isActive == true) return
        worker = Store.scope.launch(Dispatchers.IO) {
            var idle = 0
            while (idle < 5) {
                val lang = cur
                val batch = pending.keys.take(6)
                if (batch.isEmpty()) { idle++; delay(400); continue }
                idle = 0
                val res = batch.map { s -> async { s to fetch(s, lang) } }.awaitAll()
                withContext(Dispatchers.Main) {
                    if (lang == cur) { res.forEach { (s, r) -> if (r != null) { cache[s] = r; dirty = true }; pending.remove(s) } }
                }
                if (res.all { it.second == null }) { delay(2500); batch.forEach { pending.remove(it) } }
                flush()
            }
        }
    }

    private fun fetch(s: String, lang: String): String? = try {
        val u = URL("https://translate.googleapis.com/translate_a/single?client=gtx&sl=ar&tl=$lang&dt=t&q=" + URLEncoder.encode(s, "UTF-8"))
        val c = u.openConnection() as HttpURLConnection
        c.connectTimeout = 8000; c.readTimeout = 8000
        val body = c.inputStream.bufferedReader().use { it.readText() }
        val arr = org.json.JSONArray(body).getJSONArray(0)
        val sb = StringBuilder(); for (i in 0 until arr.length()) sb.append(arr.getJSONArray(i).optString(0))
        sb.toString().ifBlank { null }
    } catch (_: Throwable) { null }
}

@Composable
fun LangButton(modifier: Modifier = Modifier) {
    var open by remember { mutableStateOf(false) }
    Row(modifier.clip(RoundedCornerShape(20.dp)).tap { open = true }.padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        T(Lang.name, 14.sp, 600, pal.m, tr = false)
        Ic("chevL", 14.dp, pal.m, modifier = Modifier.rotate(-90f))
    }
    if (open) LangPicker { open = false }
}

@Composable
fun LangPicker(onClose: () -> Unit) {
    var q by remember { mutableStateOf("") }
    Dialog(onClose, DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.fillMaxSize().background(pal.bg).statusBarsPadding().navigationBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(36.dp).clip(CircleShape).tap { onClose() }, contentAlignment = Alignment.Center) { Ic("x", 22.dp) }
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { T("اللغة", 17.sp, 800) }
                Spacer(Modifier.size(36.dp))
            }
            Box(Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) { Field(q, { q = it }, "بحث", icon = "search") }
            LazyColumn(Modifier.fillMaxSize()) {
                items(Lang.ALL.filter { q.isBlank() || it.name.contains(q, true) || it.code.contains(q, true) }, key = { it.code }) { l ->
                    Row(Modifier.fillMaxWidth().tap { Lang.set(l.code); onClose() }.padding(horizontal = 20.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                        T(l.name, 16.sp, if (l.code == Lang.cur) 800 else 500, tr = false)
                        Spacer(Modifier.weight(1f))
                        if (l.code == Lang.cur) Ic("check", 20.dp, Color(0xFF3797F0))
                    }
                }
            }
        }
    }
}

@Composable
fun AnimTitle(size: Int = 46, modifier: Modifier = Modifier) {
    val t = rememberInfiniteTransition(label = "ig")
    val x by t.animateFloat(0f, 1f, infiniteRepeatable(tween(3500, easing = LinearEasing)), label = "igx")
    val s = size * 8f
    androidx.compose.material3.Text("Jusoor", modifier, style = androidx.compose.ui.text.TextStyle(
        brush = androidx.compose.ui.graphics.Brush.linearGradient(listOf(Color(0xFFF59E0B), Color(0xFFDD2A7B), Color(0xFF8A3FF0), Color(0xFF3B82F6), Color(0xFFF59E0B), Color(0xFFDD2A7B)),
            start = androidx.compose.ui.geometry.Offset(x * s - s, 0f), end = androidx.compose.ui.geometry.Offset(x * s + s * 0.5f, s * 0.2f), tileMode = androidx.compose.ui.graphics.TileMode.Repeated),
        fontSize = size.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Black, fontFamily = androidx.compose.ui.text.font.FontFamily.SansSerif))
}

@Composable
fun AuthBackdrop(content: @Composable BoxScope.() -> Unit) {
    Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color(0xFF0A0B16), Color(0xFF12132A), Color(0xFF0B0C18))))) {
        Box(Modifier.align(Alignment.TopCenter).offset(y = 120.dp).size(320.dp).background(androidx.compose.ui.graphics.Brush.radialGradient(listOf(Color(0x338A3FF0), Color.Transparent)), CircleShape))
        Box(Modifier.align(Alignment.BottomEnd).offset(x = 60.dp, y = 40.dp).size(300.dp).background(androidx.compose.ui.graphics.Brush.radialGradient(listOf(Color(0x22DD2A7B), Color.Transparent)), CircleShape))
        content()
    }
}
