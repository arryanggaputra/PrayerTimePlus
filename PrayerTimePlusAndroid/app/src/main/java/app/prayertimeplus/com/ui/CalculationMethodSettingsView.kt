package app.prayertimeplus.com.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.prayertimeplus.com.utils.CalculationMethod
import app.prayertimeplus.com.utils.PrayerPreferences
import app.prayertimeplus.com.ui.components.CalculationMethodList

@Composable
fun CalculationMethodSettingsView(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedMethod by remember { 
        mutableStateOf(
            try {
                CalculationMethod.valueOf(PrayerPreferences.getCalculationMethod(context))
            } catch (e: Exception) {
                CalculationMethod.MWL
            }
        ) 
    }
    
    var selectedJuristic by remember {
        mutableStateOf(PrayerPreferences.getJuristicMethod(context))
    }
    
    // Theme colors
    val colors = MaterialTheme.colorScheme

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        // Gradient Header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    brush = Brush.horizontalGradient(
                        colors = listOf(colors.primary, colors.secondary)
                    )
                )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .height(56.dp)
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Back",
                            tint = colors.onPrimary
                        )
                    }
                    Text(
                        text = "Calculation Method",
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.onPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
             Spacer(modifier = Modifier.height(20.dp))

             // Juristic Method Section
             Text(
                text = "Asr Method (Juristic)",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(bottom = 8.dp, start = 4.dp)
            )
            
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 1.dp,
                modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp)
            ) {
                Column {
                    JuristicRow(
                        title = "Standard (Shafi, Maliki, Hanbali)",
                        isSelected = selectedJuristic == "STANDARD",
                        onClick = { 
                            selectedJuristic = "STANDARD"
                            PrayerPreferences.saveJuristicMethod(context, "STANDARD")
                        }
                    )
                    // Divider
                    Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Color.LightGray.copy(alpha = 0.2f)))
                    
                    JuristicRow(
                        title = "Hanafi",
                        isSelected = selectedJuristic == "HANAFI",
                        onClick = { 
                            selectedJuristic = "HANAFI"
                            PrayerPreferences.saveJuristicMethod(context, "HANAFI")
                        }
                    )
                }
            }
             
             Text(
                text = "Calculation Method",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(bottom = 8.dp, start = 4.dp)
            )

            // Reused List Component
            // Wrapped in a Surface for card effect
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 2.dp,
                modifier = Modifier.weight(1f).fillMaxWidth()
            ) {
                CalculationMethodList(
                    selectedMethod = selectedMethod,
                    onMethodSelected = { method ->
                        selectedMethod = method
                        PrayerPreferences.saveCalculationMethod(context, method.name)
                    },
                    modifier = Modifier.padding(8.dp)
                )
            }
            
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
private fun JuristicRow(
    title: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        if (isSelected) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = "Selected",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
