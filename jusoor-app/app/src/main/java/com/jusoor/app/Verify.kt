package com.jusoor.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.animation.AnimatedVisibility
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** رموز التحقق بالبريد عبر دالة Supabase (email-code) */
object Mail {
    private const val URL_ = "https://wlaubtcencsshjdxiukc.supabase.co/functions/v1/email-code"
    private const val KEY = "sb_publishable_13tWaCt5If6zV4yhdYh07Q_OF0vVPsF"

    /** returns null on success, otherwise the server error code */
    suspend fun call(action: String, email: String, purpose: String, code: String = ""): String? = withContext(Dispatchers.IO) {
        try {
            val c = URL(URL_).openConnection() as HttpURLConnection
            c.connectTimeout = 15000; c.readTimeout = 30000; c.requestMethod = "POST"; c.doOutput = true
            c.setRequestProperty("Content-Type", "application/json"); c.setRequestProperty("apikey", KEY)
            val body = JSONObject().put("action", action).put("email", email.trim().lowercase()).put("purpose", purpose).put("code", code)
            c.outputStream.use { it.write(body.toString().toByteArray()) }
            val s = (if (c.responseCode in 200..299) c.inputStream else c.errorStream)?.bufferedReader()?.use { it.readText() } ?: ""
            val j = try { JSONObject(s) } catch (_: Exception) { JSONObject() }
            if (j.optBoolean("ok")) null else j.optString("error", "network")
        } catch (_: Exception) { "network" }
    }

    fun text(code: String) = when {
        code == "network" -> "تعذّر الاتصال بالإنترنت"
        code == "too_soon" -> "انتظر قليلاً قبل طلب رمز جديد"
        code == "wrong" -> "الرمز غير صحيح"
        code == "expired" || code == "no_code" -> "انتهت صلاحية الرمز، اطلب رمزاً جديداً"
        code == "too_many" -> "محاولات كثيرة، اطلب رمزاً جديداً"
        code == "no_mail_provider" || code == "mail_from_missing" -> "خدمة البريد غير مفعّلة بعد"
        code.startsWith("provider_error") -> "تعذّر إرسال البريد، حاول لاحقاً"
        else -> "حدث خطأ، حاول مرة أخرى"
    }
    fun notConfigured(code: String) = code == "no_mail_provider" || code == "mail_from_missing"
}

class PendingVerify(val purpose: String, val email: String, val name: String = "", val handle: String = "", val pw: String = "")

/** شاشة إدخال رمز التحقق (إنشاء حساب / استعادة كلمة المرور) */
@Composable
fun VerifyScreen() {
    val pv = Store.pendingVerify ?: run { Store.back(); return }
    val reset = pv.purpose == "reset"
    var code by remember { mutableStateOf("") }
    var np by remember { mutableStateOf("") }
    var step by remember { mutableIntStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    var err by remember { mutableStateOf<String?>(null) }
    var wait by remember { mutableIntStateOf(45) }
    LaunchedEffect(wait) { if (wait > 0) { delay(1000); wait-- } }
    AuthScaffold {
        T(if (step == 1) "كلمة مرور جديدة" else "أدخل رمز التحقق", 26.sp, 900, modifier = Modifier.fillMaxWidth(), align = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        T(if (step == 1) "اختر كلمة مرور جديدة لحسابك." else "أرسلنا رمزاً من ٦ أرقام إلى بريدك، اكتبه هنا.", 14.5.sp, 400, pal.m, Modifier.fillMaxWidth(), TextAlign.Center)
        if (step == 0) T(pv.email, 14.5.sp, 700, Color.White, Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 20.dp), TextAlign.Center, tr = false) else Spacer(Modifier.height(20.dp))
        if (step == 0) Field(code, { v -> code = v.filter { it.isDigit() }.take(6); err = null }, "······", "lock", keyboard = KeyboardType.Number, ltr = true, label = "رمز التحقق")
        else Field(np, { np = it; err = null }, "كلمة المرور الجديدة", "lock", password = true, ltr = true)
        AnimatedVisibility(err != null) { T(err ?: "", 13.sp, 600, pal.red, Modifier.padding(top = 8.dp)) }
        Spacer(Modifier.height(16.dp))
        Btn(if (busy) "جارٍ التحقق..." else if (step == 1) "حفظ كلمة المرور" else if (reset) "تحقق" else "تحقق وإنشاء الحساب", {
            if (busy) return@Btn
            if (step == 0) {
                if (code.length != 6) { err = "اكتب الرمز المكوّن من ٦ أرقام"; return@Btn }
                busy = true
                Store.scope.launch {
                    if (reset) { busy = false; step = 1; return@launch }
                    val r = Mail.call("verify", pv.email, pv.purpose, code)
                    if (r != null) { busy = false; err = Mail.text(r); return@launch }
                    Store.cloudSignup(pv.name, pv.handle, pv.email, pv.pw) { x -> busy = false; err = x; if (x == null) Store.pendingVerify = null }
                }
            } else {
                if (np.length < 6) { err = "كلمة المرور قصيرة (٦ أحرف على الأقل)"; return@Btn }
                busy = true
                Store.scope.launch {
                    val r = Cloud.resetWithCode(pv.email, code, np); busy = false
                    if (r != null) { err = r; if (r.contains("الرمز") || r.contains("صلاحية")) step = 0 } else { Store.pendingVerify = null; Store.toast("تم تغيير كلمة المرور، سجّل الدخول"); Store.replace("login") }
                }
            }
        }, Modifier.fillMaxWidth(), "p", pill = true)
        if (step == 0) {
            Spacer(Modifier.height(12.dp))
            T(if (wait > 0) "إعادة الإرسال بعد $wait ث" else "إعادة إرسال الرمز", 14.sp, 700, if (wait > 0) pal.m else Color(0xFF6AB6F5), Modifier.fillMaxWidth().tap {
                if (wait > 0) return@tap
                Store.scope.launch { val r = Mail.call("send", pv.email, pv.purpose); if (r == null) { wait = 45; Store.toast("تم إرسال رمز جديد") } else err = Mail.text(r) }
            }.padding(8.dp), TextAlign.Center)
        }
    }
}
