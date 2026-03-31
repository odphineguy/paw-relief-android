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
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.navigation.NavController
import com.abemedia.pawrelief.R
import com.abemedia.pawrelief.data.DogProfile
import com.abemedia.pawrelief.data.remote.AnalysisResult
import com.abemedia.pawrelief.viewmodel.AppViewModel
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TriggerAnalysisScreen(
    navController: NavController,
    viewModel: AppViewModel,
    isPremium: Boolean = false,
    onShowUpgrade: () -> Unit = {}
) {
    val symptomLogs by viewModel.symptomLogs.collectAsState()
    val triggerLogs by viewModel.triggerLogs.collectAsState()
    val selectedDogId by viewModel.selectedDogId.collectAsState()
    val dogs by viewModel.dogs.collectAsState()
    val currentDog = dogs.find { it.id == selectedDogId }

    val dogSymptoms = symptomLogs.filter { it.dogId == selectedDogId }
    val dogTriggers = triggerLogs.filter { it.dogId == selectedDogId }

    val analysisResult by viewModel.analysisResult.collectAsState()
    val isLoading by viewModel.analysisLoading.collectAsState()
    val error by viewModel.analysisError.collectAsState()

    // Only auto-run analysis if premium
    LaunchedEffect(selectedDogId, isPremium) {
        if (isPremium) viewModel.runAnalysis()
    }

    val blue = Color(0xFF3B82F6)
    val today = LocalDate.now().format(DateTimeFormatter.ofPattern("MMMM d, yyyy"))

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Detailed Analysis", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
        ) {
            // Premium header banner
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = blue
            ) {
                Row(
                    modifier = Modifier.padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.golden_paw),
                        contentDescription = "Paw Relief",
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        Text(
                            "Paw Relief — AI Health Analysis",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Powered by AI Pattern Detection",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Report meta
                Text(
                    "Generated: $today  |  ${dogSymptoms.size} symptoms, ${dogTriggers.size} triggers analyzed",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Pet Info card
                if (currentDog != null) {
                    SectionHeader("Pet Information")
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            InfoCell("Name", currentDog.name)
                            InfoCell("Breed", currentDog.breed)
                            InfoCell("Age", "${currentDog.age} yrs")
                            InfoCell("Weight", currentDog.weight?.let { "${it.toInt()} lbs" } ?: "--")
                        }
                    }
                }

                // Premium gate
                if (!isPremium) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFFEF3C7))
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Default.Lock, contentDescription = null, tint = Color(0xFFF59E0B), modifier = Modifier.size(36.dp))
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Premium Feature", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                "AI-powered analysis requires a Premium subscription. Unlock detailed patterns, correlations, and personalized recommendations.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.Gray,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = onShowUpgrade,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF102A4F))
                            ) {
                                Text("Upgrade to Premium", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                when {
                    !isPremium -> { /* Gate shown above */ }
                    isLoading -> {
                        Spacer(modifier = Modifier.height(40.dp))
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CircularProgressIndicator(color = blue)
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                "Analyzing patterns with AI...",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                "This may take a moment",
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Spacer(modifier = Modifier.height(40.dp))
                    }
                    error != null -> {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text("Analysis Error", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(error!!, color = MaterialTheme.colorScheme.onErrorContainer, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    analysisResult != null -> {
                        val result = analysisResult!!

                        // Severity Trend — calculated from actual data for consistency
                        SectionHeader("Severity Trend")
                        val avgSeverity = if (dogSymptoms.isNotEmpty()) dogSymptoms.map { it.severity.toDouble() }.average() else 0.0
                        val trendDirection = when {
                            avgSeverity >= 7.0 -> "Elevated"
                            avgSeverity >= 5.0 -> "Moderate"
                            avgSeverity >= 3.0 -> "Mild"
                            else -> "Low"
                        }
                        val trendColor = when {
                            avgSeverity >= 7.0 -> Color(0xFFEF4444)
                            avgSeverity >= 5.0 -> Color(0xFFF59E0B)
                            else -> Color(0xFF10B981)
                        }
                        val trendIcon = when {
                            avgSeverity >= 7.0 -> Icons.Default.TrendingUp
                            avgSeverity >= 5.0 -> Icons.Default.DragHandle
                            else -> Icons.Default.TrendingDown
                        }
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = trendColor.copy(alpha = 0.1f),
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(trendIcon, contentDescription = null, tint = trendColor, modifier = Modifier.size(28.dp))
                                    }
                                }
                                Spacer(modifier = Modifier.width(16.dp))
                                Column {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            trendDirection,
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Surface(color = trendColor, shape = RoundedCornerShape(8.dp)) {
                                            Text(
                                                "${"%.1f".format(avgSeverity)}/10",
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold,
                                                style = MaterialTheme.typography.labelMedium
                                            )
                                        }
                                    }
                                    Text(
                                        result.severityTrend.summary,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        // Trigger Distribution
                        if (dogTriggers.isNotEmpty()) {
                            SectionHeader("Trigger Distribution (${dogTriggers.size} entries)")
                            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    val triggerGroups = dogTriggers.groupBy { it.triggerType }.entries.sortedByDescending { it.value.size }
                                    val colors = listOf(Color(0xFF3B82F6), Color(0xFFF59E0B), Color(0xFF10B981), Color(0xFFEF4444), Color(0xFF8B5CF6), Color(0xFF06B6D4), Color(0xFF6B7280))
                                    triggerGroups.forEachIndexed { index, (type, logs) ->
                                        val pct = (logs.size * 100) / dogTriggers.size
                                        val color = colors[index % colors.size]
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(type, modifier = Modifier.width(100.dp), fontWeight = FontWeight.Medium, style = MaterialTheme.typography.bodyMedium)
                                            Box(
                                                modifier = Modifier.weight(1f).height(20.dp).clip(RoundedCornerShape(4.dp)).background(MaterialTheme.colorScheme.surfaceVariant)
                                            ) {
                                                Box(
                                                    modifier = Modifier.fillMaxHeight().fillMaxWidth(pct / 100f).clip(RoundedCornerShape(4.dp)).background(color)
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("${logs.size}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                                        }
                                    }
                                }
                            }
                        }

                        // Symptom Summary
                        SectionHeader("Symptom Summary (${dogSymptoms.size} entries)")
                        Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                // Table header
                                Row(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                                    Text("SYMPTOM", modifier = Modifier.weight(1f), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("COUNT", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(50.dp), textAlign = TextAlign.Center)
                                    Text("AVG", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(50.dp), textAlign = TextAlign.Center)
                                }
                                HorizontalDivider(color = blue)
                                val symptomGroups = dogSymptoms.groupBy { it.symptom }.entries.sortedByDescending { it.value.size }
                                symptomGroups.forEach { (type, logs) ->
                                    val avg = logs.map { it.severity.toDouble() }.average()
                                    val sevColor = when {
                                        avg >= 7 -> Color(0xFFEF4444)
                                        avg >= 4 -> Color(0xFFF59E0B)
                                        else -> Color(0xFF10B981)
                                    }
                                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text(type, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                                        Text("${logs.size}", modifier = Modifier.width(50.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyMedium)
                                        Surface(color = sevColor, shape = RoundedCornerShape(8.dp), modifier = Modifier.width(50.dp)) {
                                            Text(
                                                "${"%.1f".format(avg)}",
                                                textAlign = TextAlign.Center,
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold,
                                                style = MaterialTheme.typography.labelMedium,
                                                modifier = Modifier.padding(vertical = 2.dp)
                                            )
                                        }
                                    }
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                }
                            }
                        }

                        // Identified Patterns
                        if (result.patterns.isNotEmpty()) {
                            SectionHeader("Identified Patterns (${result.patterns.size})")
                            result.patterns.forEach { pattern ->
                                Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            val confColor = when (pattern.confidence) {
                                                "high" -> Color(0xFFEF4444)
                                                "medium" -> Color(0xFFF59E0B)
                                                else -> Color(0xFF9CA3AF)
                                            }
                                            Surface(color = confColor, shape = RoundedCornerShape(6.dp)) {
                                                Text(
                                                    pattern.confidence.uppercase(),
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                                    color = Color.White,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(pattern.description, style = MaterialTheme.typography.bodyMedium)
                                        if (pattern.affectedSymptoms.isNotEmpty() || pattern.relatedTriggers.isNotEmpty()) {
                                            Spacer(modifier = Modifier.height(8.dp))
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                pattern.affectedSymptoms.forEach { s ->
                                                    Surface(color = Color(0xFFDBEAFE), shape = RoundedCornerShape(6.dp)) {
                                                        Text(s, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp), style = MaterialTheme.typography.labelSmall, color = Color(0xFF1E40AF))
                                                    }
                                                }
                                                pattern.relatedTriggers.forEach { t ->
                                                    Surface(color = Color(0xFFFEF3C7), shape = RoundedCornerShape(6.dp)) {
                                                        Text(t, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp), style = MaterialTheme.typography.labelSmall, color = Color(0xFF92400E))
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Correlations
                        if (result.correlations.isNotEmpty()) {
                            SectionHeader("Correlations (${result.correlations.size})")
                            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                                        Text("TRIGGER", modifier = Modifier.weight(1f), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text("SYMPTOM", modifier = Modifier.weight(1f), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text("FREQ", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(40.dp), textAlign = TextAlign.Center)
                                    }
                                    HorizontalDivider(color = blue)
                                    result.correlations.forEach { corr ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(corr.trigger, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                                            Text(corr.symptom, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                                            Surface(color = blue, shape = RoundedCornerShape(6.dp), modifier = Modifier.width(40.dp)) {
                                                Text(
                                                    "${corr.frequency}x",
                                                    textAlign = TextAlign.Center,
                                                    color = Color.White,
                                                    fontWeight = FontWeight.Bold,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    modifier = Modifier.padding(vertical = 2.dp)
                                                )
                                            }
                                        }
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                    }
                                }
                            }
                        }

                        // Recommendations
                        if (result.recommendations.isNotEmpty()) {
                            SectionHeader("Recommendations")
                            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    result.recommendations.forEach { rec ->
                                        Row(verticalAlignment = Alignment.Top) {
                                            Text("•", color = blue, fontWeight = FontWeight.Bold, modifier = Modifier.padding(end = 8.dp, top = 1.dp))
                                            Text(rec, style = MaterialTheme.typography.bodyMedium)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Export buttons (only when analysis is loaded)
                if (isPremium && analysisResult != null && currentDog != null) {
                    val context = LocalContext.current
                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = {
                            saveAnalysisPdf(context, currentDog, analysisResult!!, dogSymptoms.size, dogTriggers.size)
                        },
                        modifier = Modifier.fillMaxWidth().height(56.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = blue),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, tint = Color.White)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Save PDF to Device", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = {
                            shareAnalysisPdf(context, currentDog, analysisResult!!, dogSymptoms.size, dogTriggers.size)
                        },
                        modifier = Modifier.fillMaxWidth().height(56.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        shape = RoundedCornerShape(16.dp),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, tint = blue)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Share Report", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = blue)
                    }
                }

                // Footer
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    "Generated by Paw Relief on $today\nThis report is for informational purposes only. Please consult with your veterinarian for medical advice.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                    lineHeight = 16.sp
                )
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    val blue = Color(0xFF3B82F6)
    Column {
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = blue
        )
        Spacer(modifier = Modifier.height(2.dp))
        HorizontalDivider(color = blue, thickness = 2.dp)
        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun InfoCell(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

// --- AI Analysis PDF Generation ---

private fun generateAnalysisPdf(
    context: Context,
    dog: DogProfile,
    result: AnalysisResult,
    symptomCount: Int,
    triggerCount: Int
): File {
    val document = PdfDocument()
    val pageWidth = 595
    val pageHeight = 842
    val margin = 50f
    val centerX = pageWidth / 2f
    val dateStr = SimpleDateFormat("MMMM dd, yyyy", Locale.getDefault()).format(Date())

    val titlePaint = Paint().apply {
        textSize = 20f; isFakeBoldText = true; textAlign = Paint.Align.CENTER
        color = android.graphics.Color.WHITE; isAntiAlias = true
    }
    val headerSubPaint = Paint().apply {
        textSize = 12f; textAlign = Paint.Align.CENTER
        color = android.graphics.Color.rgb(200, 220, 255); isAntiAlias = true
    }
    val sectionPaint = Paint().apply {
        textSize = 15f; isFakeBoldText = true
        color = android.graphics.Color.rgb(59, 130, 246); isAntiAlias = true
    }
    val bodyPaint = Paint().apply {
        textSize = 12f; color = android.graphics.Color.BLACK; isAntiAlias = true
    }
    val boldPaint = Paint().apply {
        textSize = 12f; isFakeBoldText = true; color = android.graphics.Color.BLACK; isAntiAlias = true
    }
    val grayPaint = Paint().apply {
        textSize = 11f; color = android.graphics.Color.GRAY; isAntiAlias = true
    }
    val accentPaint = Paint().apply {
        textSize = 12f; isFakeBoldText = true
        color = android.graphics.Color.rgb(59, 130, 246); isAntiAlias = true
    }
    val linePaint = Paint().apply {
        color = android.graphics.Color.LTGRAY; strokeWidth = 0.5f
    }
    val blueBgPaint = Paint().apply {
        color = android.graphics.Color.rgb(59, 130, 246)
    }

    val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
    val page = document.startPage(pageInfo)
    val canvas = page.canvas
    var y = 0f

    // Blue header banner
    canvas.drawRect(0f, 0f, pageWidth.toFloat(), 80f, blueBgPaint)
    canvas.drawText("Paw Relief — AI Health Analysis", centerX, 35f, titlePaint)
    canvas.drawText("Powered by AI Pattern Detection", centerX, 55f, headerSubPaint)
    y = 100f

    // Report meta
    grayPaint.textAlign = Paint.Align.CENTER
    canvas.drawText("Generated: $dateStr  |  $symptomCount symptoms, $triggerCount triggers analyzed", centerX, y, grayPaint)
    grayPaint.textAlign = Paint.Align.LEFT
    y += 25f

    // Pet info
    sectionPaint.textAlign = Paint.Align.LEFT
    canvas.drawText("Pet Information", margin, y, sectionPaint)
    y += 5f
    canvas.drawLine(margin, y, pageWidth - margin, y, Paint().apply { color = android.graphics.Color.rgb(59, 130, 246); strokeWidth = 2f })
    y += 18f
    canvas.drawText("${dog.name}  •  ${dog.breed}  •  ${dog.age} yrs  •  ${dog.weight?.let { "${it.toInt()} lbs" } ?: "--"}", margin, y, bodyPaint)
    y += 25f

    // Severity Trend
    val avgSev = result.severityTrend.averageSeverity
    canvas.drawText("Severity Trend", margin, y, sectionPaint)
    y += 5f
    canvas.drawLine(margin, y, pageWidth - margin, y, Paint().apply { color = android.graphics.Color.rgb(59, 130, 246); strokeWidth = 2f })
    y += 18f
    canvas.drawText("Average Severity: ${"%.1f".format(avgSev)}/10", margin, y, boldPaint)
    y += 16f
    canvas.drawText(result.severityTrend.summary, margin, y, bodyPaint)
    y += 25f

    // Patterns
    if (result.patterns.isNotEmpty()) {
        canvas.drawText("Identified Patterns (${result.patterns.size})", margin, y, sectionPaint)
        y += 5f
        canvas.drawLine(margin, y, pageWidth - margin, y, Paint().apply { color = android.graphics.Color.rgb(59, 130, 246); strokeWidth = 2f })
        y += 18f
        result.patterns.forEach { pattern ->
            canvas.drawText("[${pattern.confidence.uppercase()}]", margin, y, accentPaint)
            y += 16f
            // Word-wrap the description
            val words = pattern.description.split(" ")
            var line = ""
            words.forEach { word ->
                val test = if (line.isEmpty()) word else "$line $word"
                if (bodyPaint.measureText(test) > pageWidth - margin * 2) {
                    canvas.drawText(line, margin + 10f, y, bodyPaint)
                    y += 15f
                    line = word
                } else {
                    line = test
                }
            }
            if (line.isNotEmpty()) {
                canvas.drawText(line, margin + 10f, y, bodyPaint)
                y += 20f
            }
        }
        y += 5f
    }

    // Correlations
    if (result.correlations.isNotEmpty()) {
        canvas.drawText("Correlations (${result.correlations.size})", margin, y, sectionPaint)
        y += 5f
        canvas.drawLine(margin, y, pageWidth - margin, y, Paint().apply { color = android.graphics.Color.rgb(59, 130, 246); strokeWidth = 2f })
        y += 18f
        // Table header
        canvas.drawText("TRIGGER", margin, y, boldPaint)
        canvas.drawText("SYMPTOM", margin + 180f, y, boldPaint)
        accentPaint.textAlign = Paint.Align.RIGHT
        canvas.drawText("FREQ", pageWidth - margin, y, boldPaint.apply { textAlign = Paint.Align.RIGHT })
        boldPaint.textAlign = Paint.Align.LEFT
        y += 4f
        canvas.drawLine(margin, y, pageWidth - margin, y, Paint().apply { color = android.graphics.Color.rgb(59, 130, 246); strokeWidth = 1f })
        y += 15f
        result.correlations.forEach { corr ->
            canvas.drawText(corr.trigger, margin, y, bodyPaint)
            canvas.drawText(corr.symptom, margin + 180f, y, bodyPaint)
            accentPaint.textAlign = Paint.Align.RIGHT
            canvas.drawText("${corr.frequency}x", pageWidth - margin, y, accentPaint)
            y += 4f
            canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)
            y += 15f
        }
        y += 5f
    }

    // Recommendations
    if (result.recommendations.isNotEmpty()) {
        canvas.drawText("Recommendations", margin, y, sectionPaint)
        y += 5f
        canvas.drawLine(margin, y, pageWidth - margin, y, Paint().apply { color = android.graphics.Color.rgb(59, 130, 246); strokeWidth = 2f })
        y += 18f
        result.recommendations.forEach { rec ->
            val words = "• $rec".split(" ")
            var line = ""
            words.forEach { word ->
                val test = if (line.isEmpty()) word else "$line $word"
                if (bodyPaint.measureText(test) > pageWidth - margin * 2) {
                    canvas.drawText(line, margin, y, bodyPaint)
                    y += 15f
                    line = word
                } else {
                    line = test
                }
            }
            if (line.isNotEmpty()) {
                canvas.drawText(line, margin, y, bodyPaint)
                y += 18f
            }
        }
    }

    // Footer
    grayPaint.textAlign = Paint.Align.CENTER
    grayPaint.textSize = 10f
    canvas.drawText("Generated by Paw Relief • pawrelief.app • For informational purposes only", centerX, pageHeight - 30f, grayPaint)

    document.finishPage(page)

    val reportsDir = File(context.cacheDir, "reports").also { it.mkdirs() }
    val dateTag = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
    val file = File(reportsDir, "${dog.name} AI Analysis $dateTag.pdf")
    FileOutputStream(file).use { document.writeTo(it) }
    document.close()
    return file
}

private fun saveAnalysisPdf(
    context: Context,
    dog: DogProfile,
    result: AnalysisResult,
    symptomCount: Int,
    triggerCount: Int
) {
    try {
        val pdfFile = generateAnalysisPdf(context, dog, result, symptomCount, triggerCount)
        val dateTag = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        val fileName = "${dog.name} AI Analysis $dateTag.pdf"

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

        Toast.makeText(context, "AI Analysis saved to Downloads", Toast.LENGTH_SHORT).show()
    } catch (e: Exception) {
        Toast.makeText(context, "Failed to save: ${e.message}", Toast.LENGTH_SHORT).show()
    }
}

private fun shareAnalysisPdf(
    context: Context,
    dog: DogProfile,
    result: AnalysisResult,
    symptomCount: Int,
    triggerCount: Int
) {
    try {
        val pdfFile = generateAnalysisPdf(context, dog, result, symptomCount, triggerCount)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", pdfFile)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "${dog.name}'s AI Health Analysis")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share AI Analysis"))
    } catch (e: Exception) {
        Toast.makeText(context, "Failed to share: ${e.message}", Toast.LENGTH_SHORT).show()
    }
}
