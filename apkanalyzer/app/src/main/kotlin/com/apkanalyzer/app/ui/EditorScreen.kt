package com.apkanalyzer.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun EditorScreen(vm: AppModel, onBack: () -> Unit) {
    var text by remember(vm.openPath) { mutableStateOf(vm.openText) }
    Column(Modifier.fillMaxSize().background(C.bg).padding(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("←", color = C.text, fontSize = 20.sp, modifier = Modifier.clickable(onClick = onBack).padding(8.dp))
            Spacer(Modifier.width(4.dp))
            Text(vm.openPath ?: "", color = C.text, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            Button(onClick = { vm.saveOpenFile(text) }, colors = ButtonDefaults.buttonColors(containerColor = C.red)) {
                Text(t("حفظ", "Save"), fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
            textStyle = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 12.sp, color = C.text),
            colors = TextFieldDefaults.colors(focusedContainerColor = C.card2, unfocusedContainerColor = C.card2),
        )
        vm.toast?.let { Dim(it) }
    }
}
