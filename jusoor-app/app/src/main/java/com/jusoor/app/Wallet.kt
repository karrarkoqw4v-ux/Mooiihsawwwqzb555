package com.jusoor.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AColor
import android.graphics.Paint
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.zxing.*
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeWriter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

const val SUPPORT_EMAIL = "karrarkooqwtoi@gmail.com"

class Tx(val id: String, val ts: Long, val kind: String, val amt: Long, val title: String, val sub: String)

object Wallet {
    var card by mutableStateOf("")
    var balance by mutableLongStateOf(0L)
    var holder by mutableStateOf("")
    var since by mutableLongStateOf(0L)
    val txs = mutableStateListOf<Tx>()
    var supportUid by mutableStateOf("")

    private fun me() = Cloud.uid ?: ""

    suspend fun refresh() {
        val id = me(); if (id.isEmpty()) return
        var w = Cloud.get("wallet/$id") as? JSONObject
        if (w == null || w.optString("card").isEmpty()) {
            var n: String
            do { n = "5" + (1..15).map { (0..9).random() }.joinToString("") } while (Cloud.get("cards/$n") != null)
            Cloud.put("cards/$n", id)
            Cloud.put("wallet/$id", JSONObject().put("card", n).put("balance", 0).put("ts", System.currentTimeMillis()))
            w = JSONObject().put("card", n).put("balance", 0).put("ts", System.currentTimeMillis())
        }
        card = w.optString("card"); balance = w.optLong("balance"); since = w.optLong("ts"); holder = Store.m().name
        val t = w.optJSONObject("tx"); txs.clear()
        t?.keys()?.forEach { k -> val o = t.getJSONObject(k); txs.add(Tx(k, o.optLong("t"), o.optString("k"), o.optLong("a"), o.optString("title"), o.optString("sub"))) }
        txs.sortByDescending { it.ts }
        if (supportUid.isEmpty()) (Cloud.get("emailIndex/${Cloud.ekey(SUPPORT_EMAIL)}") as? String)?.let { supportUid = it }
    }

    private suspend fun record(uid: String, kind: String, amt: Long, title: String, sub: String) {
        Cloud.put("wallet/$uid/tx/t${System.currentTimeMillis()}${(100..999).random()}", JSONObject().put("t", System.currentTimeMillis()).put("k", kind).put("a", amt).put("title", title).put("sub", sub))
    }

    private suspend fun inc(uid: String, n: Long) = Cloud.patch("wallet/$uid", JSONObject().put("balance", JSONObject().put(".sv", JSONObject().put("increment", n))))

    /** Reels earnings: 1000 views = 250 IQD, 10000 views = 10000 IQD (paid once per tier). */
    suspend fun syncEarnings() {
        val id = me(); if (id.isEmpty()) return
        for (p in Store.m().posts.filter { it.cat == "ريلز" }) {
            val target = if (p.views >= 10000) 10000L else if (p.views >= 1000) 250L else 0L
            if (target == 0L) continue
            val paid = (Cloud.get("wallet/$id/earned/${p.id}") as? Number)?.toLong() ?: 0L
            if (target > paid) {
                Cloud.put("wallet/$id/earned/${p.id}", target)
                inc(id, target - paid); record(id, "in", target - paid, "أرباح فيديو", "${p.views} مشاهدة")
            }
        }
        refresh()
    }

    suspend fun transfer(toCard: String, amt: Long): String? {
        val id = me()
        if (amt <= 0) return "أدخل مبلغاً صحيحاً"
        if (amt > balance) return "الرصيد غير كافٍ"
        val to = Cloud.get("cards/$toCard") as? String ?: return "البطاقة غير موجودة"
        if (to == id) return "ما تقدر تحول لنفسك"
        val toName = (Cloud.get("users/$to/name") as? String) ?: "مستخدم"
        if (!inc(id, -amt)) return "تعذّر التحويل"
        inc(to, amt)
        record(id, "out", amt, "تحويل إلى $toName", "تحويل مالي"); record(to, "in", amt, "تحويل من ${Store.m().name}", "تحويل مالي")
        refresh(); return null
    }

    suspend fun payRequest(toUid: String, amt: Long): String? {
        if (amt > balance) return "رصيدك غير كافٍ"
        val toCard = Cloud.get("wallet/$toUid/card") as? String ?: return "المستلم ما عنده محفظة"
        return transfer(toCard, amt)
    }

    /** Support account only: credit another user's wallet. */
    suspend fun supportCredit(userId: String, amt: Long): Boolean {
        if (Store.m().email.lowercase() != SUPPORT_EMAIL) return false
        if (amt <= 0) return false
        if (Cloud.get("wallet/$userId") == null) return false
        inc(userId, amt); record(userId, "in", amt, "إضافة رصيد من الدعم", "إيداع"); return true
    }
}

fun iqd(n: Long) = "%,d".format(n) + " د.ع"
private fun fmtCard(c: String) = c.chunked(4).joinToString(" ")
private fun maskCard(c: String) = c.mapIndexed { i, ch -> if (i < 3) ch else '•' }.joinToString("").chunked(4).joinToString(" ")
private fun dt(ts: Long) = SimpleDateFormat("dd/MM/yyyy, hh:mm a", Locale.ENGLISH).format(Date(ts))
private val WalletGrad = Brush.linearGradient(listOf(Color(0xFF2B1B4E), Color(0xFF4B1F5E), Color(0xFF7A2A5A)))

@Composable
fun WalletScreen() {
    LaunchedEffect(Unit) { Wallet.refresh(); Wallet.syncEarnings() }
    Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF1B1030), Color(0xFF0E0A1A), Color(0xFF050508))))) {
        TopBar("المحفظة الرقمية")
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(8.dp))
            Box(Modifier.fillMaxWidth().aspectRatio(1.6f).clip(RoundedCornerShape(22.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF1A1A1F), Color(0xFF2A2A31), Color(0xFF17171B))))
                .border(1.5.dp, Brush.linearGradient(listOf(Color(0xFFE9C98E), Color(0x33FFFFFF), Color(0xFFB98B73))), RoundedCornerShape(22.dp))
                .pointerInput(Unit) { detectTapGestures(onDoubleTap = { if (Wallet.card.isNotEmpty()) Store.go("walletqr") else Store.toast("البطاقة غير جاهزة: تأكد من نشر قواعد قاعدة البيانات") }) }.padding(20.dp)) {
                Box(Modifier.align(Alignment.TopEnd).offset(x = 40.dp, y = (-40).dp).size(170.dp).background(Brush.radialGradient(listOf(Color(0x44E9C98E), Color.Transparent)), CircleShape))
                Row(Modifier.align(Alignment.TopStart).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column { T("jusoor. card", 18.sp, 800, Color.White, tr = false); T("Jusoor Pay", 12.sp, 400, Color(0xCCFFFFFF), tr = false) }
                    Spacer(Modifier.weight(1f))
                    Box(Modifier.width(46.dp).height(30.dp)) {
                        Box(Modifier.size(30.dp).clip(CircleShape).background(Color(0xFFEF4444)).align(Alignment.CenterStart))
                        Box(Modifier.size(30.dp).clip(CircleShape).background(Color(0xCCF59E0B)).align(Alignment.CenterEnd))
                    }
                }
                Box(Modifier.align(Alignment.CenterStart).offset(y = (-18).dp).size(44.dp, 34.dp).clip(RoundedCornerShape(7.dp)).background(Brush.linearGradient(listOf(Color(0xFFE9C98E), Color(0xFFB98B73)))))
                T(if (Wallet.card.isEmpty()) "•••• •••• •••• ••••" else fmtCard(Wallet.card), 22.sp, 700, Color(0xFFDADADF), Modifier.align(Alignment.CenterStart).offset(y = 26.dp), tr = false)
                Row(Modifier.align(Alignment.BottomStart).fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                    T(Wallet.holder, 15.sp, 600, Color.White, tr = false)
                    Spacer(Modifier.weight(1f))
                    T(if (Wallet.since > 0) SimpleDateFormat("MM / yy", Locale.ENGLISH).format(Date(Wallet.since + 4L * 365 * 86400000)) else "-- / --", 13.sp, 500, Color(0xCCFFFFFF), tr = false)
                }
            }
            T("اضغط مرتين على البطاقة لعرض الباركود", 11.5.sp, 400, pal.m, Modifier.padding(top = 6.dp))
            Spacer(Modifier.height(14.dp))
            T("الرصيد المتوفر", 13.sp, 400, pal.m)
            T(iqd(Wallet.balance), 34.sp, 800, Color(0xFFE9C98E), tr = false)
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Btn("إضافة أموال", { val s = Wallet.supportUid; if (s.isNotEmpty()) Store.go("chat", s) else Store.toast("حساب الدعم غير متاح حالياً") }, Modifier.weight(1f), "b", "plus")
                Btn("تحويل أموال", { Store.go("wallettransfer") }, Modifier.weight(1f), "s", "send")
            }
            Spacer(Modifier.height(18.dp))
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(pal.s1).padding(12.dp), verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Ic("info", 18.dp, pal.m)
                T("أرباح الريلز: 1000 مشاهدة = 250 د.ع، و10,000 مشاهدة = 10,000 د.ع. تُضاف تلقائياً إلى رصيدك.", 12.5.sp, 400, pal.m, lh = 1.5f)
            }
            Spacer(Modifier.height(18.dp))
            Row(Modifier.fillMaxWidth()) { T("آخر العمليات", 16.sp, 800) }
            if (Wallet.txs.isEmpty()) T("لا توجد عمليات بعد", 13.sp, 400, pal.m, Modifier.padding(vertical = 24.dp))
            Wallet.txs.forEach { t ->
                Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.size(40.dp).clip(CircleShape).background(if (t.kind == "in") Color(0xFF14301F) else pal.s2), contentAlignment = Alignment.Center) { Ic(if (t.kind == "in") "plus" else "send", 18.dp, if (t.kind == "in") Color(0xFF4ADE80) else pal.t) }
                    Column(Modifier.weight(1f)) { T(t.title, 14.sp, 700, maxLines = 1); T("${t.sub} • ${dt(t.ts)}", 11.5.sp, 400, pal.m, maxLines = 1, tr = false) }
                    T((if (t.kind == "in") "+" else "-") + iqd(t.amt), 14.sp, 700, if (t.kind == "in") Color(0xFF4ADE80) else pal.t, tr = false)
                }
            }
            Spacer(Modifier.height(30.dp))
        }
    }
}

private fun qrBitmap(text: String, px: Int = 720): Bitmap {
    val m = QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, px, px, mapOf(EncodeHintType.MARGIN to 0))
    val b = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
    for (x in 0 until px) for (y in 0 until px) b.setPixel(x, y, if (m[x, y]) AColor.BLACK else AColor.WHITE)
    return b
}

private fun saveQrCard(card: String): Boolean = try {
    val w = 1080; val h = 1500
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888); val c = Canvas(bmp)
    val p = Paint(Paint.ANTI_ALIAS_FLAG)
    p.shader = android.graphics.LinearGradient(0f, 0f, w.toFloat(), h.toFloat(), intArrayOf(0xFF2B1B4E.toInt(), 0xFF7A2A5A.toInt(), 0xFFDD2A7B.toInt()), null, android.graphics.Shader.TileMode.CLAMP)
    c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p); p.shader = null
    p.color = AColor.WHITE; p.textAlign = Paint.Align.CENTER; p.textSize = 78f; p.isFakeBoldText = true
    c.drawText("Jusoor Pay", w / 2f, 230f, p)
    p.textSize = 56f; p.isFakeBoldText = true; c.drawText("استخدم جسور", w / 2f, 380f, p)
    val box = android.graphics.RectF(90f, 470f, w - 90f, 1330f); p.color = AColor.WHITE; c.drawRoundRect(box, 60f, 60f, p)
    c.drawBitmap(qrBitmap("jusoorpay:$card", 640), 220f, 530f, null)
    p.color = AColor.BLACK; p.textSize = 54f; p.isFakeBoldText = true; c.drawText(fmtCard(card), w / 2f, 1250f, p)
    val v = android.content.ContentValues().apply { put(android.provider.MediaStore.Images.Media.DISPLAY_NAME, "jusoor_pay_${System.currentTimeMillis()}.png"); put(android.provider.MediaStore.Images.Media.MIME_TYPE, "image/png"); if (android.os.Build.VERSION.SDK_INT >= 29) put(android.provider.MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Jusoor") }
    val u = Store.ctx.contentResolver.insert(android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI, v)!!
    Store.ctx.contentResolver.openOutputStream(u)!!.use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }; true
} catch (_: Throwable) { false }

@Composable
fun WalletQrScreen() {
    val card = Wallet.card
    Column(Modifier.fillMaxSize()) {
        TopBar("باركود البطاقة")
        Column(Modifier.weight(1f).padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(Brush.linearGradient(listOf(Color(0xFF2B1B4E), Color(0xFF7A2A5A), Color(0xFFDD2A7B)))).padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                T("Jusoor Pay", 22.sp, 800, Color.White, tr = false); T("استخدم جسور", 16.sp, 700, Color.White)
                Spacer(Modifier.height(16.dp))
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Color.White).padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    if (card.isNotEmpty()) androidx.compose.foundation.Image(remember(card) { qrBitmap("jusoorpay:$card", 600).asImageBitmap() }, null, Modifier.fillMaxWidth().aspectRatio(1f))
                    Spacer(Modifier.height(10.dp)); T(fmtCard(card), 18.sp, 800, Color.Black, tr = false)
                }
            }
            Spacer(Modifier.height(14.dp))
            T("استخدم هذا الباركود لاستلام الأموال من مستخدمين آخرين", 13.sp, 400, pal.m, align = androidx.compose.ui.text.style.TextAlign.Center)
            Spacer(Modifier.height(14.dp))
            Btn("حفظ كصورة", { Store.toast(if (saveQrCard(card)) "تم الحفظ في المعرض" else "تعذّر الحفظ") }, Modifier.fillMaxWidth(), "b", "download")
        }
    }
}

private fun decodeBitmap(b: Bitmap): String? = try {
    val px = IntArray(b.width * b.height); b.getPixels(px, 0, b.width, 0, 0, b.width, b.height)
    MultiFormatReader().apply { setHints(mapOf(DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE), DecodeHintType.TRY_HARDER to true)) }
        .decode(BinaryBitmap(HybridBinarizer(RGBLuminanceSource(b.width, b.height, px)))).text
} catch (_: Throwable) { null }

@Composable
fun WalletScanScreen() {
    val ctx = LocalContext.current
    var live by remember { mutableStateOf(false) }
    var code by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { u ->
        if (u != null) scope.launch {
            val r = withContext(Dispatchers.IO) { try { ctx.contentResolver.openInputStream(u)?.use { android.graphics.BitmapFactory.decodeStream(it) }?.let { decodeBitmap(it) } } catch (_: Throwable) { null } }
            if (r != null && r.startsWith("jusoorpay:")) code = r.removePrefix("jusoorpay:") else Store.toast("ما لقينا باركود صالح بالصورة")
        }
    }
    val camPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { if (it) live = true else Store.toast("لازم تسمح بالكاميرا") }
    LaunchedEffect(Unit) { Wallet.refresh() }
    if (code != null) { SendMoney(code!!) { code = null }; return }
    Column(Modifier.fillMaxSize()) {
        TopBar("الماسح")
        if (live) Box(Modifier.weight(1f).fillMaxWidth()) {
            ScanCamera { r -> if (r.startsWith("jusoorpay:")) { live = false; code = r.removePrefix("jusoorpay:") } }
            T("وجّه الكاميرا نحو باركود البطاقة", 14.sp, 600, Color.White, Modifier.align(Alignment.BottomCenter).padding(30.dp))
        } else Column(Modifier.weight(1f).padding(24.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            T("امسح باركود بطاقة لتحويل الأموال", 16.sp, 700); Spacer(Modifier.height(16.dp))
            Btn("مسح مباشر بالكاميرا", { if (ctx.checkSelfPermission(android.Manifest.permission.CAMERA) == android.content.pm.PackageManager.PERMISSION_GRANTED) live = true else camPerm.launch(android.Manifest.permission.CAMERA) }, Modifier.fillMaxWidth(), "b", "camera")
            Spacer(Modifier.height(10.dp))
            Btn("رفع صورة الباركود", { pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, Modifier.fillMaxWidth(), "s", "image")
        }
    }
}

@Composable
private fun ScanCamera(onCode: (String) -> Unit) {
    val ctx = LocalContext.current
    val owner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    androidx.compose.ui.viewinterop.AndroidView(factory = { c ->
        val pv = androidx.camera.view.PreviewView(c)
        val fut = androidx.camera.lifecycle.ProcessCameraProvider.getInstance(c)
        fut.addListener({
            val prov = fut.get()
            val prev = androidx.camera.core.Preview.Builder().build().also { it.setSurfaceProvider(pv.surfaceProvider) }
            val an = androidx.camera.core.ImageAnalysis.Builder().setBackpressureStrategy(androidx.camera.core.ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST).build()
            var done = false
            an.setAnalyzer(java.util.concurrent.Executors.newSingleThreadExecutor()) { ip ->
                try {
                    val buf = ip.planes[0].buffer; val data = ByteArray(buf.remaining()); buf.get(data)
                    val src = PlanarYUVLuminanceSource(data, ip.planes[0].rowStride, ip.height, 0, 0, ip.width, ip.height, false)
                    val r = MultiFormatReader().apply { setHints(mapOf(DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE))) }.decode(BinaryBitmap(HybridBinarizer(src)))
                    if (!done) { done = true; pv.post { onCode(r.text) } }
                } catch (_: Throwable) {} finally { ip.close() }
            }
            prov.unbindAll(); prov.bindToLifecycle(owner, androidx.camera.core.CameraSelector.DEFAULT_BACK_CAMERA, prev, an)
        }, androidx.core.content.ContextCompat.getMainExecutor(c))
        pv
    }, modifier = Modifier.fillMaxSize())
}

@Composable
private fun SendMoney(toCard: String, onClose: () -> Unit) {
    var verifying by remember { mutableStateOf(true) }
    var name by remember { mutableStateOf("") }
    var amt by remember { mutableStateOf("") }
    var receipt by remember { mutableStateOf<Triple<Long, String, Long>?>(null) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(toCard) {
        delay(3000)
        val uid = Cloud.get("cards/$toCard") as? String
        if (uid == null) { Store.toast("البطاقة غير موجودة"); onClose(); return@LaunchedEffect }
        name = (Cloud.get("users/$uid/name") as? String) ?: "مستخدم"; verifying = false
    }
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth()) { Box(Modifier.size(40.dp).clip(CircleShape).tap { onClose() }, contentAlignment = Alignment.Center) { Ic("x", 22.dp) } }
        val r = receipt
        if (r != null) {
            Spacer(Modifier.height(10.dp))
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(Color(0xFFF8F8F8)).padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(78.dp).clip(CircleShape).background(Color(0xFF12B76A)), contentAlignment = Alignment.Center) { Ic("check", 42.dp, Color.White, sw = 3f) }
                Spacer(Modifier.height(14.dp)); T("تم إرسال المبلغ", 14.sp, 500, Color(0xFF666666))
                T(iqd(r.first), 32.sp, 800, Color(0xFF111111), tr = false)
                Spacer(Modifier.height(10.dp))
                listOf("من" to Store.m().name, "إلى" to r.second, "رقم بطاقة المستلم" to maskCard(toCard), "الوقت والتاريخ" to dt(r.third), "رقم الحركة" to "JP" + r.third).forEach { (k, v) ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp)) { T(k, 12.5.sp, 500, Color(0xFF777777)); Spacer(Modifier.weight(1f)); T(v, 13.5.sp, 700, Color(0xFF111111), tr = false) }
                    Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFFE6E6E6)))
                }
                Spacer(Modifier.height(10.dp)); T("Jusoor Pay • مدفوعات سريعة وآمنة", 12.sp, 500, Color(0xFF777777))
            }
            Spacer(Modifier.height(16.dp)); Btn("تم", onClose, Modifier.fillMaxWidth(), "b")
        } else if (verifying) {
            Spacer(Modifier.weight(1f))
            androidx.compose.material3.CircularProgressIndicator(color = Color(0xFFDD2A7B)); Spacer(Modifier.height(14.dp)); T("جارٍ التحقق من البطاقة...", 15.sp, 600)
            Spacer(Modifier.weight(1f))
        } else {
            Spacer(Modifier.height(10.dp))
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(WalletGrad).padding(18.dp)) {
                T("اسم حامل البطاقة", 12.sp, 400, Color(0xCCFFFFFF)); T(name, 20.sp, 800, Color.White, tr = false)
                Spacer(Modifier.height(10.dp)); T(maskCard(toCard), 20.sp, 700, Color.White, tr = false)
            }
            Spacer(Modifier.height(14.dp)); T("رصيدك: ${iqd(Wallet.balance)}", 14.sp, 600, pal.m, tr = false)
            Spacer(Modifier.height(10.dp))
            AmountField(amt, { amt = it }, "المبلغ بالدينار")
            Spacer(Modifier.height(12.dp))
            Btn(if (busy) "جارٍ الإرسال..." else "إضافة أموال", {
                val a = amt.toLongOrNull() ?: 0L
                if (!busy) { busy = true; scope.launch { val e = Wallet.transfer(toCard, a); busy = false; if (e != null) Store.toast(e) else receipt = Triple(a, name, System.currentTimeMillis()) } }
            }, Modifier.fillMaxWidth(), "b")
        }
    }
}

@Composable
fun TransferScreen() {
    var num by remember { mutableStateOf("") }
    var code by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) { Wallet.refresh() }
    if (code != null) { SendMoney(code!!) { code = null; Store.back() }; return }
    Column(Modifier.fillMaxSize().imePadding()) {
        TopBar("تحويل أموال")
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(WalletGrad).padding(18.dp)) {
                T("رصيدك الحالي", 12.sp, 400, Color(0xCCFFFFFF)); T(iqd(Wallet.balance), 30.sp, 800, Color(0xFFE9C98E), tr = false)
            }
            T("رقم حساب المستلم", 14.sp, 700)
            Field(num, { num = it.filter { c -> c.isDigit() }.take(16) }, "رقم البطاقة (16 رقم)", keyboard = KeyboardType.Number, ltr = true)
            Btn("متابعة", { if (num.length == 16) code = num else Store.toast("أدخل رقم الحساب كاملاً (16 رقم)") }, Modifier.fillMaxWidth(), "b")
            Btn("مسح باركود بدل الكتابة", { Store.go("walletscan") }, Modifier.fillMaxWidth(), "s", "camera")
        }
    }
}

class ThousandsTransform : androidx.compose.ui.text.input.VisualTransformation {
    override fun filter(text: androidx.compose.ui.text.AnnotatedString): androidx.compose.ui.text.input.TransformedText {
        val raw = text.text
        val out = StringBuilder()
        val map = IntArray(raw.length + 1)
        for (i in raw.indices) { if (i > 0 && (raw.length - i) % 3 == 0) out.append(','); map[i] = out.length; out.append(raw[i]) }
        map[raw.length] = out.length
        return androidx.compose.ui.text.input.TransformedText(androidx.compose.ui.text.AnnotatedString(out.toString()), object : androidx.compose.ui.text.input.OffsetMapping {
            override fun originalToTransformed(offset: Int) = map[offset.coerceIn(0, raw.length)]
            override fun transformedToOriginal(offset: Int): Int { var o = 0; for (i in 0..raw.length) { if (map[i] <= offset) o = i }; return o }
        })
    }
}

@Composable
fun AmountField(value: String, onChange: (String) -> Unit, placeholder: String) {
    Box(Modifier.fillMaxWidth().heightIn(min = 54.dp).clip(RoundedCornerShape(14.dp)).background(pal.s1).padding(horizontal = 14.dp), contentAlignment = Alignment.CenterStart) {
        if (value.isEmpty()) T(placeholder, 15.sp, 400, pal.m)
        androidx.compose.foundation.text.BasicTextField(value, { onChange(it.filter { c -> c.isDigit() }.take(12).trimStart('0')) }, Modifier.fillMaxWidth(), singleLine = true,
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Number), visualTransformation = ThousandsTransform(),
            textStyle = androidx.compose.ui.text.TextStyle(fontFamily = Cairo, fontSize = 20.sp, color = pal.t, textAlign = androidx.compose.ui.text.style.TextAlign.Start), cursorBrush = androidx.compose.ui.graphics.SolidColor(pal.t))
    }
}
