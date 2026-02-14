@file:Suppress("unused")

package app.prayertimeplus.com.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Brightness5
import androidx.compose.material.icons.filled.Brightness7
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.*
import kotlinx.coroutines.delay

// Model
data class PrayerItem(
    val name: String,
    val timeText: String
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PrayerHomeScreen(
    modifier: Modifier = Modifier,
    locationText: String = "Surabaya, Indonesia",
    prayers: List<PrayerItem> = emptyList(),
    isLoading: Boolean = false,
    errorMessage: String? = null,
    onRetry: () -> Unit = {},
    hijriDate: String? = null,
    calculationMethodName: String = "",
    onLocationClick: () -> Unit = {},
    onCalculationMethodClick: () -> Unit = {}
) {
    // Use colors from the Material theme so the UI stays consistent with the forced light theme
    val colors = MaterialTheme.colorScheme
    val appBackground = colors.background
    val onPrimary = colors.onPrimary

    // Live clock state
    var now by remember { mutableStateOf(Calendar.getInstance()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = Calendar.getInstance()
            delay(1000L)
        }
    }

    val nowMinutes = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)

    fun timeToMinutes(t: String): Int {
        val parts = t.split(':')
        return (parts.getOrNull(0)?.toIntOrNull() ?: 0) * 60 + (parts.getOrNull(1)?.toIntOrNull() ?: 0)
    }
    
    // LOG: Show what location is being displayed
    val context = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(locationText, prayers.size) {
        android.util.Log.i("HomeScreen", "HOME: locationText=$locationText, prayers=${prayers.size}")
        android.util.Log.i("HomeScreen", "HOME: Preferences - City: ${app.prayertimeplus.com.utils.PrayerPreferences.getCity(context)}")
        android.util.Log.i("HomeScreen", "HOME: Preferences - Country: ${app.prayertimeplus.com.utils.PrayerPreferences.getCountry(context)}")
    }

    // If we have no prayers yet (loading / network failure), show a safe fallback UI
    if (prayers.isEmpty()) {
        Column(modifier = modifier.fillMaxSize().background(appBackground)) {
            // Header with new theme colors
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.4f)
                    .background(brush = Brush.linearGradient(colors = listOf(colors.primary, colors.secondary)))
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 20.dp)
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Top Row: Date & Location (iOS Style)
                    Row(
                        modifier = Modifier.fillMaxWidth(), 
                        horizontalArrangement = Arrangement.SpaceBetween, 
                        verticalAlignment = Alignment.Top
                    ) {
                        // Date Section
                        Column {
                            val dateFmt = SimpleDateFormat("EEEE, d MMM", Locale.getDefault())
                            Text(
                                text = dateFmt.format(now.time).uppercase(Locale.getDefault()),
                                color = onPrimary.copy(alpha = 0.85f),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                lineHeight = 14.sp
                            )
                            Text(
                                text = hijriDate ?: "—",
                                color = onPrimary.copy(alpha = 0.65f),
                                fontSize = 11.sp,
                                modifier = Modifier.offset(y = (-2).dp)
                            )
                        }

                        // Location Button (iOS Style: Translucent Pill)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .background(Color.White.copy(alpha = 0.1f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                .widthIn(max = 150.dp)
                                .clickable { onLocationClick() }
                        ) {
                            Icon(
                                imageVector = Icons.Filled.LocationOn, // Or NearMe to match iOS "location.fill"
                                contentDescription = "Location",
                                tint = onPrimary.copy(alpha = 0.8f),
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = locationText,
                                color = onPrimary.copy(alpha = 0.8f),
                                fontSize = 12.sp,
                                maxLines = 1,
                                modifier = Modifier.basicMarquee(
                                    iterations = Int.MAX_VALUE,
                                    delayMillis = 2000,
                                    initialDelayMillis = 2000
                                )
                            )
                        }
                    }

                    // Center Content
                    Column(
                        modifier = Modifier.fillMaxWidth().weight(1f), 
                        horizontalAlignment = Alignment.CenterHorizontally, 
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(text = "Current Time", color = onPrimary.copy(alpha = 0.9f), style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(now.time),
                            color = onPrimary,
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold,
                            fontSize = 48.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(text = "Next: —", color = onPrimary.copy(alpha = 0.75f), fontSize = 12.sp)
                        Surface(color = onPrimary.copy(alpha = 0.15f), shape = RoundedCornerShape(8.dp)) {
                            Text(text = "--:--:--", modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp), color = onPrimary, fontFamily = FontFamily.Serif, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }

            // Loading / empty state for prayer list
            Column(modifier = Modifier
                .fillMaxWidth()
                .weight(0.6f)
                .offset(y = (-20).dp)
                .background(appBackground, shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .padding(horizontal = 16.dp, vertical = 20.dp)
            ) {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    if (isLoading) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator()
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Loading prayer times…", style = MaterialTheme.typography.bodySmall)
                        }
                    } else if (!errorMessage.isNullOrBlank()) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(text = "Failed to load prayer times", style = MaterialTheme.typography.titleSmall)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(text = errorMessage, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                            Spacer(modifier = Modifier.height(12.dp))
                            androidx.compose.material3.Button(onClick = onRetry) {
                                Text("Retry")
                            }
                        }
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("No prayer times available", style = MaterialTheme.typography.bodySmall)
                            Spacer(modifier = Modifier.height(8.dp))
                            androidx.compose.material3.Button(onClick = onRetry) {
                                Text("Retry")
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
            }
        }
        return
    }

    // --- POPULATED STATE (With iOS UI Mappings) ---

    // safe: prayers is not empty here
    val nextIndex = prayers.indexOfFirst { timeToMinutes(it.timeText) > nowMinutes }.let { if (it == -1) 0 else it }
    val nextPrayer = prayers[nextIndex]

    // countdown to next
    val nextParts = nextPrayer.timeText.split(":").mapNotNull { it.toIntOrNull() }
    val nextCal = Calendar.getInstance().apply {
        if (nextParts.size >= 2) set(Calendar.HOUR_OF_DAY, nextParts[0]).also { set(Calendar.MINUTE, nextParts[1]) }
        set(Calendar.SECOND, 0)
        if (timeInMillis <= now.timeInMillis) add(Calendar.DAY_OF_MONTH, 1)
    }
    val diffMs = nextCal.timeInMillis - now.timeInMillis
    val h = (diffMs / 3600000).toInt()
    val m = ((diffMs / 60000) % 60).toInt()
    val s = ((diffMs / 1000) % 60).toInt()
    val countdownText = String.format(Locale.getDefault(), "%02d:%02d:%02d", h, m, s)



    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Yellow)
    ) {
        val maxHeight = maxHeight
        val headerHeight = maxHeight * 0.4f
        // We want the bottom panel to take 60% of screen height + 20dp overlap
        // It will be aligned to BottomCenter so it goes all the way down
        val bottomPanelHeight = (maxHeight * 0.6f) + 20.dp

        /* =======================
         * HEADER (TOP GRADIENT)
         * ======================= */
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(headerHeight)
                .align(Alignment.TopCenter)
                .background(
                    brush = Brush.linearGradient(
                        colors = listOf(colors.primary, colors.secondary)
                    )
                )
                .statusBarsPadding()
                .padding(horizontal = 20.dp, vertical = 20.dp)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {

                // --- Top Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column {
                        val dateFmt =
                            SimpleDateFormat("EEEE, d MMM", Locale.getDefault())
                        Text(
                            text = dateFmt.format(now.time)
                                .uppercase(Locale.getDefault()),
                            color = onPrimary.copy(alpha = 0.85f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = hijriDate ?: "—",
                            color = onPrimary.copy(alpha = 0.65f),
                            fontSize = 11.sp
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .background(
                                Color.White.copy(alpha = 0.12f),
                                RoundedCornerShape(12.dp)
                            )
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                            .widthIn(max = 160.dp)
                            .clickable { onLocationClick() }
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LocationOn,
                            contentDescription = null,
                            tint = onPrimary.copy(alpha = 0.8f),
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = locationText,
                            color = onPrimary.copy(alpha = 0.8f),
                            fontSize = 12.sp,
                            maxLines = 1,
                            modifier = Modifier.basicMarquee(
                                iterations = Int.MAX_VALUE
                            )
                        )
                    }
                }

                // --- Center Content
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "Current Time",
                        color = onPrimary.copy(alpha = 0.9f)
                    )

                    Text(
                        text = SimpleDateFormat(
                            "HH:mm:ss",
                            Locale.getDefault()
                        ).format(now.time),
                        color = onPrimary,
                        fontSize = 48.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Serif
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Next: ${nextPrayer.name}",
                        color = onPrimary.copy(alpha = 0.75f),
                        fontSize = 12.sp
                    )

                    Surface(
                        color = onPrimary.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = countdownText,
                            modifier = Modifier.padding(
                                horizontal = 6.dp,
                                vertical = 2.dp
                            ),
                            color = onPrimary,
                            fontFamily = FontFamily.Serif
                        )
                    }
                }
            }
        }

        /* =======================
         * BOTTOM PANEL (BLUE)
         * ======================= */
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(bottomPanelHeight)
                .align(Alignment.BottomCenter)
        ) {

            // 🔹 Background FULL HEIGHT
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        appBackground,
                        shape = RoundedCornerShape(
                            topStart = 24.dp,
                            topEnd = 24.dp
                        )
                    )
            )

            // 🔹 Content
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        start = 20.dp,
                        end = 20.dp,
                        top = 20.dp, // Content starts after the curve
                        bottom = 10.dp
                    )
            ) {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {

                    item {
                        CalculationMethodHint(
                            methodName = calculationMethodName,
                            onClick = onCalculationMethodClick
                        )
                    }

                    item {
                        Text(
                            text = "For precise prayer times, please select the calculation method that matches your local standard.",
                            fontSize = 11.sp,
                            lineHeight = 11.sp,
                            color = Color.Gray,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp)
                        )
                    }

                    itemsIndexed(prayers) { index, p ->
                        val pMinutes = timeToMinutes(p.timeText)
                        val foundIndex =
                            prayers.indexOfLast {
                                timeToMinutes(it.timeText) <= nowMinutes
                            }
                        val currentIndex =
                            if (foundIndex == -1)
                                prayers.lastIndex
                            else foundIndex

                        PrayerRow(
                            prayer = p,
                            isNext = p.name == nextPrayer.name,
                            isCurrent = index == currentIndex,
                            isPast = index < currentIndex
                        )
                    }
                }
            }
        }
    }

}

@Composable
fun CalculationMethodHint(
    methodName: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (methodName.isNotEmpty()) {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .clickable { onClick() }
                .padding(bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Info,
                contentDescription = "Info",
                tint = Color.Gray,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Calculation Method",
                fontSize = 12.sp,
                color = Color.Gray,
                maxLines = 1 // Ensure label doesn't wrap weirdly
            )
            // Weight ensures this text takes available space but respects the icon at the end
            Text(
                text = methodName,
                fontSize = 12.sp,
                lineHeight = 12.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.End,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 4.dp)
            )
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = "Select",
                tint = Color.Gray,
                modifier = Modifier.size(12.dp)
            )
        }
    }
}

@Composable
fun PrayerRow(prayer: PrayerItem, isNext: Boolean, isPast: Boolean, isCurrent: Boolean = false) {
    val colors = MaterialTheme.colorScheme
    val contentAlpha = if (isPast) 1f else 1f // iOS keeps opacity largely consistent, uses color to differentiate
    // But iOS "isPast" isn't explicitly dim, just not highlighted. "Current" is highlighted.
    
    val animatedAlpha by animateFloatAsState(targetValue = contentAlpha, animationSpec = tween(durationMillis = 300))

    // Log when this row is rendered/recomposed
    androidx.compose.runtime.SideEffect {
        android.util.Log.d("PrayerRow", "Rendering Row: ${prayer.name} - ${prayer.timeText} (Current: $isCurrent)")
    }

    Row(modifier = Modifier
        .fillMaxWidth()
        .shadow(
            elevation = 0.5.dp, // Subtle shadow like iOS
            shape = RoundedCornerShape(12.dp)
        )
        .then(
            if (isCurrent) {
                Modifier.background(
                    brush = Brush.horizontalGradient(colors = listOf(colors.primary, colors.secondary)),
                    shape = RoundedCornerShape(12.dp)
                )
            } else {
                Modifier.background(Color.White, shape = RoundedCornerShape(12.dp)) // iOS uses white/off-white
            }
        )
        .padding(horizontal = 12.dp, vertical = 10.dp) // iOS Padding
        .alpha(animatedAlpha),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left Side: Icon + Name
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            val icon = when (prayer.name.lowercase(Locale.getDefault())) {
                "fajr" -> Icons.Default.WbTwilight
                "sunrise" -> Icons.Default.LightMode
                "dhuhr" -> Icons.Default.Brightness7
                "asr" -> Icons.Default.Brightness5
                "maghrib" -> Icons.Default.WbTwilight
                "isha" -> Icons.Default.NightsStay
                else -> Icons.Default.Brightness7
            }
            // iOS icons are grey when inactive, white with some opacity when active
            val iconColor = if (isCurrent) colors.onPrimary.copy(alpha = 0.9f) else Color.Gray

            Icon(imageVector = icon, contentDescription = prayer.name, tint = iconColor)

            Column {
                Text(
                    text = prayer.name, 
                    fontWeight = FontWeight.SemiBold, 
                    color = if (isCurrent) colors.onPrimary else colors.onSurface
                )
                if (isCurrent) {
                    Text(text = "Now", color = colors.onPrimary.copy(alpha = 0.9f), style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        // Right Side: Time
        Text(
            text = prayer.timeText, 
            fontWeight = FontWeight.Bold, 
            color = if (isCurrent) colors.onPrimary else colors.onSurface, 
            fontFamily = FontFamily.Serif,
            style = MaterialTheme.typography.bodyLarge
        )
    }
}
