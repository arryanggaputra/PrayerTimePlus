package app.prayertimeplus.com.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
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
import app.prayertimeplus.com.utils.CalculationMethod
import app.prayertimeplus.com.utils.PrayerTimeCalculator

@Composable
fun CalculationMethodSettingsView(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    
    var selectedMethod by remember { 
        mutableStateOf(PrayerPreferences.getCalculationMethod(context))
    }
    var selectedJuristic by remember {
        mutableStateOf(PrayerPreferences.getJuristicMethod(context))
    }
    var showMethodPicker by remember { mutableStateOf(false) }
    var showJuristicPicker by remember { mutableStateOf(false) }
    
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFFCFCFC))
    ) {
        // Header with gradient
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(100.dp)
                .background(
                    brush = Brush.horizontalGradient(
                        colors = listOf(colors.primary, colors.secondary)
                    )
                )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp),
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
                    text = "Calculation Method",
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                
                Spacer(modifier = Modifier.weight(1f))
                Spacer(modifier = Modifier.width(48.dp))
            }
        }
        
        // Content
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
                .padding(top = 10.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Calculation Method Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.White,
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    // Method Picker Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showMethodPicker = true }
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Calculation Method",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = CalculationMethod.valueOf(selectedMethod).displayName,
                                fontSize = 12.sp,
                                color = colors.primary
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = null,
                            tint = Color.Gray
                        )
                    }
                    
                    Text(
                        text = "Determines Fajr and Isha angles. Default is MWL.",
                        fontSize = 12.sp,
                        color = Color.Gray,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                    
                    Divider(color = Color.LightGray.copy(alpha = 0.3f), modifier = Modifier.padding(start = 16.dp))
                    
                    // Juristic Method Picker Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showJuristicPicker = true }
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Asr Method (Juristic)",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = selectedJuristic,
                                fontSize = 12.sp,
                                color = colors.primary
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = null,
                            tint = Color.Gray
                        )
                    }
                    
                    Text(
                        text = "Standard (Shafi, Maliki, Hanbali) uses shadow factor 1. Hanafi uses shadow factor 2 (later Asr).",
                        fontSize = 12.sp,
                        color = Color.Gray,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
    
    // Method Picker Dialog
    if (showMethodPicker) {
        AlertDialog(
            onDismissRequest = { showMethodPicker = false },
            title = { Text("Select Method") },
            text = {
                LazyColumn {
                    items(CalculationMethod.values().toList()) { method ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedMethod = method.name
                                    PrayerPreferences.saveCalculationMethod(context, method.name)
                                    showMethodPicker = false
                                }
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = method.displayName,
                                    fontWeight = FontWeight.Medium
                                )
                                val params = PrayerTimeCalculator.getParameters(method)
                                val desc = "Fajr ${params.fajrAngle}°, Isha ${if (params.ishaAngle == 0.0) "${params.ishaInterval}m" else "${params.ishaAngle}°"}"
                                Text(
                                    text = desc,
                                    fontSize = 12.sp,
                                    color = Color.Gray
                                )
                            }
                            if (method.name == selectedMethod) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Selected",
                                    tint = colors.primary
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showMethodPicker = false }) {
                    Text("Cancel")
                }
            }
        )
    }
    
    // Juristic Method Picker Dialog
    if (showJuristicPicker) {
        AlertDialog(
            onDismissRequest = { showJuristicPicker = false },
            title = { Text("Select Asr Method") },
            text = {
                Column {
                    listOf("Standard", "Hanafi").forEach { method ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedJuristic = method
                                    PrayerPreferences.saveJuristicMethod(context, method)
                                    showJuristicPicker = false
                                }
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = method,
                                modifier = Modifier.weight(1f)
                            )
                            if (method == selectedJuristic) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Selected",
                                    tint = colors.primary
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showJuristicPicker = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
