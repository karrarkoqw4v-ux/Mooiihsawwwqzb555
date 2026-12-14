package com.matjari.app

import android.content.Context
import android.content.ContextWrapper
import android.graphics.Bitmap
import android.provider.Settings
import android.util.Base64
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color
import androidx.fragment.app.FragmentActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/** التعرّف على الجهاز: آخر حساب دخل منه يُحفظ على السحابة بمعرّف الجهاز، فيظهر بعد حذف التطبيق وإعادة تنزيله */
object DeviceTrust {
    private fun aid(ctx: Context) = Settings.Secure.getString(ctx.contentResolver, Settings.Secure.ANDROID_ID).orEmpty()
    private fun sha(s: String) = MessageDigest.getInstance("SHA-256").digest(s.toByteArray())
    fun id(ctx: Context) = sha("mjdev:" + aid(ctx)).joinToString("") { "%02x".format(it) }.take(32)
    private fun key(ctx: Context) = SecretKeySpec(sha("mjkey:" + aid(ctx)), "AES")
    private fun enc(ctx: Context, plain: String): String {
        val iv = ByteArray(12).also { SecureRandom().nextBytes(it) }
        val c = Cipher.getInstance("AES/GCM/NoPadding"); c.init(Cipher.ENCRYPT_MODE, key(ctx), GCMParameterSpec(128, iv))
        return Base64.encodeToString(iv + c.doFinal(plain.toByteArray()), Base64.NO_WRAP)
    }
    fun dec(ctx: Context, s: String): String = runCatching {
        val b = Base64.decode(s, Base64.NO_WRAP); val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.DECRYPT_MODE, key(ctx), GCMParameterSpec(128, b.copyOfRange(0, 12))); String(c.doFinal(b.copyOfRange(12, b.size)))
    }.getOrDefault("")
    private fun thumb(b64: String): String {
        val bmp = base64ToBitmap(b64) ?: return ""
        val k = 96f / maxOf(bmp.width, bmp.height); val s = if (k < 1f) Bitmap.createScaledBitmap(bmp, (bmp.width * k).toInt(), (bmp.height * k).toInt(), true) else bmp
        val o = ByteArrayOutputStream(); s.compress(Bitmap.CompressFormat.JPEG, 70, o); return Base64.encodeToString(o.toByteArray(), Base64.NO_WRAP)
    }
    private var last = ""
    suspend fun save(ctx: Context, u: User, balance: Int) = withContext(Dispatchers.IO) {
        if (u.provider == "local" || Auth.isAdminName(u.username) || u.refreshToken.isEmpty()) return@withContext
        val sig = "${u.uid}|$balance|${u.avatar.hashCode()}|${u.name}|${u.refreshToken.hashCode()}"
        if (sig == last) return@withContext; last = sig
        runCatching { Db.put("devices/" + id(ctx), JSONObject().put("uid", u.uid).put("u", u.username).put("n", u.name).put("av", thumb(u.avatar)).put("bal", balance).put("p", u.provider).put("rt", enc(ctx, u.refreshToken)).put("ts", System.currentTimeMillis())) }
    }
    suspend fun load(ctx: Context): JSONObject? = runCatching { Db.obj("devices/" + id(ctx)) }.getOrNull()
    suspend fun forget(ctx: Context) { last = ""; runCatching { Db.delete("devices/" + id(ctx)) } }
}

private fun Context.activity(): FragmentActivity? { var c = this; while (c is ContextWrapper) { if (c is FragmentActivity) return c; c = c.baseContext }; return null }

/** بطاقة "آخر تسجيل دخول" */
@Composable
fun LastLoginCard(st: AppState) {
    val ctx = LocalContext.current
    var rec by remember { mutableStateOf<JSONObject?>(null) }
    LaunchedEffect(Unit) { if (st.cfg.cloud) rec = DeviceTrust.load(ctx) }
    val r = rec ?: return
    st.lastDevice = r
    Appear(350) { Row(Modifier.fillMaxWidth().padding(bottom = 14.dp).card(18.dp).click { st.error = ""; st.go("lastlogin") }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Avatar(r.optString("av"), r.optString("n"), 52.dp); Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) { T("آخر تسجيل دخول", 11, C.Muted); T(r.optString("n"), 16, bold = true, maxLines = 1); T(ltr("@" + r.optString("u")), 12, C.Sub) }
        Ico("backl", C.PSoft, 22.dp)
    } }
}

@Composable
fun LastLoginScreen(st: AppState) {
    val ctx = LocalContext.current; val scope = rememberCoroutineScope(); val r = st.lastDevice ?: run { st.reset("welcome"); return }
    var pass by remember { mutableStateOf("") }
    val google = r.optString("p") == "google"
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Header("مرحباً بعودتك", { st.back() })
        Spacer(Modifier.height(16.dp))
        Appear(0) { Avatar(r.optString("av"), r.optString("n"), 110.dp) }
        T(r.optString("n"), 22, bold = true, modifier = Modifier.padding(top = 12.dp)); T(ltr("@" + r.optString("u")), 14, C.Muted)
        Spacer(Modifier.height(22.dp))
        if (google) {
            GoogleButton(busy = st.busy) { googleLogin(st, scope, ctx) }
        } else {
            Column(Modifier.fillMaxWidth()) { SectionLabel("كلمة المرور", 6); Field(pass, "••••••", true, KeyboardType.Password) { pass = it } }
            if (st.error.isNotEmpty()) T(st.error, 13, C.Danger, modifier = Modifier.padding(top = 10.dp), align = TextAlign.Center)
            Spacer(Modifier.height(16.dp))
            PrimaryBtn(if (st.busy) "جاري المعالجة..." else "دخول", loading = st.busy) {
                if (st.busy) return@PrimaryBtn
                if (pass.length < 6) { st.error = "أدخل كلمة المرور"; return@PrimaryBtn }
                st.busy = true; st.error = ""
                scope.launch { try { st.login(Auth.signIn(st.cfg, ctx, r.optString("u"), pass)); st.reset("home") } catch (e: Exception) { st.error = e.message ?: "خطأ" } finally { st.busy = false } }
            }
            T("نسيت كلمة السر؟", 14, C.PSoft, true, Modifier.fillMaxWidth().padding(top = 18.dp).click { st.error = ""; st.go("recover") }, align = TextAlign.Center)
        }
        T("الدخول بحساب آخر", 13, C.Muted, true, Modifier.fillMaxWidth().padding(top = 18.dp).click { st.reset("welcome") }, align = TextAlign.Center)
        T("إزالة هذا الحساب من الجهاز", 12, C.Danger, false, Modifier.fillMaxWidth().padding(top = 14.dp).click { scope.launch { DeviceTrust.forget(ctx); st.lastDevice = null; st.reset("welcome") } }, align = TextAlign.Center)
    }
}

/** استرجاع كلمة السر: تذكّر الرصيد ثم التحقق بالبصمة ثم كلمة سر جديدة */
@Composable
fun RecoverScreen(st: AppState) {
    val ctx = LocalContext.current; val scope = rememberCoroutineScope(); val r = st.lastDevice ?: run { st.reset("welcome"); return }
    var step by remember { mutableIntStateOf(1) }; var bal by remember { mutableStateOf("") }; var err by remember { mutableStateOf("") }
    var p1 by remember { mutableStateOf("") }; var p2 by remember { mutableStateOf("") }
    val prefs = st.prefs
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Header("استرجاع كلمة السر", { st.back() })
        Spacer(Modifier.height(10.dp)); Avatar(r.optString("av"), r.optString("n"), 84.dp); T(ltr("@" + r.optString("u")), 14, C.Muted, modifier = Modifier.padding(top = 8.dp, bottom = 16.dp))
        Row(Modifier.padding(bottom = 18.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { (1..3).forEach { i -> Box(Modifier.width(54.dp).height(6.dp).clip(CircleShape).background(if (i <= step) C.P else C.Line)) } }
        when (step) {
            1 -> Column(Modifier.fillMaxWidth()) {
                T("كم تتذكر رصيدك في حسابك؟", 18, bold = true, align = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                T("اكتب رصيدك التقريبي ($CUR) للتأكد أنك صاحب الحساب.", 13, C.Sub, modifier = Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 14.dp), align = TextAlign.Center)
                AmountField(bal, "0") { bal = it }
                if (err.isNotEmpty()) T(err, 13, C.Danger, modifier = Modifier.padding(top = 10.dp))
                Spacer(Modifier.height(16.dp))
                PrimaryBtn("متابعة") {
                    val lockUntil = prefs.getLong("recLock", 0L)
                    if (System.currentTimeMillis() < lockUntil) { err = "محاولات كثيرة، حاول بعد ساعة"; return@PrimaryBtn }
                    val real = r.optInt("bal"); val given = bal.toIntOrNull() ?: -1
                    val tol = maxOf(1000, real * 15 / 100)
                    if (given >= 0 && kotlin.math.abs(given - real) <= tol) { prefs.edit().putInt("recFails", 0).apply(); err = ""; step = 2 }
                    else { val f = prefs.getInt("recFails", 0) + 1; prefs.edit().putInt("recFails", f).apply(); if (f >= 5) { prefs.edit().putLong("recLock", System.currentTimeMillis() + 3600000).putInt("recFails", 0).apply(); err = "تم إيقاف المحاولات لمدة ساعة" } else err = "الرصيد غير مطابق (${5 - f} محاولات متبقية)" }
                }
            }
            2 -> Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(90.dp).clip(CircleShape).background(C.P.copy(alpha = .2f)), Alignment.Center) { Ico("lock", C.PSoft, 44.dp) }
                T("التحقق بالبصمة", 18, bold = true, modifier = Modifier.padding(top = 12.dp))
                T("ضع بصمتك أو وجهك المسجّل في هذا الجهاز. إذا لم تكن بصمة صاحب الحساب لن يتم السماح.", 13, C.Sub, modifier = Modifier.padding(top = 6.dp, bottom = 14.dp), align = TextAlign.Center)
                if (err.isNotEmpty()) T(err, 13, C.Danger, modifier = Modifier.padding(bottom = 10.dp), align = TextAlign.Center)
                PrimaryBtn("تحقق بالبصمة") {
                    val act = ctx.activity() ?: run { err = "تعذّر فتح التحقق"; return@PrimaryBtn }
                    val a = androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG or androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
                    if (androidx.biometric.BiometricManager.from(act).canAuthenticate(a) != androidx.biometric.BiometricManager.BIOMETRIC_SUCCESS) { err = "فعّل بصمة الإصبع أو الوجه في إعدادات الجهاز أولاً"; return@PrimaryBtn }
                    val info = androidx.biometric.BiometricPrompt.PromptInfo.Builder().setTitle("التحقق من الهوية").setSubtitle("بصمة صاحب الحساب فقط").setAllowedAuthenticators(a).setNegativeButtonText("إلغاء").build()
                    androidx.biometric.BiometricPrompt(act, androidx.core.content.ContextCompat.getMainExecutor(act), object : androidx.biometric.BiometricPrompt.AuthenticationCallback() {
                        override fun onAuthenticationSucceeded(res: androidx.biometric.BiometricPrompt.AuthenticationResult) { err = ""; step = 3 }
                        override fun onAuthenticationFailed() { err = "البصمة غير مطابقة" }
                        override fun onAuthenticationError(code: Int, msg: CharSequence) { if (code != androidx.biometric.BiometricPrompt.ERROR_USER_CANCELED && code != androidx.biometric.BiometricPrompt.ERROR_NEGATIVE_BUTTON) err = msg.toString() }
                    }).authenticate(info)
                }
            }
            else -> Column(Modifier.fillMaxWidth()) {
                T("تم التحقق بنجاح", 18, C.Ok, true, Modifier.fillMaxWidth(), align = TextAlign.Center)
                T("اختر كلمة سر جديدة", 13, C.Sub, modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 10.dp), align = TextAlign.Center)
                SectionLabel("كلمة المرور الجديدة", 6); Field(p1, "••••••", true, KeyboardType.Password) { p1 = it }
                SectionLabel("تأكيد كلمة المرور"); Field(p2, "أعد كتابتها", true, KeyboardType.Password) { p2 = it }
                if (err.isNotEmpty()) T(err, 13, C.Danger, modifier = Modifier.padding(top = 10.dp))
                Spacer(Modifier.height(16.dp))
                PrimaryBtn(if (st.busy) "جاري الحفظ..." else "حفظ ودخول", loading = st.busy) {
                    if (st.busy) return@PrimaryBtn
                    if (p1.length < 6) { err = "كلمة المرور 6 أحرف على الأقل"; return@PrimaryBtn }
                    if (p1 != p2) { err = "كلمتا المرور غير متطابقتين"; return@PrimaryBtn }
                    st.busy = true; err = ""
                    scope.launch { try { st.login(Auth.recover(st.cfg, r.optString("u"), DeviceTrust.dec(ctx, r.optString("rt")), p1)); st.reset("home") } catch (e: Exception) { err = e.message ?: "خطأ" } finally { st.busy = false } }
                }
            }
        }
    }
}
