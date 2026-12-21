package com.jusoor.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

@Composable
fun ChangePasswordScreen() {
    var o by remember { mutableStateOf("") }; var n by remember { mutableStateOf("") }; var n2 by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }; var err by remember { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxSize()) {
        TopBar("تغيير كلمة السر")
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Field(o, { o = it; err = null }, "كلمة السر الحالية", password = true, ltr = true)
            T("نسيت كلمة السر؟", 13.sp, 600, Color(0xFF6AB6F5), Modifier.tap { Store.toast("استعادة كلمة السر بالبريد غير متاحة حالياً") })
            Field(n, { n = it; err = null }, "كلمة السر الجديدة", password = true, ltr = true)
            Field(n2, { n2 = it; err = null }, "تأكيد كلمة السر الجديدة", password = true, ltr = true)
            err?.let { T(it, 13.sp, 600, pal.red) }
            Btn(if (busy) "جارٍ الحفظ..." else "حفظ", {
                if (n != n2) err = "كلمتا السر غير متطابقتين" else if (!busy) { busy = true; Store.scope.launch { val e = Cloud.changePassword(o, n); busy = false; if (e != null) err = e else { Store.toast("تم تغيير كلمة السر"); Store.back() } } }
            }, Modifier.fillMaxWidth(), "b")
        }
    }
}

@Composable
fun ChangeEmailScreen() {
    var pw by remember { mutableStateOf("") }; var e by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }; var err by remember { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxSize()) {
        TopBar("تغيير البريد الإلكتروني")
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            T("البريد الحالي: ${Store.m().email}", 13.sp, 400, pal.m, tr = false)
            Field(pw, { pw = it; err = null }, "كلمة السر", password = true, ltr = true)
            T("نسيت كلمة السر؟", 13.sp, 600, Color(0xFF6AB6F5), Modifier.tap { Store.toast("استعادة كلمة السر بالبريد غير متاحة حالياً") })
            Field(e, { e = it; err = null }, "البريد الإلكتروني الجديد", ltr = true, keyboard = androidx.compose.ui.text.input.KeyboardType.Email)
            err?.let { T(it, 13.sp, 600, pal.red) }
            Btn(if (busy) "جارٍ الحفظ..." else "حفظ", { if (!busy) { busy = true; Store.scope.launch { val r = Cloud.changeEmail(pw, e); busy = false; if (r != null) err = r else { Store.toast("تم تغيير البريد"); Store.back() } } } }, Modifier.fillMaxWidth(), "b")
        }
    }
}
