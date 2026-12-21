package com.jusoor.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun SocialSetupScreen() {
    val p = Store.pendingSocial
    var name by remember { mutableStateOf(p?.second ?: "") }
    var handle by remember { mutableStateOf((p?.first ?: "").substringBefore("@").lowercase().replace(Regex("[^a-z0-9._]"), "").take(20)) }
    var err by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    AuthBackdrop {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding().verticalScroll(rememberScrollState()).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(40.dp))
            AnimTitle(40)
            Spacer(Modifier.height(24.dp))
            Avatar(if ((p?.third ?: "").isNotEmpty()) p!!.third else "none", 96.dp)
            Spacer(Modifier.height(8.dp)); T(p?.first ?: "", 13.sp, 400, pal.m, tr = false)
            Spacer(Modifier.height(20.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Field(name, { name = it; err = null }, "الاسم", "user")
                Field(handle, { handle = it.lowercase(); err = null }, "اسم المستخدم", "at", ltr = true)
                err?.let { T(it, 13.sp, 600, pal.red) }
                Btn(if (busy) "جارٍ الإنشاء..." else "متابعة", { if (!busy && name.isNotBlank()) { busy = true; Store.socialFinish(name, handle) { r -> busy = false; err = r } } }, Modifier.fillMaxWidth(), "b")
            }
        }
    }
}
