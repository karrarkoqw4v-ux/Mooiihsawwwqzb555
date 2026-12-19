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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext

private enum class Step { EMAIL, CODE, NEWPASS }

/** نسيت كلمة السر: ثلاث نوافذ (بريد، رمز بلوحة التطبيق، كلمة سر جديدة) ثم دخول مباشر. */
@Composable
fun ForgotFlow(onBack: () -> Unit, onAuthed: () -> Unit, startAt: Int = 0, startEmail: String = "") {
    val ctx = LocalContext.current
    var step by remember { mutableStateOf(Step.values()[startAt]) }
    var email by remember { mutableStateOf(startEmail) }
    var code by remember { mutableStateOf(if (startAt == 1) "4819" else "") }
    var pass by remember { mutableStateOf("") }
    var pass2 by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    fun back() { error = null; when (step) { Step.EMAIL -> onBack(); Step.CODE -> { step = Step.EMAIL; code = "" }; Step.NEWPASS -> { step = Step.CODE; code = "" } } }
    BackHandler { back() }

    Box(Modifier.fillMaxSize()) {
        LightBackground()
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding().padding(horizontal = 20.dp)) {
            Box(Modifier.padding(top = 10.dp).size(44.dp).pressable { back() }.glass(CircleShape, dark = false), contentAlignment = Alignment.Center) {
                Text("›", fontFamily = Plex, fontSize = 26.sp, color = Color(0xFF111111))
            }
            Text(when (step) { Step.EMAIL -> "نسيت كلمة السر؟"; Step.CODE -> "أدخل الرمز"; Step.NEWPASS -> "كلمة سر جديدة" },
                fontFamily = Plex, fontWeight = FontWeight.SemiBold, fontSize = 36.sp, color = Color(0xFF111111), modifier = Modifier.padding(top = 28.dp))
            Text(when (step) { Step.EMAIL -> "اكتب بريدك الإلكتروني وراح نرسل لك رمز تحقق مكوّن من 6 أرقام"; Step.CODE -> "أرسلنا رمز من 6 أرقام إلى\n$email"; Step.NEWPASS -> "اختر كلمة سر قوية لحسابك" },
                fontFamily = Plex, fontSize = 16.sp, lineHeight = 28.sp, color = Color(0xFF555555), modifier = Modifier.padding(top = 8.dp, bottom = 22.dp))

            when (step) {
                Step.EMAIL -> Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(Color.White)) {
                    FormRow("البريد", email, { email = it }, "name@example.com", keyboard = KeyboardType.Email, last = true)
                }
                Step.CODE -> CodeBoxes(code)
                Step.NEWPASS -> {
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(Color.White)) {
                        FormRow("الجديدة", pass, { pass = it }, "••••••••", password = true)
                        FormRow("التأكيد", pass2, { pass2 = it }, "أعد كتابتها", password = true, last = true)
                    }
                    Rules(pass, pass2)
                }
            }
            error?.let { Text(it, color = C.Danger, fontFamily = Plex, fontSize = 15.sp, lineHeight = 24.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 14.dp)) }
            Spacer(Modifier.weight(1f))

            if (step == Step.CODE) {
                // ينتقل مباشرة للنافذة التالية عند اكتمال 6 أرقام
                Keypad(dark = false, onDigit = { d -> if (code.length < 6) { code += d; if (code.length == 6) { step = Step.NEWPASS; error = null } } }, onDelete = { code = code.dropLast(1) })
            } else {
                Box(Modifier.fillMaxWidth().height(56.dp).pressable {
                    if (step == Step.EMAIL) {
                        error = if (!UserStore.validEmail(email)) "البريد الإلكتروني غير صحيح" else CodeSender.send(email)
                        if (error == null) { step = Step.CODE; code = "" }
                    } else {
                        error = UserStore.resetPassword(ctx, email, pass, pass2)
                        if (error == null) onAuthed()
                    }
                }.primaryFill(RoundedCornerShape(28.dp)), contentAlignment = Alignment.Center) {
                    Text(if (step == Step.EMAIL) "إرسال الرمز" else "حفظ وتسجيل الدخول", color = Color.White, fontFamily = Plex, fontWeight = FontWeight.Medium, fontSize = 17.sp)
                }
                if (step == Step.EMAIL) Text("تذكرتها؟ العودة لتسجيل الدخول", color = C.Link, fontFamily = Plex, fontSize = 15.sp, textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().pressable { onBack() }.padding(vertical = 16.dp))
                else Spacer(Modifier.height(18.dp))
            }
        }
    }
}

@Composable
private fun Rules(p: String, p2: String) {
    val ok = listOf("8 أحرف أو أكثر" to (p.length >= 8), "حرف كبير وحرف صغير" to (p.any { it.isUpperCase() } && p.any { it.isLowerCase() }),
        "رقم واحد على الأقل" to p.any { it.isDigit() }, "الكلمتان متطابقتان" to (p.isNotEmpty() && p == p2))
    val score = ok.count { it.second }
    Row(Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(4) { i -> Box(Modifier.weight(1f).height(4.dp).clip(RoundedCornerShape(2.dp)).background(if (i < score) C.Green else Color(0x33000000))) }
    }
    Column(Modifier.padding(top = 12.dp, start = 4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        ok.forEach { (t, v) -> Text((if (v) "✓ " else "○ ") + t, fontFamily = Plex, fontSize = 15.sp, color = if (v) C.Green else Color(0xFF777777)) }
    }
}
