package com.jarvis.assistant.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jarvis.assistant.ui.chat.ChatViewModel
import com.jarvis.assistant.ui.theme.JarvisCyan
import com.jarvis.assistant.ui.theme.JarvisDark
import com.jarvis.assistant.ui.theme.JarvisMuted
import com.jarvis.assistant.ui.theme.JarvisSurface
import com.jarvis.assistant.ui.theme.JarvisText

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: ChatViewModel,
    onBack: () -> Unit
) {
    var serverUrl by remember { mutableStateOf(viewModel.getServerUrl()) }
    val state by viewModel.state.collectAsState()

    Scaffold(
        containerColor = JarvisDark,
        topBar = {
            TopAppBar(
                title = { Text("Configurações", color = JarvisCyan, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Voltar", tint = JarvisCyan)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = JarvisSurface)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(16.dp)
        ) {
            Text("URL do servidor", color = JarvisText, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = serverUrl,
                onValueChange = { serverUrl = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = JarvisCyan,
                    unfocusedBorderColor = JarvisMuted,
                    focusedTextColor = JarvisText,
                    unfocusedTextColor = JarvisText,
                    cursorColor = JarvisCyan
                )
            )
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = { viewModel.setServerUrl(serverUrl) },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = JarvisCyan, contentColor = JarvisDark)
            ) {
                Text("Salvar URL", fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(24.dp))
            OutlinedButton(
                onClick = { viewModel.testHealth() },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = JarvisCyan)
            ) {
                Text("Testar conexão")
            }
            Spacer(Modifier.height(16.dp))
            Text("Status: ${state.serverStatus}", color = JarvisMuted, fontSize = 13.sp)
            Spacer(Modifier.height(24.dp))
            OutlinedButton(
                onClick = { viewModel.clearHistory() },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = JarvisMuted)
            ) {
                Text("Apagar histórico")
            }
        }
    }
}
