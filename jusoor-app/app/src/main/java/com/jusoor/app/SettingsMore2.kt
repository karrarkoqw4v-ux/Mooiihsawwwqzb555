package com.jusoor.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

@Composable
fun LangScreen() {
    Column(Modifier.fillMaxSize()) {
        TopBar("اللغة والترجمات")
        Column(Modifier.padding(16.dp)) { T("اللغة الحالية", 13.sp, 400, pal.m); LangButton() ; T("تُترجم نصوص التطبيق تلقائياً وتُحفظ على جهازك.", 12.5.sp, 400, pal.m, Modifier.padding(top = 8.dp)) }
    }
}

@Composable
fun EditNameScreen() {
    val a = Store.m()
    var name by remember { mutableStateOf(a.name) }
    var bio by remember { mutableStateOf(a.bio) }
    var link by remember { mutableStateOf(a.link) }
    Column(Modifier.fillMaxSize().imePadding()) {
        TopBar("تعديل الاسم والتفاصيل")
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Field(name, { name = it }, "الاسم", "user")
            Field(bio, { bio = it }, "النبذة", singleLine = false, minLines = 3)
            Field(link, { link = it }, "رابط", "link", ltr = true)
            PbgPicker()
            Btn("حفظ", { a.name = name.ifBlank { a.name }; a.bio = bio; a.link = link; Store.save(); Store.scope.launch { Cloud.saveProfile(a) }; Store.toast("تم الحفظ"); Store.back() }, Modifier.fillMaxWidth(), "b")
        }
    }
}
