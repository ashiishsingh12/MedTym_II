package com.example.ui.scanner

import android.graphics.Bitmap
import android.util.Log
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import kotlin.math.max
import kotlin.math.roundToInt

data class GeminiMedicineData(
    val name: String,
    val form: String,
    val power: String,
    val dosage: String
)

object GeminiPacketScanner {
    private const val TAG = "LocalPacketScanner"
    private const val MAX_IMAGE_DIMENSION = 1600

    private val recognizer by lazy {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }

    suspend fun analyzePacket(bitmap: Bitmap): Result<GeminiMedicineData> {
        return try {
            val scaledBitmap = scaleBitmapIfNeeded(bitmap)
            val image = InputImage.fromBitmap(scaledBitmap, 0)
            val visionText = recognizer.process(image).await()
            val rawText = visionText.text.trim()

            if (rawText.isBlank()) {
                return Result.failure(
                    IllegalStateException("Strip par text clear nahi dikha. Achhi roshni mein photo lein.")
                )
            }

            // Aapke MedicinePacketTextParser.parse(visionText) se bestName nikalte hain
            val scanResult = MedicinePacketTextParser.parse(visionText)
            val power = extractPower(rawText)
            val form = inferForm(rawText)
            val dosage = defaultDosageForForm(form)

            val rawName = scanResult.bestName
                ?: scanResult.candidates.firstOrNull()
                ?: extractFallbackName(rawText)

            val cleanName = rawName
                .replace(
                    Regex("""\b\d+(?:\.\d+)?\s*(?:mg|gm|g|mcg|ml|%|IU)(?:/\d+(?:\.\d+)?\s*(?:ml|gm|g))?\b""", RegexOption.IGNORE_CASE),
                    ""
                )
                .replace(Regex("""\s{2,}"""), " ")
                .trim()

            if (cleanName.isBlank()) {
                return Result.failure(
                    IllegalStateException("Medicine ka naam nahi padh paaye. Strip ke naam wale hisse par focus karein.")
                )
            }

            Result.success(
                GeminiMedicineData(
                    name = cleanName,
                    form = form,
                    power = power,
                    dosage = dosage
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Local OCR scan failed", e)
            Result.failure(
                IllegalStateException(e.localizedMessage ?: "Local OCR scan fail ho gaya. Dobara try karein.")
            )
        }
    }

    private fun extractFallbackName(rawText: String): String {
        return rawText.lines()
            .map { it.trim() }
            .firstOrNull { line ->
                line.length >= 2 && line.any { it.isLetter() }
            }
            .orEmpty()
    }

    private fun extractPower(text: String): String {
        val match = Regex(
            """\b\d+(?:\.\d+)?\s*(?:mg|gm|g|mcg|ml|%|IU)(?:/\d+(?:\.\d+)?\s*(?:ml|gm|g))?\b""",
            RegexOption.IGNORE_CASE
        ).find(text)
        return match?.value?.replace(Regex("""\s+"""), " ")?.trim().orEmpty()
    }

    private fun inferForm(text: String): String {
        val lower = text.lowercase()
        return when {
            "capsule" in lower || "cap " in lower -> "Capsule"
            "syrup" in lower || "suspension" in lower -> "Syrup"
            "injection" in lower || "inj." in lower || "inj " in lower -> "Injection"
            "drops" in lower || "drop " in lower -> "Drops"
            "inhaler" in lower || "rotacap" in lower -> "Inhaler"
            "cream" in lower -> "Cream"
            "gel" in lower -> "Gel"
            "spray" in lower -> "Spray"
            "sachet" in lower -> "Sachet"
            "powder" in lower -> "Powder"
            else -> "Tablet"
        }
    }

    private fun defaultDosageForForm(form: String): String {
        return when (form) {
            "Capsule" -> "1 capsule"
            "Syrup" -> "5 ml"
            "Drops" -> "2 drops"
            "Inhaler" -> "2 puffs"
            "Sachet" -> "1 sachet"
            else -> "1 tablet"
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
