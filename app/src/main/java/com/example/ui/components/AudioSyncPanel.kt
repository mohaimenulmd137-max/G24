package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.engine.AudioSyncEngine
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
fun AudioSyncPanel(
    project: VideoProject,
    currentTimeMs: Long,
    audioBusy: Boolean,
    builtInPresets: List<AudioSyncEngine.BuiltInPreset>,
    onUploadAudioClick: () -> Unit,
    onSelectBuiltIn: (AudioSyncEngine.BuiltInPreset) -> Unit,
    onToggleBeatSync: () -> Unit,
    onSnapKeyframesToBeats: () -> Unit,
    onMatchDurationToAudio: () -> Unit,
    onRemoveAudio: () -> Unit,
    onToggleMasterSfx: () -> Unit = {},
    onSetMasterSfxVolume: (Float) -> Unit = {},
    onSetMusicVolume: (Float) -> Unit = {},
    isRecordingVoiceover: Boolean = false,
    voiceoverElapsedSec: Int = 0,
    onToggleVoiceoverRecording: () -> Unit = {},
    onSelectAmbientMood: (AmbientSoundMood) -> Unit = {},
    onToggleAutoDuck: () -> Unit = {},
    onToggleSubtitles: () -> Unit = {},
    onImportSrtClick: () -> Unit = {},
    onGenerateSubtitlesFromText: (String) -> Unit = {},
    onClearSubtitles: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val track = project.audioTrack

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Offline Voiceover Narration Recorder Card
        Card(
            colors = CardDefaults.cardColors(containerColor = StudioSurface),
            border = BorderStroke(
                1.dp,
                if (isRecordingVoiceover) BeatCoral else GpsEmerald.copy(alpha = 0.55f)
            ),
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
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = Icons.Default.Mic,
                            contentDescription = "Record voiceover narration",
                            tint = if (isRecordingVoiceover) BeatCoral else GpsEmerald,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "Voiceover Narration (নিজের ভয়েসওভার)",
                                style = MaterialTheme.typography.titleSmall,
                                color = if (isRecordingVoiceover) BeatCoral else GpsEmerald
                            )
                            Text(
                                text = "সর্বোচ্চ ১৫ মিনিট সরাসরি কণ্ঠে বর্ণনা রেকর্ড করুন — প্রিভিউ ও MP4-এ অটো যুক্ত হবে",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (isRecordingVoiceover) {
                        val mins = voiceoverElapsedSec / 60
                        val secs = voiceoverElapsedSec % 60
                        Surface(
                            color = BeatCoral.copy(alpha = 0.22f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "REC %02d:%02d".format(mins, secs),
                                style = MaterialTheme.typography.labelMedium,
                                color = BeatCoral,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                Button(
                    onClick = onToggleVoiceoverRecording,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isRecordingVoiceover) BeatCoral else GpsEmerald,
                        contentColor = StudioObsidian
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("voiceover_record_button")
                ) {
                    Icon(
                        imageVector = if (isRecordingVoiceover) Icons.Default.Stop else Icons.Default.Mic,
                        contentDescription = if (isRecordingVoiceover) "Stop recording voiceover" else "Start recording voiceover",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (isRecordingVoiceover) {
                            "Stop & Attach Voiceover (থামুন ও সেভ করুন)"
                        } else {
                            "Record Voiceover (ভয়েসওভার রেকর্ড)"
                        },
                        style = MaterialTheme.typography.titleSmall
                    )
                }
            }
        }

        // Upload Audio + Sync Controls
        Card(
            colors = CardDefaults.cardColors(containerColor = StudioSurface),
            border = BorderStroke(1.dp, StrokeSubtle),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.GraphicEq,
                            contentDescription = "Audio Beat Sync",
                            tint = BeatCoral,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Audio Waveform & Beat Sync",
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                    if (track != null) {
                        Surface(
                            color = BeatCoral.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "${track.bpm} BPM • ${track.beatTimestampsMs.size} beats",
                                style = MaterialTheme.typography.labelSmall,
                                color = BeatCoral,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                if (audioBusy) {
                    LinearProgressIndicator(
                        color = TelemetryCyan,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = "Analyzing audio beats & waveform...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TelemetryCyan
                    )
                }

                if (track != null) {
                    // Waveform & Beat Ticks Visualizer
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(78.dp)
                            .background(StudioObsidian, RoundedCornerShape(12.dp))
                            .padding(horizontal = 8.dp, vertical = 8.dp)
                    ) {
                        Canvas(modifier = Modifier.fillMaxWidth().height(62.dp)) {
                            val bins = track.waveformBins
                            if (bins.isNotEmpty()) {
                                val barW = (size.width / bins.size) * 0.65f
                                val step = size.width / bins.size
                                val dur = track.durationMs.coerceAtLeast(1L).toFloat()
                                val playProgress = ((currentTimeMs % track.durationMs.coerceAtLeast(1L)) / dur).coerceIn(0f, 1f)

                                bins.forEachIndexed { idx, amp ->
                                    val x = idx * step
                                    val h = (amp * size.height).coerceAtLeast(4f)
                                    val y = (size.height - h) * 0.5f
                                    val frac = idx.toFloat() / bins.size
                                    val color = if (frac <= playProgress) TelemetryCyan else Color(0xFF334155)
                                    drawRoundRect(
                                        color = color,
                                        topLeft = Offset(x, y),
                                        size = Size(barW.coerceAtLeast(2f), h),
                                        cornerRadius = CornerRadius(3f, 3f)
                                    )
                                }

                                // Beat peak indicators
                                track.beatTimestampsMs.forEach { beatMs ->
                                    val bx = (beatMs / dur) * size.width
                                    drawLine(
                                        color = BeatCoral.copy(alpha = 0.7f),
                                        start = Offset(bx, 0f),
                                        end = Offset(bx, 8f),
                                        strokeWidth = 2.5f
                                    )
                                }

                                // Playhead line
                                val px = playProgress * size.width
                                drawLine(
                                    color = RouteAmber,
                                    start = Offset(px, 0f),
                                    end = Offset(px, size.height),
                                    strokeWidth = 3f
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = track.displayName,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1
                            )
                            Text(
                                text = "Duration: ${track.durationMs / 1000}s",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = onRemoveAudio,
                            modifier = Modifier.size(48.dp).testTag("remove_audio_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = "Remove audio track",
                                tint = BeatCoral
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onUploadAudioClick,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TelemetryCyan,
                            contentColor = StudioObsidian
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("upload_audio_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.AudioFile,
                            contentDescription = "Upload audio file",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Upload Audio", style = MaterialTheme.typography.titleSmall)
                    }

                    if (track != null) {
                        OutlinedButton(
                            onClick = onSnapKeyframesToBeats,
                            border = BorderStroke(1.dp, BeatCoral),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("snap_beats_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoFixHigh,
                                contentDescription = "Sync keyframes to beats",
                                tint = BeatCoral,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Beat Sync", color = BeatCoral)
                        }
                    }
                }

                if (track != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Auto Beat-Sync Camera & Pulse",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Switch(
                            checked = project.beatSyncEnabled,
                            onCheckedChange = { onToggleBeatSync() },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = StudioObsidian,
                                checkedTrackColor = TelemetryCyan
                            ),
                            modifier = Modifier.testTag("beat_sync_switch")
                        )
                    }

                    OutlinedButton(
                        onClick = onMatchDurationToAudio,
                        border = BorderStroke(1.dp, StrokeSubtle),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().height(44.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Sync,
                            contentDescription = "Match video duration to audio",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Match Video Duration (${track.durationMs / 1000}s)")
                    }
                }
            }
        }

        // Offline Sound VFX & Volume Mixer Card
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
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = "Auto Map Sound Effects",
                            tint = RouteAmber,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text("Auto Map Sound VFX (সাউন্ড ইফেক্ট)", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "মিসাইল, বর্ডার, বিমান, ট্যাংক ও সাবমেরিনের অটো সাউন্ড",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = project.sfxEnabled,
                        onCheckedChange = { onToggleMasterSfx() },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = StudioObsidian,
                            checkedTrackColor = RouteAmber
                        ),
                        modifier = Modifier.testTag("master_sfx_switch")
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("SFX Volume (ইফেক্ট ভলিউম)", style = MaterialTheme.typography.bodyMedium)
                    Text("${(project.sfxVolume * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = RouteAmber)
                }
                Slider(
                    value = project.sfxVolume.coerceIn(0f, 1.5f),
                    onValueChange = onSetMasterSfxVolume,
                    enabled = project.sfxEnabled,
                    valueRange = 0f..1.5f,
                    colors = SliderDefaults.colors(thumbColor = RouteAmber, activeTrackColor = RouteAmber),
                    modifier = Modifier.testTag("master_sfx_volume_slider")
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Background Music Volume (মিউজিক ভলিউম)", style = MaterialTheme.typography.bodyMedium)
                    Text("${(project.musicVolume * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = TelemetryCyan)
                }
                Slider(
                    value = project.musicVolume.coerceIn(0f, 1.5f),
                    onValueChange = onSetMusicVolume,
                    valueRange = 0f..1.5f,
                    colors = SliderDefaults.colors(thumbColor = TelemetryCyan, activeTrackColor = TelemetryCyan),
                    modifier = Modifier.testTag("music_volume_slider")
                )
            }
        }

        // Ambient Suspense Sound Moods, Auto-Ducking & Timed Bengali Subtitles (.SRT / Auto Split)
        SubtitleAndAmbientAudioSection(
            project = project,
            onSelectAmbientMood = onSelectAmbientMood,
            onToggleAutoDuck = onToggleAutoDuck,
            onToggleSubtitles = onToggleSubtitles,
            onImportSrtClick = onImportSrtClick,
            onGenerateSubtitlesFromText = onGenerateSubtitlesFromText,
            onClearSubtitles = onClearSubtitles
        )

        // Built-In Offline Beat Tracks
        Text(
            text = "Built-in Offline Beat Tracks (অফলাইন মিউজিক)",
            style = MaterialTheme.typography.titleSmall
        )

        builtInPresets.forEach { preset ->
            val active = project.audioTrack?.id == preset.id
            Surface(
                color = if (active) StudioSurfaceElevated else StudioSurface,
                border = BorderStroke(1.dp, if (active) TelemetryCyan else StrokeSubtle),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelectBuiltIn(preset) }
                    .testTag("builtin_track_${preset.id}")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.MusicNote,
                            contentDescription = "Built-in beat track",
                            tint = if (active) TelemetryCyan else RouteAmber,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(preset.title, style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "${preset.durationSec}s • Offline Synth Beat",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Text(
                        text = if (active) "ACTIVE" else "USE",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (active) TelemetryCyan else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))
    }
}
