package com.abemedia.pawrelief.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import com.abemedia.pawrelief.data.DogProfile
import com.abemedia.pawrelief.viewmodel.AppViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditDogProfileScreen(
    navController: NavController,
    viewModel: AppViewModel,
    dogId: String?
) {
    val dogs by viewModel.dogs.collectAsState()
    val dog = dogs.find { it.id == dogId }

    if (dog == null) {
        LaunchedEffect(Unit) {
            navController.popBackStack()
        }
        return
    }

    var name by remember { mutableStateOf(dog.name) }
    var breed by remember { mutableStateOf(dog.breed) }
    var age by remember { mutableStateOf(dog.age.toString()) }
    var weight by remember { mutableStateOf(dog.weight?.toString() ?: "") }
    var allergies by remember { mutableStateOf(dog.allergies.joinToString(", ")) }
    var ageType by remember { mutableStateOf(if (dog.birthday != null) 1 else 0) }
    var birthday by remember { mutableStateOf(
        dog.birthday?.let {
            try { java.time.LocalDate.parse(it).atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli() }
            catch (e: Exception) { null }
        }
    ) }
    var selectedImageUri by remember { mutableStateOf<Uri?>(dog.photoUrl?.let { Uri.parse(it) }) }
    var showDatePicker by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri -> if (uri != null) selectedImageUri = uri }
    )

    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = birthday ?: System.currentTimeMillis()
    )

    if (showDatePicker) {
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        birthday = millis
                        val now = Calendar.getInstance()
                        val birthCal = Calendar.getInstance().apply { timeInMillis = millis }
                        var ageYears = now.get(Calendar.YEAR) - birthCal.get(Calendar.YEAR)
                        if (now.get(Calendar.DAY_OF_YEAR) < birthCal.get(Calendar.DAY_OF_YEAR)) {
                            ageYears--
                        }
                        age = ageYears.coerceAtLeast(0).toString()
                    }
                    showDatePicker = false
                }) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    val colorScheme = MaterialTheme.colorScheme

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Edit Pet",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = { navController.popBackStack() },
                        modifier = Modifier.padding(start = 8.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = colorScheme.surface,
                            modifier = Modifier.size(40.dp),
                            shadowElevation = 2.dp
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", modifier = Modifier.padding(8.dp))
                        }
                    }
                },
                actions = {
                    Spacer(modifier = Modifier.size(56.dp))
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        },
        containerColor = colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Profile Image — tap to open photo picker
            Box(
                modifier = Modifier.size(120.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    modifier = Modifier
                        .size(120.dp)
                        .clickable {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                    shape = RoundedCornerShape(24.dp),
                    color = colorScheme.primary
                ) {
                    if (selectedImageUri != null) {
                        AsyncImage(
                            model = selectedImageUri,
                            contentDescription = "Pet photo",
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(24.dp)),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.Pets,
                                contentDescription = null,
                                tint = colorScheme.onPrimary,
                                modifier = Modifier.size(48.dp)
                            )
                        }
                    }
                }

                Surface(
                    modifier = Modifier
                        .size(32.dp)
                        .align(Alignment.BottomEnd),
                    shape = CircleShape,
                    color = colorScheme.surface,
                    shadowElevation = 2.dp
                ) {
                    Icon(
                        Icons.Default.PhotoCamera,
                        contentDescription = "Change photo",
                        modifier = Modifier.padding(6.dp),
                        tint = colorScheme.primary
                    )
                }

                if (selectedImageUri != null) {
                    Surface(
                        modifier = Modifier
                            .size(24.dp)
                            .align(Alignment.TopEnd)
                            .clickable { selectedImageUri = null },
                        shape = CircleShape,
                        color = Color(0xFFFF8A8A)
                    ) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "Remove photo",
                            modifier = Modifier.padding(4.dp),
                            tint = Color.White
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            // Pet Info Group
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    "Pet Info",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 8.dp, bottom = 8.dp)
                )
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        TextField(
                            value = name,
                            onValueChange = { name = it },
                            placeholder = { Text("Name") },
                            colors = TextFieldDefaults.colors(
                                unfocusedContainerColor = Color.Transparent,
                                focusedContainerColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent,
                                focusedIndicatorColor = Color.Transparent
                            ),
                            textStyle = LocalTextStyle.current.copy(fontWeight = FontWeight.Bold),
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 24.dp), color = colorScheme.outline.copy(alpha = 0.5f))
                        TextField(
                            value = breed,
                            onValueChange = { breed = it },
                            placeholder = { Text("Breed") },
                            colors = TextFieldDefaults.colors(
                                unfocusedContainerColor = Color.Transparent,
                                focusedContainerColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent,
                                focusedIndicatorColor = Color.Transparent
                            ),
                            textStyle = LocalTextStyle.current.copy(fontWeight = FontWeight.Bold),
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Age Group
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    "Age",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 8.dp, bottom = 8.dp)
                )
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(modifier = Modifier.fillMaxWidth().padding(4.dp)) {
                                Surface(
                                    modifier = Modifier.weight(1f).clickable { ageType = 0 },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (ageType == 0) colorScheme.surface else Color.Transparent,
                                    shadowElevation = if (ageType == 0) 1.dp else 0.dp
                                ) {
                                    Text(
                                        "Age (years)",
                                        modifier = Modifier.padding(vertical = 8.dp),
                                        textAlign = TextAlign.Center,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    )
                                }
                                Surface(
                                    modifier = Modifier.weight(1f).clickable { ageType = 1 },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (ageType == 1) colorScheme.surface else Color.Transparent,
                                    shadowElevation = if (ageType == 1) 1.dp else 0.dp
                                ) {
                                    Text(
                                        "Birthday",
                                        modifier = Modifier.padding(vertical = 8.dp),
                                        textAlign = TextAlign.Center,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        HorizontalDivider(color = colorScheme.outline.copy(alpha = 0.5f))

                        if (ageType == 0) {
                            TextField(
                                value = age,
                                onValueChange = { age = it },
                                placeholder = { Text("Enter age") },
                                colors = TextFieldDefaults.colors(
                                    unfocusedContainerColor = Color.Transparent,
                                    focusedContainerColor = Color.Transparent,
                                    unfocusedIndicatorColor = Color.Transparent,
                                    focusedIndicatorColor = Color.Transparent
                                ),
                                textStyle = LocalTextStyle.current.copy(fontWeight = FontWeight.Bold),
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                            )
                        } else {
                            val dateFormat = SimpleDateFormat("MMMM dd, yyyy", Locale.getDefault())
                            val displayDate = birthday?.let { dateFormat.format(it) }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showDatePicker = true }
                                    .padding(vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.CalendarMonth,
                                    contentDescription = null,
                                    tint = colorScheme.primary,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = displayDate ?: "Select Birthday",
                                        fontWeight = FontWeight.Bold,
                                        color = if (displayDate != null) colorScheme.onSurface else colorScheme.onSurfaceVariant,
                                        fontSize = 16.sp
                                    )
                                    if (displayDate != null) {
                                        Text(
                                            text = "${age.toIntOrNull() ?: 0} years old",
                                            color = colorScheme.onSurfaceVariant,
                                            fontSize = 13.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Weight Group
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    "Weight",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 8.dp, bottom = 8.dp)
                )
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    TextField(
                        value = weight,
                        onValueChange = { weight = it },
                        placeholder = { Text("Weight in lbs") },
                        colors = TextFieldDefaults.colors(
                            unfocusedContainerColor = Color.Transparent,
                            focusedContainerColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent
                        ),
                        textStyle = LocalTextStyle.current.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Known Allergies Group
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    "Known Allergies",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 8.dp, bottom = 8.dp)
                )
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    TextField(
                        value = allergies,
                        onValueChange = { allergies = it },
                        placeholder = { Text("e.g. Chicken, Dust") },
                        colors = TextFieldDefaults.colors(
                            unfocusedContainerColor = Color.Transparent,
                            focusedContainerColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent
                        ),
                        textStyle = LocalTextStyle.current.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(40.dp))

            Button(
                onClick = {
                    val updatedDog = dog.copy(
                        name = name,
                        breed = breed,
                        age = age.toIntOrNull() ?: dog.age,
                        weight = weight.toDoubleOrNull(),
                        allergies = allergies.split(",").map { it.trim() }.filter { it.isNotEmpty() },
                        photoUrl = selectedImageUri?.toString(),
                        birthday = if (ageType == 1 && birthday != null) {
                            java.time.Instant.ofEpochMilli(birthday!!).toString().substringBefore("T")
                        } else null
                    )
                    viewModel.updateDog(updatedDog)
                    navController.popBackStack()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                colors = ButtonDefaults.buttonColors(containerColor = colorScheme.primary),
                shape = RoundedCornerShape(16.dp),
                enabled = name.isNotBlank() && breed.isNotBlank() &&
                    (ageType == 0 && age.isNotBlank() || ageType == 1 && birthday != null)
            ) {
                Text("Update Pet", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = colorScheme.onPrimary)
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                "Delete Pet Profile",
                color = Color(0xFFFF8A8A),
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                modifier = Modifier
                    .clickable {
                        viewModel.deleteDog(dog.id)
                        navController.popBackStack()
                    }
                    .padding(8.dp)
            )

            Spacer(modifier = Modifier.height(40.dp))
        }
    }
}
