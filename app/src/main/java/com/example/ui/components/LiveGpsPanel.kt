package com.example.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.engine.LocationTracker
import com.example.model.GpsPoint
import com.example.ui.theme.BeatCoral
import com.example.ui.theme.GpsEmerald
import com.example.ui.theme.RouteAmber
import com.example.ui.theme.StrokeSubtle
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.TelemetryCyan

@Composable
fun LiveGpsPanel(
    isTracking: Boolean,
    status: LocationTracker.TrackingStatus,
    points: List<GpsPoint>,
    totalDistanceKm: Double,
    onStartTrackingClick: () -> Unit,
    onStopTrackingClick: () -> Unit,
    onClearTrackClick: () -> Unit,
    onConvertToVideoClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val latest = points.lastOrNull()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = StudioSurface),
            border = BorderStroke(1.dp, StrokeSubtle),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.GpsFixed,
                            contentDescription = "Real-time GPS Tracking",
                            tint = if (isTracking) GpsEmerald else TelemetryCyan,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Real-Time Location Tracker", style = MaterialTheme.typography.titleSmall)
                    }
                    Surface(
                        color = if (isTracking) GpsEmerald.copy(alpha = 0.2f) else StudioObsidian,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = if (isTracking) "LIVE" else "STANDBY",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isTracking) GpsEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                val statusText = when (status) {
                    LocationTracker.TrackingStatus.Idle -> "Ready to record real-time GPS route on map."
                    LocationTracker.TrackingStatus.Searching -> "Searching for GPS satellites / network fix..."
                    is LocationTracker.TrackingStatus.Locked -> "Locked via ${status.provider.uppercase()} (±${status.accuracyMeters.toInt()}m)"
                    is LocationTracker.TrackingStatus.Error -> status.message
                }
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (status is LocationTracker.TrackingStatus.Error) BeatCoral else MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Telemetry Readouts
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TelemetryStatBox(
                        label = "POINTS",
                        value = "${points.size}",
                        modifier = Modifier.weight(1f)
                    )
                    TelemetryStatBox(
                        label = "DISTANCE",
                        value = "${"%.2f".format(totalDistanceKm)} km",
                        modifier = Modifier.weight(1f)
                    )
                    TelemetryStatBox(
                        label = "SPEED",
                        value = "${latest?.speedKmh?.toInt() ?: 0} km/h",
                        modifier = Modifier.weight(1f)
                    )
                }

                if (latest != null) {
                    Text(
                        text = "Last Fix: ${"%.5f".format(latest.lat)}°, ${"%.5f".format(latest.lon)}°",
                        style = MaterialTheme.typography.labelMedium,
                        color = TelemetryCyan
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (!isTracking) {
                        Button(
                            onClick = onStartTrackingClick,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = GpsEmerald,
                                contentColor = StudioObsidian
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("start_gps_button")
                        ) {
                            Icon(Icons.Default.MyLocation, "Start live GPS tracking", modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Start Live Track", style = MaterialTheme.typography.titleSmall)
                        }
                    } else {
                        Button(
                            onClick = onStopTrackingClick,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = BeatCoral,
                                contentColor = StudioObsidian
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("stop_gps_button")
                        ) {
                            Icon(Icons.Default.StopCircle, "Stop live GPS tracking", modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Stop Tracking", style = MaterialTheme.typography.titleSmall)
                        }
                    }

                    OutlinedButton(
                        onClick = onClearTrackClick,
                        enabled = points.isNotEmpty(),
                        border = BorderStroke(1.dp, StrokeSubtle),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Default.DeleteSweep, "Clear GPS track", modifier = Modifier.size(18.dp))
                    }
                }

                Button(
                    onClick = onConvertToVideoClick,
                    enabled = points.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RouteAmber,
                        contentColor = StudioObsidian
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("convert_gps_to_video_button")
                ) {
                    Icon(Icons.Default.MovieCreation, "Convert GPS trail to map video", modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Make Animated Video from Live Track", style = MaterialTheme.typography.titleSmall)
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun TelemetryStatBox(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        color = StudioObsidian,
        border = BorderStroke(1.dp, StrokeSubtle),
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(2.dp))
            Text(value, style = MaterialTheme.typography.labelMedium, color = TelemetryCyan)
        }
    }
}
