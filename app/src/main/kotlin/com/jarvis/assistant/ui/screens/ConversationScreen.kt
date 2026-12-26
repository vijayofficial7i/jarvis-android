package com.jarvis.assistant.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.jarvis.assistant.core.domain.model.*
import com.jarvis.assistant.ui.components.StatusBadgeChip
import com.jarvis.assistant.ui.theme.JarvisColors
import com.jarvis.assistant.ui.viewmodel.JarvisUiState

@Composable
fun ConversationScreen(
    state: JarvisUiState,
    onSendMessage: (String) -> Unit,
    onResolveConfirmation: (messageId: String, approved: Boolean) -> Unit,
    onClearChat: () -> Unit,
    onModeChange: (BrainMode) -> Unit
) {
    var input by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(state.messages.size) {
        if (state.messages.isNotEmpty()) {
            listState.animateScrollToItem(state.messages.size - 1)
        }
    }

    val quickPrompts = listOf(
        "आज की तारीख बताओ",
        "Device status",
        "15 minute baad pani peene ka reminder lagao",
        "Note save karo: Phase 1 checklist",
        "Internet बंद है, मेरे notes दिखाओ",
        "245 * 18",
        "Open YouTube"
    )

    Column(modifier = Modifier.fillMaxSize()) {
        // Top Header Bar
        Surface(
            color = JarvisColors.SurfaceNavy,
            border = BorderStroke(1.dp, JarvisColors.BorderCyan)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("J.A.R.V.I.S. CHANNEL", style = MaterialTheme.typography.titleMedium, color = JarvisColors.CyanGlow)
                    Text(
                        state.capability.activeBrainHeadline,
                        style = MaterialTheme.typography.labelSmall,
                        color = JarvisColors.TextMuted
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AssistChip(
                        onClick = {
                            val next = when (state.capability.activeMode) {
                                BrainMode.AUTO -> BrainMode.ONLINE_ONLY
                                BrainMode.ONLINE_ONLY -> BrainMode.OFFLINE_ONLY
                                BrainMode.OFFLINE_ONLY -> BrainMode.AUTO
                            }
                            onModeChange(next)
                        },
                        label = { Text(state.capability.activeMode.name) }
                    )
                    IconButton(onClick = onClearChat) {
                        Icon(Icons.Outlined.DeleteSweep, contentDescription = "Clear conversation", tint = JarvisColors.TextMuted)
                    }
                }
            }
        }

        // Messages
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(vertical = 12.dp)
        ) {
            if (state.messages.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = JarvisColors.CardNavy,
                        border = BorderStroke(1.dp, JarvisColors.BorderCyan),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("Ready for Commands", style = MaterialTheme.typography.titleMedium, color = JarvisColors.CyanGlow)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "Ask in Hindi, English, or Hinglish. Offline rule commands run instantly even without internet; Online AI answers when configured in AI Models.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = JarvisColors.TextMuted
                            )
                        }
                    }
                }
            }

            items(state.messages, key = { it.id }) { msg ->
                ChatBubble(
                    message = msg,
                    onApprove = { onResolveConfirmation(msg.id, true) },
                    onDeny = { onResolveConfirmation(msg.id, false) }
                )
            }

            if (state.isThinking) {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(8.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Text("Processing via Dual-Brain Router...", style = MaterialTheme.typography.bodySmall, color = JarvisColors.CyanGlow)
                    }
                }
            }
        }

        // Suggestion Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            quickPrompts.forEach { sample ->
                SuggestionChip(
                    onClick = { onSendMessage(sample) },
                    label = { Text(sample, maxLines = 1) }
                )
            }
        }

        // Input Composer
        Surface(
            color = JarvisColors.SurfaceNavy,
            border = BorderStroke(1.dp, JarvisColors.BorderCyan)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    placeholder = { Text("Hindi, English, or Hinglish...") },
                    maxLines = 4,
                    modifier = Modifier.weight(1f)
                )
                FilledIconButton(
                    onClick = {
                        val toSend = input
                        input = ""
                        onSendMessage(toSend)
                    },
                    enabled = input.isNotBlank() && !state.isThinking
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send message")
                }
            }
        }
    }
}

@Composable
private fun ChatBubble(
    message: ChatMessage,
    onApprove: () -> Unit,
    onDeny: () -> Unit
) {
    val isUser = message.role == MessageRole.USER
    val align = if (isUser) Alignment.End else Alignment.Start
    val containerColor = if (isUser) JarvisColors.ElectricBlue.copy(alpha = 0.25f) else JarvisColors.CardNavy
    val borderColor = when {
        isUser -> JarvisColors.ElectricBlue
        message.errorKind != AiErrorKind.NONE -> JarvisColors.RoseAlert
        else -> JarvisColors.BorderCyan
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = align
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = containerColor,
            border = BorderStroke(1.dp, borderColor),
            modifier = Modifier.widthIn(max = 340.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (!isUser) {
                    val badgeText = buildString {
                        append(message.source.badgeLabel)
                        message.providerLabel?.let { append(" • $it") }
                        message.modelLabel?.let { append(" ($it)") }
                    }
                    val badgeColor = when (message.source) {
                        ResponseSource.ONLINE_AI -> JarvisColors.EmeraldOk
                        ResponseSource.OFFLINE_LLM -> JarvisColors.CyanGlow
                        ResponseSource.RULE_ENGINE -> JarvisColors.SkyAccent
                        ResponseSource.SYSTEM_STATUS -> JarvisColors.AmberWarn
                    }
                    StatusBadgeChip(label = badgeText, accent = badgeColor)
                }

                Text(
                    text = message.content,
                    style = MaterialTheme.typography.bodyMedium,
                    color = JarvisColors.TextPrimary
                )

                message.pendingConfirmation?.let { conf ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = JarvisColors.CardElevated,
                        border = BorderStroke(1.dp, JarvisColors.AmberWarn)
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(conf.humanTitle, style = MaterialTheme.typography.titleSmall, color = JarvisColors.AmberWarn)
                            Text(conf.humanDetail, style = MaterialTheme.typography.bodySmall)
                            Text(conf.riskReason, style = MaterialTheme.typography.labelSmall, color = JarvisColors.TextMuted)
                            if (!conf.resolved) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(onClick = onApprove) { Text("Confirm") }
                                    OutlinedButton(onClick = onDeny) { Text("Cancel") }
                                }
                            } else {
                                Text(
                                    text = if (conf.approved == true) "Approved by user" else "Canceled by user",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = JarvisColors.TextMuted
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
