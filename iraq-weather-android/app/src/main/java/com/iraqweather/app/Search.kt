package com.iraqweather.app

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val FF = FontFamily(Font(R.font.tajawal_regular), Font(R.font.tajawal_bold, FontWeight.Bold))
private fun ts(size: Int, color: Color = Color(0xFFF0F7FF), bold: Boolean = false) =
    TextStyle(color = color, fontSize = size.sp, fontFamily = FF, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal)

@Composable
fun SearchOverlay(st: AppState) {
    var q by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<Place>>(emptyList()) }
    var local by remember { mutableStateOf<List<City>>(emptyList()) }
    var msg by remember { mutableStateOf(I18n.tr("اكتب اسم المدينة أو القضاء (مثال: سامراء، زاخو، الفاو)")) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    fun close() { st.showSearch = false }
    fun search() {
        val t = q.trim(); if (t.isEmpty() || busy) return
        local = CITIES.filter { it.name.contains(t) || it.key.contains(t.lowercase()) }
        busy = true; msg = I18n.tr("جاري البحث…")
        scope.launch {
            val r = withContext(Dispatchers.IO) { try { parseGeocode(Api.get(geocodeUrl(t))) } catch (_: Exception) { null } }
            busy = false
            if (r == null) { results = emptyList(); msg = I18n.tr("تعذّر البحث على الإنترنت (نعرض المحفوظ والمحافظات فقط)") }
            else { results = r; msg = I18n.tr("%d نتيجة".format(r.size + local.size)) }
        }
    }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Box(Modifier.fillMaxSize().background(Color(0xE6000A18)).pointerInput(Unit) { detectTapGestures { close() } }) {
            Column(Modifier.systemBarsPadding().imePadding().padding(14.dp).fillMaxWidth()
                .background(Color(0xFF0A1C34), RoundedCornerShape(24.dp)).pointerInput(Unit) { detectTapGestures { } }
                .padding(16.dp).verticalScroll(rememberScrollState())) {
                BasicText(I18n.tr("بحث عن مدينة أو قضاء"), style = ts(22, bold = true))
                Spacer(Modifier.height(10.dp))
                BasicTextField(q, { q = it }, singleLine = true, textStyle = ts(18), cursorBrush = SolidColor(Color.White),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search), keyboardActions = KeyboardActions(onSearch = { search() }),
                    modifier = Modifier.fillMaxWidth().background(Color(0x22FFFFFF), RoundedCornerShape(14.dp)).padding(14.dp))
                Spacer(Modifier.height(8.dp))
                BasicText(msg, style = ts(14, Color(0xFF96B2D0)))
                Spacer(Modifier.height(8.dp))
                local.forEach { c -> Row(c.name, I18n.tr("%s  ·  محافظة".format(c.name)).substringAfter("·").trim()) { st.sel = c.key; st.tab = "map"; close() } }
                results.forEach { p -> Row(p.name, p.admin) { scope.launch { if (st.addPlace(p)) close() } } }
                if (st.places.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    BasicText(I18n.tr("%d مكان محفوظ من %d".format(st.places.size, MAX_PLACES)), style = ts(16, Color(0xFF96B2D0), true))
                    st.places.forEach { p ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            BasicText("★ " + p.name, style = ts(18), modifier = Modifier.weight(1f).clickable { st.sel = p.key; st.tab = "map"; close() }.padding(8.dp))
                            BasicText(I18n.tr("حذف من المحفوظات"), style = ts(14, Color(0xFFFF8080)), modifier = Modifier.clickable { st.removePlace(p.key) }.padding(8.dp))
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                BasicText(I18n.tr("إغلاق"), style = ts(18, Color(0xFF4CC9F0), true), modifier = Modifier.clickable { close() }.padding(8.dp))
            }
        }
    }
}

@Composable
private fun Row(title: String, sub: String, onClick: () -> Unit) {
    androidx.compose.foundation.layout.Row(Modifier.fillMaxWidth().padding(vertical = 3.dp).background(Color(0x14FFFFFF), RoundedCornerShape(12.dp))
        .clickable { onClick() }.padding(12.dp)) {
        BasicText(title, style = ts(18, bold = true), modifier = Modifier.weight(1f))
        BasicText(sub, style = ts(14, Color(0xFF96B2D0)))
    }
}
