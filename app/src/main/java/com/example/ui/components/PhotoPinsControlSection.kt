package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AnimationScene
import com.example.model.DragOverlayTarget
import com.example.model.MapPhotoPin
import com.example.model.PhotoPinPopOrder
import com.example.ui.theme.BeatCoral
import com.example.ui.theme.GpsEmerald
import com.example.ui.theme.RouteAmber
import com.example.ui.theme.StrokeSubtle
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.TelemetryCyan
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt

private val PHOTO_PIN_BORDER_COLORS = listOf(
    0xFF00E5FF.toInt() to "Cyan",
    0xFFFF5E7E.toInt() to "Coral",
    0xFFFFB300.toInt() to "Amber",
    0xFF00E676.toInt() to "Emerald",
    0xFFFFFFFF.toInt() to "White",
    0xFFB388FF.toInt() to "Violet"
)

@Composable
internal fun PhotoPinsControlSection(
    scene: AnimationScene,
    onUpdateScene: (AnimationScene) -> Unit,
    onAddPhotosClick: () -> Unit,
    onMovePinOnMap: (DragOverlayTarget.PhotoPin) -> Unit = {},
    onAnchorPinToCamera: (pinId: String) -> Unit = {},
    onDeletePin: (pinId: String) -> Unit = {},
    onClearAllPins: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Default.PhotoLibrary,
                    contentDescription = "Circular photo pop-up pins",
                    tint = TelemetryCyan,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "ফটো পিন • গোল ছবি পপ-আপ (${scene.photoPins.size}/12)",
                    style = MaterialTheme.typography.labelMedium,
                    color = TelemetryCyan,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (scene.photoPins.size > 1) {
                TextButton(
                    onClick = onClearAllPins,
                    modifier = Modifier.testTag("clear_photo_pins_button")
                ) {
                    Text("সব মুছুন", style = MaterialTheme.typography.labelSmall, color = BeatCoral)
                }
            }
        }

        Text(
            text = "ম্যাপের ওপর ১–৮টি ছোট গোল ছবি পপ-আপ হবে। আঙুল দিয়ে টেনে যেকোনো জায়গায় বসান।",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Button(
            onClick = onAddPhotosClick,
            colors = ButtonDefaults.buttonColors(
                containerColor = TelemetryCyan,
                contentColor = StudioObsidian
            ),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("add_photo_pins_button")
        ) {
            Icon(
                imageVector = Icons.Default.AddPhotoAlternate,
                contentDescription = "Pick photos from gallery",
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "গ্যালারি থেকে ছবি যোগ করুন (১–৮টি)",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (scene.photoPins.isNotEmpty()) {
            // Pop Order Toggle (One by One vs All Together)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "পপ-আপ ধরণ:",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                PhotoPinPopOrder.entries.forEach { order ->
                    FilterChip(
                        selected = scene.photoPinPopOrder == order,
                        onClick = { onUpdateScene(scene.copy(photoPinPopOrder = order)) },
                        label = {
                            Text(
                                text = order.bengaliName,
                                style = MaterialTheme.typography.labelSmall
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = RouteAmber,
                            selectedLabelColor = StudioObsidian
                        ),
                        modifier = Modifier.testTag("photo_pin_order_${order.name}")
                    )
                }
            }

            // Per-Pin Control Cards
            scene.photoPins.forEachIndexed { idx, pin ->
                PhotoPinItemCard(
                    index = idx,
                    pin = pin,
                    onUpdatePin = { updated ->
                        val nextList = scene.photoPins.map { if (it.id == updated.id) updated else it }
                        onUpdateScene(scene.copy(photoPins = nextList))
                    },
                    onMoveOnMap = {
                        val label = pin.caption.trim().ifBlank { "ছবি ${idx + 1}" }
                        onMovePinOnMap(DragOverlayTarget.PhotoPin(idx, label))
                    },
                    onAnchorToCamera = { onAnchorPinToCamera(pin.id) },
                    onDelete = { onDeletePin(pin.id) }
                )
            }
        }
    }
}

@Composable
private fun PhotoPinItemCard(
    index: Int,
    pin: MapPhotoPin,
    onUpdatePin: (MapPhotoPin) -> Unit,
    onMoveOnMap: () -> Unit,
    onAnchorToCamera: () -> Unit,
    onDelete: () -> Unit
) {
    val borderColor = remember(pin.borderColorHex) { Color(pin.borderColorHex) }

    val thumbnailBitmap by produceState<Bitmap?>(initialValue = null, pin.imagePath) {
        value = withContext(Dispatchers.IO) {
            decodeThumbnail(pin.imagePath, 144)
        }
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = StudioSurfaceElevated),
        border = BorderStroke(1.dp, borderColor.copy(alpha = 0.55f)),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("photo_pin_card_$index")
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                // Circular Thumbnail
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(StudioSurface)
                        .border(2.dp, borderColor, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    val bmp = thumbnailBitmap
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = pin.caption.ifBlank { "Photo pin ${index + 1}" },
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Text(
                            text = "${index + 1}",
                            style = MaterialTheme.typography.labelMedium,
                            color = borderColor
                        )
                    }
                }

                OutlinedTextField(
                    value = pin.caption,
                    onValueChange = { onUpdatePin(pin.copy(caption = it.take(32))) },
                    label = { Text("ক্যাপশন (ছবি ${index + 1})") },
                    placeholder = { Text("যেমন: তাজমহল / ঢাকা") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("delete_photo_pin_$index")
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Delete photo pin ${index + 1}",
                        tint = BeatCoral,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Action chips: Move on Map | Pin to Camera | Leader Line
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = false,
                    onClick = onMoveOnMap,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.OpenWith,
                            contentDescription = "Move photo on map",
                            modifier = Modifier.size(14.dp)
                        )
                    },
                    label = { Text("ম্যাপে সরান", style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier.testTag("move_photo_pin_$index")
                )
                FilterChip(
                    selected = false,
                    onClick = onAnchorToCamera,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.MyLocation,
                            contentDescription = "Anchor photo to current camera",
                            modifier = Modifier.size(14.dp)
                        )
                    },
                    label = { Text("এখানে পিন", style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier.testTag("anchor_photo_pin_$index")
                )
                FilterChip(
                    selected = pin.showLeaderLine,
                    onClick = { onUpdatePin(pin.copy(showLeaderLine = !pin.showLeaderLine)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Timeline,
                            contentDescription = "Toggle connector line",
                            modifier = Modifier.size(14.dp)
                        )
                    },
                    label = { Text("সংযোগ লাইন", style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = GpsEmerald,
                        selectedLabelColor = StudioObsidian
                    ),
                    modifier = Modifier.testTag("leader_line_photo_pin_$index")
                )
            }

            // Border Color Swatches
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "রিং রঙ:",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(end = 4.dp)
                )
                PHOTO_PIN_BORDER_COLORS.forEach { (colorInt, label) ->
                    val swatchColor = Color(colorInt)
                    val isSelected = pin.borderColorHex == colorInt
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(30.dp)
                            .clip(CircleShape)
                            .clickable { onUpdatePin(pin.copy(borderColorHex = colorInt)) }
                            .testTag("photo_pin_color_${index}_$label")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(if (isSelected) 24.dp else 19.dp)
                                .clip(CircleShape)
                                .background(swatchColor)
                                .border(
                                    width = if (isSelected) 2.5.dp else 1.dp,
                                    color = if (isSelected) Color.White else StrokeSubtle,
                                    shape = CircleShape
                                )
                        )
                    }
                }
            }

            // Size Slider
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "আকার: ${(pin.sizeScale * 100f).roundToInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.width(74.dp)
                )
                Slider(
                    value = pin.sizeScale,
                    onValueChange = { onUpdatePin(pin.copy(sizeScale = it.coerceIn(0.55f, 2.0f))) },
                    valueRange = 0.55f..2.0f,
                    colors = SliderDefaults.colors(
                        thumbColor = borderColor,
                        activeTrackColor = borderColor
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("photo_pin_size_slider_$index")
                )
            }
        }
    }
}

private fun decodeThumbnail(path: String, maxPx: Int): Bitmap? {
    val file = File(path)
    if (!file.exists()) return null
    return runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        var sample = 1
        while (bounds.outWidth / sample > maxPx * 2 || bounds.outHeight / sample > maxPx * 2) {
            sample *= 2
        }
        BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })
    }.getOrNull()
}
