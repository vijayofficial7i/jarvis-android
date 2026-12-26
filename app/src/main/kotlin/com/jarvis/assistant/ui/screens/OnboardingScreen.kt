package com.jarvis.assistant.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.jarvis.assistant.core.domain.model.BrainMode
import com.jarvis.assistant.core.domain.model.LanguagePreference
import com.jarvis.assistant.ui.components.HudPanelCard
import com.jarvis.assistant.ui.components.JarvisCoreOrb
import com.jarvis.assistant.ui.components.StatusBadgeChip
import com.jarvis.assistant.ui.theme.JarvisColors

@Composable
fun OnboardingScreen(
    onComplete: (assistantName: String, language: LanguagePreference) -> Unit
) {
    var assistantName by remember { mutableStateOf("J.A.R.V.I.S.") }
    var selectedLang by remember { mutableStateOf(LanguagePreference.AUTO) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Spacer(Modifier.height(12.dp))
        JarvisCoreOrb(
            isThinking = false,
            isOnline = true,
            brainMode = BrainMode.AUTO,
            assistantName = assistantName,
            size = 148.dp
        )
        Text(
            text = "INITIALIZE J.A.R.V.I.S.",
            style = MaterialTheme.typography.headlineLarge,
            color = JarvisColors.CyanGlow
        )
        Text(
            text = "Personal Dual-Brain Android Assistant • ₹0 Architecture",
            style = MaterialTheme.typography.bodyMedium,
            color = JarvisColors.TextMuted
        )

        HudPanelCard(highlightBorder = true) {
            Text("1. Dual-Brain Transparency", style = MaterialTheme.typography.titleMedium, color = JarvisColors.CyanGlow)
            Spacer(Modifier.height(6.dp))
            Text(
                "• Offline Rule Engine: Date/time, calculations, telemetry, notes, reminders, memory, and app launch work offline right now.\n" +
                    "• Online AI (Optional): Add your own free-tier Gemini, Groq, OpenRouter, or self-hosted key in AI Models.\n" +
                    "• Offline Neural LLM (Phase 3): Architecture ready for downloadable GGUF / LiteRT-LM models.",
                style = MaterialTheme.typography.bodyMedium
            )
        }

        HudPanelCard {
            Text("2. Privacy & Infinix XOS Readiness", style = MaterialTheme.typography.titleMedium, color = JarvisColors.SkyAccent)
            Spacer(Modifier.height(6.dp))
            Text(
                "• Zero hardcoded secrets — API keys stay encrypted in Android Keystore.\n" +
                    "• Every answer shows which brain replied.\n" +
                    "• After launch, review Battery Unrestricted & Auto-Start in Privacy & Permissions so Infinix Phone Master does not stop reminders.",
                style = MaterialTheme.typography.bodyMedium
            )
        }

        HudPanelCard {
            Text("3. Personalize Assistant", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = assistantName,
                onValueChange = { assistantName = it.take(24) },
                label = { Text("Assistant Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))
            Text("Preferred Language", style = MaterialTheme.typography.labelMedium)
            Spacer(Modifier.height(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                LanguagePreference.entries.forEach { lang ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        RadioButton(
                            selected = selectedLang == lang,
                            onClick = { selectedLang = lang }
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(lang.displayName, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }

        StatusBadgeChip("Phase 1 Foundation • Local-First", JarvisColors.EmeraldOk)

        Button(
            onClick = { onComplete(assistantName, selectedLang) },
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = JarvisColors.ElectricBlue,
                contentColor = MaterialTheme.colorScheme.onSecondary
            )
        ) {
            Text("ACTIVATE J.A.R.V.I.S.", fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(16.dp))
    }
}
