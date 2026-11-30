package com.gramly.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.clickable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

private enum class Mode { Login, Signup, Forgot }

private val emailRe = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
private val userRe = Regex("^[a-z0-9._]{3,30}$")

@Composable
fun AuthHost(vm: AppVM) {
    var mode by remember { mutableStateOf(Mode.Login) }
    Column(
        Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()
            .verticalScroll(rememberScrollState()).padding(horizontal = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(56.dp))
        Wordmark(56)
        Spacer(Modifier.height(28.dp))
        when (mode) {
            Mode.Login -> LoginForm(vm, { mode = Mode.Signup }, { mode = Mode.Forgot })
            Mode.Signup -> SignupForm(vm) { mode = Mode.Login }
            Mode.Forgot -> ForgotForm(vm) { mode = Mode.Login }
        }
        Spacer(Modifier.height(32.dp))
    }
}

@Composable
private fun LoginForm(vm: AppVM, toSignup: () -> Unit, toForgot: () -> Unit) {
    var id by remember { mutableStateOf("") }
    var pw by remember { mutableStateOf("") }
    var err by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    AppField(id, { id = it; err = null }, "اسم المستخدم أو البريد أو الهاتف")
    Spacer(Modifier.height(12.dp))
    AppField(pw, { pw = it; err = null }, "كلمة السر", password = true)
    err?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp)) }
    Spacer(Modifier.height(16.dp))
    PrimaryButton("تسجيل الدخول", enabled = id.isNotBlank() && pw.isNotEmpty(), loading = busy) {
        busy = true
        scope.launch { err = vm.login(id, pw); busy = false }
    }
    Spacer(Modifier.height(16.dp))
    Text("هل نسيت كلمة السر؟", color = Blue, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, modifier = Modifier.clickable { toForgot() })
    Spacer(Modifier.height(28.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        HorizontalDivider(Modifier.weight(1f)); Text("  أو  ", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp); HorizontalDivider(Modifier.weight(1f))
    }
    Spacer(Modifier.height(24.dp))
    OutlinedButton(onClick = toSignup, modifier = Modifier.fillMaxWidth().height(48.dp), shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp)) {
        Text("إنشاء حساب جديد", color = Blue, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun SignupForm(vm: AppVM, toLogin: () -> Unit) {
    var email by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var user by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var pw by remember { mutableStateOf("") }
    var err by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Text("أنشئ حسابك لمشاركة الصور والفيديوهات مع أصدقائك", textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 15.sp)
    Spacer(Modifier.height(20.dp))
    AppField(email, { email = it; err = null }, "البريد الإلكتروني", keyboard = KeyboardType.Email)
    Spacer(Modifier.height(10.dp))
    AppField(phone, { phone = it; err = null }, "رقم الهاتف (اختياري)", keyboard = KeyboardType.Phone)
    Spacer(Modifier.height(10.dp))
    AppField(name, { name = it; err = null }, "الاسم الكامل")
    Spacer(Modifier.height(10.dp))
    AppField(user, { user = it.lowercase(); err = null }, "اسم المستخدم")
    Spacer(Modifier.height(10.dp))
    AppField(pw, { pw = it; err = null }, "كلمة السر (6 أحرف على الأقل)", password = true)
    err?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp)) }
    Spacer(Modifier.height(16.dp))
    PrimaryButton("التسجيل", loading = busy, enabled = email.isNotBlank() && name.isNotBlank() && user.isNotBlank() && pw.isNotEmpty()) {
        err = when {
            !emailRe.matches(email.trim()) -> "صيغة البريد الإلكتروني غير صحيحة"
            name.trim().length < 2 -> "الاسم قصير جدا"
            !userRe.matches(user.trim()) -> "اسم المستخدم: 3 إلى 30 حرفا إنجليزيا أو أرقاما أو . _"
            pw.length < 6 -> "كلمة السر يجب ألا تقل عن 6 أحرف"
            else -> null
        }
        if (err == null) {
            busy = true
            scope.launch { err = vm.register(user, email, phone, name, pw); busy = false }
        }
    }
    Spacer(Modifier.height(24.dp))
    Row { Text("لديك حساب بالفعل؟ ", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp); Text("تسجيل الدخول", color = Blue, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, modifier = Modifier.clickable { toLogin() }) }
}

@Composable
private fun ForgotForm(vm: AppVM, back: () -> Unit) {
    var user by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var pw by remember { mutableStateOf("") }
    var msg by remember { mutableStateOf<String?>(null) }
    var ok by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Text("استعادة الحساب", fontSize = 20.sp, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(8.dp))
    Text("أدخل اسم المستخدم والبريد المسجل ثم اختر كلمة سر جديدة.", textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
    Spacer(Modifier.height(18.dp))
    AppField(user, { user = it.lowercase(); msg = null }, "اسم المستخدم")
    Spacer(Modifier.height(10.dp))
    AppField(email, { email = it; msg = null }, "البريد الإلكتروني", keyboard = KeyboardType.Email)
    Spacer(Modifier.height(10.dp))
    AppField(pw, { pw = it; msg = null }, "كلمة السر الجديدة", password = true)
    msg?.let { Text(it, color = if (ok) Blue else MaterialTheme.colorScheme.error, fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp)) }
    Spacer(Modifier.height(16.dp))
    PrimaryButton("إعادة تعيين كلمة السر", enabled = user.isNotBlank() && email.isNotBlank() && pw.length >= 6) {
        scope.launch {
            val e = vm.reset(user, email, pw)
            ok = e == null
            msg = e ?: "تم تغيير كلمة السر. يمكنك تسجيل الدخول الآن."
        }
    }
    Spacer(Modifier.height(20.dp))
    Text("العودة إلى تسجيل الدخول", color = Blue, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, modifier = Modifier.clickable { back() })
}
