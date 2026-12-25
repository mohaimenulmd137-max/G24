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
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.example.engine.AdaptivePreferenceEngine
import com.example.model.DecisionReport
import com.example.model.MapStyle
import com.example.model.VideoProject
import com.example.model.formatDurationHms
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
    stepByStepMode: Boolean,
    project: VideoProject,
    decisionReport: DecisionReport?,
    adaptiveMemory: AdaptivePreferenceEngine.AdaptiveMemorySnapshot,
    onPromptChange: (String) -> Unit,
    onToggleStepByStep: () -> Unit,
    onGenerateClick: () -> Unit,
    onVoiceClick: () -> Unit,
    onQuickPromptClick: (String) -> Unit,
    onScaleDurationSeconds: (Int) -> Unit,
    onSelectMapStyle: (MapStyle) -> Unit,
    onOpenTeachDialog: () -> Unit,
    onExportBrain: () -> Unit,
    onImportBrain: () -> Unit,
    onClearMemory: () -> Unit,
    onCleanResetProject: () -> Unit = {},
    onOpenScriptStoryboard: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val quickIdeas = listOf(
        "লোহিত সাগরের উপকূল ঘেঁষে গড়ে ওঠা এই অঞ্চল ছিল পূর্ব ও পশ্চিমের বাণিজ্য পথের এক গুরুত্বপূর্ণ সংযোগস্থল",
        "চীন থেকে সমরকন্দ ও ইস্তাম্বুল হয়ে ভেনিস পর্যন্ত প্রাচীন রেশম পথের বাণিজ্য রুট দেখাও ফ্লো অ্যারো দিয়ে",
        "বঙ্গোপসাগরের উপকূল হয়ে চট্টগ্রাম থেকে মালাক্কা প্রণালী বাণিজ্য পথ দেখাও",
        "তেহরান থেকে ২০০০ কিলোমিটার মিসাইল রেঞ্জ দেখাও এবং এখানে তীর দিয়ে লেখো: প্রধান ক্ষেপণাস্ত্র ঘাঁটি ১০ সেকেন্ড",
        "ন্যাটো (NATO) দেশগুলো নীল করো ১৯৪৯ থেকে ২০২৪ সাল পর্যন্ত দেখাও",
        "শিরোনাম দাও: এশিয়ার নতুন পরাশক্তি কে? ৫ সেকেন্ড তারপর লাল সতর্কতা চিহ্ন দাও: হরমুজ প্রণালী অবরোধ",
        "বাংলাদেশ এবং ভারতের তুলনামূলক দেখাও সেনাবাহিনী বন্দুক জনসংখ্যা অর্থনৈতিক অবস্থা মিসাইল আয়তন ১০ সেকেন্ড",
        "জাপান থেকে একটা মিসাইল রকেট আকাশ পথ দিয়ে আমেরিকার উপর দিয়ে আফ্রিকায় পড়ে ভূখণ্ডে গর্ত হয়ে আগুন ধরে যাবে ১০ সেকেন্ড",
        "ভারতের মানচিত্র দেখাও তারপর ভারতের মানচিত্র থেকে সেনাবাহিনী আমেরিকার দিকে হাঁটতে থাকবে তারপর আমেরিকার ম্যাপ দেখাও তারপর আমেরিকার থেকে সেনাবাহিনী উঠে হাঁটতে থাকবে তারপর দুজনের প্রস্তুতি ক্যামেরায় দেখাও",
        "জাপান লাল কালি দিয়ে আস্তে আস্তে আঁকো ১০ সেকেন্ড তারপর আফগানিস্তান নীল ৩ সেকেন্ড তারপর এই দুটো মানচিত্র দেখাও তারপর জাপান থেকে আফগানিস্তান বিমান যাবে",
        "আমরা প্রথমে কুয়েতে যাব কুয়েতে যাওয়ার পরে কুরিয়ার দের রাজধানী লাল কালি দিয়ে"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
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

        // Full Documentary Script -> Multi-Scene Storyboard + Subtitles
        OutlinedButton(
            onClick = onOpenScriptStoryboard,
            border = BorderStroke(1.dp, RouteAmber.copy(alpha = 0.8f)),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("open_script_storyboard_button")
        ) {
            Icon(
                imageVector = Icons.Default.AutoStories,
                contentDescription = "Open full script to documentary storyboard generator",
                tint = RouteAmber,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "স্ক্রিপ্ট → ডকুমেন্টারি সিন (Auto Storyboard)",
                style = MaterialTheme.typography.titleSmall,
                color = RouteAmber
            )
        }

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
                    text = "ধাপে ধাপে যা দেখাতে চান লিখুন বা ভয়েস দিন (১ সেকেন্ড থেকে ১ ঘন্টা পর্যন্ত):",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = promptText,
                    onValueChange = onPromptChange,
                    placeholder = {
                        Text(
                            "যেমন: জাপান লাল কালি দিয়ে আঁকো ১০ সেকেন্ড তারপর আফগানিস্তান নীল ৩ সেকেন্ড তারপর এই দুটো দেখাও...",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    },
                    maxLines = 4,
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

                Text(
                    text = "টিপস: উপকূল, বাণিজ্য পথ, সংযোগস্থল, পূর্ব ও পশ্চিম, ইতিহাস বা এডুকেশন বর্ণনা লিখে বা ভয়েস দিয়ে এক ক্লিকে ডকুমেন্টারি রুট তৈরি করতে পারবেন।",
                    style = MaterialTheme.typography.labelSmall,
                    color = GpsEmerald
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = !stepByStepMode,
                        onClick = { if (stepByStepMode) onToggleStepByStep() },
                        label = { Text("New Video (নতুন)", style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = TelemetryCyan,
                            selectedLabelColor = StudioObsidian
                        )
                    )
                    FilterChip(
                        selected = stepByStepMode,
                        onClick = { if (!stepByStepMode) onToggleStepByStep() },
                        label = { Text("Add Step-by-Step (ধাপে ধাপে যোগ)", style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = GpsEmerald,
                            selectedLabelColor = StudioObsidian
                        )
                    )
                    OutlinedButton(
                        onClick = onCleanResetProject,
                        border = BorderStroke(1.dp, BeatCoral.copy(alpha = 0.65f)),
                        modifier = Modifier.height(34.dp).testTag("ai_clean_reset_button")
                    ) {
                        Icon(Icons.Default.CleaningServices, "Start fresh clean project", tint = BeatCoral, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Clean Reset", color = BeatCoral, style = MaterialTheme.typography.labelSmall)
                    }
                }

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
                            contentDescription = "Auto generate sequential scenes",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Auto Create Sequence", style = MaterialTheme.typography.titleSmall)
                    }
                }
            }
        }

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

        Text(
            text = "এক ক্লিকে সিকোয়েন্স আইডিয়া (Quick Prompts)",
            style = MaterialTheme.typography.titleSmall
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

        // Total Video Duration Scale (Up to 1 Hour = 3600s)
        Card(
            colors = CardDefaults.cardColors(containerColor = StudioSurface),
            border = BorderStroke(1.dp, StrokeSubtle),
            shape = RoundedCornerShape(14.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                            text = "Total Duration (১ সেকেন্ড – ১ ঘন্টা)",
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                    Text(
                        text = formatDurationHms(project.totalDurationMs),
                        style = MaterialTheme.typography.labelMedium,
                        color = TelemetryCyan
                    )
                }

                Slider(
                    value = (project.totalDurationMs / 1000f).coerceIn(1f, 3600f),
                    onValueChange = { onScaleDurationSeconds(it.toInt()) },
                    valueRange = 1f..3600f,
                    colors = SliderDefaults.colors(
                        thumbColor = RouteAmber,
                        activeTrackColor = RouteAmber,
                        inactiveTrackColor = StudioSurfaceElevated
                    ),
                    modifier = Modifier.testTag("duration_slider")
                )

                val quickDurs = listOf(
                    15 to "15s",
                    60 to "1m",
                    302 to "5m 2s",
                    900 to "15m",
                    1800 to "30m",
                    3600 to "1 Hr"
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    quickDurs.forEach { (sec, label) ->
                        val active = kotlin.math.abs((project.totalDurationMs / 1000L) - sec) <= 1L
                        FilterChip(
                            selected = active,
                            onClick = { onScaleDurationSeconds(sec) },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RouteAmber,
                                selectedLabelColor = StudioObsidian
                            )
                        )
                    }
                }
            }
        }

        Text(
            text = "Real Map Layer (রিয়েল স্যাটেলাইট / স্ট্রিট ম্যাপ)",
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

        // On-Device Adaptive Learning & Teach GeoMotion Card
        Card(
            colors = CardDefaults.cardColors(containerColor = StudioSurface),
            border = BorderStroke(1.dp, StrokeSubtle),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.School,
                            contentDescription = "Custom Places and Rules",
                            tint = GpsEmerald,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Custom Places & Rules (ম্যানুয়াল শব্দ ও স্থান)",
                            style = MaterialTheme.typography.titleSmall,
                            color = GpsEmerald
                        )
                    }
                    Text(
                        text = "Auto-Learning বন্ধ",
                        style = MaterialTheme.typography.labelSmall,
                        color = RouteAmber
                    )
                }

                Text(
                    text = "নিজে নিজে শেখা বাতিল করা হয়েছে — অ্যাপ কেবল আপনার নির্দেশমতোই কাজ করবে। ম্যানুয়াল স্থান: ${adaptiveMemory.learnedPlaces.size}টি • নিয়ম: ${adaptiveMemory.learnedRules.size}টি",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = onOpenTeachDialog,
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("teach_place_button")
                    ) {
                        Icon(Icons.Default.School, "Teach place or command rule", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Teach Place / Command (শেখান)", style = MaterialTheme.typography.labelMedium)
                    }

                    OutlinedButton(
                        onClick = onClearMemory,
                        border = BorderStroke(1.dp, StrokeSubtle),
                        modifier = Modifier.height(44.dp)
                    ) {
                        Icon(Icons.Default.RestartAlt, "Reset memory", tint = BeatCoral, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Reset", color = BeatCoral, style = MaterialTheme.typography.labelMedium)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onExportBrain,
                        border = BorderStroke(1.dp, StrokeSubtle),
                        modifier = Modifier.weight(1f).height(40.dp)
                    ) {
                        Icon(Icons.Default.FileDownload, "Export brain backup", tint = TelemetryCyan, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Backup Brain", style = MaterialTheme.typography.labelSmall)
                    }

                    OutlinedButton(
                        onClick = onImportBrain,
                        border = BorderStroke(1.dp, StrokeSubtle),
                        modifier = Modifier.weight(1f).height(40.dp)
                    ) {
                        Icon(Icons.Default.FileUpload, "Import brain backup", tint = GpsEmerald, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Load Brain", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))
    }
}
