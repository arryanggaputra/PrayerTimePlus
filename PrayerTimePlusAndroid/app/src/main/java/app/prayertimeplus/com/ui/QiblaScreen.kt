package app.prayertimeplus.com.ui

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.hardware.GeomagneticField
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun QiblaScreen(
    modifier: Modifier = Modifier,
    latitude: Double = 0.0,
    longitude: Double = 0.0,
    locationText: String = "Unknown Location"
) {
    val context = LocalContext.current
    val sensorManager = remember { context.getSystemService(android.content.Context.SENSOR_SERVICE) as SensorManager }

    var currentAzimuth by remember { mutableStateOf(0f) }

    // Calculate Qibla direction (Kaaba location: 21.4225° N, 39.8262° E)
    val qiblaDirection = remember(latitude, longitude) {
        calculateQiblaDirection(latitude, longitude)
    }

    val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val vibratorManager = context.getSystemService(android.content.Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
        vibratorManager.defaultVibrator
    } else {
        context.getSystemService(android.content.Context.VIBRATOR_SERVICE) as Vibrator
    }

    // Alignment logic
    var isAligned by remember { mutableStateOf(false) }
    
    LaunchedEffect(currentAzimuth, qiblaDirection) {
         // Compass azimuth is 0 at North, increasing clockwise.
         // Qibla direction is degrees from North clockwise.
         // We align phone top to Qibla.
         // Phone top azimuth is `currentAzimuth`.
         // We want `currentAzimuth` to equal `qiblaDirection`.
         
         val diff = kotlin.math.abs(currentAzimuth - qiblaDirection)
         val normalizedDiff = if (diff > 180) 360 - diff else diff
         
         val aligned = normalizedDiff < 3 // 3 degrees threshold
         
         if (aligned != isAligned) {
             // Trigger Haptic on state change (enter or exit)
             if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                 vibrator.vibrate(VibrationEffect.createOneShot(50, VibrationEffect.DEFAULT_AMPLITUDE))
             } else {
                 vibrator.vibrate(50)
             }
         }
         isAligned = aligned
    }

    DisposableEffect(Unit) {
        val rotationSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                event?.let {
                    val rotationMatrix = FloatArray(9)
                    SensorManager.getRotationMatrixFromVector(rotationMatrix, it.values)
                    val orientation = FloatArray(3)
                    SensorManager.getOrientation(rotationMatrix, orientation)
                    var azimuth = Math.toDegrees(orientation[0].toDouble()).toFloat()
                    
                    // Correct for Magnetic Declination to get True North
                    val geoField = GeomagneticField(
                        latitude.toFloat(),
                        longitude.toFloat(),
                        0f, // Altitude
                        System.currentTimeMillis()
                    )
                    azimuth += geoField.declination
                    
                    // Normalize azimuth to 0-360
                    val targetAzimuth = (azimuth + 360) % 360

                    // Calculate shortest difference between target and current
                    var diff = targetAzimuth - currentAzimuth
                    if (diff > 180) diff -= 360
                    if (diff < -180) diff += 360
                    
                    // Adaptive alpha based on how fast we are rotating (similar to iOS)
                    // 0.05 for stability when still
                    // 0.12 for normal movement
                    // 0.28 for fast rotation
                    val absDiff = kotlin.math.abs(diff)
                    val alpha = when {
                        absDiff < 1.5 -> 0.05f
                        absDiff < 6.0 -> 0.12f
                        else -> 0.28f
                    }
                    
                    // Apply low-pass filter
                    currentAzimuth = (currentAzimuth + alpha * diff + 360) % 360
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }

        sensorManager.registerListener(listener, rotationSensor, SensorManager.SENSOR_DELAY_GAME)

        onDispose {
            sensorManager.unregisterListener(listener)
        }
    }

    val colors = MaterialTheme.colorScheme

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Qibla Compass",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = colors.onBackground
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = locationText,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onBackground.copy(alpha = 0.7f)
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Qibla Direction: ${qiblaDirection.toInt()}°",
            style = MaterialTheme.typography.bodyLarge.copy(
                shadow = if (isAligned) Shadow(color = Color.Green, blurRadius = 20f) else null
            ),
            fontWeight = FontWeight.SemiBold,
            color = if (isAligned) Color.Green else colors.primary
        )

        Spacer(modifier = Modifier.weight(1f))

        // Compass
        Box(
            modifier = Modifier
                .size(300.dp)
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            CompassView(
                currentAzimuth = currentAzimuth,
                qiblaDirection = qiblaDirection,
                isAligned = isAligned
            )
        }

        Spacer(modifier = Modifier.weight(1f))

        // Instructions
        Text(
            text = "Point your device flat and rotate until the arrow points to the Kaaba",
            style = MaterialTheme.typography.bodySmall,
            color = colors.onBackground.copy(alpha = 0.6f),
            modifier = Modifier.padding(horizontal = 32.dp)
        )

        Spacer(modifier = Modifier.height(20.dp))
    }
}

@Composable
fun CompassView(
    currentAzimuth: Float,
    qiblaDirection: Float,
    isAligned: Boolean
) {
    val colors = MaterialTheme.colorScheme

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        // Compass circle and markings
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .rotate(-currentAzimuth)
        ) {
            val radius = size.minDimension / 2
            val center = Offset(size.width / 2, size.height / 2)

            // Outer circle
            drawCircle(
                color = if (isAligned) Color.Green.copy(alpha = 0.6f) else colors.primary.copy(alpha = 0.3f),
                radius = radius,
                center = center,
                style = Stroke(width = if (isAligned) 4.dp.toPx() else 2.dp.toPx())
            )
            
            if (isAligned) {
                 drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.Green.copy(alpha=0.3f), Color.Transparent),
                        center = center,
                        radius = radius * 1.2f
                    ),
                    radius = radius * 1.2f,
                    center = center
                 )
            }

            // Inner circle
            drawCircle(
                color = colors.primary.copy(alpha = 0.1f),
                radius = radius * 0.9f,
                center = center,
                style = Stroke(width = 1.dp.toPx())
            )

            // Cardinal directions
            val directions = listOf("N", "E", "S", "W")
            directions.forEachIndexed { index, direction ->
                val angle = index * 90f
                rotate(angle, center) {
                    val lineStart = Offset(center.x, center.y - radius * 0.9f)
                    val lineEnd = Offset(center.x, center.y - radius)
                    drawLine(
                        color = if (direction == "N") Color.Red else colors.onBackground,
                        start = lineStart,
                        end = lineEnd,
                        strokeWidth = if (direction == "N") 4.dp.toPx() else 2.dp.toPx()
                    )
                }
            }

            // Minor tick marks
            for (i in 0 until 360 step 10) {
                if (i % 90 != 0) {
                    rotate(i.toFloat(), center) {
                        val lineStart = Offset(center.x, center.y - radius * 0.95f)
                        val lineEnd = Offset(center.x, center.y - radius)
                        drawLine(
                            color = colors.onBackground.copy(alpha = 0.3f),
                            start = lineStart,
                            end = lineEnd,
                            strokeWidth = 1.dp.toPx()
                        )
                    }
                }
            }

            // Qibla direction arrow (pointing to Kaaba)
            rotate(qiblaDirection, center) {
                val arrowPath = Path().apply {
                    moveTo(center.x, center.y - radius * 0.7f)
                    lineTo(center.x - 15.dp.toPx(), center.y - radius * 0.5f)
                    lineTo(center.x, center.y - radius * 0.6f)
                    lineTo(center.x + 15.dp.toPx(), center.y - radius * 0.5f)
                    close()
                }
                drawPath(
                    path = arrowPath,
                    color = Color(0xFF00C853) // Green for Qibla
                )
            }
        }

        // Center dot (device orientation indicator)
        Box(
            modifier = Modifier
                .size(16.dp)
                .background(colors.primary, CircleShape)
        )

        // Direction labels (these stay fixed in screen space)
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "N",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Red,
                modifier = Modifier.offset(y = (-10).dp)
            )

            Text(
                text = "S",
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                color = colors.onBackground,
                modifier = Modifier.offset(y = 10.dp)
            )
        }

        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "W",
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                color = colors.onBackground,
                modifier = Modifier.offset(x = (-10).dp)
            )

            Text(
                text = "E",
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                color = colors.onBackground,
                modifier = Modifier.offset(x = 10.dp)
            )
        }
    }
}

// Calculate Qibla direction from current location to Kaaba
fun calculateQiblaDirection(latitude: Double, longitude: Double): Float {
    // Kaaba coordinates
    val kaabaLat = Math.toRadians(21.4225)
    val kaabaLng = Math.toRadians(39.8262)

    val currentLat = Math.toRadians(latitude)
    val currentLng = Math.toRadians(longitude)

    val deltaLng = kaabaLng - currentLng

    val y = sin(deltaLng) * cos(kaabaLat)
    val x = cos(currentLat) * sin(kaabaLat) - sin(currentLat) * cos(kaabaLat) * cos(deltaLng)

    val bearing = Math.toDegrees(atan2(y, x))

    return ((bearing + 360) % 360).toFloat()
}

