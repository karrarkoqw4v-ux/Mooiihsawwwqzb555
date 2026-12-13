package com.matjari.app

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.URL

private fun finish(st: AppState, u: User, scope: CoroutineScope) {
    st.user = u; st.store.save(u); st.error = ""; st.reset("home")
    scope.launch { runCatching { Auth.saveProfile(st.cfg, u) } }
}

fun googleLogin(st: AppState, scope: CoroutineScope, ctx: Context) {
    if (!st.cfg.googleReady) { st.error = "تسجيل جوجل غير مُعدّ بعد: عبّي web_client_id و firebase_api_key في auth_config.xml"; st.go("auth"); return }
    if (st.busy) return
    st.busy = true; st.error = ""
    scope.launch {
        try { Auth.google(st.cfg, ctx)?.let { finish(st, it, scope) } }
        catch (e: Exception) { st.error = e.message ?: "خطأ غير معروف"; if (st.screen != "auth") st.go("auth") }
        finally { st.busy = false }
    }
}

@Composable
fun AuthScreen(st: AppState) {
    val scope = rememberCoroutineScope(); val ctx = LocalContext.current
    val signup = st.authMode == "signup"
    var name by remember { mutableStateOf("") }; var email by remember { mutableStateOf("") }; var pass by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Header(if (signup) "إنشاء حساب" else "تسجيل الدخول", { if (!st.back()) st.reset("splash") })
        Box(Modifier.align(Alignment.CenterHorizontally).padding(vertical = 10.dp)) { AppLogo(90.dp) }
        if (signup) { Label("الاسم"); TextBox(name, "اسمك", false) { name = it } }
        Label("البريد الإلكتروني"); TextBox(email, "name@example.com", false, KeyboardType.Email) { email = it.trim() }
        Label("كلمة المرور"); TextBox(pass, "••••••", true, KeyboardType.Password) { pass = it }
        if (st.error.isNotEmpty()) T(st.error, 13, C.Danger, modifier = Modifier.padding(top = 10.dp))
        Spacer(Modifier.height(18.dp))
        PrimaryBtn(if (st.busy) "جاري المعالجة..." else if (signup) "إنشاء الحساب" else "دخول") {
            if (st.busy) return@PrimaryBtn
            if (!st.cfg.ready) { st.error = "Firebase غير مُعدّ: عبّي firebase_api_key في auth_config.xml"; return@PrimaryBtn }
            if (email.isEmpty() || pass.length < 6 || (signup && name.isEmpty())) { st.error = "أكمل الحقول (كلمة المرور 6 أحرف على الأقل)"; return@PrimaryBtn }
            st.busy = true; st.error = ""
            scope.launch {
                try { finish(st, if (signup) Auth.signUp(st.cfg, name.trim(), email, pass) else Auth.signIn(st.cfg, email, pass), scope) }
                catch (e: Exception) { st.error = e.message ?: "خطأ" } finally { st.busy = false }
            }
        }
        Row(Modifier.fillMaxWidth().padding(vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f).height(1.dp).background(C.Line)); T("أو", 13, C.Muted, modifier = Modifier.padding(horizontal = 10.dp)); Box(Modifier.weight(1f).height(1.dp).background(C.Line))
        }
        Row(Modifier.fillMaxWidth().height(54.dp).card(14.dp).click { googleLogin(st, scope, ctx) }, Arrangement.Center, Alignment.CenterVertically) {
            T("G", 22, Color(0xFF4285F4), bold = true); Spacer(Modifier.width(10.dp)); T("المتابعة بحساب جوجل", 16, bold = true)
        }
        T(if (signup) "عندك حساب؟ تسجيل الدخول" else "ما عندك حساب؟ إنشاء حساب", 14, C.PSoft, modifier = Modifier.fillMaxWidth().padding(top = 20.dp).click { st.authMode = if (signup) "login" else "signup"; st.error = "" }, align = TextAlign.Center)
    }
}

@Composable private fun Label(s: String) = SectionLabel(s, 12)

@Composable
private fun TextBox(value: String, hint: String, secret: Boolean, kb: KeyboardType = KeyboardType.Text, onChange: (String) -> Unit) {
    Box(Modifier.fillMaxWidth().height(50.dp).card(12.dp).padding(horizontal = 13.dp), Alignment.CenterStart) {
        BasicTextField(value, onChange, Modifier.fillMaxWidth(), singleLine = true, textStyle = TextStyle(color = Color.White, fontSize = 15.sp), cursorBrush = SolidColor(C.P),
            visualTransformation = if (secret) PasswordVisualTransformation() else VisualTransformation.None, keyboardOptions = KeyboardOptions(keyboardType = kb))
        if (value.isEmpty()) T(hint, 14, C.Muted)
    }
}

@Composable
fun ProfileScreen(st: AppState) {
    val u = st.user
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Header("صفحتي", { st.reset("home") })
        if (u == null) {
            Spacer(Modifier.height(40.dp)); AppLogo(100.dp)
            T("سجّل الدخول لإدارة حسابك وإعلاناتك", 15, Color(0xFFDDDDDD), modifier = Modifier.padding(vertical = 20.dp), align = TextAlign.Center)
            PrimaryBtn("تسجيل الدخول") { st.authMode = "login"; st.go("auth") }
            return@Column
        }
        var photo by remember(u.photo) { mutableStateOf<ImageBitmap?>(null) }
        LaunchedEffect(u.photo) {
            if (u.photo.isNotEmpty()) photo = withContext(Dispatchers.IO) { runCatching { BitmapFactory.decodeStream(URL(u.photo).openStream()).asImageBitmap() }.getOrNull() }
        }
        Box(Modifier.size(104.dp).clip(CircleShape).background(C.Sel).border(3.dp, C.P, CircleShape), Alignment.Center) {
            val b = photo
            if (b != null) Image(b, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            else T(u.name.take(1).uppercase(), 40, bold = true)
        }
        T(u.name, 22, bold = true, modifier = Modifier.padding(top = 12.dp))
        T(u.email, 14, C.Muted, modifier = Modifier.padding(top = 2.dp, bottom = 20.dp))
        Column(Modifier.fillMaxWidth().card().padding(14.dp)) {
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), Arrangement.SpaceBetween) { T("طريقة الدخول", 14, C.Muted); T(if (u.provider == "google") "حساب جوجل" else "بريد وكلمة مرور", 14) }
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), Arrangement.SpaceBetween) { T("معرّف الحساب", 14, C.Muted); T(u.uid.take(10) + "…", 13) }
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), Arrangement.SpaceBetween) { T("قاعدة البيانات", 14, C.Muted); T(if (st.cfg.dbUrl.isNotEmpty()) "متصلة" else "غير مُعدّة", 14, if (st.cfg.dbUrl.isNotEmpty()) C.Ok else C.Warn) }
        }
        Spacer(Modifier.height(18.dp))
        PrimaryBtn("طلباتي", "chat", outline = true) { st.go("orders") }
        Spacer(Modifier.height(12.dp))
        PrimaryBtn("تسجيل الخروج", outline = true) { st.store.clear(); st.user = null; st.reset("splash") }
    }
}
