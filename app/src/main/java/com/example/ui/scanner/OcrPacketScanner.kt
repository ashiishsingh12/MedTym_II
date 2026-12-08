package com.example.ui.scanner

import android.graphics.Bitmap
import androidx.annotation.OptIn
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageProxy
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.math.max
import kotlin.math.roundToInt

data class OcrMedicineResult(
    val name: String,
    val power: String
)

object OcrPacketScanner {
    private const val MAX_IMAGE_DIMENSION = 1600

    private val recognizer by lazy {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }

    suspend fun recognizeFromBitmap(bitmap: Bitmap): Result<OcrMedicineResult> {
        val scaledBitmap = scaleBitmapIfNeeded(bitmap)
        val inputImage = InputImage.fromBitmap(scaledBitmap, 0)
        return suspendCancellableCoroutine { continuation ->
            recognizer.process(inputImage)
                .addOnSuccessListener { visionText ->
                    val parsed = parseMedicineText(visionText)
                    if (parsed != null && parsed.name.isNotBlank()) {
                        continuation.resume(Result.success(parsed))
                    } else {
                        continuation.resume(
                            Result.failure(
                                IllegalStateException(
                                    "Could not read medicine name clearly. Hold steady in good light and try again."
                                )
                            )
                        )
                    }
                }
                .addOnFailureListener { err ->
                    continuation.resume(
                        Result.failure(
                            IllegalStateException(
                                err.localizedMessage ?: "OCR text scan failed. Please try again."
                            )
                        )
                    )
                }
        }
    }

    @OptIn(ExperimentalGetImage::class)
    fun processImageProxy(
        imageProxy: ImageProxy,
        onResult: (OcrMedicineResult?) -> Unit
    ) {
        val mediaImage = imageProxy.image
        if (mediaImage == null) {
            imageProxy.close()
            onResult(null)
            return
        }

        val inputImage = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
        recognizer.process(inputImage)
            .addOnSuccessListener { visionText ->
                onResult(parseMedicineText(visionText))
            }
            .addOnFailureListener {
                onResult(null)
            }
            .addOnCompleteListener {
                imageProxy.close()
            }
    }

    internal fun parseMedicineText(visionText: Text): OcrMedicineResult? {
        val rawLines = visionText.textBlocks
            .flatMap { it.lines }
            .mapNotNull { line ->
                val cleaned = line.text.trim().replace(Regex("\\s+"), " ")
                if (cleaned.isBlank()) null
                else LineCandidate(
                    text = cleaned,
                    height = line.boundingBox?.height()?.coerceAtLeast(1) ?: 16,
                    top = line.boundingBox?.top ?: 0
                )
            }
            .ifEmpty {
                visionText.text.lines()
                    .map { it.trim().replace(Regex("\\s+"), " ") }
                    .filter { it.isNotBlank() }
                    .mapIndexed { index, text ->
                        LineCandidate(text = text, height = 20, top = index * 24)
                    }
            }

        if (rawLines.isEmpty()) return null

        val explicitPower = extractExplicitPower(rawLines)
        val bestNameCandidate = pickBestNameLine(rawLines) ?: return null

        var resolvedPower = explicitPower
        if (resolvedPower.isBlank()) {
            resolvedPower = inferTrailingStrengthFromName(bestNameCandidate.text)
        }

        val cleanedName = cleanMedicineName(bestNameCandidate.text, resolvedPower)
        if (cleanedName.count { it.isLetter() } < 2) return null

        return OcrMedicineResult(
            name = cleanedName.take(80),
            power = resolvedPower.take(40)
        )
    }

    private fun extractExplicitPower(lines: List<LineCandidate>): String {
        val ratioRegex = Regex(
            """\b(\d+(?:\.\d+)?)\s*(mg|mcg|ug|µg|gm|grams?|g|iu|ml)\s*/\s*(\d*(?:\.\d+)?)\s*(ml|gm|g|puff|puffs|spray|actuation)\b""",
            RegexOption.IGNORE_CASE
        )
        val comboRegex = Regex(
            """\b(\d+(?:\.\d+)?)\s*/\s*(\d+(?:\.\d+)?)\s*(mg|mcg|ug|µg|gm|grams?|g)\b""",
            RegexOption.IGNORE_CASE
        )
        val singleStrengthRegex = Regex(
            """\b(\d+(?:\.\d+)?)\s*(mg|mcg|ug|µg|gm|grams?|g|iu|%)\b""",
            RegexOption.IGNORE_CASE
        )
        val volumeRegex = Regex(
            """\b(\d+(?:\.\d+)?)\s*(ml)\b""",
            RegexOption.IGNORE_CASE
        )

        val candidates = mutableListOf<Pair<Int, String>>()

        for (line in lines) {
            val lower = line.text.lowercase(Locale.US)
            if (isNonStrengthMetadataLine(lower)) continue

            ratioRegex.find(line.text)?.let { match ->
                val value1 = match.groupValues[1]
                val unit1 = normalizePowerUnit(match.groupValues[2])
                val value2 = match.groupValues[3]
                val unit2 = normalizePowerUnit(match.groupValues[4])
                val formatted = "$value1 $unit1/${value2}$unit2"
                candidates.add(100 + line.height to formatted)
            }

            comboRegex.find(line.text)?.let { match ->
                val v1 = match.groupValues[1]
                val v2 = match.groupValues[2]
                val unit = normalizePowerUnit(match.groupValues[3])
                candidates.add(90 + line.height to "$v1/$v2 $unit")
            }

            singleStrengthRegex.findAll(line.text).forEach { match ->
                val numeric = match.groupValues[1].toDoubleOrNull() ?: return@forEach
                val unit = normalizePowerUnit(match.groupValues[2])
                if (!isPlausibleStrengthValue(numeric, unit)) return@forEach
                // Avoid bare "g" on pack counts like "10g" unless plausible or explicit gm/mg
                val formatted = if (unit == "%") "${match.groupValues[1]}%" else "${match.groupValues[1]} $unit"
                val priorityBoost = when (unit) {
                    "mg", "mcg" -> 75
                    "IU" -> 70
                    "gm" -> 60
                    "%" -> 55
                    else -> 50
                }
                candidates.add(priorityBoost + line.height to formatted)
            }

            if (candidates.isEmpty()) {
                volumeRegex.find(line.text)?.let { match ->
                    val numeric = match.groupValues[1].toDoubleOrNull() ?: return@let
                    if (numeric in 0.5..500.0) {
                        candidates.add(25 + line.height to "${match.groupValues[1]} ml")
                    }
                }
            }
        }

        return candidates.maxByOrNull { it.first }?.second.orEmpty()
    }

    private fun inferTrailingStrengthFromName(nameLine: String): String {
        val match = Regex("""\b(\d{1,4})\s*$""").find(nameLine.trim()) ?: return ""
        val number = match.groupValues[1].toIntOrNull() ?: return ""
        return if (number in COMMON_TABLET_STRENGTHS) "$number mg" else ""
    }

    private fun pickBestNameLine(lines: List<LineCandidate>): LineCandidate? {
        val maxHeight = lines.maxOfOrNull { it.height }?.coerceAtLeast(1) ?: 1
        val minTop = lines.minOfOrNull { it.top } ?: 0
        val maxTop = lines.maxOfOrNull { it.top }?.coerceAtLeast(minTop + 1) ?: (minTop + 1)

        var bestLine: LineCandidate? = null
        var bestScore = Int.MIN_VALUE

        for (line in lines) {
            val text = line.text
            val lower = text.lowercase(Locale.US)
            if (isBoilerplateLine(lower)) continue

            val letterCount = text.count { it.isLetter() }
            val digitCount = text.count { it.isDigit() }
            if (letterCount < 3) continue
            if (digitCount > letterCount + 2) continue

            var score = ((line.height.toFloat() / maxHeight.toFloat()) * 65f).roundToInt()

            val relativeY = (line.top - minTop).toFloat() / (maxTop - minTop).toFloat()
            if (relativeY <= 0.55f) score += 12

            val wordCount = text.split(Regex("\\s+")).size
            if (wordCount in 1..3 && text.length in 3..34) score += 18
            if (wordCount > 5) score -= 20

            if (Regex("""\b\d+(?:\.\d+)?\s*(mg|mcg|gm|g|iu|%)\b""", RegexOption.IGNORE_CASE).containsMatchIn(text)) {
                score += 10
            }

            if (PHARMACOPOEIA_ONLY_REGEX.matches(lower)) score -= 40
            if (lower.startsWith("tablet") || lower.startsWith("capsule") || lower.startsWith("syrup")) {
                score -= 18
            }
            if (text.any { it.isUpperCase() }) score += 6

            if (score > bestScore) {
                bestScore = score
                bestLine = line
            }
        }

        return bestLine
    }

    private fun cleanMedicineName(rawLine: String, detectedPower: String): String {
        var cleaned = rawLine
            .replace("®", "")
            .replace("™", "")
            .replace("©", "")
            .trim()

        // Remove explicit strength tokens from the medicine name
        cleaned = cleaned.replace(
            Regex(
                """\b\d+(?:\.\d+)?\s*(?:mg|mcg|ug|µg|gm|grams?|g|iu|ml|%)(?:\s*/\s*\d*(?:\.\d+)?\s*(?:ml|gm|g|mg))?\b""",
                RegexOption.IGNORE_CASE
            ),
            ""
        )

        // If strength was inferred as trailing number like "Dolo-650" -> "Dolo"
        if (detectedPower.isNotBlank()) {
            val powerNum = Regex("""^\d+(?:\.\d+)?""").find(detectedPower)?.value
            if (!powerNum.isNullOrBlank()) {
                cleaned = cleaned.replace(Regex("""[-\s]*\b$powerNum\b\s*$"""), "")
            }
        }

        // Remove trailing pharmacopoeia / dosage-form suffixes
        cleaned = cleaned.replace(
            Regex(
                """\b(?:tablets?|tabs?|capsules?|caps?|syrup|oral\s+suspension|suspension|drops?|inhaler|powder|sachets?|cream|gel|ointment|solution|ip|bp|usp)\b\.?$""",
                RegexOption.IGNORE_CASE
            ),
            ""
        )
        cleaned = cleaned.replace(
            Regex("""\b(?:ip|bp|usp)\b\.?$""", RegexOption.IGNORE_CASE),
            ""
        )

        cleaned = cleaned
            .replace(Regex("""[-:;,/|]+$"""), "")
            .replace(Regex("""\s+"""), " ")
            .trim()

        // Fallback if stripping removed too much (e.g., if line itself was "Calcium Tablets")
        if (cleaned.count { it.isLetter() } < 2) {
            cleaned = rawLine
                .replace(Regex("""[®™©]"""), "")
                .replace(Regex("""\s+"""), " ")
                .trim()
        }

        return cleaned
    }

    private fun isNonStrengthMetadataLine(lower: String): Boolean {
        return lower.contains("mrp") ||
            lower.contains("rs.") ||
            lower.contains("inr") ||
            lower.contains("batch") ||
            lower.contains("b.no") ||
            lower.contains("exp") ||
            lower.contains("mfg") ||
            lower.contains("mfd") ||
            lower.contains("lic") ||
            lower.contains("1x") ||
            lower.contains("10x")
    }

    private fun isBoilerplateLine(lower: String): Boolean {
        if (BOILERPLATE_KEYWORDS.any { lower.contains(it) }) return true
        if (BOILERPLATE_PREFIXES.any { lower.startsWith(it) }) return true
        if (Regex("""^\d{1,2}[/-]\d{2,4}$""").matches(lower)) return true
        if (Regex("""^(?:\d+x\d+|\d+\s*(?:tabs?|tablets?|caps?|capsules?))$""").matches(lower)) return true
        return false
    }

    private fun isPlausibleStrengthValue(value: Double, unit: String): Boolean {
        return when (unit) {
            "IU" -> value in 10.0..500_000.0
            "%" -> value in 0.01..50.0
            "mg", "mcg" -> value in 0.1..5000.0
            "gm" -> value in 0.1..500.0
            else -> value in 0.1..1000.0
        }
    }

    private fun normalizePowerUnit(rawUnit: String): String {
        return when (rawUnit.lowercase(Locale.US)) {
            "g", "gm", "gram", "grams" -> "gm"
            "ug", "µg", "mcg" -> "mcg"
            "iu" -> "IU"
            "mg" -> "mg"
            "ml" -> "ml"
            "%" -> "%"
            else -> rawUnit.lowercase(Locale.US)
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

    private data class LineCandidate(
        val text: String,
        val height: Int,
        val top: Int
    )

    private val COMMON_TABLET_STRENGTHS = setOf(
        5, 10, 15, 20, 25, 30, 40, 50, 75, 100, 125, 150,
        200, 250, 300, 325, 400, 500, 625, 650, 750, 850, 1000
    )

    private val PHARMACOPOEIA_ONLY_REGEX = Regex("""^(?:i\.?p\.?|b\.?p\.?|u\.?s\.?p\.?)$""")

    private val BOILERPLATE_KEYWORDS = listOf(
        "rx only", "schedule h", "warning", "caution", "keep out of reach",
        "store in", "cool and dry", "cool, dry", "protect from", "sunlight",
        "moisture", "as directed", "physician", "manufactured by", "marketed by",
        "distributed by", "pvt. ltd", "pvt ltd", "limited", "pharmaceuticals",
        "laboratories", "composition", "each uncoated", "each film", "each tablet",
        "each capsule", "excipients", "titanium dioxide", "incl. of all taxes",
        "all taxes", "m.r.p", "mrp", "batch no", "b.no", "mfg.", "mfd.", "exp.",
        "expiry", "regd. trademark", "for external use", "shake well", "not for",
        "lic. no", "mfg lic", "http", "www.", "@"
    )

    private val BOILERPLATE_PREFIXES = listOf(
        "each ", "contains ", "store ", "keep ", "warning", "caution",
        "dosage:", "dose:", "batch", "mfg", "mfd", "exp", "mrp", "rs.", "inr",
        "for oral", "for external", "net wt", "net weight"
    )
}
