package app.prayertimeplus.com.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import app.prayertimeplus.com.R
import app.prayertimeplus.com.utils.CalculationMethod
import app.prayertimeplus.com.utils.PrayerPreferences
import kotlinx.coroutines.launch
import androidx.compose.foundation.ExperimentalFoundationApi

@OptIn(ExperimentalFoundationApi::class, ExperimentalAnimationApi::class)
@Composable
fun OnboardingScreen(
    onFinish: () -> Unit
) {
    // Native Compose Pager State (no Accompanist)
    // Assuming Compose BOM is recent enough. If not, we fall back to manual layout if build fails, but logic suggests it is used.
    // However, build.gradle doesn't show specific version, just BOM. Let's assume standard Pager is available.
    // If "pagerState" is hard to usage without imports, we will use a simple AnimatedContent or Crossfade custom implementation to be safe from dependency hell.
    // Given the previous error, let's use a simple CUSTOM state pager to guarantee success without adding libs.
    
    var currentPage by remember { mutableStateOf(0) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    // Onboarding State
    var locationGranted by remember { mutableStateOf(PrayerPreferences.useGps(context)) }
    var selectedMethod by remember { 
        mutableStateOf(
            try {
                CalculationMethod.valueOf(PrayerPreferences.getCalculationMethod(context))
            } catch (e: Exception) {
                CalculationMethod.MWL
            }
        ) 
    }

    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // Simple manually implemented Pager using AnimatedContent (safe from experimental/version issues)
        androidx.compose.animation.AnimatedContent(
            targetState = currentPage,
            transitionSpec = {
                if (targetState > initialState) {
                    slideInHorizontally { width -> width } + fadeIn() with
                    slideOutHorizontally { width -> -width } + fadeOut()
                } else {
                    slideInHorizontally { width -> -width } + fadeIn() with
                    slideOutHorizontally { width -> width } + fadeOut()
                }
            }
        ) { page ->
             when (page) {
                0 -> WelcomePage(
                    onNext = { currentPage = 1 }
                )
                1 -> LocationPermissionPage(
                    isGranted = locationGranted,
                    onGrant = { 
                        locationGranted = true
                        PrayerPreferences.saveUseGps(context, true)
                        currentPage = 2
                    },
                    onSkip = {
                        PrayerPreferences.saveUseGps(context, false)
                        currentPage = 2
                    }
                )
                2 -> CalculationMethodPage(
                    initialMethod = selectedMethod,
                    onMethodSelected = { method ->
                        selectedMethod = method
                        PrayerPreferences.saveCalculationMethod(context, method.name)
                    },
                    onFinish = {
                        PrayerPreferences.setOnboardingCompleted(context, true)
                        onFinish()
                    }
                )
            }
        }
    }
}

@Composable
fun WelcomePage(onNext: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Spacer(modifier = Modifier.weight(1f))
        
        // Icon / Logo Placeholder
        Box(
            modifier = Modifier
                .size(120.dp)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Archive, // Placeholder for App Icon
                contentDescription = null,
                modifier = Modifier.size(64.dp),
                tint = MaterialTheme.colorScheme.primary
            )
        }
        
        Spacer(modifier = Modifier.height(40.dp))
        
        Text(
            text = "Prayer Time Plus",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        Text(
            text = "Accurate prayer times, wherever you are. Beautifully designed for your peace of mind.",
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyLarge,
            color = Color.Gray
        )
        
        Spacer(modifier = Modifier.weight(1f))
        
        Button(
            onClick = onNext,
            modifier = Modifier.fillMaxWidth().height(50.dp),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text("Get Started")
        }
        Spacer(modifier = Modifier.height(20.dp))
    }
}

@Composable
fun LocationPermissionPage(
    isGranted: Boolean,
    onGrant: () -> Unit,
    onSkip: () -> Unit
) {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                      permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            onGrant()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Spacer(modifier = Modifier.weight(1f))
        
        Box(
            modifier = Modifier
                .size(120.dp)
                .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.1f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.LocationOn,
                contentDescription = null,
                modifier = Modifier.size(64.dp),
                tint = MaterialTheme.colorScheme.secondary
            )
        }
        
        Spacer(modifier = Modifier.height(40.dp))
        
        Text(
            text = "Enable Location",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        Text(
            text = "To provide accurate prayer times for your exact position, we need access to your location.",
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyMedium,
            color = Color.Gray
        )
        
        Spacer(modifier = Modifier.weight(1f))
        
        Button(
            onClick = {
                if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                    onGrant()
                } else {
                    launcher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                }
            },
            modifier = Modifier.fillMaxWidth().height(50.dp),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text("Enable Location Access")
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        TextButton(onClick = onSkip) {
            Text("Enter Location Manually", color = Color.Gray)
        }
        Spacer(modifier = Modifier.height(20.dp))
    }
}

@Composable
fun CalculationMethodPage(
    initialMethod: CalculationMethod,
    onMethodSelected: (CalculationMethod) -> Unit,
    onFinish: () -> Unit
) {
    var selected by remember { mutableStateOf(initialMethod) }
    // Top 5 common methods usually
    val commonMethods = listOf(
        CalculationMethod.MWL,
        CalculationMethod.ISNA,
        CalculationMethod.EGYPT,
        CalculationMethod.MAKKAH,
        CalculationMethod.KARACHI,
        CalculationMethod.INDONESIA,
        CalculationMethod.TURKEY
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(40.dp))
        
        Text(
            text = "Calculation Method",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        
        Spacer(modifier = Modifier.height(8.dp))
        
        Text(
            text = "Select the convention used in your region.",
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyMedium,
            color = Color.Gray
        )
        
        Spacer(modifier = Modifier.height(24.dp))
        
        // List
        Column(
            modifier = Modifier.weight(1f).fillMaxWidth()
        ) {
            commonMethods.forEach { method ->
                 Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (selected == method) MaterialTheme.colorScheme.primary.copy(alpha = 0.1f) else Color.Transparent)
                        .selectable(selected = (selected == method), onClick = { 
                            selected = method 
                            onMethodSelected(method)
                        })
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = method.displayName,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (selected == method) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                    )
                    if (selected == method) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Selected",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
        
        Button(
            onClick = onFinish,
            modifier = Modifier.fillMaxWidth().height(50.dp),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text("Complete Setup")
        }
        Spacer(modifier = Modifier.height(20.dp))
    }
}
