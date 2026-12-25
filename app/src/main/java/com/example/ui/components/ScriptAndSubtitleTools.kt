package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine.SubtitleAndStoryboardEngine
import com.example.model.AmbientSoundMood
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
fun ScriptStoryboardDialog(
    onDismiss: () -> Unit,
    onGenerateStoryboard: (String) -> Unit
) {
    var scriptText by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = StudioSurface,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.AutoStories, "Script to storyboard", tint = TelemetryCyan, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(8.dp))
                Text("স্ক্রিপ্ট → ডকুমেন্টারি সিন", style = MaterialTheme.typography.titleMedium)
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "[বিরতি], [সামান্য বিরতি], স্থান, সংখ্যা ও সালসহ পুরো গল্প পেস্ট করুন—অ্যাপ অটো সিন, জোন, আইকন, আবহাওয়া ও বাংলা সাবটাইটেল সাজিয়ে দেবে।",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(
                    onClick = { scriptText = SubtitleAndStoryboardEngine.SAMPLE_RUSSIA_YAMAL_SCRIPT },
                    border = BorderStroke(1.dp, RouteAmber.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth().testTag("load_sample_russia_script_button")
                ) {
                    Text("রাশিয়া–ইয়ামাল ডেমো স্ক্রিপ্ট বসান", color = RouteAmber, style = MaterialTheme.typography.labelSmall)
                }
                OutlinedTextField(
                    value = scriptText,
                    onValueChange = { scriptText = it },
                    label = { Text("আপনার পুরো গল্প / স্ক্রিপ্ট লিখুন বা পেস্ট করুন") },
                    minLines = 6,
                    maxLines = 10,
                    modifier = Modifier.fillMaxWidth().testTag("script_storyboard_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (scriptText.isNotBlank()) {
                        onGenerateStoryboard(scriptText)
                        onDismiss()
                    }
                },
                enabled = scriptText.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = TelemetryCyan, contentColor = StudioObsidian),
                modifier = Modifier.testTag("generate_storyboard_confirm_button")
            ) {
                Text("অটো সিন তৈরি করুন", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("বাতিল") }
        }
    )
}

@Composable
internal fun SubtitleAndAmbientAudioSection(
    project: VideoProject,
    onSelectAmbientMood: (AmbientSoundMood) -> Unit,
    onToggleAutoDuck: () -> Unit,
    onToggleSubtitles: () -> Unit,
    onImportSrtClick: () -> Unit,
    onGenerateSubtitlesFromText: (String) -> Unit,
    onClearSubtitles: () -> Unit,
    modifier: Modifier = Modifier
) {
    var quickCaptionText by remember { mutableStateOf("") }

    Card(
        colors = CardDefaults.cardColors(containerColor = StudioSurface),
        border = BorderStroke(1.dp, TelemetryCyan.copy(alpha = 0.45f)),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Ambient Suspense / Atmospheric Sound Moods
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.GraphicEq, "Ambient suspense soundscape", tint = RouteAmber, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("রহস্যময় ব্যাকগ্রাউন্ড সাউন্ড (Ambient Mood)", style = MaterialTheme.typography.titleSmall, color = RouteAmber)
            }
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AmbientSoundMood.entries.forEach { mood ->
                    FilterChip(
                        selected = project.ambientSoundMood == mood,
                        onClick = { onSelectAmbientMood(mood) },
                        label = { Text(mood.bengaliName, style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = RouteAmber,
                            selectedLabelColor = StudioObsidian
                        ),
                        modifier = Modifier.testTag("ambient_mood_${mood.name}")
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Auto Ducking (ভয়েসে মিউজিক নিচু)", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        "ভয়েসওভারের সময় ব্যাকগ্রাউন্ড সাউন্ড ও SFX স্বয়ংক্রিয়ভাবে নরম হবে।",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = project.autoDuckMusic,
                    onCheckedChange = { onToggleAutoDuck() },
                    colors = SwitchDefaults.colors(checkedTrackColor = TelemetryCyan),
                    modifier = Modifier.testTag("auto_duck_switch")
                )
            }

            HorizontalDivider(color = StrokeSubtle)

            // Timed Bengali Subtitles (.SRT + Auto Split)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.ClosedCaption, "Bengali subtitles", tint = GpsEmerald, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "বাংলা সাবটাইটেল (${project.subtitleCues.size} লাইন)",
                        style = MaterialTheme.typography.titleSmall,
                        color = GpsEmerald
                    )
                }
                Switch(
                    checked = project.showSubtitles,
                    onCheckedChange = { onToggleSubtitles() },
                    colors = SwitchDefaults.colors(checkedTrackColor = GpsEmerald),
                    modifier = Modifier.testTag("show_subtitles_switch")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onImportSrtClick,
                    border = BorderStroke(1.dp, TelemetryCyan.copy(alpha = 0.7f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f).height(44.dp).testTag("import_srt_button")
                ) {
                    Icon(Icons.Default.UploadFile, "Import SRT file", tint = TelemetryCyan, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("SRT ফাইল আনুন", style = MaterialTheme.typography.labelSmall, color = TelemetryCyan)
                }
                if (project.subtitleCues.isNotEmpty()) {
                    OutlinedButton(
                        onClick = onClearSubtitles,
                        border = BorderStroke(1.dp, BeatCoral.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.height(44.dp).testTag("clear_subtitles_button")
                    ) {
                        Icon(Icons.Default.Delete, "Clear subtitles", tint = BeatCoral, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("মুছুন", style = MaterialTheme.typography.labelSmall, color = BeatCoral)
                    }
                }
            }

            OutlinedTextField(
                value = quickCaptionText,
                onValueChange = { quickCaptionText = it },
                label = { Text("গল্পের লাইন পেস্ট করে অটো সাবটাইটেল বানান") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth().testTag("quick_subtitle_input")
            )
            Button(
                onClick = {
                    if (quickCaptionText.isNotBlank()) {
                        onGenerateSubtitlesFromText(quickCaptionText)
                        quickCaptionText = ""
                    }
                },
                enabled = quickCaptionText.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = GpsEmerald, contentColor = StudioObsidian),
                modifier = Modifier.fillMaxWidth().height(42.dp).testTag("apply_quick_subtitles_button")
            ) {
                Text("পুরো ভিডিওতে সাবটাইটেল বসান", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
