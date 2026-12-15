package com.matjari.app

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

val FAM_NAMES = listOf("كلاسيك", "مجلة", "تطبيقات", "بسيط", "لوحة تحكم", "قصص كبيرة")
val FAM_DESC = listOf("بانر متحرك + أقسام + شبكة منتجات", "بانر كبير + أقسام عريضة + بطاقات منتجات كبيرة", "شبكة أيقونات كبيرة + منتجات بعمودين", "ترحيب + بحث + صف منتجات أفقي", "رصيدك ونقاطك + أزرار سريعة + قائمة", "منتجات بصور كبيرة بعرض الشاشة")

@Composable private fun TopBar(st: AppState, title: String = "متجري") {
    val u = st.user
    Row(Modifier.fillMaxWidth().padding(bottom = 14.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        Box(Modifier.click { st.go("profile") }) { Avatar(u?.avatar ?: "", u?.name ?: "؟", 42.dp) }
        T(title, 21, bold = true)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            IconBtn("chat", dot = st.unread > 0 && st.pb("notifChat"), onClick = { st.go("chats") })
            IconBtn("bell", dot = st.orders.any { it.status == "قيد التنفيذ" } && st.pb("notifOrders"), onClick = { st.otab = 0; st.go("orders") })
        }
    }
    st.updateAvail?.let { Row(Modifier.fillMaxWidth().padding(bottom = 12.dp).clip(RoundedCornerShape(14.dp)).background(C.Banner).click { st.go("updates") }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) { Ico("refresh", Color.White, 24.dp); Spacer(Modifier.width(10.dp)); T("تحديث جديد متاح — اضغط لتحميله", 14, Color.White, true) } }
    if (st.cs("notice").isNotEmpty()) T(st.cs("notice"), 13, C.Warn, true, Modifier.fillMaxWidth().padding(bottom = 12.dp).card(12.dp, C.Card, C.Warn).padding(12.dp))
}

@Composable private fun SearchBox(st: AppState) = Row(Modifier.fillMaxWidth().padding(bottom = 14.dp).card(14.dp).click { st.go("browse") }.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
    Ico("search", Color(0xFF60A5FA)); Spacer(Modifier.width(10.dp)); T("ابحث عن حسابات، خدمات، منتجات ...", 14, C.Muted)
}

@Composable private fun SectionTitle(st: AppState, s: String) = Row(Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 10.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
    T(s, 18, bold = true)
    Row(Modifier.click { st.cat = ""; st.go("browse") }, verticalAlignment = Alignment.CenterVertically) { Ico("chev", C.Muted, 16.dp); T("عرض الكل", 13, C.Muted) }
}

@Composable private fun EmptyProducts(st: AppState) = Column(Modifier.fillMaxWidth().card(16.dp).padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
    Ico("cube", C.Muted, 40.dp); T("لا توجد منتجات بعد", 16, bold = true, modifier = Modifier.padding(top = 10.dp)); T(if (st.isAdmin) "أضف منتجاتك من لوحة التحكم ← المنتجات" else "سيضيف المسؤول المنتجات قريباً", 13, C.Muted, modifier = Modifier.padding(top = 4.dp), align = TextAlign.Center)
}

@Composable fun ProdBig(st: AppState, p: Product, h: Int = 150) = Column(Modifier.fillMaxWidth().padding(bottom = 12.dp).card(20.dp).click { st.sel = p.id; st.go("product") }) {
    Box(Modifier.fillMaxWidth().height(h.dp).background(C.Banner), Alignment.Center) { ProdLogo(p, (h * .66f).dp); Box(Modifier.align(Alignment.TopStart).padding(10.dp).click { st.toggleFav(p.id) }) { Ico("heart", if (p.id in st.favs) C.Danger else Color.White, 22.dp) } }
    Row(Modifier.fillMaxWidth().padding(14.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) { T(p.name, 17, bold = true, maxLines = 1); T(p.sub, 12, C.Muted, modifier = Modifier.padding(top = 3.dp), maxLines = 1) }
        T((if (p.prices.size > 1) "من " else "") + money(p.from), 16, C.PSoft, true)
    }
}

@Composable fun ProdRow(st: AppState, p: Product) = Row(Modifier.fillMaxWidth().padding(bottom = 10.dp).card(16.dp).click { st.sel = p.id; st.go("product") }.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
    ProdLogo(p, 64.dp); Spacer(Modifier.width(12.dp))
    Column(Modifier.weight(1f)) { T(p.name, 15, bold = true, maxLines = 1); T(p.sub, 12, C.Muted, modifier = Modifier.padding(top = 2.dp), maxLines = 1) }
    T((if (p.prices.size > 1) "من " else "") + money(p.from), 14, C.PSoft, true)
}

@Composable private fun Grid2(st: AppState, l: List<Product>) = l.chunked(2).forEach { row ->
    Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), Arrangement.spacedBy(10.dp)) { row.forEach { p -> ProdCard(st, p, Modifier.weight(1f)) }; if (row.size == 1) Spacer(Modifier.weight(1f)) }
}

/** 1) مجلة: بانر كبير، أقسام عريضة، بطاقات كبيرة */
@Composable fun ColumnScope.HomeMagazine(st: AppState) {
    TopBar(st)
    Box(Modifier.fillMaxWidth().height(190.dp).clip(RoundedCornerShape(24.dp)).background(C.Banner).border(1.dp, C.Line, RoundedCornerShape(24.dp)).click { st.go("browse") }.padding(20.dp)) {
        Column(Modifier.align(Alignment.CenterStart)) { T("اكتشف أفضل", 16, Color(0xFFE3DEFF)); T("الخدمات والمنتجات", 26, Color.White, true); Spacer(Modifier.height(12.dp)); Box(Modifier.clip(RoundedCornerShape(99.dp)).background(Color.White).padding(horizontal = 18.dp, vertical = 9.dp)) { T("تسوق الآن", 14, Color(0xFF1D1B2E), true) } }
        Box(Modifier.align(Alignment.CenterEnd)) { Bag3D() }
    }
    Spacer(Modifier.height(14.dp))
    CATS.chunked(2).forEach { row ->
        Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), Arrangement.spacedBy(8.dp)) {
            row.forEach { (l, ic) -> Row(Modifier.weight(1f).card(16.dp).click { st.cat = l; st.query = ""; st.go("browse") }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(38.dp).clip(RoundedCornerShape(11.dp)).background(iconColor(ic).copy(alpha = .18f)), Alignment.Center) { Ico(ic, iconColor(ic), 22.dp) }; Spacer(Modifier.width(10.dp)); T(l, 14, bold = true, maxLines = 1) } }
            if (row.size == 1) Spacer(Modifier.weight(1f))
        }
    }
    SectionTitle(st, "مختارات لك")
    if (st.products.isEmpty()) EmptyProducts(st) else st.products.take(4).forEach { ProdBig(st, it, 160) }
}

/** 2) تطبيقات: شبكة أيقونات كبيرة وبحث بالأعلى */
@Composable fun ColumnScope.HomeApps(st: AppState) {
    TopBar(st); SearchBox(st)
    Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), Arrangement.spacedBy(10.dp)) {
        listOf("wallet" to "المحفظة", "gift" to "الهدايا", "play" to "اربح", "cart" to "السلة").forEachIndexed { i, (ic, l) ->
            Column(Modifier.weight(1f).click { st.go(listOf("wallet", "gifts", "earn", "cart")[i]) }, horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(62.dp).clip(RoundedCornerShape(20.dp)).background(C.Btn), Alignment.Center) { Ico(ic, Color.White, 30.dp, 2.6f) }
                T(l, 12, modifier = Modifier.padding(top = 6.dp))
            }
        }
    }
    SectionTitle(st, "الأقسام")
    Row(Modifier.fillMaxWidth().padding(bottom = 12.dp).horizontalScroll(rememberScrollState()), Arrangement.spacedBy(10.dp)) {
        CATS.forEach { (l, ic) -> Column(Modifier.width(88.dp).card(18.dp).click { st.cat = l; st.query = ""; st.go("browse") }.padding(vertical = 14.dp), horizontalAlignment = Alignment.CenterHorizontally) { Ico(ic, iconColor(ic), 32.dp); T(l, 12, modifier = Modifier.padding(top = 6.dp), maxLines = 1) } }
    }
    SectionTitle(st, "الأكثر طلباً")
    if (st.products.isEmpty()) EmptyProducts(st) else Grid2(st, st.products.take(6))
}

/** 3) بسيط: ترحيب كبير، صف منتجات أفقي */
@Composable fun ColumnScope.HomeMinimal(st: AppState) {
    val u = st.user
    Row(Modifier.fillMaxWidth().padding(bottom = 4.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        Column { T("أهلاً بك", 14, C.Muted); T(u?.name ?: "", 28, bold = true, maxLines = 1) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { IconBtn("chat", dot = st.unread > 0 && st.pb("notifChat"), onClick = { st.go("chats") }); IconBtn("bell", onClick = { st.otab = 0; st.go("orders") }) }
    }
    st.updateAvail?.let { T("تحديث جديد متاح — اضغط لتحميله", 13, C.PSoft, true, Modifier.fillMaxWidth().padding(vertical = 8.dp).click { st.go("updates") }) }
    if (st.cs("notice").isNotEmpty()) T(st.cs("notice"), 13, C.Warn, true, Modifier.fillMaxWidth().padding(vertical = 8.dp))
    Spacer(Modifier.height(10.dp)); SearchBox(st)
    Row(Modifier.fillMaxWidth().padding(bottom = 16.dp).horizontalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) { CATS.forEach { (l, _) -> Chip(l, false) { st.cat = l; st.query = ""; st.go("browse") } } }
    if (st.pb("giftTip")) T("🎁 هدية اليوم بانتظارك — اضغط للاستلام", 14, C.Warn, true, Modifier.fillMaxWidth().padding(bottom = 16.dp).click { st.go("gifts") })
    SectionTitle(st, "أحدث المنتجات")
    if (st.products.isEmpty()) EmptyProducts(st) else Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), Arrangement.spacedBy(10.dp)) { st.products.take(10).forEach { ProdCard(st, it, Modifier.width(150.dp)) } }
    SectionTitle(st, "كل المنتجات")
    st.products.forEach { ProdRow(st, it) }
}

/** 4) لوحة تحكم: رصيدك ونقاطك وأزرار سريعة */
@Composable fun ColumnScope.HomeDash(st: AppState) {
    TopBar(st, "لوحتي")
    Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), Arrangement.spacedBy(10.dp)) {
        Column(Modifier.weight(1.3f).clip(RoundedCornerShape(20.dp)).background(C.Banner).click { st.go("wallet") }.padding(16.dp)) { T("رصيدك", 13, Color(0xFFE3DEFF)); T(if (st.pb("hideBalance", false)) "*****" else money(st.balance), 22, Color.White, true, Modifier.padding(top = 4.dp), maxLines = 1) }
        Column(Modifier.weight(1f).card(20.dp).click { st.go("earn") }.padding(16.dp)) { T("نقاطك", 13, C.Muted); T(num(st.points), 22, C.Warn, true, Modifier.padding(top = 4.dp)) }
    }
    Row(Modifier.fillMaxWidth().padding(bottom = 14.dp), Arrangement.spacedBy(8.dp)) {
        listOf(Triple("plus", "شحن", "addfunds"), Triple("send", "تحويل", "transfer"), Triple("gift", "هدايا", "gifts"), Triple("play", "اربح", "earn")).forEach { (ic, l, t) ->
            Row(Modifier.weight(1f).card(14.dp).click { st.go(t) }.padding(vertical = 12.dp), Arrangement.Center, Alignment.CenterVertically) { Ico(ic, iconColor(ic), 20.dp); Spacer(Modifier.width(4.dp)); T(l, 12, bold = true, maxLines = 1) }
        }
    }
    SearchBox(st)
    SectionTitle(st, "منتجات جديدة")
    if (st.products.isEmpty()) EmptyProducts(st) else st.products.take(8).forEach { ProdRow(st, it) }
}

/** 5) قصص كبيرة: أقسام أفقية ثم منتجات بصور كبيرة */
@Composable fun ColumnScope.HomeStory(st: AppState) {
    TopBar(st)
    Row(Modifier.fillMaxWidth().padding(bottom = 14.dp).horizontalScroll(rememberScrollState()), Arrangement.spacedBy(14.dp)) {
        CATS.forEach { (l, ic) -> Column(Modifier.click { st.cat = l; st.query = ""; st.go("browse") }, horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(64.dp).clip(CircleShape).background(C.Btn).padding(3.dp).clip(CircleShape).background(C.Card), Alignment.Center) { Ico(ic, iconColor(ic), 28.dp) }
            T(l, 11, C.Sub, modifier = Modifier.padding(top = 5.dp), maxLines = 1) } }
    }
    if (st.products.isEmpty()) EmptyProducts(st) else st.products.take(6).forEach { ProdBig(st, it, 210) }
}
