package com.viberoom.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController

@Composable
fun ProfileScreen(nav: NavHostController) {
    val user = AppStore.currentUser
    var groupName by remember { mutableStateOf("") }
    var convertAmount by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var turkish by remember { mutableStateOf(true) }
    val groups = remember { mutableStateListOf<String>() }

    LaunchedEffect(Unit) {
        AppStore.session?.let { session ->
            Thread {
                val wallet = ApiClient.wallet(session)
                val groupResult = ApiClient.groups(session)
                android.os.Handler(android.os.Looper.getMainLooper()).post {
                    wallet.onSuccess { AppStore.currentUser = it }
                    groupResult.onSuccess { items ->
                        groups.clear()
                        groups.addAll(items)
                    }
                }
            }.start()
        }
    }

    Column(
        Modifier.fillMaxSize().background(Color(0xFF0B0B12)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Text(if (turkish) "Profil" else "Profile", fontSize = 25.sp, fontWeight = FontWeight.Bold)
            TextButton(onClick = { nav.popBackStack() }) { Text(if (turkish) "← Geri" else "← Back") }
        }
        Card(
            Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF171722)),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(user?.name ?: "Kullanıcı", fontSize = 21.sp, fontWeight = FontWeight.Bold)
                Text("Jeton: ${AppStore.currentUser?.tokens ?: 0}", color = Color(0xFFD8CAFF))
                Text("Elmas: ${AppStore.currentUser?.diamonds ?: 0}", color = Color(0xFF76D7C4))
            }
        }

        OutlinedTextField(
            value = convertAmount,
            onValueChange = { convertAmount = it.filter(Char::isDigit) },
            label = { Text(if (turkish) "Elmas dönüştür" else "Convert diamonds") },
            modifier = Modifier.fillMaxWidth()
        )
        Button(
            onClick = {
                val amount = convertAmount.toIntOrNull() ?: 0
                val session = AppStore.session
                if (amount > 0 && session != null) {
                    Thread {
                        val result = ApiClient.convertDiamonds(session, amount)
                        android.os.Handler(android.os.Looper.getMainLooper()).post {
                            result.fold(
                                onSuccess = {
                                    AppStore.currentUser = it
                                    convertAmount = ""
                                    message = "Elmaslar jetona dönüştürüldü"
                                },
                                onFailure = { message = it.message ?: "Dönüştürülemedi" }
                            )
                        }
                    }.start()
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Elması 1:1 Jetona Çevir") }

        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Text(if (turkish) "Türkçe" else "English")
            Switch(checked = turkish, onCheckedChange = { turkish = it })
        }

        OutlinedTextField(
            value = groupName,
            onValueChange = { groupName = it },
            label = { Text(if (turkish) "Yeni grup adı" else "New group name") },
            modifier = Modifier.fillMaxWidth()
        )
        Button(
            onClick = {
                val session = AppStore.session ?: return@Button
                Thread {
                    val result = ApiClient.createGroup(session, groupName.trim())
                    android.os.Handler(android.os.Looper.getMainLooper()).post {
                        result.fold(
                            onSuccess = {
                                groups.add(it)
                                groupName = ""
                                message = "Grup oluşturuldu"
                            },
                            onFailure = { message = it.message ?: "Grup oluşturulamadı" }
                        )
                    }
                }.start()
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text(if (turkish) "Grup Oluştur" else "Create Group") }

        Text(if (turkish) "Gruplarım" else "My Groups", fontWeight = FontWeight.Bold)
        groups.forEach { Text("• $it") }
        if (message.isNotBlank()) Text(message, color = Color(0xFFD8CAFF))

        Spacer(Modifier.weight(1f))
        OutlinedButton(
            onClick = {
                AppStore.session = null
                AppStore.currentUser = null
                nav.navigate("login") {
                    popUpTo("login") { inclusive = true }
                }
            },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFFF8A9A))
        ) { Text(if (turkish) "Çıkış Yap" else "Log Out") }
    }
}
