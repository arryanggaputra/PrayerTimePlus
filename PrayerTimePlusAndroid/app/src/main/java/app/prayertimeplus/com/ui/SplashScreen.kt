package app.prayertimeplus.com.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.prayertimeplus.com.R

@Composable
fun SplashScreen(
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(colors.primary, colors.secondary)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // App Icon or Logo
            // Using a simple icon or text if resource not guaranteed
            // Assuming we have an icon, else fall back to text
            // Image(painter = painterResource(id = R.drawable.ic_launcher_foreground), contentDescription = "Logo")
            
            Text(
                text = "PrayerTimePlus",
                color = Color.White,
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.displaySmall
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            Text(
                text = "Accurate Prayer Times & Qibla",
                color = Color.White.copy(alpha = 0.8f),
                fontSize = 16.sp,
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}
