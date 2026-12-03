package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.PlaceEntry
import com.example.ui.theme.RouteAmber
import com.example.ui.theme.StrokeSubtle
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.TelemetryCyan

@Composable
fun QuickLocationSearchBar(
    query: String,
    results: List<PlaceEntry>,
    isSearchingOnline: Boolean,
    onQueryChange: (String) -> Unit,
    onClear: () -> Unit,
    onSearchOnline: () -> Unit,
    onJumpToPlace: (PlaceEntry) -> Unit,
    onAddFlyScene: (PlaceEntry) -> Unit,
    onAddCountryScene: (PlaceEntry) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(StudioObsidian)
            .padding(horizontal = 12.dp, vertical = 4.dp)
    ) {
        Surface(
            color = StudioSurface,
            border = BorderStroke(1.dp, if (query.isNotBlank()) TelemetryCyan else StrokeSubtle),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().height(42.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = "Search location on map",
                    tint = TelemetryCyan,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = Color.White),
                    cursorBrush = SolidColor(TelemetryCyan),
                    decorationBox = { inner ->
                        if (query.isEmpty()) {
                            Text(
                                text = "যেকোনো দেশ, শহর বা স্থান খুঁজুন (Search Map)...",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        inner()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("global_location_search_input")
                )
                if (query.isNotBlank()) {
                    TextButton(
                        onClick = onSearchOnline,
                        enabled = !isSearchingOnline,
                        modifier = Modifier.testTag("global_search_online_button")
                    ) {
                        if (isSearchingOnline) {
                            CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = TelemetryCyan)
                        } else {
                            Icon(Icons.Default.Public, "Search Online", tint = RouteAmber, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(3.dp))
                            Text("Online", style = MaterialTheme.typography.labelSmall, color = RouteAmber)
                        }
                    }
                    IconButton(
                        onClick = onClear,
                        modifier = Modifier.size(32.dp).testTag("global_search_clear_button")
                    ) {
                        Icon(Icons.Default.Close, "Clear search", modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        if (query.isNotBlank() && results.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            Surface(
                color = StudioSurfaceElevated,
                border = BorderStroke(1.dp, TelemetryCyan.copy(alpha = 0.55f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 188.dp)
                ) {
                    items(results.take(12)) { place ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onJumpToPlace(place)
                                    onClear()
                                }
                                .padding(horizontal = 10.dp, vertical = 7.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${place.nameEn} (${place.nameBn})",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White,
                                    maxLines = 1
                                )
                                Text(
                                    text = "${place.country} • ${place.category}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                TextButton(
                                    onClick = {
                                        onJumpToPlace(place)
                                        onClear()
                                    }
                                ) {
                                    Icon(Icons.Default.NearMe, "Jump to place", tint = TelemetryCyan, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(2.dp))
                                    Text("Go", style = MaterialTheme.typography.labelSmall, color = TelemetryCyan)
                                }
                                TextButton(
                                    onClick = {
                                        onAddFlyScene(place)
                                        onClear()
                                    }
                                ) {
                                    Text("+Clip", style = MaterialTheme.typography.labelSmall, color = RouteAmber)
                                }
                                if (place.category.equals("Country", ignoreCase = true)) {
                                    TextButton(
                                        onClick = {
                                            onAddCountryScene(place)
                                            onClear()
                                        }
                                    ) {
                                        Text("+Border", style = MaterialTheme.typography.labelSmall, color = Color(0xFF00E676))
                                    }
                                }
                            }
                        }
                        HorizontalDivider(color = StrokeSubtle.copy(alpha = 0.4f))
                    }
                }
            }
        }
    }
}
