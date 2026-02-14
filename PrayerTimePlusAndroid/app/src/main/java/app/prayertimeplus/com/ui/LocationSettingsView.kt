package app.prayertimeplus.com.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.prayertimeplus.com.utils.PrayerPreferences

@Composable
fun LocationSettingsView(
    onBack: () -> Unit,
    onManualLocationClick: () -> Unit,
    onLocationSaved: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    
    var useGps by remember { mutableStateOf(PrayerPreferences.useGps(context)) }
    var showManualLocationDialog by remember { mutableStateOf(false) }
    var manualCity by remember { mutableStateOf(PrayerPreferences.getCity(context)) }
    var manualCountry by remember { mutableStateOf(PrayerPreferences.getCountry(context)) }
    
    val locationText = if (useGps) {
        "${PrayerPreferences.getCity(context)}, ${PrayerPreferences.getCountry(context)}"
    } else {
        "${PrayerPreferences.getCity(context)}, ${PrayerPreferences.getCountry(context)}"
    }
    
    android.util.Log.i("LocationSettings", "Current location displayed: $locationText")
    android.util.Log.i("LocationSettings", "GPS enabled: $useGps")
    android.util.Log.i("LocationSettings", "Coordinates: lat=${PrayerPreferences.getLatitude(context)}, lon=${PrayerPreferences.getLongitude(context)}")
    
    // LOG: When screen is first displayed
    LaunchedEffect(Unit) {
        android.util.Log.i("LocationSettings", "========== LOCATION SETTINGS OPENED ==========")
        android.util.Log.i("LocationSettings", "Preferences - City: ${PrayerPreferences.getCity(context)}")
        android.util.Log.i("LocationSettings", "Preferences - Country: ${PrayerPreferences.getCountry(context)}")
        android.util.Log.i("LocationSettings", "Preferences - GPS: ${PrayerPreferences.useGps(context)}")
        android.util.Log.i("LocationSettings", "Preferences - Lat: ${PrayerPreferences.getLatitude(context)}")
        android.util.Log.i("LocationSettings", "Preferences - Lon: ${PrayerPreferences.getLongitude(context)}")
        android.util.Log.i("LocationSettings", "===========================================")
    }
    
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFFCFCFC))
    ) {
        // Header with gradient
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    brush = Brush.horizontalGradient(
                        colors = listOf(colors.primary, colors.secondary)
                    )
                )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .height(56.dp)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.Default.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White
                    )
                }
                
                Spacer(modifier = Modifier.weight(1f))
                
                Text(
                    text = "Location",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                
                Spacer(modifier = Modifier.weight(1f))
                
                // Invisible spacer for centering
                Spacer(modifier = Modifier.width(48.dp))
            }
        }
        
        // Content
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .padding(top = 10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.White,
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    // Current Location Display
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Current Location",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = locationText,
                                fontSize = 12.sp,
                                color = colors.primary
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = null,
                            tint = colors.primary
                        )
                    }
                    
                    Divider(color = Color.LightGray.copy(alpha = 0.3f), modifier = Modifier.padding(start = 16.dp))
                    
                    // Use GPS Toggle
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Use GPS",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = useGps,
                            onCheckedChange = {
                                useGps = it
                                PrayerPreferences.saveUseGps(context, it)
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = colors.primary,
                                checkedTrackColor = colors.primary.copy(alpha = 0.3f)
                            )
                        )
                    }
                    
                    // Manual Location Button (only if GPS is OFF)
                    if (!useGps) {
                        Divider(color = Color.LightGray.copy(alpha = 0.3f), modifier = Modifier.padding(start = 16.dp))
                        
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onManualLocationClick() }
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Edit Location Manually",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.Blue,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = null,
                                tint = Color.Gray
                            )
                        }
                    }
                }
            }
        }
    }
    
    // Manual Location Dialog - only show when state is true
    if (showManualLocationDialog) {
        AlertDialog(
            onDismissRequest = { showManualLocationDialog = false },
            title = { Text("Edit Location Manually") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = manualCity,
                        onValueChange = { manualCity = it },
                        label = { Text("City") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = manualCountry,
                        onValueChange = { manualCountry = it },
                        label = { Text("Country") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (manualCity.isNotBlank() && manualCountry.isNotBlank()) {
                            // Use Geocoder to get lat/lon from city/country (like iOS CLGeocoder)
                            try {
                                val geocoder = android.location.Geocoder(context)
                                val locationString = "${manualCity.trim()}, ${manualCountry.trim()}"
                                val addresses = geocoder.getFromLocationName(locationString, 1)
                                
                                if (addresses != null && addresses.isNotEmpty()) {
                                    val address = addresses[0]
                                    val lat = address.latitude
                                    val lon = address.longitude
                                    
                                    // Save manual location
                                    // CRITICAL FIX: Pass empty string for timezone to force ViewModel to fetch the correct one for this location.
                                    // Previously it was using TimeZone.getDefault().id which is wrong if user sets a location in a different timezone.
                                    PrayerPreferences.saveManualLocation(
                                        context,
                                        lat,
                                        lon,
                                        manualCity.trim(),
                                        manualCountry.trim(),
                                        "" // Empty timezone triggers fetch in ViewModel
                                    )
                                    android.widget.Toast.makeText(context, "Location saved", android.widget.Toast.LENGTH_SHORT).show()
                                    
                                    // Trigger immediate refresh in UI/ViewModel
                                    onLocationSaved()

                                    showManualLocationDialog = false
                                } else {
                                    // Show error - location not found
                                    android.widget.Toast.makeText(
                                        context,
                                        "Location not found. Please check city and country names.",
                                        android.widget.Toast.LENGTH_SHORT
                                    ).show()
                                }
                            } catch (e: Exception) {
                                // Show error
                                android.widget.Toast.makeText(
                                    context,
                                    "Error finding location: ${e.message}",
                                    android.widget.Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    }
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showManualLocationDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
