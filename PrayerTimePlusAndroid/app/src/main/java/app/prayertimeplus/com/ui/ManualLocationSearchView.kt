package app.prayertimeplus.com.ui

import android.location.Address
import android.location.Geocoder
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ManualLocationSearchView(
    onBack: () -> Unit,
    onLocationSelected: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    
    var searchText by remember { mutableStateOf("") }
    var searchResults by remember { mutableStateOf<List<Address>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    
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
                    text = "Select Location",
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                
                Spacer(modifier = Modifier.weight(1f))
                Spacer(modifier = Modifier.width(48.dp))
            }
        }
        
        // Search Bar
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            shape = RoundedCornerShape(12.dp),
            color = Color.White,
            shadowElevation = 2.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = "Search",
                    tint = Color.Gray
                )
                
                Spacer(modifier = Modifier.width(8.dp))
                
                TextField(
                    value = searchText,
                    onValueChange = { 
                        searchText = it
                        if (it.length >= 2) {
                            // Perform search
                            scope.launch {
                                isSearching = true
                                errorMessage = null
                                searchResults = performGeocoding(context, it)
                                isSearching = false
                            }
                        } else {
                            searchResults = emptyList()
                        }
                    },
                    placeholder = { Text("Search city (e.g. Jakarta, London)") },
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        disabledContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                    ),
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                
                if (searchText.isNotEmpty()) {
                    IconButton(onClick = { 
                        searchText = ""
                        searchResults = emptyList()
                    }) {
                        Icon(
                            imageVector = Icons.Default.Clear,
                            contentDescription = "Clear",
                            tint = Color.Gray
                        )
                    }
                }
            }
        }
        
        // Helper text
        if (searchText.isEmpty() && searchResults.isEmpty()) {
            Text(
                text = "Type the city name and results will appear",
                fontSize = 12.sp,
                color = Color.Gray,
                modifier = Modifier.padding(horizontal = 20.dp)
            )
        }
        
        // Loading indicator
        if (isSearching) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        }
        
        // Error message
        errorMessage?.let { error ->
            Text(
                text = error,
                color = Color.Red,
                modifier = Modifier.padding(20.dp)
            )
        }
        
        // Search Results
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
        ) {
            items(searchResults) { address ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White,
                    shadowElevation = 1.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                // Save location
                                val city = address.locality ?: address.subAdminArea ?: address.featureName ?: "Unknown"
                                val country = address.countryName ?: ""
                                val lat = address.latitude
                                val lon = address.longitude
                                
                                    // Save the manual location
                                    PrayerPreferences.saveManualLocation(
                                        context,
                                        lat,
                                        lon,
                                        city,
                                        country,
                                        "" // Pass empty/null to trigger auto-detection in ViewModel!
                                    )
                                onLocationSelected()
                            }
                            .padding(16.dp)
                    ) {
                        Text(
                            text = address.locality ?: address.subAdminArea ?: address.featureName ?: "Unknown City",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium
                        )
                        
                        val locationParts = listOfNotNull(
                            address.adminArea,
                            address.countryName
                        )
                        if (locationParts.isNotEmpty()) {
                            Text(
                                text = locationParts.joinToString(", "),
                                fontSize = 12.sp,
                                color = Color.Gray
                            )
                        }
                    }
                }
            }
        }
    }
}

private suspend fun performGeocoding(context: android.content.Context, query: String): List<Address> {
    return withContext(Dispatchers.IO) {
        try {
            val geocoder = Geocoder(context)
            geocoder.getFromLocationName(query, 10) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }
}
