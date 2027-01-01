package com.jarvis.assistant.ui.chat

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jarvis.assistant.domain.model.Message
import com.jarvis.assistant.ui.common.CopyButton
import com.jarvis.assistant.ui.common.MarkdownText
import com.jarvis.assistant.ui.theme.*
import com.jarvis.assistant.wifi.WifiScanner

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    viewModel: ChatViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.state.collectAsState()
    var input by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val context = LocalContext.current

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        viewModel.handleWifiScan()
    }

    LaunchedEffect(state.messages.size) {
        if (state.messages.isNotEmpty()) {
            listState.animateScrollToItem(state.messages.size - 1)
        }
    }

    LaunchedEffect(state.error) {
        if (state.error?.contains("Permissão de Wi-Fi") == true) {
            val missing = WifiScanner.missingPermissions(context)
            if (missing.isNotEmpty()) {
                permissionLauncher.launch(missing)
            }
        }
    }

    Scaffold(
        containerColor = JarvisDark,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("JARVIS", color = JarvisCyan, fontWeight = FontWeight.Bold)
                        Text("Sistema online", color = JarvisMuted, fontSize = 11.sp)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Voltar", tint = JarvisCyan)
                    }
                },
                actions = {
                    val lastAssistant = state.messages.lastOrNull { it.role == "assistant" }
                    if (lastAssistant != null) {
                        IconButton(onClick = {
                            val cm = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                            cm.setPrimaryClip(android.content.ClipData.newPlainText("JARVIS", lastAssistant.content))
                        }) {
                            Icon(
                                Icons.Default.ContentCopy,
                                contentDescription = "Copiar última resposta",
                                tint = JarvisCyan
                            )
                        }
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
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 12.dp)
            ) {
                items(state.messages, key = { it.id }) { msg ->
                    MessageBubble(msg)
                }
                if (state.isSending) {
                    item { TypingIndicator() }
                }
            }

            state.error?.let { err ->
                if (!err.contains("Permissão de Wi-Fi")) {
                    Text(
                        text = err,
                        color = Color(0xFFFF6B6B),
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(JarvisSurface)
                    .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    placeholder = { Text("Digite uma mensagem...", color = JarvisMuted) },
                    modifier = Modifier.weight(1f),
                    maxLines = 4,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = JarvisCyan,
                        unfocusedBorderColor = JarvisMuted,
                        focusedTextColor = JarvisText,
                        unfocusedTextColor = JarvisText,
                        cursorColor = JarvisCyan
                    )
                )
                Spacer(Modifier.width(8.dp))
                IconButton(
                    onClick = {
                        if (input.isNotBlank()) {
                            viewModel.sendMessage(input.trim())
                            input = ""
                        }
                    },
                    enabled = !state.isSending && input.isNotBlank(),
                    modifier = Modifier
                        .background(JarvisCyan, RoundedCornerShape(50))
                        .size(48.dp)
                ) {
                    Icon(Icons.Default.Send, contentDescription = "Enviar", tint = JarvisDark)
                }
            }
        }
    }
}

@Composable
private fun MessageBubble(msg: Message) {
    val isUser = msg.role == "user"
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 280.dp)
                .background(
                    color = if (isUser) JarvisCyan else JarvisSurfaceLight,
                    shape = RoundedCornerShape(
                        topStart = 16.dp,
                        topEnd = 16.dp,
                        bottomStart = if (isUser) 16.dp else 4.dp,
                        bottomEnd = if (isUser) 4.dp else 16.dp
                    )
                )
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            MarkdownText(
                text = msg.content,
                color = if (isUser) JarvisDark else JarvisText,
                fontSize = 15.sp,
                boldColor = if (isUser) JarvisDark else JarvisCyan
            )
        }
        if (!isUser) {
            Spacer(Modifier.height(2.dp))
            CopyButton(textToCopy = msg.content)
        }
    }
}

@Composable
private fun TypingIndicator() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Start
    ) {
        Box(
            modifier = Modifier
                .background(JarvisSurfaceLight, RoundedCornerShape(16.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Text("JARVIS está processando...", color = JarvisCyan, fontSize = 14.sp)
        }
    }
}
