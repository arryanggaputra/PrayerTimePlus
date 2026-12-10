package app.prayertimeplus.com.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.prayertimeplus.com.billing.TipJarManager
import app.prayertimeplus.com.billing.TipJarMessage
import app.prayertimeplus.com.billing.TipOption
import app.prayertimeplus.com.ui.components.AppHeader

private val GoldAccent = Color(0xFFD4AF37)

@Composable
fun TipJarScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val manager = remember { TipJarManager(context) }
    val state by manager.state.collectAsState()

    DisposableEffect(manager) {
        manager.connect()
        onDispose { manager.disconnect() }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFCFCFC))
    ) {
        AppHeader(title = "Support the App", onBack = onBack)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Favorite,
                contentDescription = null,
                tint = GoldAccent,
                modifier = Modifier
                    .padding(top = 8.dp)
                    .size(44.dp)
            )

            Text(
                text = "Prayer Time Plus is free, with no ads and no tracking. If it helps you, a tip keeps it that way.",
                fontSize = 14.sp,
                color = Color.Gray,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 8.dp)
            )

            when {
                state.loading -> CircularProgressIndicator(modifier = Modifier.padding(24.dp))
                state.unavailable -> {
                    Text(
                        text = "Tips are not available right now.",
                        fontSize = 14.sp,
                        color = Color.Gray,
                        modifier = Modifier.padding(top = 16.dp)
                    )
                    TextButton(onClick = { manager.connect() }) {
                        Text("Try Again")
                    }
                }
                else -> state.tips.forEach { tip ->
                    TipRow(
                        tip = tip,
                        isPurchasing = state.purchasingId == tip.id,
                        enabled = state.purchasingId == null,
                        onClick = { context.findActivity()?.let { manager.purchase(it, tip) } }
                    )
                }
            }

            Text(
                text = "Tips are optional and unlock no extra features.",
                fontSize = 12.sp,
                color = Color.Gray,
                textAlign = TextAlign.Center
            )
        }
    }

    state.message?.let { message ->
        val (title, body) = when (message) {
            TipJarMessage.THANK_YOU -> "Thank you!" to "JazakAllahu khairan for supporting Prayer Time Plus."
            TipJarMessage.PENDING -> "Payment Pending" to "Your tip will go through once the payment is confirmed."
            TipJarMessage.FAILED -> "Purchase Failed" to "The purchase could not be completed. Please try again."
        }
        AlertDialog(
            onDismissRequest = { manager.clearMessage() },
            confirmButton = {
                TextButton(onClick = { manager.clearMessage() }) { Text("OK") }
            },
            title = { Text(title) },
            text = { Text(body) }
        )
    }
}

@Composable
private fun TipRow(
    tip: TipOption,
    isPurchasing: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.CardGiftcard,
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(24.dp)
            )

            Spacer(modifier = Modifier.width(16.dp))

            Text(
                text = tip.title,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )

            Button(
                onClick = onClick,
                enabled = enabled,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.widthIn(min = 92.dp)
            ) {
                if (isPurchasing) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                } else {
                    Text(text = tip.price, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
