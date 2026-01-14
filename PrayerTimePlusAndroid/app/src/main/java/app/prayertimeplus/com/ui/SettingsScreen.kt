package app.prayertimeplus.com.ui

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import app.prayertimeplus.com.utils.PrayerPreferences

@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val scrollState = rememberScrollState()
    val prayerNames = listOf("Fajr", "Sunrise", "Dhuhr", "Asr", "Maghrib", "Isha")

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .verticalScroll(scrollState)
    ) {
        // Header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(80.dp) // Match MainScreen header roughly
                .background(
                    brush = Brush.horizontalGradient(
                        colors = listOf(colors.primary, colors.secondary)
                    )
                )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.onPrimary,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            // Theme Selection Section
            SettingsSection(title = "Appearance") {
                 Column(modifier = Modifier.padding(vertical = 16.dp)) {
                    Text(
                        text = "App Theme",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                     
                     val context = LocalContext.current
                     val currentThemeCode = PrayerPreferences.getAppTheme(context)

                     
                     Row(
                         modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                         horizontalArrangement = Arrangement.spacedBy(16.dp)
                     ) {
                         app.prayertimeplus.com.ui.theme.AppTheme.values().forEach { theme ->
                             ThemeOption(
                                 theme = theme,
                                 isSelected = theme.name == currentThemeCode,
                                 onSelect = {
                                     PrayerPreferences.saveAppTheme(context, theme.name)

                                 },

                             )
                         }
                     }
                     

                 }
            }

            // Calculation Configuration Section
            SettingsSection(title = "Calculation Method") {
                Column {
                    // Calculation Method Selector
                    CalculationMethodRow("Calculation Method", false)
                    Text(
                        text = "Determines Fajr and Isha angles. Default is MWL.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.Gray,
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp)
                    )
                    
                    Divider(color = Color.LightGray.copy(alpha = 0.3f), thickness = 0.5.dp, modifier = Modifier.padding(start = 16.dp))
                    
                    // Juristic Method Selector
                    CalculationMethodRow("Asr Method (Juristic)", true)
                    Text(
                        text = "Standard (Shafi, Maliki, Hanbali) uses shadow factor 1. Hanafi uses shadow factor 2 (later Asr).",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.Gray,
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp)
                    )
                }
            }

            // Prayer Notifications Section
            SettingsSection(title = "Prayer Notifications") {
                Column {
                    prayerNames.forEachIndexed { index, name ->
                        NotificationSettingRow(name = name)
                        if (index < prayerNames.size - 1) {
                            Divider(color = Color.LightGray.copy(alpha = 0.3f), thickness = 0.5.dp, modifier = Modifier.padding(start = 16.dp))
                        }
                    }
                }
            }

            // Adzan Sound Section
            SettingsSection(title = null) { // No title above, just inside
                Column {
                    // Check permission state
                    var isNotificationPermissionGranted by remember { mutableStateOf(true) }
                    
                    // Simple check on composition/resume
                    LaunchedEffect(Unit) {
                         if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                             isNotificationPermissionGranted = androidx.core.content.ContextCompat.checkSelfPermission(
                                 context,
                                 android.Manifest.permission.POST_NOTIFICATIONS
                             ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                         }
                    }

                    // Adzan Toggle
                    var isAdzanEnabled by remember { mutableStateOf(PrayerPreferences.isAdzanSoundEnabled(context)) }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Play Adzan Sound",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium
                        )
                        Switch(
                            checked = isAdzanEnabled,
                            onCheckedChange = {
                                isAdzanEnabled = it
                                PrayerPreferences.saveAdzanSoundEnabled(context, it)
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = colors.primary,
                                checkedTrackColor = colors.primary.copy(alpha = 0.3f),
                                uncheckedThumbColor = Color.Gray,
                                uncheckedTrackColor = Color.LightGray
                            )
                        )
                    }

                    Divider(color = Color.LightGray.copy(alpha = 0.3f), thickness = 0.5.dp, modifier = Modifier.padding(start = 16.dp))

                    Text(
                        text = "If disabled, the default system notification sound will be used.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.Gray,
                        modifier = Modifier.padding(16.dp)
                    )
                    
                    if (!isNotificationPermissionGranted) {
                         Divider(color = Color.LightGray.copy(alpha = 0.3f), thickness = 0.5.dp, modifier = Modifier.padding(start = 16.dp))
                         // Warning clickable row
                         Row(
                             modifier = Modifier
                                 .fillMaxWidth()
                                 .clickable {
                                     val intent = android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                         data = android.net.Uri.fromParts("package", context.packageName, null)
                                     }
                                     context.startActivity(intent)
                                 }
                                 .padding(16.dp)
                         ) {
                             Text(
                                text = "Notification permission is disabled. Tap here to enable in Settings.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                fontWeight = FontWeight.Bold
                            )
                         }
                    }

                    Divider(color = Color.LightGray.copy(alpha = 0.3f), thickness = 0.5.dp, modifier = Modifier.padding(start = 16.dp))

                    // Test Notification Button
                    TextButton(
                        onClick = {
                            if (isNotificationPermissionGranted) {
                                // Trigger notification logic
                                app.prayertimeplus.com.utils.PrayerNotificationManager.scheduleTestNotification(context)
                                Toast.makeText(context, "Notification scheduled in 5 seconds...", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, "Please enable notification permissions first", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                    ) {
                        Text("Test Notification (5s)", color = if (isNotificationPermissionGranted) colors.primary else Color.Gray, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            // Prayer Time Corrections Section
            SettingsSection(title = "Prayer Time Corrections") {
                Column {
                    prayerNames.forEachIndexed { index, name ->
                        CorrectionRow(name = name)
                        if (index < prayerNames.size - 1) {
                            Divider(color = Color.LightGray.copy(alpha = 0.3f), thickness = 0.5.dp, modifier = Modifier.padding(start = 16.dp))
                        }
                    }
                }
            }

             Text(
                text = "Changes are applied automatically.",
                style = MaterialTheme.typography.labelSmall,
                color = Color.Gray,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            
            Spacer(modifier = Modifier.height(60.dp)) // Bottom padding for nav bar
        }
    }
}

@Composable
fun CalculationMethodRow(title: String, isJuristic: Boolean) {
    val context = LocalContext.current
    var showDialog by remember { mutableStateOf(false) }
    
    val currentMethod = if (isJuristic) PrayerPreferences.getJuristicMethod(context) else PrayerPreferences.getCalculationMethod(context)
     val displayText = if (isJuristic) {
          currentMethod // STANDARD or HANAFI is fine
     } else {
          // Map enum to nicer string if needed, or just use name
          try {
              val m = app.prayertimeplus.com.utils.CalculationMethod.valueOf(currentMethod)
              val params = app.prayertimeplus.com.utils.PrayerTimeCalculator.getParameters(m)
              "${m.displayName} (Fajr ${params.fajrAngle}°, Isha ${if (params.ishaAngle==0.0) "${params.ishaInterval}m" else "${params.ishaAngle}°"})"
          } catch (e: Exception) { currentMethod }
     }

    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text(title) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    if (isJuristic) {
                         app.prayertimeplus.com.utils.JuristicMethod.values().forEach { method ->
                             Row(
                                 modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        PrayerPreferences.saveJuristicMethod(context, method.name)
                                        showDialog = false
                                    }
                                    .padding(vertical = 12.dp),
                                 verticalAlignment = Alignment.CenterVertically
                             ) {
                                 RadioButton(selected = method.name == currentMethod, onClick = null)
                                 Spacer(modifier = Modifier.width(8.dp))
                                 Text(method.name)
                             }
                         }
                    } else {
                         app.prayertimeplus.com.utils.CalculationMethod.values().forEach { method ->
                             val params = app.prayertimeplus.com.utils.PrayerTimeCalculator.getParameters(method)
                             val desc = "Fajr ${params.fajrAngle}°, Isha ${if (params.ishaAngle==0.0) "${params.ishaInterval} min" else "${params.ishaAngle}°"}"
                             
                             Row(
                                 modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        PrayerPreferences.saveCalculationMethod(context, method.name)
                                        showDialog = false
                                    }
                                    .padding(vertical = 12.dp),
                                 verticalAlignment = Alignment.CenterVertically
                             ) {
                                 RadioButton(selected = method.name == currentMethod, onClick = null)
                                 Spacer(modifier = Modifier.width(8.dp))
                                 Column {
                                     Text(method.displayName, fontWeight = FontWeight.Bold)
                                     Text(desc, style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                                 }
                             }
                         }
                     }
                }
            },
            confirmButton = {
                TextButton(onClick = { showDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { showDialog = true }
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = displayText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Icon(
           imageVector = Icons.Default.Add, // Standard chevron usually better but Add is imported
           contentDescription = "Select",
           tint = Color.Gray
        )
    }
}

@Composable
fun SettingsSection(title: String?, content: @Composable () -> Unit) {
    Column {
        if (title != null) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 12.dp, start = 4.dp)
            )
        }
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface, // Or OffWhite if defined
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            content()
        }
    }
}

@Composable
fun NotificationSettingRow(name: String) {
    val context = LocalContext.current
    var isEnabled by remember { mutableStateOf(PrayerPreferences.getNotificationEnabled(context, name)) }
    val colors = MaterialTheme.colorScheme

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = name,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium
        )
        Switch(
            checked = isEnabled,
            onCheckedChange = {
                isEnabled = it
                PrayerPreferences.saveNotificationEnabled(context, name, it)
            },
            colors = SwitchDefaults.colors(
                checkedThumbColor = colors.primary,
                checkedTrackColor = colors.primary.copy(alpha = 0.3f),
                uncheckedThumbColor = Color.Gray,
                uncheckedTrackColor = Color.LightGray
            )
        )
    }
}

@Composable
fun CorrectionRow(name: String) {
    val context = LocalContext.current
    var offset by remember { mutableStateOf(PrayerPreferences.getCorrection(context, name)) }
    val colors = MaterialTheme.colorScheme

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = name,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Decrement
            IconButton(
                onClick = {
                    val newOffset = offset - 1
                    if (newOffset >= -60) {
                        offset = newOffset
                        PrayerPreferences.saveCorrection(context, name, newOffset)
                    }
                },
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(Color.Gray.copy(alpha = 0.1f))
            ) {
                Icon(
                    imageVector = Icons.Default.Remove,
                    contentDescription = "Decrease",
                    modifier = Modifier.size(16.dp),
                    tint = Color.Black.copy(alpha = 0.7f)
                )
            }

            // Value
            Text(
                text = "${if (offset > 0) "+" else ""}$offset min",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (offset == 0) Color.Gray else if (offset > 0) colors.primary else Color.Red,
                modifier = Modifier.width(50.dp).wrapContentWidth(Alignment.CenterHorizontally)
            )

            // Increment
             IconButton(
                onClick = {
                    val newOffset = offset + 1
                    if (newOffset <= 60) {
                        offset = newOffset
                        PrayerPreferences.saveCorrection(context, name, newOffset)
                    }
                },
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(Color.Gray.copy(alpha = 0.1f))
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Increase",
                    modifier = Modifier.size(16.dp),
                    tint = Color.Black.copy(alpha = 0.7f)
                )
            }
        }
    }
}

@Composable
fun ThemeOption(
    theme: app.prayertimeplus.com.ui.theme.AppTheme,
    isSelected: Boolean,
    onSelect: () -> Unit
) {
    val color = when (theme) {
        app.prayertimeplus.com.ui.theme.AppTheme.GREEN -> app.prayertimeplus.com.ui.theme.GreenPrimary
        app.prayertimeplus.com.ui.theme.AppTheme.BLUE -> app.prayertimeplus.com.ui.theme.BluePrimary
        app.prayertimeplus.com.ui.theme.AppTheme.PURPLE -> app.prayertimeplus.com.ui.theme.PurplePrimary
        app.prayertimeplus.com.ui.theme.AppTheme.BROWN -> app.prayertimeplus.com.ui.theme.BrownPrimary
        else -> Color.Gray
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable { onSelect() }
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(color)
        ) {
            if (isSelected) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = "Selected",
                    tint = Color.White
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = theme.displayName,
            style = MaterialTheme.typography.labelMedium,
            color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Gray
        )
    }
}


