package com.example.ui.scanner

import com.google.mlkit.vision.text.Text

data class OcrLineCandidate(
    val text: String,
    val heightPx: Int,
    val widthPx: Int
)

data class MedicineScanResult(
    val bestName: String?,
    val candidates: List<String>
)

data class ParsedMedicineDetails(
    val name: String,
    val form: String,
    val power: String,
    val dosage: String,
    val candidates: List<String>
)

object MedicinePacketTextParser {

    private val noiseKeywords = listOf(
        "batch", "b.no", "b no", "lot no", "lot:", "mfg", "mfd", "exp.", "exp:", "expiry",
        "mrp", "m.r.p", "incl. of all", "inclusive of all", "taxes", "rs.", "inr", "₹",
        "store in", "store at", "keep out of reach", "keep away from", "warning", "caution",
        "schedule h", "schedule g", "schedule x", "prescription", "registered medical",
        "physician", "composition", "each uncoated", "each film", "each enteric",
        "each hard gelatin", "each soft gelatin", "each tablet contains", "each capsule contains",
        "each 5 ml", "each ml contains", "contains:", "excipients", "q.s.", "colour:",
        "titanium dioxide", "manufactured by", "marketed by", "mfg. lic", "lic. no",
        "regd. trade", "trademark", "protect from light", "moisture", "directions for use",
        "dosage:", "as directed by", "for external use", "for oral use", "swallow whole",
        "do not chew", "not to be sold", "retail", "www.", "http", "toll free", "customer care",
        "net qty", "net weight", "strip of", "blister", "pack of"
    )

    private val dosageOrStrengthRegex = Regex(
        """\b\d+(\.\d+)?\s*(mg|mcg|g|gm|ml|iu|%)\b|\b(650|625|500|400|250|200|150|100|80|50|40|25|20|10|5)\b""",
        RegexOption.IGNORE_CASE
    )

    private val exactPowerRegex = Regex(
        """\b\d+(?:\.\d+)?\s*(?:mg|mcg|gm|g|ml|%|IU)(?:/\d+(?:\.\d+)?\s*(?:ml|gm|g))?\b""",
        RegexOption.IGNORE_CASE
    )

    private val pureDateOrCodeRegex = Regex(
        """^[\d\s/\-.:,#]+$|^(JAN|FEB|MAR|APR|MAY|JUN|JUL|AUG|SEP|OCT|NOV|DEC)\s*[-/]?\s*\d{2,4}$""",
        RegexOption.IGNORE_CASE
    )

    fun parse(visionText: Text): MedicineScanResult {
        val rawLines = visionText.textBlocks.flatMap { block ->
            block.lines.map { line ->
                val box = line.boundingBox
                OcrLineCandidate(
                    text = line.text,
                    heightPx = box?.height()?.coerceAtLeast(1) ?: 24,
                    widthPx = box?.width()?.coerceAtLeast(1) ?: 100
                )
            }
        }
        return extractMedicineNameCandidates(rawLines)
    }

    fun parseRawText(rawText: String): ParsedMedicineDetails {
        val lines = rawText.lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .map { line ->
                OcrLineCandidate(
                    text = line,
                    heightPx = 24,
                    widthPx = (line.length * 12).coerceAtLeast(80)
                )
            }

        val scanResult = extractMedicineNameCandidates(lines)
        val power = extractPower(rawText)
        val form = inferForm(rawText)
        val dosage = defaultDosageForForm(form)

        val cleanName = (scanResult.bestName ?: lines.firstOrNull()?.text.orEmpty())
            .replace(exactPowerRegex, "")
            .replace(Regex("""\s{2,}"""), " ")
            .trim()

        return ParsedMedicineDetails(
            name = cleanName,
            form = form,
            power = power,
            dosage = dosage,
            candidates = scanResult.candidates
        )
    }

    fun extractPower(text: String): String {
        val match = exactPowerRegex.find(text)
        return match?.value?.replace(Regex("""\s+"""), " ")?.trim().orEmpty()
    }

    fun inferForm(text: String): String {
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

    fun defaultDosageForForm(form: String): String {
        return when (form) {
            "Capsule" -> "1 capsule"
            "Syrup" -> "5 ml"
            "Drops" -> "2 drops"
            "Inhaler" -> "2 puffs"
            "Sachet" -> "1 sachet"
            else -> "1 tablet"
        }
    }

    fun extractMedicineNameCandidates(lines: List<OcrLineCandidate>): MedicineScanResult {
        if (lines.isEmpty()) return MedicineScanResult(bestName = null, candidates = emptyList())

        val maxHeight = lines.maxOfOrNull { it.heightPx }?.coerceAtLeast(1) ?: 1

        val scored = lines.mapNotNull { candidate ->
            val cleaned = cleanCandidateText(candidate.text)
            if (!isPlausibleMedicineLine(cleaned)) return@mapNotNull null

            val lower = cleaned.lowercase()
            val heightRatio = candidate.heightPx.toDouble() / maxHeight.toDouble()
            var score = heightRatio * 65.0

            val words = cleaned.split(" ").filter { it.isNotBlank() }
            when (words.size) {
                1 -> score += 10.0
                2, 3 -> score += 18.0
                4 -> score += 8.0
                else -> score -= (words.size - 4) * 6.0
            }

            if (cleaned.firstOrNull()?.isUpperCase() == true) {
                score += 8.0
            }

            if (dosageOrStrengthRegex.containsMatchIn(cleaned)) {
                score += 10.0
            }

            if (cleaned.length in 3..32) {
                score += 8.0
            } else if (cleaned.length > 48) {
                score -= 14.0
            }

            if (lower == "tablets" || lower == "capsules" || lower == "syrup" ||
                lower.endsWith(" tablets ip") || lower.endsWith(" capsules ip")
            ) {
                score -= 10.0
            }

            cleaned to score
        }
            .sortedByDescending { it.second }
            .map { it.first }
            .distinctBy { it.lowercase() }
            .take(5)

        return MedicineScanResult(
            bestName = scored.firstOrNull(),
            candidates = scored
        )
    }

    private fun cleanCandidateText(raw: String): String {
        var text = raw
            .replace('\n', ' ')
            .replace(Regex("""[®™©•|*]+"""), " ")
            .replace(Regex("""^(Rx|R\s*x)[:.\-\s]+""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s+"""), " ")
            .trim()
            .trim('-', ':', '.', ',', ';', '/')

        if (text.length > 80) {
            text = text.take(80).trimEnd()
        }
        return text
    }

    private fun isPlausibleMedicineLine(text: String): Boolean {
        if (text.length < 3) return false
        val letterCount = text.count { it.isLetter() }
        if (letterCount < 2) return false
        if (pureDateOrCodeRegex.matches(text)) return false

        val lower = text.lowercase()
        if (noiseKeywords.any { lower.contains(it) }) return false

        val digitCount = text.count { it.isDigit() }
        if (digitCount > letterCount * 2 && !dosageOrStrengthRegex.containsMatchIn(text)) {
            return false
        }

        return true
    }
}
