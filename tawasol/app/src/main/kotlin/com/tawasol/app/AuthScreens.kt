package com.tawasol.app

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

enum class AuthStep { LOGIN, SIGNUP, RECOVERY }

@Composable
internal fun LightPage(title: String, subtitle: String, onBack: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    BackHandler { onBack() }
    Box(Modifier.fillMaxSize()) {
        LightBackground()
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding().padding(horizontal = 20.dp)) {
            Box(Modifier.padding(top = 10.dp).size(44.dp).pressable { onBack() }.glass(CircleShape, dark = false), contentAlignment = Alignment.Center) {
                Text("›", fontFamily = Plex, fontSize = 26.sp, color = Color(0xFF111111))
            }
            Text(title, fontFamily = Plex, fontWeight = FontWeight.SemiBold, fontSize = 36.sp, color = Color(0xFF111111), modifier = Modifier.padding(top = 28.dp))
            Text(subtitle, fontFamily = Plex, fontSize = 16.sp, lineHeight = 28.sp, color = Color(0xFF555555), modifier = Modifier.padding(top = 8.dp, bottom = 22.dp))
            content()
        }
    }
}

@Composable
internal fun BottomPrimary(label: String, onClick: () -> Unit) {
    Box(Modifier.fillMaxWidth().height(56.dp).pressable(onClick = onClick).primaryFill(RoundedCornerShape(28.dp)), contentAlignment = Alignment.Center) {
        Text(label, color = Color.White, fontFamily = Plex, fontWeight = FontWeight.Medium, fontSize = 17.sp)
    }
}

@Composable
internal fun LinkText(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) =
    Text(text, color = C.Link, fontFamily = Plex, fontSize = 15.sp, textAlign = TextAlign.Center, modifier = modifier.pressable(onClick = onClick).padding(vertical = 14.dp))

@Composable
internal fun ErrorText(e: String?) { e?.let { Text(it, color = C.Danger, fontFamily = Plex, fontSize = 15.sp, lineHeight = 24.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 14.dp)) } }

/** البريد + كلمة السر؛ إن لم يكن عنده حساب: إنشاء حساب ثم استرداد اختياري. */
@Composable
fun AuthFlow(start: AuthStep, onBack: () -> Unit, onForgot: () -> Unit, onAuthed: () -> Unit) {
    val ctx = LocalContext.current
    var step by remember { mutableStateOf(start) }
    var username by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }
    var pass2 by remember { mutableStateOf("") }
    var recEmail by remember { mutableStateOf(true) }
    var rec by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    fun go(s: AuthStep) { error = null; step = s }

    when (step) {
        AuthStep.LOGIN -> LightPage("تسجيل الدخول", "اكتب بريدك الإلكتروني وكلمة السر", onBack) {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(Color.White)) {
                FormRow("البريد", email, { email = it }, "name@example.com", keyboard = KeyboardType.Email)
                FormRow("كلمة السر", pass, { pass = it }, "••••••••", password = true, last = true)
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("نسيت كلمة السر؟", color = C.Link, fontFamily = Plex, fontSize = 15.sp, modifier = Modifier.pressable { onForgot() })
                Text("ما عندي حساب", color = C.Link, fontFamily = Plex, fontSize = 15.sp, modifier = Modifier.pressable { go(AuthStep.SIGNUP) })
            }
            ErrorText(error)
            Spacer(Modifier.weight(1f))
            BottomPrimary("دخول") { error = UserStore.logIn(ctx, email, pass); if (error == null) onAuthed() }
            Spacer(Modifier.height(18.dp))
        }
        AuthStep.SIGNUP -> LightPage("إنشاء حساب", "اختر اسم مستخدم وبريداً وكلمة سر", { go(AuthStep.LOGIN) }) {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(Color.White)) {
                FormRow("المستخدم", username, { username = it }, "اسم المستخدم")
                FormRow("البريد", email, { email = it }, "name@example.com", keyboard = KeyboardType.Email)
                FormRow("كلمة السر", pass, { pass = it }, "8 أحرف على الأقل", password = true)
                FormRow("التأكيد", pass2, { pass2 = it }, "أعد كتابتها", password = true, last = true)
            }
            ErrorText(error)
            Spacer(Modifier.weight(1f))
            BottomPrimary("إنشاء الحساب") { error = UserStore.signUp(ctx, username, email, pass, pass2); if (error == null) go(AuthStep.RECOVERY) }
            LinkText("عندي حساب؟ تسجيل الدخول", Modifier.fillMaxWidth()) { go(AuthStep.LOGIN) }
        }
        AuthStep.RECOVERY -> LightPage("حماية الحساب", "أضف بريداً أو رقماً للاسترداد إن نسيت كلمة السر. الخطوة اختيارية ويمكنك تخطيها.", { onAuthed() }) {
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color(0x1A000000)).padding(3.dp)) {
                listOf(true to "بريد استرداد", false to "رقم استرداد").forEach { (isE, t) ->
                    Box(Modifier.weight(1f).height(38.dp).clip(RoundedCornerShape(13.dp)).background(if (recEmail == isE) Color.White else Color.Transparent).pressable { recEmail = isE; rec = ""; error = null }, contentAlignment = Alignment.Center) {
                        Text(t, fontFamily = Plex, fontWeight = FontWeight.Medium, fontSize = 15.sp, color = Color(0xFF111111))
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(Color.White)) {
                if (recEmail) FormRow("البريد", rec, { rec = it }, "recovery@example.com", keyboard = KeyboardType.Email, last = true)
                else FormRow("الرقم", rec, { rec = it }, "07xxxxxxxxx", keyboard = KeyboardType.Phone, last = true)
            }
            ErrorText(error)
            Spacer(Modifier.weight(1f))
            BottomPrimary("حفظ والمتابعة") { error = UserStore.setRecovery(ctx, recEmail, rec); if (error == null) onAuthed() }
            LinkText("تخطي", Modifier.fillMaxWidth()) { onAuthed() }
        }
    }
}
