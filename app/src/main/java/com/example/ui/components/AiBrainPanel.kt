package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.DecisionReport
import com.example.model.MapStyle
import com.example.model.VideoProject
import com.example.ui.theme.BeatCoral
import com.example.ui.theme.GpsEmerald
import com.example.ui.theme.RouteAmber
import com.example.ui.theme.StrokeSubtle
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.TelemetryCyan

@Composable
fun AiBrainPanel(
    promptText: String,
    isListeningVoice: Boolean,
    project: VideoProject,
    decisionReport: DecisionReport?,
    onPromptChange: (String) -> Unit,
    onGenerateClick: () -> Unit,
    onVoiceClick: () -> Unit,
    onQuickPromptClick: (String) -> Unit,
    onDurationChangeSec: (Int) -> Unit,
    onSelectMapStyle: (MapStyle) -> Unit,
    modifier: Modifier = Modifier
) {
    val quickIdeas = listOf(
        "ঢাকা থেকে কক্সবাজার ২০ সেকেন্ড বিট সিঙ্ক",
        "Dhaka to Dubai to London 24s cinematic",
        "সাজেক ভ্যালি ও বান্দরবান ড্রোন রুট",
        "Tokyo to Paris to New York neon beat 18s",
        "ঢাকা থেকে মক্কা ও মদিনা স্যাটেলাইট ১৫ সেকেন্ড"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header Badge
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Psychology,
                contentDescription = "In-app AI Brain",
                tint = TelemetryCyan,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = "In-App Smart Director (Offline Brain)",
                style = MaterialTheme.typography.titleSmall,
                color = TelemetryCyan
            )
        }

        // Prompt Input + Voice Mic + Auto Create
        Card(
            colors = CardDefaults.cardColors(containerColor = StudioSurface),
            border = BorderStroke(1.dp, StrokeSubtle),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "বাংলা বা ইংরেজিতে লিখুন বা ভয়েস দিন (বানান ভুল হলেও নিজেই ঠিক করে নেবে):",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = promptText,
                    onValueChange = onPromptChange,
                    placeholder = {
                        Text(
                            "যেমন: dhka থেকে কক্সবজার ২০ সেকেন্ড বিট সিঙ্ক...",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    },
                    maxLines = 3,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = TelemetryCyan,
                        unfocusedBorderColor = StrokeSubtle,
                        focusedContainerColor = StudioObsidian,
                        unfocusedContainerColor = StudioObsidian
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ai_prompt_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledTonalIconButton(
                        onClick = onVoiceClick,
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = if (isListeningVoice) BeatCoral else StudioSurfaceElevated,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("voice_prompt_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Mic,
                            contentDescription = "Speak route in Bengali or English"
                        )
                    }

                    Button(
                        onClick = onGenerateClick,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TelemetryCyan,
                            contentColor = StudioObsidian
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("generate_video_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = "Auto generate map animation",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Auto Create Video",
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                }
            }
        }

        // Decision Report / Typo Self-Correction Feedback
        if (decisionReport != null) {
            Surface(
                color = Color(0xFF0E2229),
                border = BorderStroke(1.dp, TelemetryCyan.copy(alpha = 0.4f)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Auto understood",
                            tint = GpsEmerald,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = decisionReport.understoodSummary,
                            style = MaterialTheme.typography.labelMedium,
                            color = GpsEmerald
                        )
                    }
                    if (decisionReport.correctionsApplied.isNotEmpty()) {
                        Text(
                            text = "Auto-Fixed: " + decisionReport.correctionsApplied.joinToString(" • "),
                            style = MaterialTheme.typography.bodyMedium,
                            color = RouteAmber
                        )
                    }
                }
            }
        }

        // Quick 1-Tap Prompt Chips
        Text(
            text = "এক ক্লিকে রেডি আইডিয়া (Quick Prompts)",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            quickIdeas.forEachIndexed { idx, idea ->
                SuggestionChip(
                    onClick = { onQuickPromptClick(idea) },
                    label = { Text(idea, style = MaterialTheme.typography.bodyMedium) },
                    colors = SuggestionChipDefaults.suggestionChipColors(
                        containerColor = StudioSurfaceElevated,
                        labelColor = MaterialTheme.colorScheme.onSurface
                    ),
                    border = BorderStroke(1.dp, StrokeSubtle),
                    modifier = Modifier.testTag("quick_idea_chip_$idx")
                )
            }
        }

        // Custom Video Duration Control
        Card(
            colors = CardDefaults.cardColors(containerColor = StudioSurface),
            border = BorderStroke(1.dp, StrokeSubtle),
            shape = RoundedCornerShape(14.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Schedule,
                            contentDescription = "Video duration",
                            tint = RouteAmber,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Custom Video Duration (ইচ্ছামত সময়)",
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                    Text(
                        text = "${project.totalDurationMs / 1000} sec",
                        style = MaterialTheme.typography.labelMedium,
                        color = TelemetryCyan
                    )
                }
                Slider(
                    value = (project.totalDurationMs / 1000f).coerceIn(5f, 120f),
                    onValueChange = { onDurationChangeSec(it.toInt()) },
                    valueRange = 5f..120f,
                    colors = SliderDefaults.colors(
                        thumbColor = RouteAmber,
                        activeTrackColor = RouteAmber,
                        inactiveTrackColor = StudioSurfaceElevated
                    ),
                    modifier = Modifier.testTag("duration_slider")
                )
            }
        }

        // Map Style Quick Picker
        Text(
            text = "Map Visual Theme (ম্যাপ স্টাইল)",
            style = MaterialTheme.typography.titleSmall
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MapStyle.entries.forEach { style ->
                val selected = project.mapStyle == style
                Surface(
                    color = if (selected) StudioSurfaceElevated else StudioSurface,
                    border = BorderStroke(
                        width = if (selected) 1.5.dp else 1.dp,
                        color = if (selected) TelemetryCyan else StrokeSubtle
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .clickable { onSelectMapStyle(style) }
                        .testTag("style_chip_${style.name}")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(Color(style.accentHex))
                        )
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(style.displayName, style = MaterialTheme.typography.labelMedium)
                            Text(
                                style.bengaliName,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))
    }
}
