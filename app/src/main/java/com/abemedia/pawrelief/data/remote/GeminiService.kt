package com.abemedia.pawrelief.data.remote

import android.util.Log
import com.abemedia.pawrelief.BuildConfig
import com.abemedia.pawrelief.data.SymptomLog
import com.abemedia.pawrelief.data.TriggerLog
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

// ============================================
// Response Models
// ============================================

@Serializable
data class SymptomPattern(
    val description: String = "",
    val confidence: String = "low",
    val affectedSymptoms: List<String> = emptyList(),
    val relatedTriggers: List<String> = emptyList()
)

@Serializable
data class Correlation(
    val trigger: String = "",
    val symptom: String = "",
    val frequency: Int = 0,
    val observation: String = ""
)

@Serializable
data class SeverityTrend(
    val direction: String = "stable",
    val averageSeverity: Double = 5.0,
    val summary: String = "Insufficient data for trend analysis"
)

@Serializable
data class AnalysisResult(
    val patterns: List<SymptomPattern> = emptyList(),
    val correlations: List<Correlation> = emptyList(),
    val severityTrend: SeverityTrend = SeverityTrend(),
    val recommendations: List<String> = emptyList()
)

// ============================================
// Gemini Service
// ============================================

object GeminiService {

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
        .readTimeout(60, java.util.concurrent.TimeUnit.SECONDS)
        .writeTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
        .build()
    private val json = Json { ignoreUnknownKeys = true; isLenient = true; allowTrailingComma = true }
    private val dateFormatter = DateTimeFormatter.ofPattern("MMM d").withZone(ZoneId.systemDefault())

    suspend fun analyzeSymptoms(
        symptoms: List<SymptomLog>,
        triggers: List<TriggerLog>
    ): AnalysisResult {
        Log.d("GeminiService", "analyzeSymptoms called: ${symptoms.size} symptoms, ${triggers.size} triggers")
        if (symptoms.size < 3 && triggers.size < 3) {
            return AnalysisResult(
                recommendations = listOf("Continue logging symptoms and triggers for better analysis. At least 3 entries are needed.")
            )
        }

        val prompt = buildAnalysisPrompt(symptoms, triggers)
        Log.d("GeminiService", "Prompt length: ${prompt.length}")
        val responseText = callGemini(prompt)
        Log.d("GeminiService", "Response length: ${responseText.length}, first 200: ${responseText.take(200)}")
        return parseResponse(responseText)
    }

    private fun buildAnalysisPrompt(symptoms: List<SymptomLog>, triggers: List<TriggerLog>): String {
        return """You are a veterinary health data analyst specializing in canine allergies. Analyze the following symptom and trigger data for a dog and identify patterns.

## Symptom Data (${symptoms.size} entries)
${summarizeSymptoms(symptoms)}

## Trigger Data (${triggers.size} entries)
${summarizeTriggers(triggers)}

## Analysis Required
Provide a JSON response with the following structure:
{
  "patterns": [
    {
      "description": "Clear description of observed pattern",
      "confidence": "high|medium|low",
      "affectedSymptoms": ["symptom types involved"],
      "relatedTriggers": ["trigger types involved"]
    }
  ],
  "correlations": [
    {
      "trigger": "trigger type",
      "symptom": "symptom type",
      "frequency": <number of co-occurrences>,
      "observation": "explanation of the correlation"
    }
  ],
  "severityTrend": {
    "direction": "improving|worsening|stable",
    "averageSeverity": <1-10>,
    "summary": "Brief trend description"
  },
  "recommendations": ["actionable suggestions for the pet owner"]
}

Important guidelines:
- Base analysis only on the provided data
- Be conservative with confidence levels
- Focus on statistically meaningful patterns (3+ occurrences)
- Recommendations should be general guidance, not medical advice
- Return ONLY valid JSON, no additional text"""
    }

    private fun summarizeSymptoms(symptoms: List<SymptomLog>): String {
        if (symptoms.isEmpty()) return "No symptoms logged."
        val grouped = symptoms.groupBy { it.symptom }
        return grouped.entries.joinToString("\n") { (type, logs) ->
            val avgSeverity = logs.map { it.severity.toDouble() }.average()
            val dates = logs.take(3).mapNotNull { it.createdAt?.let { ts -> formatDate(ts) } }
            val dateStr = dates.joinToString(", ") + if (logs.size > 3) "..." else ""
            "- $type: ${logs.size} occurrences, avg severity ${"%.1f".format(avgSeverity)}/10, dates: $dateStr"
        }
    }

    private fun summarizeTriggers(triggers: List<TriggerLog>): String {
        if (triggers.isEmpty()) return "No triggers logged."
        val grouped = triggers.groupBy { it.triggerType }
        return grouped.entries.joinToString("\n") { (type, logs) ->
            val locations = logs.mapNotNull { it.location }.distinct().take(2)
            val locStr = if (locations.isNotEmpty()) ", locations: ${locations.joinToString(", ")}" else ""
            "- $type: ${logs.size} occurrences$locStr"
        }
    }

    private fun formatDate(iso: String): String {
        return try {
            dateFormatter.format(Instant.parse(iso))
        } catch (e: Exception) {
            iso.take(10)
        }
    }

    private fun callGemini(prompt: String): String {
        val apiKey = BuildConfig.GEMINI_API_KEY
        val url = "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=$apiKey"

        val body = """
        {
            "contents": [{"parts": [{"text": ${Json.encodeToString(prompt)}}]}],
            "generationConfig": {
                "temperature": 0.3,
                "topP": 0.8,
                "maxOutputTokens": 8192,
                "responseMimeType": "application/json"
            }
        }
        """.trimIndent()

        val request = Request.Builder()
            .url(url)
            .post(body.toRequestBody("application/json".toMediaType()))
            .build()

        val response = client.newCall(request).execute()
        val responseBody = response.body?.string() ?: throw Exception("Empty response from Gemini")

        if (!response.isSuccessful) {
            throw Exception("Gemini API error ${response.code}: $responseBody")
        }

        // Extract text from Gemini response — find the last part with "text" key
        // (thinking models may have thought parts before the actual text)
        val responseJson = json.parseToJsonElement(responseBody)
        val parts = responseJson
            .jsonObject["candidates"]!!
            .jsonArray[0]
            .jsonObject["content"]!!
            .jsonObject["parts"]!!
            .jsonArray

        // Get the last part that has a "text" field (skip thought parts)
        val textPart = parts.lastOrNull { it.jsonObject.containsKey("text") }
            ?: throw Exception("No text part in Gemini response")

        return textPart.jsonObject["text"]!!.jsonPrimitive.content
    }

    private fun parseResponse(responseText: String): AnalysisResult {
        return try {
            // Handle markdown code blocks that Gemini sometimes returns
            val jsonString = Regex("```json\\n?([\\s\\S]*?)\\n?```")
                .find(responseText)?.groupValues?.get(1)
                ?: Regex("```\\n?([\\s\\S]*?)\\n?```")
                    .find(responseText)?.groupValues?.get(1)
                ?: responseText

            Log.d("GeminiService", "Parsing JSON (length ${jsonString.trim().length}): ${jsonString.trim().take(200)}")
            json.decodeFromString<AnalysisResult>(jsonString.trim())
        } catch (e: Exception) {
            Log.e("GeminiService", "Parse failed: ${e.message}", e)
            Log.e("GeminiService", "Raw text: ${responseText.take(500)}")
            AnalysisResult(
                recommendations = listOf("Unable to parse AI analysis. Please try again.")
            )
        }
    }
}
