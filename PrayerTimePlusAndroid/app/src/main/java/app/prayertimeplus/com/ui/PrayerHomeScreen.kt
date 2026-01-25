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
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.filled.Info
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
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
                    .padding(20.dp)
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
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
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = calculationMethodName,
                                color = onPrimary.copy(alpha = 0.5f),
                                fontSize = 10.sp,
                                lineHeight = 11.sp
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                    .widthIn(max = 150.dp)
                                    .clickable { onLocationClick() }
                                    .basicMarquee(
                                        iterations = Int.MAX_VALUE,
                                        delayMillis = 2000,
                                        initialDelayMillis = 2000
                                    ),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.NearMe,
                                contentDescription = "Location",
                                tint = onPrimary.copy(alpha = 0.8f),
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = locationText,
                                color = onPrimary.copy(alpha = 0.8f),
                                fontSize = 12.sp,
                                maxLines = 1
                            )
                        }
                    }

                    Column(modifier = Modifier.fillMaxWidth().weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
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
                    // Show either loading spinner or error UI with retry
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

    // --- PREMIUM UI (Populated State) ---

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

    Column(modifier = modifier.fillMaxSize().background(appBackground)) {
        // Header with new theme colors
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.4f)
                .background(brush = Brush.linearGradient(colors = listOf(colors.primary, colors.secondary)))
                .statusBarsPadding()
                .padding(20.dp)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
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
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = calculationMethodName,
                            color = onPrimary.copy(alpha = 0.5f),
                            fontSize = 10.sp,
                            lineHeight = 11.sp
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = "Location",
                            tint = onPrimary.copy(alpha = 0.8f),
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = locationText,
                            color = onPrimary.copy(alpha = 0.8f),
                            fontSize = 12.sp,
                            modifier = Modifier
                                .widthIn(max = 150.dp)
                                .clickable { onLocationClick() }
                                .basicMarquee(
                                    iterations = Int.MAX_VALUE,
                                    delayMillis = 2000,
                                    initialDelayMillis = 2000
                                ),
                            maxLines = 1
                        )
                    }
                }

                Column(modifier = Modifier.fillMaxWidth().weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Text(text = "Current Time", color = onPrimary.copy(alpha = 0.9f), style = MaterialTheme.typography.bodyMedium)
                    Text(
                        text = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(now.time),
                        color = onPrimary,
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                        fontSize = 48.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = "Next: ${nextPrayer.name.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }}", color = onPrimary.copy(alpha = 0.75f), fontSize = 12.sp)
                    Surface(color = onPrimary.copy(alpha = 0.15f), shape = RoundedCornerShape(8.dp)) {
                        Text(text = countdownText, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp), color = onPrimary, fontFamily = FontFamily.Serif, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }

        // List panel
        Column(modifier = Modifier
            .fillMaxWidth()
            .weight(0.6f)
            .offset(y = (-20).dp)
            .background(appBackground, shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
            .padding(horizontal = 16.dp, vertical = 20.dp)
        ) {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), userScrollEnabled = false) {
                itemsIndexed(prayers) { index, p ->
                    val pMinutes = timeToMinutes(p.timeText)
                    val isNext = p.name == nextPrayer.name

                    // Current prayer is the one that has started but next prayer hasn't
                    // Find the last prayer that has passed.
                    val foundIndex = prayers.indexOfLast { timeToMinutes(it.timeText) <= nowMinutes }
                    
                    // Logic fix: If foundIndex is -1 (meaning it's early morning before Fajr, e.g. 00:15),
                    // then the current active prayer is technically Isha from "yesterday".
                    // Since we are showing today's list, we highlight Isha (last item) as the active period.
                    val currentPrayerIndex = if (foundIndex == -1) prayers.lastIndex else foundIndex
                    
                    val isCurrent = currentPrayerIndex >= 0 && index == currentPrayerIndex

                    // Past prayers are those before the current prayer
                    // For the wrap-around case (index == -1 -> lastIndex), 
                    // ALL prayers in the list are "future" relative to 00:15, so none should be "past".
                    // If foundIndex != -1, standard logic applies.
                    val isPast = if (foundIndex == -1) false else (pMinutes < nowMinutes && !isCurrent)

                    PrayerRow(prayer = p, isNext = isNext, isPast = isPast, isCurrent = isCurrent)
                }
            }

            // Calculation Method Hint
            CalculationMethodHint(
                methodName = calculationMethodName,
                onClick = onCalculationMethodClick
            )

            Spacer(modifier = Modifier.weight(1f))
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
                .padding(horizontal = 4.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Info,
                contentDescription = "Calculation Method",
                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Method: $methodName",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                fontSize = 11.sp
            )
        }
    }
}

@Composable
fun PrayerRow(prayer: PrayerItem, isNext: Boolean, isPast: Boolean, isCurrent: Boolean = false) {
    val colors = MaterialTheme.colorScheme
    val contentAlpha = if (isPast) 0.45f else 1f
    val animatedAlpha by animateFloatAsState(targetValue = contentAlpha, animationSpec = tween(durationMillis = 300))

    Row(modifier = Modifier
        .fillMaxWidth()
        .then(
            if (isCurrent) {
                Modifier.background(
                    brush = Brush.linearGradient(colors = listOf(colors.primary, colors.secondary)),
                    shape = RoundedCornerShape(12.dp)
                )
            } else {
                Modifier.background(colors.surface, shape = RoundedCornerShape(12.dp))
            }
        )
        .padding(horizontal = 12.dp, vertical = 12.dp)
        .alpha(animatedAlpha),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            val icon = when (prayer.name.lowercase(Locale.getDefault())) {
                "fajr" -> Icons.Default.WbTwilight        // Dawn/early morning twilight
                "sunrise" -> Icons.Default.LightMode      // Sunrise
                "dhuhr" -> Icons.Default.Brightness7      // Midday bright sun
                "asr" -> Icons.Default.Brightness5        // Afternoon sun
                "maghrib" -> Icons.Default.WbTwilight     // Sunset/evening twilight
                "isha" -> Icons.Default.NightsStay        // Night/moon
                else -> Icons.Default.Brightness7
            }
            val iconColor = if (isCurrent) colors.onPrimary.copy(alpha = 0.8f) else colors.onSurface.copy(alpha = 0.6f)
            val textColor = if (isCurrent) colors.onPrimary else colors.onSurface

            Icon(imageVector = icon, contentDescription = prayer.name, tint = iconColor)
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(text = prayer.name, fontWeight = FontWeight.SemiBold, color = textColor)
                when {
                    isCurrent -> Text(text = "Now", color = colors.onPrimary.copy(alpha = 0.9f), style = MaterialTheme.typography.labelSmall)
                    isNext -> Text(text = "Upcoming", color = colors.primary, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        Text(text = prayer.timeText, fontWeight = FontWeight.Bold, color = if (isCurrent) colors.onPrimary else colors.onSurface, fontFamily = FontFamily.Serif)
    }
}
