package com.abemedia.pawrelief.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.abemedia.pawrelief.data.SymptomLog
import com.abemedia.pawrelief.data.SymptomType
import com.abemedia.pawrelief.data.TriggerLog
import com.abemedia.pawrelief.data.TriggerType
import com.abemedia.pawrelief.ui.theme.SeverityHigh
import com.abemedia.pawrelief.ui.theme.SeverityLow
import com.abemedia.pawrelief.ui.theme.SeverityMedium
import com.abemedia.pawrelief.ui.components.PetAvatar
import com.abemedia.pawrelief.viewmodel.AppViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogEntryScreen(
    navController: NavController,
    viewModel: AppViewModel,
    onDismiss: (() -> Unit)? = null
) {
    var selectedTabIndex by remember { mutableStateOf(0) }
    val isSheet = onDismiss != null

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Add Entry", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { onDismiss?.invoke() ?: navController.popBackStack() }) {
                        Icon(
                            if (isSheet) Icons.Default.Close else Icons.Default.ArrowBack,
                            contentDescription = if (isSheet) "Close" else "Back"
                        )
                    }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            // Segmented Tabs Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { selectedTabIndex = 0 },
                    shape = RoundedCornerShape(12.dp),
                    color = if (selectedTabIndex == 0) Color(0xFF4A7DFF) else Color(0xFFE0E0E0)
                ) {
                    Text(
                        "Log Symptom",
                        modifier = Modifier.padding(vertical = 12.dp),
                        textAlign = TextAlign.Center,
                        color = if (selectedTabIndex == 0) Color.White else Color.Gray,
                        fontWeight = FontWeight.Bold
                    )
                }
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { selectedTabIndex = 1 },
                    shape = RoundedCornerShape(12.dp),
                    color = if (selectedTabIndex == 1) Color(0xFF4A7DFF) else Color(0xFFE0E0E0)
                ) {
                    Text(
                        "Log Trigger",
                        modifier = Modifier.padding(vertical = 12.dp),
                        textAlign = TextAlign.Center,
                        color = if (selectedTabIndex == 1) Color.White else Color.Gray,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Box(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
                if (selectedTabIndex == 0) {
                    LogSymptomTab(navController, viewModel, onDismiss)
                } else {
                    LogTriggerTab(navController, viewModel, onDismiss)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogSymptomTab(
    navController: NavController,
    viewModel: AppViewModel,
    onDismiss: (() -> Unit)? = null
) {
    val selectedDogId by viewModel.selectedDogId.collectAsState()
    val dogs by viewModel.dogs.collectAsState()
    val currentDog = dogs.find { it.id == selectedDogId }
    var selectedSymptom by remember { mutableStateOf("") }
    var severity by remember { mutableStateOf(5f) }
    var notes by remember { mutableStateOf("") }
    val selectedTriggers = remember { mutableStateListOf<String>() }
    var showPhotoDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Spacer(modifier = Modifier.height(8.dp))
        
        // Pet badge
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = Color(0xFFF5F5F5), // Light gray background
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PetAvatar(
                    photoUrl = currentDog?.photoUrl,
                    name = currentDog?.name ?: "Pet",
                    size = 36.dp,
                    shape = RoundedCornerShape(8.dp),
                    backgroundColor = Color(0xFF4A7DFF)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    currentDog?.name ?: "Unknown Pet",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Symptom type grid (6 rows of 2 columns)
        Text("Select Symptom Type *", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        
        val symptomChunks = SymptomType.entries.chunked(2)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            symptomChunks.forEach { rowSymptoms ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowSymptoms.forEach { type ->
                        val isSelected = selectedSymptom == type.label
                        val bgColor = if (isSelected) Color(0xFF1E3A8A) else Color(0xFF4A7DFF)
                        
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = bgColor,
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    if (selectedSymptom == type.label) {
                                        selectedSymptom = ""
                                    } else {
                                        selectedSymptom = type.label
                                    }
                                }
                        ) {
                            Text(
                                text = type.label,
                                color = Color.White,
                                textAlign = TextAlign.Center,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(vertical = 12.dp)
                            )
                        }
                    }
                }
            }
        }

        // Severity slider
        Text(
            "Severity: ${severity.toInt()}/10",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Mild", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
            Slider(
                value = severity,
                onValueChange = { severity = it },
                valueRange = 1f..10f,
                steps = 8,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp),
                colors = SliderDefaults.colors(
                    thumbColor = Color.White,
                    activeTrackColor = Color(0xFF4A7DFF),
                    inactiveTrackColor = Color(0xFFE0E0E0)
                )
            )
            Text("Severe", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
        }

        // Photo (optional) box
        Text("Photo (optional)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        val stroke = Stroke(width = 4f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(20f, 20f), 0f))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(100.dp)
                .clickable { showPhotoDialog = true }
                .drawBehind { 
                    drawRoundRect(
                        color = Color.LightGray, 
                        style = stroke, 
                        cornerRadius = CornerRadius(16.dp.toPx())
                    ) 
                },
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Default.PhotoCamera, contentDescription = null, tint = Color(0xFF8BA4FF))
                Spacer(modifier = Modifier.height(4.dp))
                Text("Add Photo", color = Color(0xFF8BA4FF), fontWeight = FontWeight.Medium)
            }
        }

        if (showPhotoDialog) {
            AlertDialog(
                onDismissRequest = { showPhotoDialog = false },
                title = { Text("Add Photo") },
                text = { Text("Where would you like to add a photo from?") },
                confirmButton = {
                    TextButton(onClick = { showPhotoDialog = false }) { Text("Take Photo") }
                },
                dismissButton = {
                    TextButton(onClick = { showPhotoDialog = false }) { Text("Choose from Library") }
                }
            )
        }

        // Notes box
        Text("Notes (optional)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        OutlinedTextField(
            value = notes,
            onValueChange = { notes = it },
            placeholder = { Text("Describe the symptom...", color = Color.LightGray) },
            modifier = Modifier.fillMaxWidth().height(100.dp),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedContainerColor = Color(0xFFF5F5F5),
                focusedContainerColor = Color(0xFFF5F5F5),
                unfocusedBorderColor = Color.Transparent,
                focusedBorderColor = Color.Transparent
            )
        )

        // Associated Triggers Checkboxes
        Text("Associated Triggers (optional)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        val triggerChunks = TriggerType.entries.chunked(2)
        Column {
            triggerChunks.forEach { rowTriggers ->
                Row(modifier = Modifier.fillMaxWidth()) {
                    rowTriggers.forEach { type ->
                        val isChecked = selectedTriggers.contains(type.label)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    if (isChecked) selectedTriggers.remove(type.label)
                                    else selectedTriggers.add(type.label)
                                }
                        ) {
                            Checkbox(
                                checked = isChecked,
                                onCheckedChange = { checked ->
                                    if (checked) selectedTriggers.add(type.label)
                                    else selectedTriggers.remove(type.label)
                                },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = Color(0xFF4A7DFF),
                                    uncheckedColor = Color.Gray
                                )
                            )
                            Text(type.label, color = Color(0xFF4A7DFF))
                        }
                    }
                    if (rowTriggers.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        // Save Button
        Button(
            onClick = {
                selectedDogId?.let { dogId ->
                    viewModel.addSymptomLog(
                        SymptomLog(
                            dogId = dogId,
                            symptom = selectedSymptom,
                            severity = severity.toInt(),
                            notes = notes.ifBlank { null },
                            triggers = selectedTriggers.toList()
                        )
                    )
                    onDismiss?.invoke() ?: navController.popBackStack()
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4A7DFF)),
            shape = RoundedCornerShape(12.dp),
            enabled = selectedSymptom.isNotBlank()
        ) {
            Text("Save Symptom", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color.White)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LogTriggerTab(
    navController: NavController,
    viewModel: AppViewModel,
    onDismiss: (() -> Unit)? = null
) {
    val selectedDogId by viewModel.selectedDogId.collectAsState()
    val dogs by viewModel.dogs.collectAsState()
    val envState by viewModel.environmentalState.collectAsState()
    
    val currentDog = dogs.find { it.id == selectedDogId }
    var selectedCategory by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Spacer(modifier = Modifier.height(8.dp))

        // Pet badge
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = Color(0xFFF5F5F5), // Light gray background
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Pet Image Placeholder
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF4A7DFF)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Pets,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    currentDog?.name ?: "Unknown Pet",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Trigger type grid (7 Triggers: 4 rows, last row has 1)
        Text("Select Trigger Type *", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        
        val triggerChunks = TriggerType.entries.chunked(2)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            triggerChunks.forEach { rowTriggers ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowTriggers.forEach { type ->
                        val isSelected = selectedCategory == type.label
                        val bgColor = if (isSelected) Color(0xFF1E3A8A) else Color(0xFF4A7DFF)
                        
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = bgColor,
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    if (selectedCategory == type.label) {
                                        selectedCategory = ""
                                    } else {
                                        selectedCategory = type.label
                                    }
                                }
                        ) {
                            Text(
                                text = type.label,
                                color = Color.White,
                                textAlign = TextAlign.Center,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(vertical = 12.dp)
                            )
                        }
                    }
                    if (rowTriggers.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        // Location text box
        Text("Location (optional)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        OutlinedTextField(
            value = location,
            onValueChange = { location = it },
            placeholder = { Text("Enter location...", color = Color.LightGray) },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedContainerColor = Color(0xFFF5F5F5),
                focusedContainerColor = Color(0xFFF5F5F5),
                unfocusedBorderColor = Color.Transparent,
                focusedBorderColor = Color.Transparent
            ),
            singleLine = true
        )

        // Notes box
        Text("Notes (optional)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        OutlinedTextField(
            value = notes,
            onValueChange = { notes = it },
            placeholder = { Text("Describe the trigger...", color = Color.LightGray) },
            modifier = Modifier.fillMaxWidth().height(100.dp),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedContainerColor = Color(0xFFF5F5F5),
                focusedContainerColor = Color(0xFFF5F5F5),
                unfocusedBorderColor = Color.Transparent,
                focusedBorderColor = Color.Transparent
            )
        )

        Spacer(modifier = Modifier.weight(1f))

        // Save Button
        Button(
            onClick = {
                selectedDogId?.let { dogId ->
                    viewModel.addTriggerLog(
                        TriggerLog(
                            dogId = dogId,
                            triggerType = selectedCategory,
                            location = location.ifBlank { null },
                            notes = notes.ifBlank { null },
                            weatherConditions = buildString {
                                envState.temperature?.let { append("${it}F") }
                                envState.humidity?.let { append(", ${it}% humidity") }
                                envState.windSpeed?.let { append(", ${it} mph") }
                            }.ifBlank { null },
                            pollenLevel = envState.pollenRisk
                        )
                    )
                    onDismiss?.invoke() ?: navController.popBackStack()
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4A7DFF)),
            shape = RoundedCornerShape(12.dp),
            enabled = selectedCategory.isNotBlank()
        ) {
            Text("Save Trigger", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color.White)
        }
    }
}