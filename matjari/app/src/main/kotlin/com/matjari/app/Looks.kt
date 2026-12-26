package com.matjari.app

import android.content.SharedPreferences
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** إعدادات التصميم: كل قسم له أشكال مستقلة */
object D {
    var nav by mutableIntStateOf(0); var card by mutableIntStateOf(0); var btn by mutableIntStateOf(0)
    var prod by mutableIntStateOf(0); var head by mutableIntStateOf(0); var fam by mutableIntStateOf(0); var bg by mutableIntStateOf(0)
    var locked = false
    fun load(p: SharedPreferences) { if (locked) return; nav = p.getInt("look_nav", 7); card = p.getInt("look_card", 9); btn = p.getInt("look_btn", 6); prod = p.getInt("look_prod", 0); head = p.getInt("look_head", 0); fam = p.getInt("look_fam", 0); bg = p.getInt("look_bg", 6) }
    fun set(k: String, v: Int) { when (k) { "nav" -> nav = v; "card" -> card = v; "btn" -> btn = v; "prod" -> prod = v; "head" -> head = v; "fam" -> fam = v; "bg" -> bg = v } }
    fun get(k: String) = when (k) { "nav" -> nav; "card" -> card; "btn" -> btn; "prod" -> prod; "fam" -> fam; "bg" -> bg; else -> head }
}

val BG_NAMES = listOf("سادة", "أمواج مائية", "شفق متحرك", "نقاط ضوئية", "أشعة قطرية", "فقاعات صاعدة", "زجاج iOS (ألوان ناعمة)")
val NAV_NAMES = listOf("عائمة كلاسيكية", "شريط ثابت بخط علوي", "أيقونات مضغوطة", "قائمة بالأعلى", "كبسولة نشطة", "فقاعة بارزة", "زر مركزي (السلة)", "زجاج عائم (iOS)")
val CARD_NAMES = listOf("إطار ناعم", "مسطّحة بلا إطار", "حواف حادة", "بارزة بظل", "توهج ملوّن", "دائرية جداً", "زجاجية شفافة", "نيون متوهج", "إطار متدرج", "زجاج iOS")
val BTN_NAMES = listOf("كلاسيكي", "كبسولة", "حاد", "مسطّح", "مضيء", "كبير بارز", "مائي زجاجي (iOS)")
val PROD_NAMES = listOf("قائمة", "شبكة من عمودين", "بطاقات كبيرة")
val HEAD_NAMES = listOf("عنوان بالوسط", "عنوان كبير جانبي", "عنوان داخل كبسولة")

class Preset(val name: String, val nav: Int, val card: Int, val btn: Int, val prod: Int, val head: Int, val pal: Int, val fam: Int, val bg: Int = 0)
/** 36 تصميماً جاهزاً: كل واحد بقائمة وبطاقات مختلفة */
val PRESETS = (0 until 36).map { i ->
    val pal = (i * 5 + i / 6) % PALS2.size
    Preset("تصميم ${i + 1}", (i / 6 + i) % 6, (i * 4 + i / 6) % 9, (i + i / 6) % 6, i % 3, (i / 3) % 3, pal, i % 6, (i % 6 + 2 * (i / 6)) % 6)
}

@Composable
fun LooksScreen(st: AppState) = Page {
    Header("التصاميم", { st.back() })
    T("اختر تصميماً جاهزاً من 36، أو غيّر كل قسم لحاله. التغيير يظهر فوراً بكل التطبيق.", 12, C.Muted, modifier = Modifier.padding(bottom = 6.dp))
    Group("تصاميم جاهزة (36)")
    PRESETS.chunked(3).forEach { row ->
        Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), Arrangement.spacedBy(8.dp)) {
            row.forEach { p ->
                val on = D.nav == p.nav && D.card == p.card && D.btn == p.btn && D.prod == p.prod && D.head == p.head && D.fam == p.fam && D.bg == p.bg && st.themeIdx == p.pal
                val pl = PALS2[p.pal]
                Column(Modifier.weight(1f).card(14.dp, C.Card, if (on) C.P else C.Line).click {
                    st.setLook("nav", p.nav); st.setLook("card", p.card); st.setLook("btn", p.btn); st.setLook("prod", p.prod); st.setLook("head", p.head); st.setLook("fam", p.fam); st.setLook("bg", p.bg); st.setTheme(p.pal)
                }.padding(9.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) { listOf(pl.bg, pl.p, pl.card).forEach { Box(Modifier.size(14.dp).clip(CircleShape).background(it).border(1.dp, C.Line, CircleShape)) } }
                    T(p.name, 12, bold = on, modifier = Modifier.padding(top = 5.dp))
                    T(FAM_NAMES[p.fam], 9, C.Muted, maxLines = 1)
                }
            }
        }
    }
    Group("الألوان")
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(bottom = 8.dp), Arrangement.spacedBy(8.dp)) {
        PALS2.forEachIndexed { i, p ->
            val on = st.themeIdx == i
            Column(Modifier.width(92.dp).card(14.dp, C.Card, if (on) C.P else C.Line).click { st.setTheme(i) }.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) { listOf(p.bg, p.p, p.card).forEach { Box(Modifier.size(16.dp).clip(CircleShape).background(it).border(1.dp, C.Line, CircleShape)) } }
                T(p.name, 11, modifier = Modifier.padding(top = 6.dp), bold = on, maxLines = 1)
            }
        }
    }
    @Composable fun Section(title: String, key: String, names: List<String>) {
        Group(title)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(bottom = 6.dp), Arrangement.spacedBy(8.dp)) {
            names.forEachIndexed { i, n -> Chip(n, D.get(key) == i) { st.setLook(key, i) } }
        }
    }
    Group("تخطيط الصفحات كاملاً (الرئيسية + المنتج + الدفع)")
    FAM_NAMES.forEachIndexed { i, n ->
        Row(Modifier.fillMaxWidth().padding(bottom = 8.dp).card(14.dp, if (D.fam == i) C.Sel else C.Card, if (D.fam == i) C.P else C.Line).click { st.setLook("fam", i) }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(20.dp).clip(CircleShape).background(if (D.fam == i) C.P else Color.Transparent).border(2.dp, if (D.fam == i) C.P else C.Muted, CircleShape)); Spacer(Modifier.width(10.dp))
            Column { T(n, 14, bold = true); T(FAM_DESC[i], 11, C.Muted) }
        }
    }
    Section("الخلفية المتحركة (مائية وأخرى)", "bg", BG_NAMES)
    Section("القائمة السفلية (والتنقل)", "nav", NAV_NAMES)
    Section("البطاقات والصناديق", "card", CARD_NAMES)
    Section("الأزرار (الدفع والشراء وغيرها)", "btn", BTN_NAMES)
    Section("عرض المنتجات", "prod", PROD_NAMES)
    Section("عناوين الشاشات", "head", HEAD_NAMES)
    Spacer(Modifier.height(10.dp))
    SmallBtn("إعادة التصميم الافتراضي", C.Muted, Modifier.fillMaxWidth()) { listOf("nav", "card", "btn", "prod", "head", "fam", "bg").forEach { st.setLook(it, 0) }; st.setTheme(0) }
}
