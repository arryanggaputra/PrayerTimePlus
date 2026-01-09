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
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
