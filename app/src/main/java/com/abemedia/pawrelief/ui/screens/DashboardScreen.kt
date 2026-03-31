package com.abemedia.pawrelief.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.navigation.NavController
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import com.abemedia.pawrelief.R
import com.abemedia.pawrelief.ui.components.PetAvatar
import com.patrykandpatrick.vico.compose.cartesian.data.columnSeries
import com.abemedia.pawrelief.ui.theme.FrauncesFontFamily
import com.abemedia.pawrelief.viewmodel.AppViewModel
import com.google.android.gms.location.LocationServices
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState

@Composable
fun DashboardScreen(navController: NavController, viewModel: AppViewModel) {
    val dogs by viewModel.dogs.collectAsState()
    val selectedDogId by viewModel.selectedDogId.collectAsState()
    val reminders by viewModel.reminders.collectAsState()
    val symptomLogs by viewModel.symptomLogs.collectAsState()
    val triggerLogs by viewModel.triggerLogs.collectAsState()
    val envState by viewModel.environmentalState.collectAsState()
    val currentLocation by viewModel.currentLocation.collectAsState()

    var showUpgradeDialog by remember { mutableStateOf(false) }

    val currentDog = dogs.find { it.id == selectedDogId }
    val dogSymptoms = symptomLogs.filter { it.dogId == selectedDogId }
    val dogTriggers = triggerLogs.filter { it.dogId == selectedDogId }

    val context = LocalContext.current
    val locationClient = remember { LocationServices.getFusedLocationProviderClient(context) }

    val requestPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        if (permissions.getOrDefault(Manifest.permission.ACCESS_FINE_LOCATION, false) ||
            permissions.getOrDefault(Manifest.permission.ACCESS_COARSE_LOCATION, false)) {
            @SuppressLint("MissingPermission")
            locationClient.lastLocation.addOnSuccessListener { location ->
                location?.let {
                    viewModel.setLocationAndFetch(it.latitude, it.longitude)
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            @SuppressLint("MissingPermission")
            locationClient.lastLocation.addOnSuccessListener { location ->
                location?.let {
                    viewModel.setLocationAndFetch(it.latitude, it.longitude)
                }
            }
        } else {
            requestPermissionLauncher.launch(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
            )
        }
        // Request notification permission on Android 13+
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissionLauncher.launch(arrayOf(Manifest.permission.POST_NOTIFICATIONS))
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // App Header with + button
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Spacer(modifier = Modifier.size(40.dp)) // Balance for the + button
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val bg = MaterialTheme.colorScheme.background
                    val isDark = (bg.red + bg.green + bg.blue) / 3f < 0.5f
                    val logoRes = if (isDark) R.drawable.golden_paw else R.drawable.paw_light
                    Image(
                        painter = painterResource(id = logoRes),
                        contentDescription = "Paw Relief",
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(8.dp))
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text("Paw Relief", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.headlineMedium, fontFamily = FrauncesFontFamily, color = MaterialTheme.colorScheme.onBackground)
                }
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .size(40.dp)
                        .clickable { navController.navigate("create-dog-profile") }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Add, contentDescription = "Add Pet", tint = Color.White)
                    }
                }
            }
        }

        // Pet selector — squared images, centered when few, max 3 visible, scrollable up to 10
        item {
            Text("My Paws", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(12.dp))
            val petImageSize = 100.dp

            if (dogs.size <= 3) {
                // Center the pets when 3 or fewer
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    dogs.forEachIndexed { index, dog ->
                        if (index > 0) Spacer(modifier = Modifier.width(16.dp))
                        val isSelected = dog.id == selectedDogId
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.clickable { viewModel.selectDog(dog.id) }
                        ) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                border = if (isSelected) androidx.compose.foundation.BorderStroke(3.dp, MaterialTheme.colorScheme.primary) else null,
                                color = Color.Transparent,
                                modifier = Modifier.size(petImageSize)
                            ) {
                                PetAvatar(
                                    photoUrl = dog.photoUrl,
                                    name = dog.name,
                                    size = petImageSize,
                                    shape = RoundedCornerShape(16.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                dog.name,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }
            } else {
                // Scrollable row when more than 3
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(dogs) { dog ->
                        val isSelected = dog.id == selectedDogId
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.clickable { viewModel.selectDog(dog.id) }
                        ) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                border = if (isSelected) androidx.compose.foundation.BorderStroke(3.dp, MaterialTheme.colorScheme.primary) else null,
                                color = Color.Transparent,
                                modifier = Modifier.size(petImageSize)
                            ) {
                                PetAvatar(
                                    photoUrl = dog.photoUrl,
                                    name = dog.name,
                                    size = petImageSize,
                                    shape = RoundedCornerShape(16.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                dog.name,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // Allergen alerts card
        item {
            Text(
                "Allergen Alerts",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column {
                    // Map Area
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                    ) {
                        val defaultLatLng = LatLng(33.4484, -112.0740) // Phoenix Fallback
                        val mapLatLng = currentLocation?.let { LatLng(it.first, it.second) } ?: defaultLatLng

                        val cameraPositionState = rememberCameraPositionState {
                            position = CameraPosition.fromLatLngZoom(mapLatLng, 10f)
                        }

                        LaunchedEffect(mapLatLng) {
                            cameraPositionState.animate(CameraUpdateFactory.newLatLngZoom(mapLatLng, 10f))
                        }

                        GoogleMap(
                            modifier = Modifier.fillMaxSize(),
                            cameraPositionState = cameraPositionState
                        ) {
                            Marker(
                                state = MarkerState(position = mapLatLng),
                                title = "Current Location",
                                snippet = "${envState.pollenRisk} Pollen"
                            )
                        }

                        // Location Badge
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color(0xFF4285F4),
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.LocationOn, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    if (currentLocation != null) "Current Location" else "Phoenix",
                                    color = Color.White, 
                                    fontWeight = FontWeight.Bold, 
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }

                    // Weather Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val tempStr = envState.temperature?.let { "$it°F" } ?: "--°F"
                        val humStr = envState.humidity?.let { "$it%" } ?: "--%"
                        val windStr = envState.windSpeed?.let { "$it mph" } ?: "-- mph"
                        WeatherItem("🌡", tempStr)
                        WeatherItem("💧", humStr)
                        WeatherItem("💨", windStr)
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant, thickness = 1.dp)

                    // Pollen Level Info
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Eco, contentDescription = null, tint = Color(0xFF81C784), modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Pollen Level", style = MaterialTheme.typography.bodyMedium, color = Color.Gray)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                // Derive label + color from AQI (matches iOS PollenUtils.pollenLevelFromAQI)
                                val aqi = envState.aqi
                                val aqiLabel = when {
                                    aqi == null -> "Unknown"
                                    aqi <= 50 -> "Low"
                                    aqi <= 100 -> "Moderate"
                                    aqi <= 150 -> "High"
                                    else -> "Very High"
                                }
                                val aqiColor = when {
                                    aqi == null -> Color.Gray
                                    aqi <= 50 -> Color(0xFF22C55E)
                                    aqi <= 100 -> Color(0xFFF59E0B)
                                    aqi <= 150 -> Color(0xFFF97316)
                                    else -> Color(0xFFEF4444)
                                }
                                Text(aqiLabel, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = aqiColor)
                                Spacer(modifier = Modifier.width(8.dp))
                                Surface(color = aqiColor, shape = RoundedCornerShape(4.dp)) {
                                    Text("AQI ${aqi?.toString() ?: "--"}", style = MaterialTheme.typography.labelSmall, color = Color.White, modifier = Modifier.padding(horizontal=6.dp, vertical=2.dp))
                                }
                            }
                        }

                        val aqi = envState.aqi
                        val highTypes = envState.highPollenTypes.joinToString(", ")
                        val noticeText = when {
                            highTypes.isNotEmpty() -> "High levels of: $highTypes"
                            aqi != null && aqi > 100 -> "Consider limiting outdoor time"
                            aqi != null && aqi > 50 -> "Some pets may be affected"
                            else -> "Safe for outdoor activities"
                        }

                        Text(noticeText, style = MaterialTheme.typography.bodySmall, color = Color.Gray, modifier = Modifier.padding(top = 4.dp))

                        Spacer(modifier = Modifier.height(12.dp))
                        // Progress bar — derived from AQI
                        val aqiProgress = when {
                            aqi == null -> 0.1f
                            aqi <= 50 -> 0.2f
                            aqi <= 100 -> 0.5f
                            aqi <= 150 -> 0.75f
                            else -> 1.0f
                        }
                        val aqiBarColor = when {
                            aqi == null -> Color.Gray
                            aqi <= 50 -> Color(0xFF22C55E)
                            aqi <= 100 -> Color(0xFFF59E0B)
                            aqi <= 150 -> Color(0xFFF97316)
                            else -> Color(0xFFEF4444)
                        }
                        LinearProgressIndicator(
                            progress = { aqiProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = aqiBarColor,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )

                        Spacer(modifier = Modifier.height(16.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant, thickness = 1.dp)
                        Spacer(modifier = Modifier.height(16.dp))

                        val dogName = currentDog?.name ?: "your pet"
                        val dogBreed = currentDog?.breed?.takeIf { it.isNotBlank() } ?: "Pitbulls"
                        
                        Text("Tips for $dogName", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))
                        
                        BulletPoint("Watch for signs of irritation in $dogName.")
                        BulletPoint("Wipe $dogName's paws and coat after outdoor time.")
                        BulletPoint("$dogBreed can be especially sensitive — monitor $dogName closely.")
                    }
                }
            }
        }

        // Identified Patterns section
        item {
            Text(
                "Identified Patterns",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))

            // Counts row
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Card(modifier = Modifier.weight(1f), shape = RoundedCornerShape(16.dp)) {
                    Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(dogSymptoms.size.toString(), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = Color(0xFF3B82F6))
                        Text("Symptoms", style = MaterialTheme.typography.labelSmall, color = Color.Gray)
                    }
                }
                Card(modifier = Modifier.weight(1f), shape = RoundedCornerShape(16.dp)) {
                    Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(dogTriggers.size.toString(), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = Color(0xFFF59E0B))
                        Text("Triggers", style = MaterialTheme.typography.labelSmall, color = Color.Gray)
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Severity chart card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    val chartColors = listOf(Color(0xFF3B82F6), Color(0xFF10B981), Color(0xFFA855F7), Color(0xFFF59E0B), Color(0xFFEF4444))

                    // Symptom breakdown with horizontal bars
                    Text("Last 7 Days", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))

                    val groupedSymptoms = dogSymptoms.groupBy { it.symptom }
                        .entries.sortedByDescending { it.value.size }
                    val maxCount = groupedSymptoms.maxOfOrNull { it.value.size } ?: 1

                    groupedSymptoms.take(5).forEachIndexed { index, (name, logs) ->
                        val color = chartColors[index % chartColors.size]
                        val pct = logs.size.toFloat() / maxCount
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, modifier = Modifier.width(110.dp))
                            Box(
                                modifier = Modifier.weight(1f).height(14.dp).clip(RoundedCornerShape(4.dp)).background(MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                Box(
                                    modifier = Modifier.fillMaxHeight().fillMaxWidth(pct).clip(RoundedCornerShape(4.dp)).background(color)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(logs.size.toString(), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, modifier = Modifier.width(24.dp))
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    Spacer(modifier = Modifier.height(12.dp))

                    // Top Triggers
                    Text("Top Triggers:", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    val triggerGroups = dogTriggers.groupBy { it.triggerType }.entries.sortedByDescending { it.value.size }
                    val triggerChipColors = listOf(Color(0xFF3B82F6), Color(0xFFF59E0B), Color(0xFF10B981), Color(0xFFEF4444), Color(0xFF8B5CF6))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        triggerGroups.take(3).forEachIndexed { index, (type, logs) ->
                            Surface(color = triggerChipColors[index % triggerChipColors.size].copy(alpha = 0.1f), shape = RoundedCornerShape(20.dp)) {
                                Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(triggerChipColors[index % triggerChipColors.size]))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("${type} (${logs.size})", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = triggerChipColors[index % triggerChipColors.size])
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Premium CTA
            Surface(
                modifier = Modifier.fillMaxWidth().clickable { showUpgradeDialog = true },
                color = Color(0xFFFFF8E1),
                shape = RoundedCornerShape(12.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFFFB300))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Lock, contentDescription = null, tint = Color(0xFFF57C00), modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Detailed Analysis", fontWeight = FontWeight.Bold, color = Color(0xFFF57C00), style = MaterialTheme.typography.bodyMedium)
                        Text("AI-powered pattern detection", style = MaterialTheme.typography.labelSmall, color = Color(0xFFF57C00).copy(alpha = 0.7f))
                    }
                    Icon(Icons.Default.ChevronRight, contentDescription = null, tint = Color(0xFFF57C00), modifier = Modifier.size(20.dp))
                }
            }
        }

        // Quick Actions section
        item {
            Text(
                "Quick Actions",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Log Entry Button
                Surface(
                    modifier = Modifier.weight(1f).height(100.dp).clickable { navController.navigate("log_entry") },
                    color = Color(0xFF4285F4),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier.size(32.dp).clip(CircleShape).background(Color.White),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, tint = Color(0xFF4285F4))
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Log Entry", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }

                // Vet Report Button
                Surface(
                    modifier = Modifier.weight(1f).height(100.dp).clickable { navController.navigate("report") },
                    color = Color(0xFF3B82F6),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Default.Description, contentDescription = null, tint = Color.White, modifier = Modifier.size(32.dp))
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Vet Report", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Disclaimer (iOS style at bottom)
        item {
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                "For informational purposes only. Not a substitute for\nprofessional veterinary advice.",
                style = MaterialTheme.typography.labelMedium,
                color = Color.Gray,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    // Upgrade to Premium dialog
    if (showUpgradeDialog) {
        AlertDialog(
            onDismissRequest = { showUpgradeDialog = false },
            icon = {
                Icon(
                    Icons.Default.Star,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(40.dp)
                )
            },
            title = {
                Text("Upgrade to Premium", fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        "Unlock the full power of Paw Relief",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    PremiumFeatureRow(icon = Icons.Default.Psychology, title = "AI-Powered Analysis", desc = "Get detailed pattern detection and personalized insights")
                    PremiumFeatureRow(icon = Icons.Default.Pets, title = "Up to 8 Pets", desc = "Track all your furry family members")
                    PremiumFeatureRow(icon = Icons.Default.Description, title = "AI Vet Report Summary", desc = "AI-generated health summaries for vet visits")
                    PremiumFeatureRow(icon = Icons.Default.TrendingUp, title = "Advanced Pattern Detection", desc = "Trigger-symptom correlations and severity trends")
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "$9.99 / month",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleLarge,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            showUpgradeDialog = false
                            navController.navigate("trigger-analysis")
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Subscribe Now", fontWeight = FontWeight.Bold)
                    }
                    TextButton(
                        onClick = { showUpgradeDialog = false },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Close")
                    }
                }
            },
            confirmButton = {},
            dismissButton = {}
        )
    }
}

@Composable
private fun PremiumFeatureRow(icon: ImageVector, title: String, desc: String) {
    Row(verticalAlignment = Alignment.Top) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(10.dp))
        Column {
            Text(title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
            Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun QuickActionCard(
    icon: ImageVector,
    label: String,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier.clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(color.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = color)
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
fun WeatherItem(icon: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(icon, style = MaterialTheme.typography.bodyMedium)
        Spacer(modifier = Modifier.width(4.dp))
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun BulletPoint(text: String) {
    Row(
        modifier = Modifier.padding(vertical = 4.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text("•", color = Color(0xFF4285F4), fontWeight = FontWeight.Bold, modifier = Modifier.padding(end = 8.dp))
        Text(text, style = MaterialTheme.typography.bodySmall, color = Color.Gray)
    }
}