package com.abemedia.pawrelief.ui.screens

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Share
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
import androidx.core.content.FileProvider
import androidx.navigation.NavController
import com.abemedia.pawrelief.data.DogProfile
import com.abemedia.pawrelief.viewmodel.AppViewModel
import java.time.Instant
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VetReportScreen(navController: NavController, viewModel: AppViewModel) {
    val context = LocalContext.current
    val dogs by viewModel.dogs.collectAsState()
    val selectedDogId by viewModel.selectedDogId.collectAsState()
    val allSymptoms by viewModel.symptomLogs.collectAsState()
    val allTriggers by viewModel.triggerLogs.collectAsState()
    val allReminders by viewModel.reminders.collectAsState()

    val currentDog = dogs.find { it.id == selectedDogId }
    var selectedPeriod by remember { mutableIntStateOf(30) }

    val cutoffInstant = Instant.now().minusSeconds(selectedPeriod * 24L * 60 * 60)
    val cutoffStr = cutoffInstant.toString()
    val symptoms = allSymptoms.filter { it.dogId == selectedDogId && (it.createdAt ?: "") >= cutoffStr }
    val triggers = allTriggers.filter { it.dogId == selectedDogId && (it.createdAt ?: "") >= cutoffStr }
    val medications = allReminders.filter { it.dogId == selectedDogId && it.type == "medication" }

    val topSymptoms = symptoms.groupBy { it.symptom }.map { (name, logs) ->
        Triple(name, logs.size, logs.map { it.severity.toDouble() }.average())
    }.sortedByDescending { it.second }

    val topTriggers = triggers.groupBy { it.triggerType }.map { (cat, logs) ->
        cat to logs.size
    }.sortedByDescending { it.second }

    val colorScheme = MaterialTheme.colorScheme

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Vet Report",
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
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                    }
                },
                actions = { Spacer(modifier = Modifier.size(56.dp)) },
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
                .padding(horizontal = 24.dp)
        ) {
            // Pet Health Report Card
            if (currentDog != null) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            "${currentDog.name}'s Health Report",
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        val details = buildString {
                            append(currentDog.breed)
                            append(" • ${currentDog.age} years old")
                            currentDog.weight?.let { append(" • ${it.toInt()} lbs") }
                        }
                        Text(details, color = colorScheme.onSurfaceVariant, fontSize = 14.sp)
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Report Period
            Text(
                "Report Period",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                modifier = Modifier.padding(bottom = 12.dp)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                listOf(7, 30, 90).forEach { days ->
                    val isSelected = selectedPeriod == days
                    Button(
                        onClick = { selectedPeriod = days },
                        modifier = Modifier.weight(1f).height(48.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isSelected) colorScheme.primary else colorScheme.surfaceVariant
                        ),
                        shape = RoundedCornerShape(12.dp),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
                    ) {
                        Text(
                            "$days Days",
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) colorScheme.onPrimary else colorScheme.onSurface,
                            fontSize = 15.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Data Summary
            Text(
                "Data Summary",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                modifier = Modifier.padding(bottom = 12.dp)
            )
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    SummaryItem(count = symptoms.size, label = "Symptoms")
                    SummaryItem(count = triggers.size, label = "Triggers")
                    SummaryItem(count = medications.size, label = "Medications")
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Top Symptoms
            Text(
                "Top Symptoms",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                modifier = Modifier.padding(bottom = 12.dp)
            )
            if (topSymptoms.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "No symptoms logged in this period",
                        color = colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(24.dp),
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        topSymptoms.forEachIndexed { index, (name, count, avgSeverity) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    name,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 16.sp,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    "${count}x",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    "avg ${"%.1f".format(avgSeverity)}/10",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = colorScheme.primary
                                )
                            }
                            if (index < topSymptoms.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 20.dp),
                                    color = colorScheme.outline.copy(alpha = 0.4f)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Top Triggers
            Text(
                "Top Triggers",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                textAlign = TextAlign.Center
            )
            if (topTriggers.isEmpty()) {
                Text(
                    "No triggers logged in this period",
                    color = colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    topTriggers.forEach { (category, count) ->
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = colorScheme.inverseSurface,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        ) {
                            Text(
                                "$category ($count)",
                                color = colorScheme.inverseOnSurface,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            // Save PDF to Device
            Button(
                onClick = {
                    if (currentDog != null) {
                        savePdfToDevice(
                            context, currentDog, selectedPeriod,
                            symptoms.size, triggers.size, medications.size,
                            topSymptoms, topTriggers
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth().height(56.dp),
                colors = ButtonDefaults.buttonColors(containerColor = colorScheme.primary),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Default.Download, contentDescription = null, tint = colorScheme.onPrimary)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Save PDF to Device", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = colorScheme.onPrimary)
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Share Report
            Button(
                onClick = {
                    if (currentDog != null) {
                        shareReport(
                            context, currentDog, selectedPeriod,
                            symptoms.size, triggers.size, medications.size,
                            topSymptoms, topTriggers
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth().height(56.dp),
                colors = ButtonDefaults.buttonColors(containerColor = colorScheme.surfaceVariant),
                shape = RoundedCornerShape(16.dp),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
            ) {
                Icon(Icons.Default.Share, contentDescription = null, tint = colorScheme.primary)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Share Report", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = colorScheme.primary)
            }

            Spacer(modifier = Modifier.height(40.dp))
        }
    }
}

@Composable
private fun SummaryItem(count: Int, label: String) {
    val colorScheme = MaterialTheme.colorScheme
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            "$count",
            fontWeight = FontWeight.Bold,
            fontSize = 32.sp,
            color = colorScheme.primary
        )
        Text(label, color = colorScheme.onSurfaceVariant, fontSize = 14.sp)
    }
}

// --- PDF Generation (unchanged — PDF is always light) ---

private fun generatePdfFile(
    context: Context,
    dog: DogProfile,
    periodDays: Int,
    symptomCount: Int,
    triggerCount: Int,
    medicationCount: Int,
    topSymptoms: List<Triple<String, Int, Double>>,
    topTriggers: List<Pair<String, Int>>
): File {
    val document = PdfDocument()
    val pageWidth = 595
    val pageHeight = 842
    val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
    val page = document.startPage(pageInfo)
    val canvas = page.canvas

    val titlePaint = Paint().apply {
        textSize = 22f; isFakeBoldText = true; textAlign = Paint.Align.CENTER
        color = android.graphics.Color.BLACK; isAntiAlias = true
    }
    val subtitlePaint = Paint().apply {
        textSize = 13f; textAlign = Paint.Align.CENTER
        color = android.graphics.Color.GRAY; isAntiAlias = true
    }
    val sectionPaint = Paint().apply {
        textSize = 16f; isFakeBoldText = true
        color = android.graphics.Color.BLACK; isAntiAlias = true
    }
    val bodyPaint = Paint().apply {
        textSize = 13f; color = android.graphics.Color.BLACK; isAntiAlias = true
    }
    val accentPaint = Paint().apply {
        textSize = 13f; isFakeBoldText = true
        color = android.graphics.Color.rgb(59, 130, 246); isAntiAlias = true
    }
    val countPaint = Paint().apply {
        textSize = 28f; isFakeBoldText = true; textAlign = Paint.Align.CENTER
        color = android.graphics.Color.rgb(59, 130, 246); isAntiAlias = true
    }
    val countLabelPaint = Paint().apply {
        textSize = 11f; textAlign = Paint.Align.CENTER
        color = android.graphics.Color.GRAY; isAntiAlias = true
    }
    val linePaint = Paint().apply {
        color = android.graphics.Color.LTGRAY; strokeWidth = 0.5f
    }

    val margin = 50f
    val centerX = pageWidth / 2f
    var y = 60f

    canvas.drawText("${dog.name}'s Health Report", centerX, y, titlePaint)
    y += 20f
    val details = buildString {
        append(dog.breed)
        append(" • ${dog.age} years old")
        dog.weight?.let { append(" • ${it.toInt()} lbs") }
    }
    canvas.drawText(details, centerX, y, subtitlePaint)
    y += 14f
    val dateStr = SimpleDateFormat("MMMM dd, yyyy", Locale.getDefault()).format(Date())
    canvas.drawText("Report Period: $periodDays Days • Generated $dateStr", centerX, y, subtitlePaint)
    y += 35f

    canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)
    y += 25f

    canvas.drawText("Data Summary", centerX, y, sectionPaint.apply { textAlign = Paint.Align.CENTER })
    y += 30f
    val colWidth = (pageWidth - margin * 2) / 3f
    listOf(
        symptomCount to "Symptoms",
        triggerCount to "Triggers",
        medicationCount to "Medications"
    ).forEachIndexed { i, (count, label) ->
        val cx = margin + colWidth * i + colWidth / 2
        canvas.drawText("$count", cx, y, countPaint)
        canvas.drawText(label, cx, y + 16f, countLabelPaint)
    }
    y += 50f

    canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)
    y += 25f

    sectionPaint.textAlign = Paint.Align.LEFT
    canvas.drawText("Top Symptoms", margin, y, sectionPaint)
    y += 20f

    if (topSymptoms.isEmpty()) {
        canvas.drawText("No symptoms logged in this period", margin, y, bodyPaint.apply { color = android.graphics.Color.GRAY })
        bodyPaint.color = android.graphics.Color.BLACK
        y += 20f
    } else {
        topSymptoms.forEach { (name, count, avg) ->
            canvas.drawText(name, margin, y, bodyPaint)
            val avgText = "avg ${"%.1f".format(avg)}/10"
            val countText = "${count}x  "
            accentPaint.textAlign = Paint.Align.RIGHT
            canvas.drawText(avgText, pageWidth - margin, y, accentPaint)
            bodyPaint.textAlign = Paint.Align.RIGHT
            canvas.drawText(countText, pageWidth - margin - accentPaint.measureText(avgText), y, bodyPaint)
            bodyPaint.textAlign = Paint.Align.LEFT
            y += 8f
            canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)
            y += 18f
        }
    }

    y += 10f
    canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)
    y += 25f

    sectionPaint.textAlign = Paint.Align.LEFT
    canvas.drawText("Top Triggers", margin, y, sectionPaint)
    y += 20f

    if (topTriggers.isEmpty()) {
        canvas.drawText("No triggers logged in this period", margin, y, bodyPaint.apply { color = android.graphics.Color.GRAY })
        bodyPaint.color = android.graphics.Color.BLACK
    } else {
        topTriggers.forEach { (category, count) ->
            canvas.drawText("• $category ($count)", margin + 10f, y, bodyPaint)
            y += 20f
        }
    }

    y = pageHeight - 40f
    subtitlePaint.textSize = 10f
    canvas.drawText("Generated by Paw Relief • pawrelief.app", centerX, y, subtitlePaint)

    document.finishPage(page)

    val reportsDir = File(context.cacheDir, "reports").also { it.mkdirs() }
    val dateTag = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
    val file = File(reportsDir, "${dog.name} Report $dateTag.pdf")
    FileOutputStream(file).use { document.writeTo(it) }
    document.close()
    return file
}

private fun savePdfToDevice(
    context: Context,
    dog: DogProfile,
    periodDays: Int,
    symptomCount: Int,
    triggerCount: Int,
    medicationCount: Int,
    topSymptoms: List<Triple<String, Int, Double>>,
    topTriggers: List<Pair<String, Int>>
) {
    try {
        val pdfFile = generatePdfFile(
            context, dog, periodDays,
            symptomCount, triggerCount, medicationCount,
            topSymptoms, topTriggers
        )

        val dateTag = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        val fileName = "${dog.name} Report $dateTag.pdf"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
                put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
            }
            val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            uri?.let {
                context.contentResolver.openOutputStream(it)?.use { out ->
                    pdfFile.inputStream().use { input -> input.copyTo(out) }
                }
            }
        } else {
            @Suppress("DEPRECATION")
            val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            pdfFile.copyTo(File(downloadsDir, fileName), overwrite = true)
        }

        Toast.makeText(context, "Report saved to Downloads", Toast.LENGTH_SHORT).show()
    } catch (e: Exception) {
        Toast.makeText(context, "Failed to save report: ${e.message}", Toast.LENGTH_SHORT).show()
    }
}

private fun shareReport(
    context: Context,
    dog: DogProfile,
    periodDays: Int,
    symptomCount: Int,
    triggerCount: Int,
    medicationCount: Int,
    topSymptoms: List<Triple<String, Int, Double>>,
    topTriggers: List<Pair<String, Int>>
) {
    try {
        val pdfFile = generatePdfFile(
            context, dog, periodDays,
            symptomCount, triggerCount, medicationCount,
            topSymptoms, topTriggers
        )

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            pdfFile
        )

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "${dog.name}'s Vet Report")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share Report"))
    } catch (e: Exception) {
        Toast.makeText(context, "Failed to share report: ${e.message}", Toast.LENGTH_SHORT).show()
    }
}
