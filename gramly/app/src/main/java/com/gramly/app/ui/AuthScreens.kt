package com.gramly.app.ui

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gramly.app.data.Media
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val emailRe = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
private val userRe = Regex("^[a-z0-9._]{3,30}$")

@Composable
fun AuthHost(vm: AppVM) {
    Box(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()) {
        when (vm.step) {
            AuthStep.Splash -> SplashScreen()
            AuthStep.Welcome -> WelcomeScreen(vm)
            AuthStep.Onboarding -> OnboardingScreen(vm)
            AuthStep.Login -> LoginScreen(vm)
            AuthStep.Signup -> SignupScreen(vm)
            AuthStep.Verify -> VerifyScreen(vm)
            AuthStep.Setup -> SetupScreen(vm)
            AuthStep.Forgot -> ForgotScreen(vm)
        }
    }
}

@Composable
fun SplashScreen() {
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        LogoMark(120.dp)
        Spacer(Modifier.height(20.dp))
        Wordmark(40)
        Spacer(Modifier.height(48.dp))
        if (!isDebuggable()) CircularProgressIndicator(Modifier.size(26.dp), color = Accent, strokeWidth = 2.dp)
    }
}

@Composable
private fun Dots(count: Int, active: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(count) { i ->
            Box(Modifier.size(if (i == active) 9.dp else 7.dp).clip(CircleShape).background(if (i == active) Accent else Color(0xFF3A3A46)))
        }
    }
}

@Composable
fun WelcomeScreen(vm: AppVM) {
    Column(Modifier.fillMaxSize().padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.weight(1f))
        LogoMark(96.dp)
        Spacer(Modifier.height(16.dp))
        Wordmark(34)
        Spacer(Modifier.height(40.dp))
        Text("شارك حياتك مع العالم", fontSize = 26.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Spacer(Modifier.height(10.dp))
        Text("انشر الصور والفيديوهات، استكشف محتوى مميزا، وتواصل مع أصدقائك.", color = Muted, textAlign = TextAlign.Center, fontSize = 14.sp)
        Spacer(Modifier.height(26.dp))
        Dots(3, 0)
        Spacer(Modifier.weight(1f))
        PrimaryButton("ابدأ الآن") { vm.step = AuthStep.Onboarding }
        Spacer(Modifier.height(18.dp))
        Text("تخطي", color = Muted, fontWeight = FontWeight.Medium, modifier = Modifier.clickable { vm.finishOnboarding() }.padding(8.dp))
    }
}

private data class Slide(val title: String, val body: String)

@Composable
private fun Illustration(page: Int) {
    Box(Modifier.size(260.dp), contentAlignment = Alignment.Center) {
        listOf(-10f to 11, 8f to 25, 0f to 4).forEachIndexed { i, (rot, seed) ->
            Box(Modifier.size(150.dp, 190.dp).graphicsLayer { rotationZ = rot; translationX = (i - 1) * 26f }.clip(RoundedCornerShape(22.dp))) {
                GradientArt(seed + page * 3, Modifier.fillMaxSize())
            }
        }
        when (page) {
            1 -> Row(
                Modifier.align(Alignment.BottomEnd).padding(bottom = 34.dp).clip(RoundedCornerShape(14.dp)).background(accentBrush).padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) { Icon(Icons.Filled.Favorite, null, tint = Color.White, modifier = Modifier.size(14.dp)); Spacer(Modifier.width(4.dp)); Text("2.5K", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
            2 -> Box(Modifier.size(64.dp).clip(CircleShape).background(Color(0xCC000000)), contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.PlayArrow, null, tint = Color.White, modifier = Modifier.size(38.dp))
            }
        }
    }
}

@Composable
fun OnboardingScreen(vm: AppVM) {
    val slides = listOf(
        Slide("اكتشف", "محتوى مميز من الأشخاص والاهتمامات حول العالم."),
        Slide("تواصل", "تابع أصدقاءك وتفاعل مع منشوراتهم وراسلهم مباشرة."),
        Slide("أنشئ", "شارك لحظاتك عبر الصور والمقاطع والقصص."),
    )
    val pager = rememberPagerState(pageCount = { slides.size })
    val scope = rememberCoroutineScope()
    Column(Modifier.fillMaxSize().padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
            Text("تخطي", color = Muted, modifier = Modifier.clickable { vm.finishOnboarding() }.padding(8.dp))
        }
        HorizontalPager(pager, Modifier.weight(1f)) { p ->
            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Illustration(p)
                Spacer(Modifier.height(36.dp))
                Text(slides[p].title, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                Text(slides[p].body, color = Muted, textAlign = TextAlign.Center, fontSize = 15.sp, modifier = Modifier.padding(horizontal = 12.dp))
            }
        }
        Dots(slides.size, pager.currentPage)
        Spacer(Modifier.height(22.dp))
        Box(
            Modifier.size(64.dp).shadow(10.dp, CircleShape, ambientColor = Accent, spotColor = Accent).clip(CircleShape).background(accentBrush).clickable {
                if (pager.currentPage < slides.lastIndex) scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } else vm.finishOnboarding()
            }.semantics { contentDescription = "التالي" },
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = Color.White) }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun AuthTitle(title: String, sub: String) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(title, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Text(sub, color = Muted, fontSize = 14.sp, textAlign = TextAlign.Center)
    }
}

@Composable
fun LoginScreen(vm: AppVM) {
    var id by remember { mutableStateOf("") }
    var pw by remember { mutableStateOf("") }
    var err by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val ctx = LocalContext.current
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(36.dp))
        Wordmark(32)
        Spacer(Modifier.height(36.dp))
        AuthTitle("تسجيل الدخول", "سجل الدخول إلى حسابك")
        Spacer(Modifier.height(26.dp))
        AppField(id, { id = it; err = null }, "اسم المستخدم أو البريد الإلكتروني", icon = Icons.Outlined.Person)
        Spacer(Modifier.height(12.dp))
        AppField(pw, { pw = it; err = null }, "كلمة المرور", icon = Icons.Outlined.Lock, password = true)
        Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.Start) {
            Text("هل نسيت كلمة المرور؟", color = Accent, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, modifier = Modifier.clickable { vm.step = AuthStep.Forgot })
        }
        err?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp)) }
        Spacer(Modifier.height(18.dp))
        PrimaryButton("تسجيل الدخول", enabled = id.isNotBlank() && pw.isNotEmpty(), loading = busy) {
            busy = true
            scope.launch { err = vm.login(id, pw); busy = false }
        }
        Spacer(Modifier.height(24.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            HorizontalDivider(Modifier.weight(1f), color = FieldStroke); Text("  أو المتابعة باستخدام  ", color = Muted, fontSize = 12.sp); HorizontalDivider(Modifier.weight(1f), color = FieldStroke)
        }
        Spacer(Modifier.height(18.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            listOf("G", "A", "f").forEach { l ->
                Box(
                    Modifier.size(56.dp).clip(CircleShape).border(1.5.dp, Accent.copy(alpha = 0.6f), CircleShape).background(FieldBg)
                        .clickable { Toast.makeText(ctx, "الدخول عبر الحسابات الخارجية غير متاح في هذه النسخة", Toast.LENGTH_SHORT).show() },
                    contentAlignment = Alignment.Center,
                ) { Text(l, fontWeight = FontWeight.Bold, fontSize = 18.sp) }
            }
        }
        Spacer(Modifier.height(28.dp))
        Row {
            Text("ليس لديك حساب؟ ", color = Muted, fontSize = 14.sp)
            Text("إنشاء حساب", color = Accent, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, modifier = Modifier.clickable { vm.step = AuthStep.Signup })
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
fun SignupScreen(vm: AppVM) {
    var name by remember { mutableStateOf("") }
    var user by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var pw by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var err by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth().padding(top = 8.dp)) { Spacer(Modifier.weight(1f)); TopIcon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "رجوع") { vm.step = AuthStep.Login } }
        Spacer(Modifier.height(8.dp))
        AuthTitle("إنشاء حساب", "أهلا بك في karii Voi")
        Spacer(Modifier.height(24.dp))
        AppField(name, { name = it; err = null }, "الاسم الكامل", icon = Icons.Outlined.Person)
        Spacer(Modifier.height(12.dp))
        AppField(user, { user = it.lowercase(); err = null }, "اسم المستخدم", icon = Icons.Outlined.AlternateEmail)
        Spacer(Modifier.height(12.dp))
        AppField(email, { email = it; err = null }, "البريد الإلكتروني", icon = Icons.Outlined.Email, keyboard = KeyboardType.Email)
        Spacer(Modifier.height(12.dp))
        AppField(phone, { phone = it; err = null }, "رقم الهاتف (اختياري)", icon = Icons.Outlined.Phone, keyboard = KeyboardType.Phone)
        Spacer(Modifier.height(12.dp))
        AppField(pw, { pw = it; err = null }, "كلمة المرور (6 أحرف على الأقل)", icon = Icons.Outlined.Lock, password = true)
        err?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp)) }
        Spacer(Modifier.height(18.dp))
        PrimaryButton("إنشاء حساب", loading = busy, enabled = name.isNotBlank() && user.isNotBlank() && email.isNotBlank() && pw.isNotEmpty()) {
            err = when {
                name.trim().length < 2 -> "الاسم قصير جدا"
                !userRe.matches(user.trim()) -> "اسم المستخدم: 3 إلى 30 حرفا إنجليزيا أو أرقاما أو . _"
                !emailRe.matches(email.trim()) -> "صيغة البريد الإلكتروني غير صحيحة"
                pw.length < 6 -> "كلمة المرور يجب ألا تقل عن 6 أحرف"
                else -> null
            }
            if (err == null) { busy = true; scope.launch { err = vm.signup(user, email, phone, name, pw); busy = false } }
        }
        Spacer(Modifier.height(16.dp))
        Text("بإنشائك الحساب فإنك توافق على شروط الاستخدام وسياسة الخصوصية.", color = Muted, fontSize = 12.sp, textAlign = TextAlign.Center)
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
fun VerifyScreen(vm: AppVM) {
    val u = vm.pendingUser ?: return
    var code by remember { mutableStateOf("") }
    var secs by remember { mutableIntStateOf(58) }
    var err by remember { mutableStateOf(false) }
    LaunchedEffect(vm.pendingCode) { secs = 58; while (secs > 0) { delay(1000); secs-- } }
    val masked = u.email.substringBefore("@").take(2) + "****@" + u.email.substringAfter("@")
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth().padding(top = 8.dp)) { Spacer(Modifier.weight(1f)); TopIcon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "رجوع") { vm.step = AuthStep.Signup } }
        Spacer(Modifier.height(16.dp))
        AuthTitle("تحقق من حسابك", "أدخل الرمز المرسل إلى $masked")
        Spacer(Modifier.height(14.dp))
        Text(
            "لم يُربط بريد إلكتروني فعلي بهذه النسخة بعد، لذلك رمز التحقق التجريبي هو: ${vm.pendingCode}",
            Modifier.testTag("demo_code").fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Accent.copy(alpha = 0.14f)).padding(12.dp),
            fontSize = 13.sp, textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(28.dp))
        BasicTextField(
            value = code, onValueChange = { v -> code = v.filter { it.isDigit() }.take(6); err = false },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            cursorBrush = SolidColor(Color.Transparent),
            textStyle = androidx.compose.ui.text.TextStyle(color = Color.Transparent),
            decorationBox = {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    repeat(6) { i ->
                        Box(
                            Modifier.weight(1f).height(56.dp).clip(RoundedCornerShape(12.dp)).background(FieldBg)
                                .border(1.dp, if (err) Red else if (i == code.length) Accent else FieldStroke, RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center,
                        ) { Text(code.getOrNull(i)?.toString() ?: "", fontSize = 22.sp, fontWeight = FontWeight.Bold) }
                    }
                }
            },
        )
        if (err) Text("الرمز غير صحيح", color = Red, fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp))
        Spacer(Modifier.height(18.dp))
        if (secs > 0) Text("إعادة إرسال الرمز بعد 00:%02d".format(secs), color = Muted, fontSize = 13.sp)
        else Text("إعادة إرسال الرمز", color = Accent, fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable { vm.newCode() })
        Spacer(Modifier.height(24.dp))
        PrimaryButton("تحقق", enabled = code.length == 6) { if (code == vm.pendingCode) vm.step = AuthStep.Setup else err = true }
    }
}

@Composable
fun SetupScreen(vm: AppVM) {
    val u = vm.pendingUser ?: return
    val ctx = LocalContext.current
    var name by remember { mutableStateOf(u.fullName) }
    var bio by remember { mutableStateOf("") }
    var avatar by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) scope.launch { avatar = withContext(Dispatchers.IO) { Media.import(ctx, uri) } }
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(36.dp))
        AuthTitle("إعداد الملف الشخصي", "أضف صورة وبعض المعلومات عنك")
        Spacer(Modifier.height(26.dp))
        Box(contentAlignment = Alignment.BottomEnd) {
            Avatar(u.copy(avatar = avatar), 104.dp, onClick = { pick.launch("image/*") })
            Box(Modifier.size(32.dp).clip(CircleShape).background(accentBrush).border(2.dp, MaterialTheme.colorScheme.background, CircleShape), contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.Add, null, tint = Color.White, modifier = Modifier.size(18.dp))
            }
        }
        Spacer(Modifier.height(24.dp))
        AppField(name, { name = it }, "الاسم الظاهر", icon = Icons.Outlined.Person)
        Spacer(Modifier.height(12.dp))
        AppField(bio, { bio = it.take(150) }, "نبذة عنك (اختياري)", singleLine = false, minLines = 3)
        Spacer(Modifier.height(22.dp))
        PrimaryButton("متابعة", enabled = name.isNotBlank()) { vm.finishSetup(name, bio, avatar) }
        Spacer(Modifier.height(12.dp))
        Text("تخطي", color = Muted, modifier = Modifier.clickable { vm.finishSetup("", "", null) }.padding(8.dp))
    }
}

@Composable
fun ForgotScreen(vm: AppVM) {
    var user by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var pw by remember { mutableStateOf("") }
    var msg by remember { mutableStateOf<String?>(null) }
    var ok by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth().padding(top = 8.dp)) { Spacer(Modifier.weight(1f)); TopIcon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "رجوع") { vm.step = AuthStep.Login } }
        Spacer(Modifier.height(20.dp))
        AuthTitle("استعادة الحساب", "أدخل اسم المستخدم والبريد المسجل ثم اختر كلمة مرور جديدة.")
        Spacer(Modifier.height(24.dp))
        AppField(user, { user = it.lowercase(); msg = null }, "اسم المستخدم", icon = Icons.Outlined.Person)
        Spacer(Modifier.height(12.dp))
        AppField(email, { email = it; msg = null }, "البريد الإلكتروني", icon = Icons.Outlined.Email, keyboard = KeyboardType.Email)
        Spacer(Modifier.height(12.dp))
        AppField(pw, { pw = it; msg = null }, "كلمة المرور الجديدة", icon = Icons.Outlined.Lock, password = true)
        msg?.let { Text(it, color = if (ok) Accent else MaterialTheme.colorScheme.error, fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp)) }
        Spacer(Modifier.height(18.dp))
        PrimaryButton("إعادة تعيين كلمة المرور", enabled = user.isNotBlank() && email.isNotBlank() && pw.length >= 6) {
            scope.launch {
                val e = vm.reset(user, email, pw)
                ok = e == null
                msg = e ?: "تم تغيير كلمة المرور. يمكنك تسجيل الدخول الآن."
            }
        }
    }
}
