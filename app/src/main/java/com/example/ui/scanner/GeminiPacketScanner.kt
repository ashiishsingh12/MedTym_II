package com.example.ui.scanner

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import kotlin.math.max
import kotlin.math.roundToInt

data class GeminiMedicineData(
    val name: String,
    val form: String,
    val power: String,
    val dosage: String
)

object GeminiPacketScanner {
    private const val TAG = "GeminiPacketScanner"
    private const val MAX_IMAGE_DIMENSION = 1280

    private val packetSchema = Schema.obj(
        properties = mapOf(
            "name" to Schema.string(
                description = "Primary medicine brand or generic name printed on the strip or packet, e.g. Dolo, Augmentin, Metformin, Crocin, Electral"
            ),
            "form" to Schema.string(
                description = "Medicine type/form from: Tablet, Capsule, Syrup, Injection, Drops, Inhaler, Powder, Cream, Gel, Spray, Sachet"
            ),
            "power" to Schema.string(
                description = "Strength or net power printed on the medicine, e.g. 500 mg, 650 mg, 10 gm, 21.8 gm, 100 mg/5ml, 2.5 ml, 1%, 200 mcg"
            ),
            "dosage" to Schema.string(
                description = "Typical single-intake dosage unit matching the form, e.g. 1 tablet, 1 capsule, 5 ml, 1 sachet, 2 puffs, 2 drops"
            )
        ),
        optionalProperties = listOf("form", "power", "dosage")
    )

    private val model by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = packetSchema
            }
        )
    }

    suspend fun analyzePacket(bitmap: Bitmap): Result<GeminiMedicineData> {
        return try {
            val scaledBitmap = scaleBitmapIfNeeded(bitmap)
            val response = withTimeout(60_000L) {
                model.generateContent(
                    content {
                        text(
                            """
                            You are a medical packaging & medicine strip Lens analyzer.
                            Carefully read the medicine strip, blister pack, box, bottle, tube, or sachet in this image.
                            Extract:
                            1. name: The medicine name without redundant dosage numbers if separate, or clean brand/generic name (e.g. "Dolo", "Pan-D", "Metformin", "Electral").
                            2. form: Best matching medicine type such as Tablet, Capsule, Syrup, Powder, Drops, Injection, Inhaler, Cream, Spray, or Sachet.
                            3. power: Exact strength/weight printed on the strip/packet (e.g. "650 mg", "500 mg", "10 gm", "100 mg/5ml", "200 mcg", "1%"). Keep unit clear (mg, gm, mcg, ml, %, IU/ml).
                            4. dosage: Typical single dose unit matching the form (e.g. "1 tablet", "1 capsule", "1 sachet", "5 ml", "2 drops").
                            If a field is unreadable, return an empty string for that optional field.
                            """.trimIndent()
                        )
                        image(scaledBitmap)
                    }
                )
            }
            val jsonText = response.text?.trim()
            if (jsonText.isNullOrBlank()) {
                return Result.failure(IllegalStateException("Gemini AI returned an empty response. Try a clearer photo."))
            }
            val json = JSONObject(jsonText)
            val parsedName = json.optString("name", "").trim()
            if (parsedName.isBlank()) {
                return Result.failure(IllegalStateException("Could not read medicine name from the strip. Hold steady and ensure good lighting."))
            }
            Result.success(
                GeminiMedicineData(
                    name = parsedName,
                    form = json.optString("form", "Tablet").trim().ifBlank { "Tablet" },
                    power = json.optString("power", "").trim(),
                    dosage = json.optString("dosage", "").trim()
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Gemini strip scan timed out", e)
            Result.failure(IllegalStateException("Scan timed out after 60 seconds. Check your internet connection and retry."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Gemini strip scan failed", e)
            Result.failure(
                IllegalStateException(e.localizedMessage ?: "Gemini Lens scan failed. Please try again.")
            )
        }
    }

    private fun scaleBitmapIfNeeded(source: Bitmap): Bitmap {
        val largest = max(source.width, source.height)
        if (largest <= MAX_IMAGE_DIMENSION || largest <= 0) return source
        val ratio = MAX_IMAGE_DIMENSION.toFloat() / largest.toFloat()
        val targetW = (source.width * ratio).roundToInt().coerceAtLeast(1)
        val targetH = (source.height * ratio).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(source, targetW, targetH, true)
    }
}
