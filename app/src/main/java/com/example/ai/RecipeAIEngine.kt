package com.example.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import com.example.BuildConfig
import com.example.model.Allergen
import com.example.model.KitchenStation
import com.example.model.RecipeCategory
import com.example.model.RecipeIngredient
import com.example.model.RecipeStep
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.ByteArrayOutputStream
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

data class RecipeEnhancementResult(
    val title: String,
    val category: RecipeCategory,
    val station: KitchenStation,
    val servings: Int,
    val prepTimeMinutes: Int,
    val description: String,
    val miseEnPlace: String,
    val ingredients: List<RecipeIngredient>,
    val steps: List<RecipeStep>,
    val allergens: List<Allergen>,
    val notes: String,
    val isAiGenerated: Boolean
)

/**
 * Kitchen AI, Smart OCR Normalizer & Multi-Language Culinary Translator for Cibus Edulia.
 */
object RecipeAIEngine {

    /**
     * Enhances raw text (from voice dictation, pasted notes, or OCR) into a structured recipe.
     */
    suspend fun enhanceRecipe(rawInput: String): RecipeEnhancementResult = withContext(Dispatchers.IO) {
        val cleaned = normalizeOcrNoiseAndCase(rawInput.trim())
        if (cleaned.isEmpty()) {
            return@withContext enhanceRecipeOffline("Nuova Ricetta")
        }

        val apiKey = try {
            BuildConfig.GEMINI_API_KEY
        } catch (_: Exception) {
            ""
        }

        if (apiKey.isNotBlank() && apiKey != "null" && apiKey != " your_api_key_here") {
            try {
                val aiResult = callGeminiApiWithText(cleaned, apiKey)
                if (aiResult != null) {
                    return@withContext aiResult
                }
            } catch (_: Exception) {
                // Fallback seamlessly to offline engine
            }
        }

        return@withContext enhanceRecipeOffline(cleaned)
    }

    /**
     * Cleans raw OCR text (fixing mixed case like "tUTte", broken hyphenated lines, OCR digit/unit errors,
     * and narrative noise) and formats it into a clean, structured recipe sheet with only essential data:
     * Title, Portions/Time, Ingredients with precise doses, and concise numbered Steps.
     */
    fun cleanAndStructureOcrText(rawOcr: String): String {
        val normalized = normalizeOcrNoiseAndCase(rawOcr)
        if (normalized.isBlank()) return ""
        val structured = enhanceRecipeOffline(normalized)
        return formatStructuredAsEssentialText(structured)
    }

    /**
     * Formats a RecipeEnhancementResult into clean, essential structured text
     * (ingredients with exact doses + numbered concise steps, without superfluous text).
     */
    fun formatStructuredAsEssentialText(res: RecipeEnhancementResult): String {
        val sb = StringBuilder()
        sb.append("Titolo: ").append(res.title.trim()).append("\n")
        sb.append("Porzioni: ").append(res.servings).append(" | Tempo: ").append(res.prepTimeMinutes).append(" min\n\n")
        sb.append("INGREDIENTI:\n")
        res.ingredients.forEach { ing ->
            val amtStr = if (ing.amount % 1.0 == 0.0) ing.amount.toInt().toString() else String.format(Locale.ROOT, "%.1f", ing.amount)
            val dosePart = if (ing.unit.equals("q.b.", true) || ing.unit.equals("a piacere", true)) {
                ing.unit
            } else {
                "$amtStr ${ing.unit}".trim()
            }
            val notePart = if (!ing.note.isNullOrBlank()) " (${ing.note})" else ""
            sb.append("- ").append(dosePart).append(" ").append(ing.name.trim()).append(notePart).append("\n")
        }
        sb.append("\nPROCEDIMENTO:\n")
        res.steps.forEachIndexed { idx, step ->
            val timerPart = if (step.timerMinutes != null && step.timerMinutes > 0) " (${step.timerMinutes} min)" else ""
            sb.append("${idx + 1}. ").append(step.instruction.trim()).append(timerPart).append("\n")
        }
        return sb.toString().trim()
    }

    /**
     * Fixes OCR transcription errors:
     * 1. Rejoins hyphenated line breaks ("mesco-\nlare" -> "mescolare")
     * 2. Fixes mixed-case words ("tUTte" -> "tutte", "fArIna" -> "farina", "cUcchiai" -> "cucchiai")
     * 3. Converts ALL-CAPS lines into readable sentence/title case
     * 4. Fixes OCR digit/letter confusions ("2SO g" -> "250 g", "I00 g" -> "100 g", "l50 ml" -> "150 ml")
     * 5. Normalizes culinary units and strips page numbers / watermarks
     */
    fun normalizeOcrNoiseAndCase(raw: String): String {
        if (raw.isBlank()) return ""

        // 1. Rejoin words broken across lines with a hyphen
        var text = raw.replace("\r\n", "\n").replace('\r', '\n')
        text = Regex("""([a-zA-ZÀ-ÿ]{2,})[-‐‑‒–]\s*\n\s*([a-zA-ZÀ-ÿ]{2,})""").replace(text, "$1$2")

        // 2. Replace vulgar fraction characters & handwritten text fractions with numbers
        text = text
            .replace("½", " 0.5 ")
            .replace("¼", " 0.25 ")
            .replace("¾", " 0.75 ")
            .replace("⅓", " 0.33 ")
            .replace("⅔", " 0.66 ")
        text = Regex("""\b1\s*/\s*2\b""").replace(text, "0.5")
        text = Regex("""\b1\s*/\s*4\b""").replace(text, "0.25")
        text = Regex("""\b3\s*/\s*4\b""").replace(text, "0.75")

        // 3. Remove stray OCR border artifacts
        text = text.replace(Regex("""[|¦§©®™~^_]+"""), " ")

        val cleanedLines = mutableListOf<String>()
        for (rawLine in text.lines()) {
            var line = rawLine.trim()
            if (line.isBlank()) continue

            // Skip page numbers, URLs, or pure noise lines
            if (Regex("""^(?:pag\.?|pagina|page|p\.)\s*\d+$""", RegexOption.IGNORE_CASE).matches(line)) continue
            if (Regex("""^[-–—\s]*\d{1,3}[-–—\s]*$""").matches(line)) continue
            if (line.contains("www.", true) || line.contains("http://", true) || line.contains("https://", true)) continue
            if (line.count { it.isLetterOrDigit() } < 2) continue

            // 4. Fix handwritten fractions, spoken quantities & OCR digit confusions ("mezzo chilo", "1/2", "un etto", "2 etti", "3 hg", "1oo g", "25o g")
            line = Regex("""\b(?:un\s+mezzo|mezzo)\s+(?:chilo|kg)\b""", RegexOption.IGNORE_CASE).replace(line, "500 g")
            line = Regex("""\b(?:mezzo|1/2|½)\s+(?:litro|lt|l)\b""", RegexOption.IGNORE_CASE).replace(line, "500 ml")
            line = Regex("""\b(?:un\s+quarto|1/4|¼)\s+(?:di\s+)?(?:litro|lt|l)\b""", RegexOption.IGNORE_CASE).replace(line, "250 ml")
            line = Regex("""\b(?:un\s+etto|1\s*etto|1\s*hg)\b(?:\s+di)?""", RegexOption.IGNORE_CASE).replace(line, "100 g")
            line = Regex("""\b(\d+)\s*(?:etti|etto|hg)\b(?:\s+di)?""", RegexOption.IGNORE_CASE).replace(line) { m ->
                val n = m.groupValues[1].toIntOrNull() ?: 1
                "${n * 100} g"
            }
            line = Regex("""\b(?:mezzo|mezza|1/2|½)\s+(bicchiere|tazza|cucchiaio|cucchiaino|bustina)\b""", RegexOption.IGNORE_CASE)
                .replace(line, "0.5 $1")
            line = Regex("""\b(?:un|uno|una)\s+(pizzico|bicchiere|tazza|cucchiaio|cucchiaino|spicchio|bustina)\b""", RegexOption.IGNORE_CASE)
                .replace(line, "1 $1")
            line = Regex("""\bdue\s+(uova|cucchiai|cucchiaini|spicchi|bicchieri|fette|foglie|bustine)\b""", RegexOption.IGNORE_CASE)
                .replace(line, "2 $1")
            line = Regex("""\btre\s+(uova|cucchiai|cucchiaini|spicchi|bicchieri|fette|foglie|bustine)\b""", RegexOption.IGNORE_CASE)
                .replace(line, "3 $1")
            line = Regex("""\bquattro\s+(uova|cucchiai|cucchiaini|spicchi|fette|foglie)\b""", RegexOption.IGNORE_CASE)
                .replace(line, "4 $1")

            line = Regex("""\b([0-9IlOoSsZzBbGg]+)\s*(g|gr|kg|hg|ml|cl|dl|l|lt|oz|lb|min|minuti|°C|pz|uova|cucchiai|cucchiaini|cucch\.?)\b""", RegexOption.IGNORE_CASE)
                .replace(line) { m ->
                    val rawNum = m.groupValues[1]
                    val unit = m.groupValues[2]
                    val looksNumeric = rawNum.any { it.isDigit() } ||
                        rawNum.startsWith("I") || rawNum.startsWith("l") ||
                        Regex("""^[Il123456789ZzSsBbGg][Oo0]+$""").matches(rawNum) ||
                        Regex("""^[Ss][Oo0]$""").matches(rawNum)
                    if (looksNumeric) {
                        val fixedNum = rawNum
                            .replace('I', '1')
                            .replace('l', '1')
                            .replace('O', '0')
                            .replace('o', '0')
                            .replace('S', '5')
                            .replace('s', '5')
                            .replace('Z', '2')
                            .replace('z', '2')
                            .replace('B', '8')
                            .replace('G', '6')
                        "$fixedNum $unit"
                    } else {
                        m.value
                    }
                }
            // Standalone handwritten numbers at start of line (e.g. "1oo farina", "25o zucchero", "5o burro")
            line = Regex("""^([-•*]?\s*)([1-9IlZzSsBb][0OoSs]{1,3})\b""").replace(line) { m ->
                val prefix = m.groupValues[1]
                val rawNum = m.groupValues[2]
                val fixedNum = rawNum
                    .replace('I', '1')
                    .replace('l', '1')
                    .replace('O', '0')
                    .replace('o', '0')
                    .replace('S', '5')
                    .replace('s', '5')
                    .replace('Z', '2')
                    .replace('z', '2')
                    .replace('B', '8')
                "$prefix$fixedNum"
            }
            line = Regex("""\b[Il]([0-9]{2,4})\b""").replace(line, "1$1")
            line = Regex("""\b[Oo][.,]([0-9]+)\s*(g|kg|ml|l|lt)\b""", RegexOption.IGNORE_CASE)
                .replace(line, "0.$1 $2")

            // 4b. Normalize handwritten notebook abbreviations ("cucch.", "c.ai", "c.ni", "qb", "q.b", "gr.", "pz.", "bust.")
            line = Regex("""\bc\.?\s*ai(?:o)?\b""", RegexOption.IGNORE_CASE).replace(line, "cucchiai")
            line = Regex("""\bc\.?\s*ni(?:o)?\b""", RegexOption.IGNORE_CASE).replace(line, "cucchiaini")
            line = Regex("""\bcucch\.?\s*ni\b""", RegexOption.IGNORE_CASE).replace(line, "cucchiaini")
            line = Regex("""\bcucch\.?(?=\s|$)""", RegexOption.IGNORE_CASE).replace(line, "cucchiai")
            line = Regex("""\bq[.,·]?\s*[bB68][.,]?(?=\s|$)""", RegexOption.IGNORE_CASE).replace(line, "q.b.")
            line = Regex("""\bpizz\.?(?=\s|$)""", RegexOption.IGNORE_CASE).replace(line, "pizzico")
            line = Regex("""\bbicch\.?(?=\s|$)""", RegexOption.IGNORE_CASE).replace(line, "bicchiere")
            line = Regex("""\bbust\.?(?=\s|$)""", RegexOption.IGNORE_CASE).replace(line, "bustina")
            line = Regex("""\bspicch\.?(?=\s|$)""", RegexOption.IGNORE_CASE).replace(line, "spicchi")

            // 5. Fix common OCR digit-inside-word mistakes (e.g. "cip0lla", "o1io", "sa1e", "pomod0ri")
            line = Regex("""(?<=[a-zA-ZÀ-ÿ])0(?=[a-zA-ZÀ-ÿ])""").replace(line, "o")
            line = Regex("""(?<=[a-zA-ZÀ-ÿ])1(?=[a-zA-ZÀ-ÿ])""").replace(line, "l")
            line = Regex("""(?<=[a-zA-ZÀ-ÿ])5(?=[a-zA-ZÀ-ÿ])""").replace(line, "s")
            line = Regex("""\bo1io\b""", RegexOption.IGNORE_CASE).replace(line, "olio")
            line = Regex("""\bsa1e\b""", RegexOption.IGNORE_CASE).replace(line, "sale")

            // 6. Separate stuck number+unit+ingredient (e.g. "250gfarina" or "250gr di farina")
            line = Regex("""^([-•*]?\s*)(\d+(?:[.,]\d+)?)\s*(g|gr|kg|ml|cl|dl|l|lt)\b\.?\s*""", RegexOption.IGNORE_CASE)
                .replace(line) { m ->
                    val prefix = m.groupValues[1]
                    val num = m.groupValues[2]
                    val unitNorm = when (m.groupValues[3].lowercase(Locale.ROOT)) {
                        "gr", "g" -> "g"
                        "lt", "l" -> "l"
                        else -> m.groupValues[3].lowercase(Locale.ROOT)
                    }
                    "$prefix$num $unitNorm "
                }

            // 7. Fix word casing ("tUTte" -> "tutte", ALL CAPS -> Sentence case) & Offline Handwriting Fuzzy Lexicon
            line = fixLineCasing(line)
            line = applyHandwritingLexiconToLine(line)

            // 8. Clean spacing around punctuation
            line = line.replace(Regex("""\s+([,.;:!?])"""), "$1")
            line = line.replace(Regex("""\s{2,}"""), " ").trim()

            cleanedLines.add(line)
        }

        return cleanedLines.joinToString("\n")
    }

    /**
     * Dedicated Offline Handwriting AI Text Reconstructor:
     * Repairs cursive character ligatures ("rn"->"m", "cl"->"d", "ri"->"n"), handwritten numbers ("1oo"->"100", "25o"->"250"),
     * shorthand culinary abbreviations, and fuzzy-matches misread words against the offline culinary vocabulary.
     */
    fun reconstructHandwrittenTextOffline(raw: String): String {
        if (raw.isBlank()) return ""
        return normalizeOcrNoiseAndCase(raw)
    }

    private val offlineCulinaryLexicon: List<String> = listOf(
        // Base ingredients & flours
        "farina", "semola", "amido", "maizena", "fecola", "zucchero", "sale", "pepe", "olio", "burro",
        "strutto", "acqua", "latte", "panna", "yogurt", "uova", "uovo", "tuorli", "tuorlo", "albumi", "albume",
        "lievito", "bicarbonato", "vaniglia", "cannella", "miele", "aceto", "vino", "birra", "brodo",
        // Cheeses & Dairy
        "parmigiano", "pecorino", "grana", "mozzarella", "ricotta", "mascarpone", "gorgonzola", "provolone",
        "scamorza", "fontina", "stracchino", "taleggio", "burrata", "caciocavallo", "formaggio",
        // Meats & Cured Meats
        "guanciale", "pancetta", "prosciutto", "speck", "mortadella", "salsiccia", "manzo", "vitello",
        "maiale", "pollo", "tacchino", "agnello", "coniglio", "anatra", "carne", "macinato",
        // Fish & Seafood
        "salmone", "tonno", "merluzzo", "baccalà", "branzino", "orata", "gamberi", "scampi", "calamari",
        "polpo", "cozze", "vongole", "acciughe", "alici", "bottarga", "pesce",
        // Vegetables, Herbs & Fruits
        "pomodori", "pomodoro", "passata", "pelati", "concentrato", "cipolla", "cipolle", "scalogno",
        "aglio", "carote", "carota", "sedano", "patate", "patata", "zucchine", "melanzane", "peperoni",
        "spinaci", "bietole", "asparagi", "carciofi", "funghi", "porcini", "piselli", "fagioli", "ceci",
        "lenticchie", "fave", "zucca", "cavolfiore", "broccoli", "radicchio", "rucola", "insalata",
        "basilico", "prezzemolo", "rosmarino", "salvia", "timo", "origano", "menta", "alloro", "erba",
        "peperoncino", "zafferano", "noce", "moscata", "zenzero", "curcuma", "paprika", "capperi", "olive",
        "limone", "arancia", "mele", "mela", "pere", "fragole", "frutti", "bosco", "banana", "pesche",
        // Nuts, Pastry & Pasta
        "mandorle", "nocciole", "noci", "pistacchi", "pinoli", "cocco", "cioccolato", "cacao", "nutella",
        "marmellata", "confettura", "gelatina", "colla", "savoiardi", "biscotti", "sfoglia", "frolla",
        "spaghetti", "rigatoni", "penne", "fusilli", "tagliatelle", "fettuccine", "lasagne", "gnocchi",
        "riso", "carnaroli", "arborio", "pane", "pangrattato", "grissini", "impasto",
        // Culinary Actions & Verbs
        "ingredienti", "procedimento", "preparazione", "porzioni", "minuti", "cottura", "forno",
        "mescolare", "aggiungere", "versare", "unire", "incorporare", "sbattere", "montare", "impastare",
        "lavorare", "stendere", "tagliare", "tritare", "affettare", "sbucciare", "pelare", "grattugiare",
        "cuocere", "infornare", "bollire", "lessare", "rosolare", "soffriggere", "friggere", "sfumare",
        "mantecare", "scolare", "condire", "servire", "impiattare", "decorare", "lasciare", "riposare",
        "raffreddare", "lievitare", "preriscaldare", "ciotola", "padella", "pentola", "teglia", "casseruola",
        "cucchiai", "cucchiaio", "cucchiaini", "cucchiaino", "pizzico", "bicchiere", "spicchio", "spicchi",
        "foglie", "rametto", "fette", "cubetti", "temperatura", "doratura"
    )

    private val directHandwritingFixes: Map<String, String> = mapOf(
        "farma" to "farina", "fanina" to "farina", "fanna" to "farina", "farlna" to "farina", "farinaoo" to "farina 00",
        "zuechero" to "zucchero", "zuccheno" to "zucchero", "2ucchero" to "zucchero", "zuccher0" to "zucchero", "zuccero" to "zucchero",
        "burlo" to "burro", "bunro" to "burro", "burr0" to "burro", "bunno" to "burro",
        "uoua" to "uova", "u0va" to "uova", "vova" to "uova", "uovo" to "uovo",
        "tuoni" to "tuorli", "tuorll" to "tuorli", "tuonli" to "tuorli", "tuonlo" to "tuorlo",
        "alburni" to "albumi", "alburno" to "albume", "a1bumi" to "albumi",
        "parrnigiano" to "parmigiano", "parmiglano" to "parmigiano", "panmigiano" to "parmigiano",
        "peccrino" to "pecorino", "peconno" to "pecorino", "peconino" to "pecorino",
        "mascanpone" to "mascarpone", "rnascarpone" to "mascarpone",
        "mozzane1la" to "mozzarella", "mozzanella" to "mozzarella", "rnozzarella" to "mozzarella",
        "guancia1e" to "guanciale", "guanclale" to "guanciale",
        "pomodon" to "pomodori", "pornodori" to "pomodori", "pomod0ri" to "pomodori", "pornodoro" to "pomodoro",
        "cipo1la" to "cipolla", "clpolla" to "cipolla", "cipol1a" to "cipolla",
        "agllo" to "aglio", "aq1io" to "aglio", "ag1io" to "aglio", "agli0" to "aglio",
        "basi1ico" to "basilico", "basihco" to "basilico", "basllco" to "basilico",
        "rosmanno" to "rosmarino", "rosmarlno" to "rosmarino", "rosmanino" to "rosmarino",
        "prezzernolo" to "prezzemolo", "prezzemo1o" to "prezzemolo", "pnezzemolo" to "prezzemolo",
        "ciocco1ato" to "cioccolato", "cloccolato" to "cioccolato", "cioccolat0" to "cioccolato",
        "hevito" to "lievito", "lleVito" to "lievito", "llevito" to "lievito", "1ievito" to "lievito",
        "canne1la" to "cannella", "vanig1ia" to "vaniglia", "vanlglla" to "vaniglia",
        "rnescolare" to "mescolare", "mescolane" to "mescolare", "mesco1are" to "mescolare",
        "aggiungene" to "aggiungere", "agglungere" to "aggiungere",
        "infornane" to "infornare", "lnfornare" to "infornare", "infonnare" to "infornare",
        "impastane" to "impastare", "irnpastare" to "impastare",
        "soffnggere" to "soffriggere", "soffriggene" to "soffriggere",
        "mantecane" to "mantecare", "rnantecare" to "mantecare",
        "tagliane" to "tagliare", "tagllare" to "tagliare",
        "cuocene" to "cuocere", "servine" to "servire", "unine" to "unire", "versane" to "versare",
        "montane" to "montare", "sbattene" to "sbattere", "bolline" to "bollire", "rosolane" to "rosolare"
    )

    private fun applyHandwritingLexiconToLine(line: String): String {
        val tokens = line.split(Regex("""\s+"""))
        return tokens.joinToString(" ") { token ->
            correctHandwrittenWordOffline(token)
        }
    }

    fun correctHandwrittenWordOffline(token: String): String {
        if (token.length < 4) return token
        val firstAlpha = token.indexOfFirst { it.isLetter() }
        val lastAlpha = token.indexOfLast { it.isLetter() }
        if (firstAlpha < 0 || lastAlpha < firstAlpha) return token

        val prefix = token.substring(0, firstAlpha)
        val core = token.substring(firstAlpha, lastAlpha + 1)
        val suffix = token.substring(lastAlpha + 1)

        if (core.any { it.isDigit() } && core.count { it.isDigit() } > 1) return token

        val lowerCore = core.lowercase(Locale.ITALY)
        val wasCapitalized = core[0].isUpperCase()
        val wasAllCaps = core.all { !it.isLetter() || it.isUpperCase() } && core.length > 2

        // 1. Exact match in lexicon -> already valid
        if (lowerCore in offlineCulinaryLexicon) return token

        // 2. Direct known cursive confusion table
        directHandwritingFixes[lowerCore]?.let { matched ->
            val cased = when {
                wasAllCaps -> matched.uppercase(Locale.ITALY)
                wasCapitalized -> matched.replaceFirstChar { it.titlecase(Locale.ITALY) }
                else -> matched
            }
            return "$prefix$cased$suffix"
        }

        // 3. Cursive ligature normalization ("rn" -> "m", "cl" -> "d", "ri" -> "n", "nn" -> "m", "ll" -> "li")
        val ligatureCandidates = listOf(
            lowerCore.replace("rn", "m").replace("cl", "d"),
            lowerCore.replace("nn", "m").replace("ll", "li"),
            lowerCore.replace("ri", "n").replace("in", "m"),
            lowerCore.replace("ni", "m").replace("uo", "va")
        )
        for (cand in ligatureCandidates) {
            if (cand != lowerCore && cand in offlineCulinaryLexicon) {
                val cased = when {
                    wasAllCaps -> cand.uppercase(Locale.ITALY)
                    wasCapitalized -> cand.replaceFirstChar { it.titlecase(Locale.ITALY) }
                    else -> cand
                }
                return "$prefix$cased$suffix"
            }
        }

        // 4. Fuzzy Levenshtein match against culinary lexicon for words >= 5 chars
        if (lowerCore.length >= 5) {
            var bestCandidate: String? = null
            var bestDist = Int.MAX_VALUE
            for (entry in offlineCulinaryLexicon) {
                if (abs(entry.length - lowerCore.length) > 1) continue
                // Require matching first letter or matching last 2 letters to avoid false positives
                val sameStart = entry[0] == lowerCore[0]
                val sameEnd = entry.last() == lowerCore.last()
                if (!sameStart && !sameEnd) continue
                val d = levenshteinDistance(lowerCore, entry)
                val maxAllowed = if (lowerCore.length >= 8 && sameStart && sameEnd) 2 else 1
                if (d in 1..maxAllowed && d < bestDist) {
                    bestDist = d
                    bestCandidate = entry
                }
            }
            if (bestCandidate != null) {
                val cased = when {
                    wasAllCaps -> bestCandidate.uppercase(Locale.ITALY)
                    wasCapitalized -> bestCandidate.replaceFirstChar { it.titlecase(Locale.ITALY) }
                    else -> bestCandidate
                }
                return "$prefix$cased$suffix"
            }
        }

        return token
    }

    private fun levenshteinDistance(a: String, b: String): Int {
        val m = a.length
        val n = b.length
        val dp = IntArray(n + 1) { it }
        for (i in 1..m) {
            var prev = dp[0]
            dp[0] = i
            for (j in 1..n) {
                val temp = dp[j]
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                dp[j] = minOf(dp[j] + 1, dp[j - 1] + 1, prev + cost)
                prev = temp
            }
        }
        return dp[n]
    }

    /**
     * Fixes mixed-case OCR glitches like "tUTte", "fArIna", "mEscolare" and normalizes ALL CAPS lines.
     */
    private fun fixLineCasing(line: String): String {
        val trimmed = line.trim()
        if (trimmed.isEmpty()) return trimmed

        // Preserve explicit section headers in clean uppercase
        val upperTrim = trimmed.uppercase(Locale.ITALY).removeSuffix(":")
        if (upperTrim in setOf("INGREDIENTI", "PROCEDIMENTO", "PREPARAZIONE", "DOSI", "METODO", "INGREDIENTS", "INSTRUCTIONS", "DIRECTIONS", "METHOD", "INGRÉDIENTS", "PRÉPARATION")) {
            return "$upperTrim:"
        }

        // Check if entire line is ALL CAPS (more than 4 letters and >80% uppercase)
        val letters = trimmed.filter { it.isLetter() }
        val isAllCapsLine = letters.length > 3 && letters.count { it.isUpperCase() }.toFloat() / letters.length > 0.78f

        val words = trimmed.split(Regex("""\s+"""))
        val fixedWords = words.mapIndexed { idx, token ->
            fixWordTokenCasing(token, isStartOfLine = (idx == 0), forceLowerFromAllCaps = isAllCapsLine)
        }.toMutableList()

        // Capitalize first letter after sentence-ending punctuation (. ! ? :)
        for (i in 1 until fixedWords.size) {
            val prev = fixedWords[i - 1]
            if (prev.endsWith(".") || prev.endsWith("!") || prev.endsWith("?") || prev.endsWith(":")) {
                val w = fixedWords[i]
                if (w.isNotEmpty() && w[0].isLowerCase()) {
                    fixedWords[i] = w.replaceFirstChar { it.titlecase(Locale.ITALY) }
                }
            }
        }

        return fixedWords.joinToString(" ")
    }

    private fun fixWordTokenCasing(token: String, isStartOfLine: Boolean, forceLowerFromAllCaps: Boolean): String {
        if (token.isEmpty()) return token

        // Keep standard acronyms / Roman numerals / units intact
        val cleanAlpha = token.trim { !it.isLetterOrDigit() }
        if (cleanAlpha.uppercase(Locale.ROOT) in setOf("DOP", "IGP", "DOC", "DOCG", "QB", "Q.B.", "ML", "CL", "DL", "KG", "GR", "II", "III", "IV")) {
            return if (cleanAlpha.uppercase(Locale.ROOT) in setOf("ML", "CL", "DL", "KG", "GR")) {
                token.lowercase(Locale.ROOT).replace("gr", "g")
            } else {
                token
            }
        }

        val letterChars = token.filter { it.isLetter() }
        if (letterChars.isEmpty()) return token

        // Detect mixed-case anomaly: any uppercase letter after index 0 (e.g., "tUTte", "fArIna", "cUcchiai", "INGRedienti")
        val firstLetterIdx = token.indexOfFirst { it.isLetter() }
        val hasTrailingUpper = firstLetterIdx >= 0 && token.substring(firstLetterIdx + 1).any { it.isUpperCase() }

        if (hasTrailingUpper || forceLowerFromAllCaps) {
            val lowered = token.lowercase(Locale.ITALY)
            return if (isStartOfLine) {
                capitalizeFirstLetterInToken(lowered)
            } else {
                lowered
            }
        }

        return if (isStartOfLine) {
            capitalizeFirstLetterInToken(token)
        } else {
            token
        }
    }

    private fun capitalizeFirstLetterInToken(token: String): String {
        val idx = token.indexOfFirst { it.isLetter() }
        if (idx < 0) return token
        // Don't capitalize units at start of line if preceded by digits, but here idx is first letter
        val before = token.substring(0, idx)
        if (before.any { it.isDigit() }) return token.lowercase(Locale.ITALY)
        return before + token[idx].titlecase(Locale.ITALY) + token.substring(idx + 1)
    }

    /**
     * Translates recipe text & structured recipe into targetLanguage ("IT", "EN", "FR", "ES", "DE").
     * Automatically converts imperial/foreign units (cups, tbsp, tsp, oz, lb) to metric (g, ml, cucchiai)
     * and returns both cleaned formatted text and structured RecipeEnhancementResult.
     */
    suspend fun translateRecipeText(
        rawInput: String,
        targetLang: String = "IT"
    ): Pair<String, RecipeEnhancementResult> = withContext(Dispatchers.IO) {
        val normalized = normalizeOcrNoiseAndCase(rawInput)
        if (normalized.isBlank()) {
            val emptyRes = enhanceRecipeOffline("Nuova Ricetta")
            return@withContext Pair("", emptyRes)
        }

        val langCode = targetLang.uppercase(Locale.ROOT).trim().ifBlank { "IT" }

        // 1. Convert imperial units (cups, oz, lb, tbsp, tsp, °F) to metric before/during translation
        val metricNormalized = convertForeignUnitsToMetric(normalized, langCode)

        // 2. Try Gemini API if configured
        val apiKey = try {
            BuildConfig.GEMINI_API_KEY
        } catch (_: Exception) {
            ""
        }
        if (apiKey.isNotBlank() && apiKey != "null" && apiKey != " your_api_key_here") {
            try {
                val geminiTranslated = callGeminiTranslateRecipe(metricNormalized, langCode, apiKey)
                if (geminiTranslated != null) {
                    val formatted = formatStructuredAsEssentialText(geminiTranslated)
                    return@withContext Pair(formatted, geminiTranslated)
                }
            } catch (_: Exception) {
                // Fallback to GTX / offline translator
            }
        }

        // 3. Try Google GTX Neural Translation endpoint if network is available
        val gtxTranslated = try {
            callGoogleGtxTranslate(metricNormalized, langCode.lowercase(Locale.ROOT))
        } catch (_: Exception) {
            null
        }

        val finalTranslatedText = if (!gtxTranslated.isNullOrBlank()) {
            normalizeOcrNoiseAndCase(gtxTranslated)
        } else {
            translateCulinaryTextOffline(metricNormalized, langCode)
        }

        val structured = enhanceRecipeOffline(finalTranslatedText)
        val formattedText = formatStructuredAsEssentialText(structured)
        Pair(formattedText, structured)
    }

    /**
     * Converts Imperial / Foreign culinary measurements into standard metric doses (g, ml, °C).
     */
    fun convertForeignUnitsToMetric(text: String, targetLang: String = "IT"): String {
        var res = text

        // Convert Fahrenheit to Celsius: e.g. "350°F" or "350 °F" or "350 F"
        res = Regex("""\b(\d{3})\s*°?\s*F\b""").replace(res) { m ->
            val f = m.groupValues[1].toIntOrNull() ?: 350
            val c = (((f - 32) * 5.0 / 9.0) / 5.0).roundToInt() * 5
            "$c°C"
        }

        // Convert oz -> g (1 oz ≈ 28 g, 1 fl oz ≈ 30 ml)
        res = Regex("""\b(\d+(?:[.,]\d+)?)\s*fl\.?\s*oz\.?\b""", RegexOption.IGNORE_CASE).replace(res) { m ->
            val v = m.groupValues[1].replace(",", ".").toDoubleOrNull() ?: 1.0
            "${(v * 30).roundToInt()} ml"
        }
        res = Regex("""\b(\d+(?:[.,]\d+)?)\s*(?:oz\.?|ounces?)\b""", RegexOption.IGNORE_CASE).replace(res) { m ->
            val v = m.groupValues[1].replace(",", ".").toDoubleOrNull() ?: 1.0
            "${(v * 28).roundToInt()} g"
        }

        // Convert lb / pounds -> g
        res = Regex("""\b(\d+(?:[.,]\d+)?)\s*(?:lbs?\.?|pounds?)\b""", RegexOption.IGNORE_CASE).replace(res) { m ->
            val v = m.groupValues[1].replace(",", ".").toDoubleOrNull() ?: 1.0
            "${(v * 450).roundToInt()} g"
        }

        // Convert cups -> g or ml depending on context (default 200 g / ml)
        res = Regex("""\b(\d+(?:[.,]\d+)?)\s*cups?\b""", RegexOption.IGNORE_CASE).replace(res) { m ->
            val v = m.groupValues[1].replace(",", ".").toDoubleOrNull() ?: 1.0
            "${(v * 200).roundToInt()} g"
        }

        // Convert tbsp / tablespoons / cas / EL -> cucchiai / tbsp
        val tbspUnit = when (targetLang.uppercase(Locale.ROOT)) {
            "IT" -> "cucchiai"
            "FR" -> "c. à soupe"
            "ES" -> "cucharadas"
            "DE" -> "EL"
            else -> "tbsp"
        }
        val tspUnit = when (targetLang.uppercase(Locale.ROOT)) {
            "IT" -> "cucchiaini"
            "FR" -> "c. à café"
            "ES" -> "cucharaditas"
            "DE" -> "TL"
            else -> "tsp"
        }

        res = Regex("""\b(\d+(?:[.,]\d+)?)\s*(?:tbsp\.?|tablespoons?|c\.?\s*à\s*s\.?|cucharadas?|EL)\b""", RegexOption.IGNORE_CASE)
            .replace(res, "$1 $tbspUnit")
        res = Regex("""\b(\d+(?:[.,]\d+)?)\s*(?:tsp\.?|teaspoons?|c\.?\s*à\s*c\.?|cucharaditas?|TL)\b""", RegexOption.IGNORE_CASE)
            .replace(res, "$1 $tspUnit")

        return res
    }

    /**
     * Offline Culinary Dictionary & Phrase Translator (EN / FR / ES / DE <-> IT).
     * Works with zero internet connection.
     */
    fun translateCulinaryTextOffline(text: String, targetLang: String = "IT"): String {
        val target = targetLang.uppercase(Locale.ROOT)
        var result = text

        // Dictionary of common culinary phrases, headers, verbs, and ingredients mapped to (IT, EN, FR, ES, DE)
        data class CulinaryTerm(val it: String, val en: String, val fr: String, val es: String, val de: String)

        val terms = listOf(
            // Headers & structure
            CulinaryTerm("INGREDIENTI:", "INGREDIENTS:", "INGRÉDIENTS:", "INGREDIENTES:", "ZUTATEN:"),
            CulinaryTerm("PROCEDIMENTO:", "INSTRUCTIONS:", "PRÉPARATION:", "PREPARACIÓN:", "ZUBEREITUNG:"),
            CulinaryTerm("PROCEDIMENTO:", "DIRECTIONS:", "INSTRUCTIONS:", "ELABORACIÓN:", "ANLEITUNG:"),
            CulinaryTerm("PROCEDIMENTO:", "METHOD:", "MÉTHODE:", "MÉTODO:", "METHODE:"),
            CulinaryTerm("Titolo:", "Title:", "Titre:", "Título:", "Titel:"),
            CulinaryTerm("Porzioni:", "Servings:", "Portions:", "Porciones:", "Portionen:"),
            CulinaryTerm("Tempo:", "Prep time:", "Temps:", "Tiempo:", "Zeit:"),
            CulinaryTerm("min", "mins", "minutes", "minutos", "Minuten"),
            CulinaryTerm("q.b.", "to taste", "au goût", "al gusto", "nach Geschmack"),
            CulinaryTerm("un pizzico di", "a pinch of", "une pincée de", "una pizca de", "eine Prise"),
            CulinaryTerm("spicchi d'aglio", "garlic cloves", "gousses d'ail", "dientes de ajo", "Knoblauchzehen"),
            CulinaryTerm("spicchio d'aglio", "clove of garlic", "gousse d'ail", "diente de ajo", "Knoblauchzehe"),
            CulinaryTerm("olio extravergine d'oliva", "extra virgin olive oil", "huile d'olive vierge extra", "aceite de oliva virgen extra", "natives Olivenöl extra"),
            CulinaryTerm("olio d'oliva", "olive oil", "huile d'olive", "aceite de oliva", "Olivenöl"),
            CulinaryTerm("olio di semi", "vegetable oil", "huile végétale", "aceite vegetal", "Pflanzenöl"),
            CulinaryTerm("burro fuso", "melted butter", "beurre fondu", "mantequilla derretida", "geschmolzene Butter"),
            CulinaryTerm("burro", "butter", "beurre", "mantequilla", "Butter"),
            CulinaryTerm("farina 00", "all-purpose flour", "farine de blé", "harina de trigo", "Weizenmehl"),
            CulinaryTerm("farina", "flour", "farine", "harina", "Mehl"),
            CulinaryTerm("zucchero a velo", "powdered sugar", "sucre glace", "azúcar glas", "Puderzucker"),
            CulinaryTerm("zucchero di canna", "brown sugar", "sucre roux", "azúcar moreno", "brauner Zucker"),
            CulinaryTerm("zucchero", "sugar", "sucre", "azúcar", "Zucker"),
            CulinaryTerm("uova", "eggs", "œufs", "huevos", "Eier"),
            CulinaryTerm("uovo", "egg", "œuf", "huevo", "Ei"),
            CulinaryTerm("tuorli", "egg yolks", "jaunes d'œufs", "yemas de huevo", "Eigelb"),
            CulinaryTerm("tuorlo", "egg yolk", "jaune d'œuf", "yema de huevo", "Eigelb"),
            CulinaryTerm("albumi", "egg whites", "blancs d'œufs", "claras de huevo", "Eiweiß"),
            CulinaryTerm("latte intero", "whole milk", "lait entier", "leche entera", "Vollmilch"),
            CulinaryTerm("latte", "milk", "lait", "leche", "Milch"),
            CulinaryTerm("panna fresca", "heavy cream", "crème fraîche", "nata líquida", "Schlagsahne"),
            CulinaryTerm("panna", "cream", "crème", "nata", "Sahne"),
            CulinaryTerm("parmigiano grattugiato", "grated parmesan", "parmesan râpé", "parmesano rallado", "geriebener Parmesan"),
            CulinaryTerm("formaggio", "cheese", "fromage", "queso", "Käse"),
            CulinaryTerm("sale e pepe", "salt and pepper", "sel et poivre", "sal y pimienta", "Salz und Pfeffer"),
            CulinaryTerm("pepe nero", "black pepper", "poivre noir", "pimienta negra", "schwarzer Pfeffer"),
            CulinaryTerm("sale", "salt", "sel", "sal", "Salz"),
            CulinaryTerm("acqua calda", "warm water", "eau chaude", "agua caliente", "warmes Wasser"),
            CulinaryTerm("acqua fredda", "cold water", "eau froide", "agua fría", "kaltes Wasser"),
            CulinaryTerm("acqua", "water", "eau", "agua", "Wasser"),
            CulinaryTerm("lievito in polvere", "baking powder", "levure chimique", "polvo de hornear", "Backpulver"),
            CulinaryTerm("lievito di birra", "yeast", "levure boulangère", "levadura", "Hefe"),
            CulinaryTerm("bicarbonato", "baking soda", "bicarbonate", "bicarbonato", "Natron"),
            CulinaryTerm("cioccolato fondente", "dark chocolate", "chocolat noir", "chocolate negro", "Zartbitterschokolade"),
            CulinaryTerm("cioccolato", "chocolate", "chocolat", "chocolate", "Schokolade"),
            CulinaryTerm("vaniglia", "vanilla", "vanille", "vainilla", "Vanille"),
            CulinaryTerm("limone", "lemon", "citron", "limón", "Zitrone"),
            CulinaryTerm("succo di limone", "lemon juice", "jus de citron", "jugo de limón", "Zitronensaft"),
            CulinaryTerm("scorza di limone", "lemon zest", "zeste de citron", "ralladura de limón", "Zitronenschale"),
            CulinaryTerm("cipolla tritata", "chopped onion", "oignon haché", "cebolla picada", "gehackte Zwiebel"),
            CulinaryTerm("cipolla", "onion", "oignon", "cebolla", "Zwiebel"),
            CulinaryTerm("aglio", "garlic", "ail", "ajo", "Knoblauch"),
            CulinaryTerm("pomodori", "tomatoes", "tomates", "tomates", "Tomaten"),
            CulinaryTerm("pomodoro", "tomato", "tomate", "tomate", "Tomate"),
            CulinaryTerm("salsa di pomodoro", "tomato sauce", "sauce tomate", "salsa de tomate", "Tomatensauce"),
            CulinaryTerm("patate", "potatoes", "pommes de terre", "patatas", "Kartoffeln"),
            CulinaryTerm("carote", "carrots", "carottes", "zanahorias", "Karotten"),
            CulinaryTerm("sedano", "celery", "céleri", "apio", "Sellerie"),
            CulinaryTerm("prezzemolo", "parsley", "persil", "perejil", "Petersilie"),
            CulinaryTerm("basilico", "basil", "basilic", "albahaca", "Basilikum"),
            CulinaryTerm("rosmarino", "rosemary", "romarin", "romero", "Rosmarin"),
            CulinaryTerm("brodo vegetale", "vegetable broth", "bouillon de légumes", "caldo de verduras", "Gemüsebrühe"),
            CulinaryTerm("brodo di pollo", "chicken broth", "bouillon de poulet", "caldo de pollo", "Hühnerbrühe"),
            CulinaryTerm("brodo", "broth", "bouillon", "caldo", "Brühe"),
            CulinaryTerm("vino bianco", "white wine", "vin blanc", "vino blanco", "Weißwein"),
            CulinaryTerm("vino rosso", "red wine", "vin rouge", "vino tinto", "Rotwein"),
            CulinaryTerm("riso", "rice", "riz", "arroz", "Reis"),
            CulinaryTerm("pollo", "chicken", "poulet", "pollo", "Hähnchen"),
            CulinaryTerm("manzo", "beef", "bœuf", "carne de res", "Rindfleisch"),
            CulinaryTerm("maiale", "pork", "porc", "cerdo", "Schweinefleisch"),
            CulinaryTerm("salmone", "salmon", "saumon", "salmón", "Lachs"),
            CulinaryTerm("gamberi", "shrimp", "crevettes", "gambas", "Garnelen"),
            CulinaryTerm("funghi", "mushrooms", "champignons", "champiñones", "Pilze"),
            CulinaryTerm("mandorle", "almonds", "amandes", "almendras", "Mandeln"),
            CulinaryTerm("noci", "walnuts", "noix", "nueces", "Walnüsse"),
            CulinaryTerm("miele", "honey", "miel", "miel", "Honig"),
            CulinaryTerm("cannella", "cinnamon", "cannelle", "canela", "Zimt"),
            // Cooking verbs & phrases
            CulinaryTerm("Preriscaldare il forno a", "Preheat the oven to", "Préchauffer le four à", "Precalentar el horno a", "Den Ofen vorheizen auf"),
            CulinaryTerm("Preriscaldare il forno", "Preheat oven", "Préchauffer le four", "Precalentar el horno", "Backofen vorheizen"),
            CulinaryTerm("In una ciotola capiente", "In a large bowl", "Dans un grand bol", "En un bol grande", "In einer großen Schüssel"),
            CulinaryTerm("In una padella", "In a pan", "Dans une poêle", "En una sartén", "In einer Pfanne"),
            CulinaryTerm("Portare a ebollizione", "Bring to a boil", "Porter à ébullition", "Llevar a ebullición", "Zum Kochen bringen"),
            CulinaryTerm("Cuocere a fuoco lento", "Simmer", "Laisser mijoter", "Cocinar a fuego lento", "Köcheln lassen"),
            CulinaryTerm("Mescolare bene", "Mix well", "Bien mélanger", "Mezclar bien", "Gut mischen"),
            CulinaryTerm("Mescolare", "Mix", "Mélanger", "Mezclar", "Mischen"),
            CulinaryTerm("Mescolare", "Stir", "Remuer", "Remover", "Umrühren"),
            CulinaryTerm("Sbattere", "Whisk", "Fouetter", "Batir", "Verquirlen"),
            CulinaryTerm("Aggiungere", "Add", "Ajouter", "Añadir", "Hinzufügen"),
            CulinaryTerm("Versare", "Pour", "Verser", "Verter", "Gießen"),
            CulinaryTerm("Tagliare a cubetti", "Dice", "Couper en dés", "Cortar en dados", "Würfeln"),
            CulinaryTerm("Tritare finemente", "Finely chop", "Hacher finement", "Picar finamente", "Fein hacken"),
            CulinaryTerm("Tritare", "Chop", "Hacher", "Picar", "Hacken"),
            CulinaryTerm("Affettare", "Slice", "Trancher", "Cortar en rodajas", "In Scheiben schneiden"),
            CulinaryTerm("Infornare per", "Bake for", "Cuire au four pendant", "Hornear durante", "Backen für"),
            CulinaryTerm("Cuocere per", "Cook for", "Cuire pendant", "Cocinar durante", "Kochen für"),
            CulinaryTerm("Rosolare", "Sauté", "Faire revenir", "Sofreír", "Anbraten"),
            CulinaryTerm("Friggere", "Fry", "Frire", "Freír", "Braten"),
            CulinaryTerm("Bollire", "Boil", "Bouillir", "Hervir", "Kochen"),
            CulinaryTerm("Scolare", "Drain", "Égoutter", "Escurrir", "Abtropfen lassen"),
            CulinaryTerm("Servire caldo", "Serve hot", "Servir chaud", "Servir caliente", "Heiß servieren"),
            CulinaryTerm("Servire", "Serve", "Servir", "Servir", "Servieren"),
            CulinaryTerm("Lasciare raffreddare", "Let cool", "Laisser refroidir", "Dejar enfriar", "Abkühlen lassen"),
            CulinaryTerm("Impastare", "Knead", "Pétrir", "Amasar", "Kneten"),
            CulinaryTerm("fino a doratura", "until golden brown", "jusqu'à ce qu'ils soient dorés", "hasta que esté dorado", "bis sie goldbraun sind"),
            CulinaryTerm("cucchiai", "tablespoons", "cuillères à soupe", "cucharadas", "Esslöffel"),
            CulinaryTerm("cucchiaini", "teaspoons", "cuillères à café", "cucharaditas", "Teelöffel")
        )

        for (term in terms) {
            val replacement = when (target) {
                "IT" -> term.it
                "EN" -> term.en
                "FR" -> term.fr
                "ES" -> term.es
                "DE" -> term.de
                else -> term.it
            }
            val sources = listOf(term.it, term.en, term.fr, term.es, term.de).filter { !it.equals(replacement, ignoreCase = true) }
            for (src in sources) {
                if (src.isBlank()) continue
                val regex = Regex("""\b${Regex.escape(src)}\b""", RegexOption.IGNORE_CASE)
                result = regex.replace(result) { matchResult ->
                    val matched = matchResult.value
                    if (matched.isNotEmpty() && matched[0].isUpperCase()) {
                        replacement.replaceFirstChar { it.titlecase(Locale.ROOT) }
                    } else {
                        replacement
                    }
                }
            }
        }

        return fixLineCasing(result)
    }

    private fun callGoogleGtxTranslate(text: String, targetLangCode: String): String? {
        val encoded = URLEncoder.encode(text, "UTF-8")
        val urlStr = "https://translate.googleapis.com/translate_a/single?client=gtx&sl=auto&tl=$targetLangCode&dt=t&q=$encoded"
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            setRequestProperty("User-Agent", "Mozilla/5.0")
            connectTimeout = 4000
            readTimeout = 5000
        }
        if (conn.responseCode !in 200..299) return null
        val responseStr = BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { it.readText() }
        val outerArray = JSONArray(responseStr)
        val sentences = outerArray.optJSONArray(0) ?: return null
        val sb = StringBuilder()
        for (i in 0 until sentences.length()) {
            val seg = sentences.optJSONArray(i)
            if (seg != null && seg.length() > 0) {
                sb.append(seg.optString(0, ""))
            }
        }
        return sb.toString().takeIf { it.isNotBlank() }
    }

    private fun callGeminiTranslateRecipe(text: String, targetLang: String, apiKey: String): RecipeEnhancementResult? {
        val langName = when (targetLang.uppercase(Locale.ROOT)) {
            "IT" -> "Italiano"
            "EN" -> "English"
            "FR" -> "Français"
            "ES" -> "Español"
            "DE" -> "Deutsch"
            else -> "Italiano"
        }
        val endpoint = "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=$apiKey"
        val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            connectTimeout = 10000
            readTimeout = 15000
            doOutput = true
        }

        val prompt = """
            Traduci questa ricetta in $langName e strutturala fornendo SOLO i dati essenziali (ingredienti con dosi precise convertite nel sistema metrico e passaggi numerati sintetici, senza aneddoti o testi superflui).
            Testo ricetta:
            $text
            
            Rispondi ESCLUSIVAMENTE con un oggetto JSON valido:
            {
              "title": "Titolo tradotto in $langName",
              "category": "ANTIPASTI | PRIMI | SECONDI | CONTORNI | DOLCI | LIEVITATI | BASI",
              "station": "ANTIPASTI_GARDE_MANGER | PRIMI | SECONDI | PASTICCERIA | LIEVITATI_FORNO | BASI_FONDI",
              "servings": 4,
              "prepTimeMinutes": 30,
              "description": "Scheda tecnica sintetica",
              "miseEnPlace": "Mise en place essenziale",
              "notes": "",
              "allergens": ["GLUTINE", "LATTOSIO", "UOVA"],
              "ingredients": [
                {"name": "Nome ingrediente in $langName", "amount": 250.0, "unit": "g", "note": ""}
              ],
              "steps": [
                {"stepNumber": 1, "instruction": "Passaggio sintetico tradotto in $langName", "timerMinutes": 10}
              ]
            }
        """.trimIndent()

        val payload = JSONObject().apply {
            put("contents", JSONArray().put(JSONObject().put("parts", JSONArray().put(JSONObject().put("text", prompt)))))
            put("generationConfig", JSONObject().put("responseMimeType", "application/json"))
        }

        OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
            writer.write(payload.toString())
            writer.flush()
        }

        if (conn.responseCode !in 200..299) return null
        val responseStr = BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { it.readText() }
        return parseGeminiJsonResponse(responseStr)
    }

    /**
     * Loads a Bitmap from a Uri, respecting EXIF orientation and scaling down if huge.
     */
    fun loadOrientedBitmap(context: Context, imageUri: Uri, maxDimension: Int = 1600): Bitmap? {
        return try {
            val bytes = context.contentResolver.openInputStream(imageUri)?.use { it.readBytes() } ?: return null
            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)

            var sampleSize = 1
            val longestSide = max(options.outWidth, options.outHeight)
            if (longestSide > maxDimension) {
                sampleSize = (longestSide / maxDimension).coerceAtLeast(1)
            }

            val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val rawBitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOptions) ?: return null

            val exifRotation = try {
                val exif = ExifInterface(bytes.inputStream())
                when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            } catch (_: Exception) {
                0f
            }

            if (exifRotation != 0f) {
                val matrix = Matrix().apply { postRotate(exifRotation) }
                Bitmap.createBitmap(rawBitmap, 0, 0, rawBitmap.width, rawBitmap.height, matrix, true)
            } else {
                rawBitmap
            }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Returns the private internal directory for recipe photos (sandboxed in context.filesDir,
     * completely invisible to the phone's gallery, reinforced with a .nomedia marker).
     */
    fun getPrivatePhotosDir(context: Context): java.io.File {
        val dir = java.io.File(context.filesDir, "private_recipe_photos")
        if (!dir.exists()) {
            dir.mkdirs()
        }
        val noMedia = java.io.File(dir, ".nomedia")
        if (!noMedia.exists()) {
            try { noMedia.createNewFile() } catch (_: Exception) {}
        }
        return dir
    }

    /**
     * Saves a Bitmap into the app's private internal storage directory (not visible in phone gallery)
     * and returns its persistent file:// URI string.
     */
    fun saveBitmapToPrivateStorage(context: Context, bitmap: Bitmap): String? {
        return try {
            val dir = getPrivatePhotosDir(context)
            val file = java.io.File(dir, "recipe_${System.currentTimeMillis()}_${java.util.UUID.randomUUID().toString().take(6)}.jpg")
            java.io.FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 88, out)
                out.flush()
            }
            Uri.fromFile(file).toString()
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Copies and normalizes any picked gallery/camera Uri into the app's private internal folder
     * so it persists across restarts and remains invisible to the system gallery.
     */
    fun saveUriToPrivateStorage(context: Context, sourceUri: Uri): String? {
        val str = sourceUri.toString()
        if (str.startsWith("file://") && str.contains("private_recipe_photos")) {
            return str
        }
        val bmp = loadOrientedBitmap(context, sourceUri, maxDimension = 1600) ?: return null
        return saveBitmapToPrivateStorage(context, bmp)
    }

    /**
     * Rotates a bitmap by the given angle in degrees (e.g. 90f).
     */
    fun rotateBitmap(source: Bitmap, degrees: Float): Bitmap {
        if (degrees % 360f == 0f) return source
        val matrix = Matrix().apply { postRotate(degrees) }
        return Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
    }

    /**
     * Crops a bitmap using normalized percentages (0.0f..1.0f) for left, top, right, bottom.
     */
    fun cropBitmap(
        source: Bitmap,
        leftRatio: Float,
        topRatio: Float,
        rightRatio: Float,
        bottomRatio: Float
    ): Bitmap {
        val normL = minOf(leftRatio, rightRatio).coerceIn(0f, 0.96f)
        val normR = maxOf(leftRatio, rightRatio).coerceIn(normL + 0.02f, 1f)
        val normT = minOf(topRatio, bottomRatio).coerceIn(0f, 0.96f)
        val normB = maxOf(topRatio, bottomRatio).coerceIn(normT + 0.02f, 1f)

        val l = (normL * source.width).toInt().coerceIn(0, (source.width - 12).coerceAtLeast(0))
        val t = (normT * source.height).toInt().coerceIn(0, (source.height - 12).coerceAtLeast(0))
        val r = (normR * source.width).toInt().coerceIn(l + 12, source.width)
        val b = (normB * source.height).toInt().coerceIn(t + 12, source.height)

        val width = (r - l).coerceAtLeast(12).coerceAtMost(source.width - l)
        val height = (b - t).coerceAtLeast(12).coerceAtMost(source.height - t)
        return Bitmap.createBitmap(source, l, t, width, height)
    }

    data class OcrDetectedBox(
        val id: Int,
        val text: String,
        val leftRatio: Float,
        val topRatio: Float,
        val rightRatio: Float,
        val bottomRatio: Float,
        val isSelected: Boolean = true
    )

    /**
     * Reconstructs normalized recipe text from the currently selected OcrDetectedBox items on the photo.
     */
    fun reconstructTextFromOcrBoxes(boxes: List<OcrDetectedBox>): String {
        val selected = boxes.filter { it.isSelected && it.text.isNotBlank() }
        if (selected.isEmpty()) return ""
        return normalizeOcrNoiseAndCase(selected.joinToString("\n") { it.text })
    }

    /**
     * Enhances a Bitmap specifically for Offline Handwriting Recognition:
     * 1. Smooth Bilinear Local Background Estimation across a grid to remove shadows, uneven lighting, and paper gradients without block boundary artifacts.
     * 2. Horizontal Notebook Ruled-Line Suppression (removes thin horizontal ruled lines that don't have vertical ink strokes).
     * 3. High-contrast ink amplification + 3x3 morphological stroke strengthening so thin cursive pen/pencil strokes stay connected.
     */
    fun enhanceHandwritingBitmapForOcr(source: Bitmap): Bitmap {
        val w = source.width.coerceAtLeast(1)
        val h = source.height.coerceAtLeast(1)
        val pixels = IntArray(w * h)
        source.getPixels(pixels, 0, w, 0, 0, w, h)

        val luma = IntArray(w * h)
        for (i in pixels.indices) {
            val c = pixels[i]
            val r = (c shr 16) and 0xFF
            val g = (c shr 8) and 0xFF
            val b = c and 0xFF
            luma[i] = (r * 77 + g * 150 + b * 29) shr 8
        }

        // Smooth local background estimation using 20x20 blocks + 3x3 grid smoothing
        val blockSize = 20
        val gridW = (w + blockSize - 1) / blockSize
        val gridH = (h + blockSize - 1) / blockSize
        val rawBlockBg = IntArray(gridW * gridH)

        for (gy in 0 until gridH) {
            val y0 = gy * blockSize
            val y1 = minOf(h, y0 + blockSize)
            for (gx in 0 until gridW) {
                val x0 = gx * blockSize
                val x1 = minOf(w, x0 + blockSize)
                var maxL = 0
                var sumL = 0
                var count = 0
                var y = y0
                while (y < y1) {
                    val rowOff = y * w
                    var x = x0
                    while (x < x1) {
                        val v = luma[rowOff + x]
                        if (v > maxL) maxL = v
                        sumL += v
                        count++
                        x += 2
                    }
                    y += 2
                }
                val avgL = if (count > 0) sumL / count else 205
                rawBlockBg[gy * gridW + gx] = ((maxL * 3 + avgL) / 4).coerceAtLeast(65)
            }
        }

        // Smooth blockBg with 3x3 neighborhood so illumination transitions are seamless
        val blockBg = IntArray(gridW * gridH)
        for (gy in 0 until gridH) {
            for (gx in 0 until gridW) {
                var sum = 0
                var cnt = 0
                for (dy in -1..1) {
                    val ny = (gy + dy).coerceIn(0, gridH - 1)
                    for (dx in -1..1) {
                        val nx = (gx + dx).coerceIn(0, gridW - 1)
                        sum += rawBlockBg[ny * gridW + nx]
                        cnt++
                    }
                }
                blockBg[gy * gridW + gx] = sum / cnt
            }
        }

        // Normalize illumination, suppress faint horizontal notebook lines & amplify ink contrast
        val contrastLuma = IntArray(w * h)
        for (y in 0 until h) {
            val gy = (y / blockSize).coerceIn(0, gridH - 1)
            val rowOff = y * w
            for (x in 0 until w) {
                val gx = (x / blockSize).coerceIn(0, gridW - 1)
                val bg = blockBg[gy * gridW + gx]
                val lum = luma[rowOff + x]
                var ratio = (lum * 255) / bg

                // Suppress faint horizontal notebook lines: if pixel is moderately gray but 3px above AND 3px below are bright paper
                if (ratio in 165..224 && y in 3 until h - 3) {
                    val aboveRatio = (luma[(y - 3) * w + x] * 255) / bg
                    val belowRatio = (luma[(y + 3) * w + x] * 255) / bg
                    if (aboveRatio > 226 && belowRatio > 226) {
                        ratio = 238
                    }
                }

                val enhanced = when {
                    ratio > 214 -> 255 // Pure paper white
                    ratio < 152 -> (ratio * 35) / 152 // Deep black ink
                    else -> ((ratio - 152) * 220 / (214 - 152) + 35).coerceIn(0, 255)
                }
                contrastLuma[rowOff + x] = enhanced
            }
        }

        // Morphological 3x3 stroke strengthening & gap closing for thin cursive pen strokes
        val outPixels = IntArray(w * h)
        for (y in 0 until h) {
            val rowOff = y * w
            for (x in 0 until w) {
                var v = contrastLuma[rowOff + x]
                if (y in 1 until h - 1 && x in 1 until w - 1 && v < 240) {
                    val minNeighbor = minOf(
                        v,
                        contrastLuma[rowOff + x - 1],
                        contrastLuma[rowOff + x + 1],
                        contrastLuma[rowOff - w + x],
                        contrastLuma[rowOff + w + x],
                        contrastLuma[rowOff - w + x - 1],
                        contrastLuma[rowOff - w + x + 1],
                        contrastLuma[rowOff + w + x - 1],
                        contrastLuma[rowOff + w + x + 1]
                    )
                    v = (v + minNeighbor) / 2
                }
                outPixels[rowOff + x] = (0xFF shl 24) or (v shl 16) or (v shl 8) or v
            }
        }

        val outBmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        outBmp.setPixels(outPixels, 0, w, 0, 0, w, h)
        return outBmp
    }

    /**
     * Creates a high-contrast adaptive binary ink bitmap specifically designed for faint pencil
     * or washed-out ballpoint handwriting.
     */
    private fun createHighContrastBinaryHandwritingBitmap(enhancedSource: Bitmap): Bitmap {
        val w = enhancedSource.width.coerceAtLeast(1)
        val h = enhancedSource.height.coerceAtLeast(1)
        val pixels = IntArray(w * h)
        enhancedSource.getPixels(pixels, 0, w, 0, 0, w, h)
        for (i in pixels.indices) {
            val v = pixels[i] and 0xFF
            val bin = if (v < 185) 0 else 255
            pixels[i] = (0xFF shl 24) or (bin shl 16) or (bin shl 8) or bin
        }
        val outBmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        outBmp.setPixels(pixels, 0, w, 0, 0, w, h)
        return outBmp
    }

    /**
     * Deskews slanted cursive handwriting by applying horizontal shear so italic handwritten strokes stand upright.
     */
    fun deskewHandwritingBitmap(source: Bitmap, shearX: Float = -0.14f): Bitmap {
        val matrix = Matrix().apply {
            setSkew(shearX, 0f, source.width / 2f, source.height / 2f)
        }
        return Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
    }

    private fun scoreHandwritingToken(token: String): Int {
        val clean = token.trim { !it.isLetterOrDigit() }.lowercase(Locale.ITALY)
        if (clean.isEmpty()) return 0
        if (clean in offlineCulinaryLexicon) return 22
        if (clean in recognizedUnits) return 16
        if (clean.all { it.isDigit() }) return 12
        if (clean.length >= 3 && clean.all { it.isLetter() }) return 6
        return 1
    }

    private fun scoreHandwritingLineCandidate(text: String): Int {
        if (text.isBlank()) return 0
        var score = 0
        val tokens = text.split(Regex("""\s+"""))
        for (t in tokens) {
            score += scoreHandwritingToken(t)
        }
        if (Regex("""\b\d+(?:[.,]\d+)?\s*(?:g|kg|hg|ml|l|pz|uova|cucchiai|cucchiaini|min)\b""", RegexOption.IGNORE_CASE).containsMatchIn(text)) {
            score += 26
        }
        return score
    }

    private data class RawBoxLine(
        val text: String,
        val left: Int,
        val top: Int,
        val right: Int,
        val bottom: Int,
        val height: Int
    )

    private suspend fun runSinglePassOcrBoxes(bitmap: Bitmap): List<RawBoxLine> {
        val image = InputImage.fromBitmap(bitmap, 0)
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

        val visionText = suspendCancellableCoroutine { cont ->
            recognizer.process(image)
                .addOnSuccessListener { result ->
                    if (cont.isActive) cont.resume(result)
                }
                .addOnFailureListener {
                    if (cont.isActive) cont.resume(null)
                }
        }

        if (visionText == null || visionText.textBlocks.isEmpty()) {
            return emptyList()
        }

        val blocksWithBounds = visionText.textBlocks.mapIndexed { idx, block ->
            Triple(idx, block, block.boundingBox)
        }.sortedWith { a, b ->
            val boxA = a.third
            val boxB = b.third
            if (boxA == null || boxB == null) 0
            else {
                val verticalOverlap = minOf(boxA.bottom, boxB.bottom) - maxOf(boxA.top, boxB.top)
                val minHeight = minOf(boxA.height(), boxB.height()).coerceAtLeast(1)
                if (verticalOverlap > minHeight * 0.35f && abs(boxA.left - boxB.left) > bitmap.width * 0.28f) {
                    boxA.left.compareTo(boxB.left)
                } else {
                    boxA.top.compareTo(boxB.top)
                }
            }
        }

        val mergedRows = mutableListOf<RawBoxLine>()
        for ((_, block, _) in blocksWithBounds) {
            val blockLines = block.lines.mapNotNull { line ->
                val box = line.boundingBox ?: return@mapNotNull null
                val rawTxt = line.text.trim()
                if (rawTxt.isBlank()) null
                else RawBoxLine(
                    text = rawTxt,
                    left = box.left.coerceAtLeast(0),
                    top = box.top.coerceAtLeast(0),
                    right = box.right.coerceAtMost(bitmap.width),
                    bottom = box.bottom.coerceAtMost(bitmap.height),
                    height = box.height().coerceAtLeast(12)
                )
            }.sortedBy { it.top }

            val rowGroups = mutableListOf<MutableList<RawBoxLine>>()
            for (line in blockLines) {
                val threshold = (line.height * 0.55f).toInt().coerceAtLeast(8)
                val matching = rowGroups.lastOrNull { grp ->
                    val avgTop = grp.map { it.top }.average().toInt()
                    abs(line.top - avgTop) <= threshold
                }
                if (matching != null) {
                    matching.add(line)
                } else {
                    rowGroups.add(mutableListOf(line))
                }
            }

            for (grp in rowGroups) {
                val sorted = grp.sortedBy { it.left }
                val joinedText = sorted.joinToString(" ") { it.text }
                val cleanedLine = normalizeOcrNoiseAndCase(joinedText).ifBlank { fixLineCasing(joinedText) }
                if (cleanedLine.isNotBlank()) {
                    mergedRows.add(
                        RawBoxLine(
                            text = cleanedLine,
                            left = sorted.minOf { it.left },
                            top = sorted.minOf { it.top },
                            right = sorted.maxOf { it.right },
                            bottom = sorted.maxOf { it.bottom },
                            height = sorted.maxOf { it.height }
                        )
                    )
                }
            }
        }
        return mergedRows
    }

    /**
     * Extracts interactive bounding boxes directly positioned over the words/lines in the photo,
     * combining 4-Pass Offline Handwriting AI (Original + Smooth Adaptive Ink + High-Contrast Binary Ink + Cursive Deskew)
     * with token-level Fuzzy Culinary Lexicon reconstruction.
     */
    suspend fun extractOcrBoxesFromBitmap(
        bitmap: Bitmap,
        handwritingMode: Boolean = true
    ): List<OcrDetectedBox> = withContext(Dispatchers.Default) {
        try {
            val bmpW = bitmap.width.toFloat().coerceAtLeast(1f)
            val bmpH = bitmap.height.toFloat().coerceAtLeast(1f)

            val pass1Rows = runSinglePassOcrBoxes(bitmap).toMutableList()

            if (handwritingMode) {
                // Pass 2: Smooth Adaptive Ink Enhancement + Ruled-Line Suppression
                val enhancedBmp = enhanceHandwritingBitmapForOcr(bitmap)
                val pass2Rows = runSinglePassOcrBoxes(enhancedBmp)
                mergeHandwritingPassRows(pass1Rows, pass2Rows, bitmap.width, bitmap.height)

                // Pass 3: Crisp Adaptive Binary Ink Pass (recovers faint pencil / light ballpoint handwriting)
                val binaryBmp = createHighContrastBinaryHandwritingBitmap(enhancedBmp)
                val pass3Rows = runSinglePassOcrBoxes(binaryBmp)
                mergeHandwritingPassRows(pass1Rows, pass3Rows, bitmap.width, bitmap.height)

                // Pass 4: Cursive Deskew Pass for slanted italic handwriting
                val deskewedBmp = deskewHandwritingBitmap(enhancedBmp, -0.15f)
                val pass4Rows = runSinglePassOcrBoxes(deskewedBmp)
                mergeHandwritingPassRows(pass1Rows, pass4Rows, bitmap.width, bitmap.height)
            }

            val finalSorted = pass1Rows.sortedBy { it.top }
            finalSorted.mapIndexed { idx, r ->
                OcrDetectedBox(
                    id = idx,
                    text = r.text,
                    leftRatio = (r.left / bmpW).coerceIn(0f, 0.98f),
                    topRatio = (r.top / bmpH).coerceIn(0f, 0.98f),
                    rightRatio = (r.right / bmpW).coerceIn(0.02f, 1f),
                    bottomRatio = (r.bottom / bmpH).coerceIn(0.02f, 1f),
                    isSelected = true
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun mergeBestTokensBetweenLines(lineA: String, lineB: String): String {
        val tokensA = lineA.trim().split(Regex("""\s+""")).filter { it.isNotBlank() }
        val tokensB = lineB.trim().split(Regex("""\s+""")).filter { it.isNotBlank() }
        if (tokensA.size != tokensB.size || tokensA.isEmpty()) {
            return if (scoreHandwritingLineCandidate(lineB) >= scoreHandwritingLineCandidate(lineA)) lineB else lineA
        }
        val merged = tokensA.indices.map { i ->
            val ta = tokensA[i]
            val tb = tokensB[i]
            if (scoreHandwritingToken(tb) > scoreHandwritingToken(ta)) tb else ta
        }
        return merged.joinToString(" ")
    }

    private fun mergeHandwritingPassRows(
        baseRows: MutableList<RawBoxLine>,
        candidateRows: List<RawBoxLine>,
        bmpW: Int,
        bmpH: Int
    ) {
        for (cand in candidateRows) {
            val overlapIdx = baseRows.indexOfFirst { existing ->
                val vOverlap = minOf(existing.bottom, cand.bottom) - maxOf(existing.top, cand.top)
                val minH = minOf(existing.height, cand.height).coerceAtLeast(1)
                val hOverlap = minOf(existing.right, cand.right) - maxOf(existing.left, cand.left)
                vOverlap > minH * 0.38f && hOverlap > -bmpW * 0.18f
            }
            if (overlapIdx >= 0) {
                val existing = baseRows[overlapIdx]
                val bestMergedText = mergeBestTokensBetweenLines(existing.text, cand.text)
                val existScore = scoreHandwritingLineCandidate(existing.text)
                val mergedScore = scoreHandwritingLineCandidate(bestMergedText)
                if (mergedScore >= existScore) {
                    baseRows[overlapIdx] = existing.copy(
                        text = bestMergedText,
                        left = minOf(existing.left, cand.left).coerceAtLeast(0),
                        right = maxOf(existing.right, cand.right).coerceAtMost(bmpW),
                        top = minOf(existing.top, cand.top).coerceAtLeast(0),
                        bottom = maxOf(existing.bottom, cand.bottom).coerceAtMost(bmpH)
                    )
                }
            } else if (scoreHandwritingLineCandidate(cand.text) >= 8) {
                baseRows.add(cand)
            }
        }
    }

    /**
     * Extracts text from a Bitmap using Google ML Kit On-Device Text Recognition + Multi-Pass Handwriting AI (100% Offline).
     */
    suspend fun extractTextFromBitmap(bitmap: Bitmap, handwritingMode: Boolean = true): String = withContext(Dispatchers.Default) {
        val boxes = extractOcrBoxesFromBitmap(bitmap, handwritingMode = handwritingMode)
        if (boxes.isNotEmpty()) {
            return@withContext reconstructTextFromOcrBoxes(boxes)
        }
        return@withContext ""
    }

    /**
     * Extracts a structured recipe from a photo Uri (uses Gemini Vision if configured, otherwise ML Kit OCR + Offline parser).
     */
    suspend fun extractRecipeFromPhoto(context: Context, imageUri: Uri): RecipeEnhancementResult = withContext(Dispatchers.IO) {
        val bitmap = loadOrientedBitmap(context, imageUri, maxDimension = 1400)
        val ocrText = if (bitmap != null) extractTextFromBitmap(bitmap) else ""

        val apiKey = try {
            BuildConfig.GEMINI_API_KEY
        } catch (_: Exception) {
            ""
        }

        if (apiKey.isNotBlank() && apiKey != "null" && apiKey != " your_api_key_here" && bitmap != null) {
            try {
                val visionResult = callGeminiVisionWithBitmap(bitmap, ocrText, apiKey)
                if (visionResult != null) {
                    return@withContext visionResult
                }
            } catch (_: Exception) {
                // Fallback to offline OCR parser
            }
        }

        if (ocrText.isNotBlank()) {
            return@withContext enhanceRecipeOffline(ocrText)
        }

        return@withContext enhanceRecipeOffline("Ricetta da Foto")
    }

    private fun callGeminiVisionWithBitmap(bitmap: Bitmap, ocrHint: String, apiKey: String): RecipeEnhancementResult? {
        val out = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 82, out)
        val base64Image = android.util.Base64.encodeToString(out.toByteArray(), android.util.Base64.NO_WRAP)

        val endpoint = "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=$apiKey"
        val url = URL(endpoint)
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            connectTimeout = 15000
            readTimeout = 20000
            doOutput = true
        }

        val prompt = """
            Estrai fedelmente la ricetta presente in questa immagine fornendo SOLO i dati strutturati essenziali (ingredienti con dosi precise e passaggi numerati sintetici), senza aneddoti o testi superflui.
            Correggi eventuali errori di battitura o maiuscole/minuscole errate.
            Testo OCR rilevato di supporto:
            $ocrHint
            
            Rispondi ESCLUSIVAMENTE con un oggetto JSON valido con questa struttura:
            {
              "title": "Titolo fedele e pulito della ricetta",
              "category": "ANTIPASTI | PRIMI | SECONDI | CONTORNI | DOLCI | LIEVITATI | BASI",
              "station": "ANTIPASTI_GARDE_MANGER | PRIMI | SECONDI | PASTICCERIA | LIEVITATI_FORNO | BASI_FONDI",
              "servings": 4,
              "prepTimeMinutes": 30,
              "description": "Scheda tecnica sintetica",
              "miseEnPlace": "Mise en place essenziale",
              "notes": "",
              "allergens": ["GLUTINE", "LATTOSIO", "UOVA", "PESCE", "CROSTACEI", "FRUTTA_A_GUSCIO", "SEDANO"],
              "ingredients": [
                {"name": "Nome ingrediente", "amount": 250.0, "unit": "g", "note": ""}
              ],
              "steps": [
                {"stepNumber": 1, "instruction": "Passaggio numerato sintetico e chiaro", "timerMinutes": 10}
              ]
            }
        """.trimIndent()

        val inlineData = JSONObject().apply {
            put("mimeType", "image/jpeg")
            put("data", base64Image)
        }
        val parts = JSONArray().apply {
            put(JSONObject().put("text", prompt))
            put(JSONObject().put("inlineData", inlineData))
        }
        val content = JSONObject().put("parts", parts)
        val generationConfig = JSONObject().put("responseMimeType", "application/json")
        val payload = JSONObject().apply {
            put("contents", JSONArray().put(content))
            put("generationConfig", generationConfig)
        }

        OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
            writer.write(payload.toString())
            writer.flush()
        }

        if (conn.responseCode !in 200..299) return null
        val responseStr = BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { it.readText() }
        return parseGeminiJsonResponse(responseStr)
    }

    private fun callGeminiApiWithText(rawInput: String, apiKey: String): RecipeEnhancementResult? {
        val endpoint = "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=$apiKey"
        val url = URL(endpoint)
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            connectTimeout = 10000
            readTimeout = 15000
            doOutput = true
        }

        val prompt = """
            Trasforma questi appunti o testo OCR in una scheda ricetta fornendo SOLO i dati strutturati essenziali (ingredienti con dosi precise e passaggi numerati sintetici), senza aneddoti o testi superflui.
            Correggi maiuscole/minuscole anomale (es. "tUTte" -> "tutte") e refusi OCR.
            Input: "$rawInput"
            
            Rispondi ESCLUSIVAMENTE con un oggetto JSON valido:
            {
              "title": "Titolo professionale della ricetta",
              "category": "ANTIPASTI | PRIMI | SECONDI | CONTORNI | DOLCI | LIEVITATI | BASI",
              "station": "ANTIPASTI_GARDE_MANGER | PRIMI | SECONDI | PASTICCERIA | LIEVITATI_FORNO | BASI_FONDI",
              "servings": 4,
              "prepTimeMinutes": 30,
              "description": "Scheda tecnica sintetica",
              "miseEnPlace": "Mise en place essenziale",
              "notes": "",
              "allergens": ["GLUTINE", "LATTOSIO", "UOVA"],
              "ingredients": [
                {"name": "Nome ingrediente", "amount": 100.0, "unit": "g", "note": ""}
              ],
              "steps": [
                {"stepNumber": 1, "instruction": "Passaggio numerato sintetico", "timerMinutes": 5}
              ]
            }
        """.trimIndent()

        val part = JSONObject().put("text", prompt)
        val parts = JSONArray().put(part)
        val content = JSONObject().put("parts", parts)
        val contents = JSONArray().put(content)
        val generationConfig = JSONObject().put("responseMimeType", "application/json")

        val payload = JSONObject().apply {
            put("contents", contents)
            put("generationConfig", generationConfig)
        }

        OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
            writer.write(payload.toString())
            writer.flush()
        }

        if (conn.responseCode !in 200..299) return null
        val responseStr = BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { it.readText() }
        return parseGeminiJsonResponse(responseStr)
    }

    private fun parseGeminiJsonResponse(responseStr: String): RecipeEnhancementResult? {
        return try {
            val root = JSONObject(responseStr)
            val candidates = root.optJSONArray("candidates") ?: return null
            if (candidates.length() == 0) return null
            val firstCandidate = candidates.getJSONObject(0)
            val contentObj = firstCandidate.optJSONObject("content") ?: return null
            val partsArr = contentObj.optJSONArray("parts") ?: return null
            if (partsArr.length() == 0) return null
            val textJson = partsArr.getJSONObject(0).optString("text", "")
                .removePrefix("```json").removePrefix("```").removeSuffix("```").trim()

            val obj = JSONObject(textJson)
            val title = obj.optString("title", "Ricetta dello Chef").ifBlank { "Ricetta dello Chef" }
            val catStr = obj.optString("category", "PRIMI").uppercase(Locale.ROOT)
            val category = try { RecipeCategory.valueOf(catStr) } catch (_: Exception) { RecipeCategory.PRIMI }
            val staStr = obj.optString("station", "PRIMI").uppercase(Locale.ROOT)
            val station = try { KitchenStation.valueOf(staStr) } catch (_: Exception) { KitchenStation.PRIMI }
            val servings = obj.optInt("servings", 4).coerceAtLeast(1)
            val prepTime = obj.optInt("prepTimeMinutes", 25).coerceAtLeast(1)
            val desc = obj.optString("description", "Scheda tecnica strutturata.")
            val mep = obj.optString("miseEnPlace", "Pesare e predisporre gli ingredienti.")

            val ingredients = mutableListOf<RecipeIngredient>()
            val ingArr = obj.optJSONArray("ingredients")
            if (ingArr != null) {
                for (i in 0 until ingArr.length()) {
                    val item = ingArr.getJSONObject(i)
                    val name = item.optString("name", "").trim()
                    val amount = item.optDouble("amount", 100.0).let { if (it.isNaN() || it <= 0.0) 1.0 else it }
                    val unit = item.optString("unit", "g").trim().ifBlank { "g" }
                    val note = item.optString("note", "").trim().ifBlank { null }
                    if (name.isNotEmpty()) {
                        ingredients.add(RecipeIngredient(name = name, amount = amount, unit = unit, note = note))
                    }
                }
            }

            val steps = mutableListOf<RecipeStep>()
            val stepsArr = obj.optJSONArray("steps")
            if (stepsArr != null) {
                for (i in 0 until stepsArr.length()) {
                    val s = stepsArr.getJSONObject(i)
                    val instr = s.optString("instruction", "").trim()
                    val timer = if (s.has("timerMinutes") && !s.isNull("timerMinutes")) s.optInt("timerMinutes", 0).takeIf { it > 0 } else null
                    if (instr.isNotEmpty()) {
                        steps.add(
                            RecipeStep(
                                stepNumber = i + 1,
                                instruction = instr,
                                timerMinutes = timer
                            )
                        )
                    }
                }
            }

            val allergens = mutableListOf<Allergen>()
            val allArr = obj.optJSONArray("allergens")
            if (allArr != null) {
                for (i in 0 until allArr.length()) {
                    val aStr = allArr.optString(i, "").uppercase(Locale.ROOT)
                    val a = when (aStr) {
                        "LATTOSIO", "LATTE" -> Allergen.LATTE
                        "FRUTTA_A_GUSCIO", "FRUTTA_GUSCIO" -> Allergen.FRUTTA_GUSCIO
                        else -> try { Allergen.valueOf(aStr) } catch (_: Exception) { null }
                    }
                    if (a != null) allergens.add(a)
                }
            }

            val notes = obj.optString("notes", "")

            RecipeEnhancementResult(
                title = title,
                category = category,
                station = station,
                servings = servings,
                prepTimeMinutes = prepTime,
                description = desc,
                miseEnPlace = mep,
                ingredients = if (ingredients.isNotEmpty()) ingredients else listOf(RecipeIngredient("Ingrediente principale", 200.0, "g")),
                steps = if (steps.isNotEmpty()) steps else listOf(RecipeStep(1, "Procedere con la preparazione")),
                allergens = allergens,
                notes = notes,
                isAiGenerated = true
            )
        } catch (_: Exception) {
            null
        }
    }

    /**
     * OFFLINE Smart Culinary Formatter Engine.
     * Cleans OCR noise/mixed case first, extracts essential structured Ingredients and numbered Steps,
     * and strips narrative fluff.
     */
    fun enhanceRecipeOffline(rawText: String): RecipeEnhancementResult {
        val text = normalizeOcrNoiseAndCase(rawText)
        val lines = text.lines().map { it.trim() }.filter { it.isNotBlank() }
        val lowerText = text.lowercase(Locale.ITALY)

        // 1. Title detection: skip generic headers and metadata lines
        var title = "Nuova Ricetta"
        val ignoredHeaders = setOf(
            "ricetta", "ricettario", "scheda", "ingredienti", "ingredienti:", "procedimento", "procedimento:",
            "preparazione", "preparazione:", "cibus edulia", "chef", "titolo:", "ingredients:", "instructions:",
            "directions:", "method:", "ingrédients:", "préparation:"
        )
        for (line in lines) {
            val clean = line
                .replace(Regex("""^(?:titolo|nome|ricetta|piatto|title|titre|título|titel)\s*[:\-–]\s*""", RegexOption.IGNORE_CASE), "")
                .trim()
            val cleanLower = clean.lowercase(Locale.ITALY)
            val looksLikeDoseLine = Regex("""^\d+\s*(?:g|kg|ml|cl|l|pz|uov|cucchia)""", RegexOption.IGNORE_CASE).containsMatchIn(clean)
            if (clean.isNotBlank() && clean.length in 3..70 &&
                cleanLower !in ignoredHeaders &&
                !looksLikeDoseLine &&
                !cleanLower.startsWith("porzioni:") &&
                !cleanLower.startsWith("dosi per") &&
                !cleanLower.startsWith("tempo:")
            ) {
                title = clean.removeSuffix(":").trim()
                break
            }
        }

        // 2. Category & Station Inference
        val (category, station) = inferCategoryAndStation(lowerText, title)

        // 3. Portions & Time Inference
        val servings = Regex("""(?:porzioni|persone|pax|porz|servings|portions)\s*[:\-]?\s*(\d+)|(\d+)\s*(?:porzioni|persone|pax|porz|servings|portions)""", RegexOption.IGNORE_CASE)
            .find(text)?.let { m -> (m.groupValues[1].ifBlank { m.groupValues[2] }).toIntOrNull() } ?: 4
        val prepTime = Regex("""(?:tempo|prep)\s*[:\-]?\s*(\d+)\s*(?:minuti|min|m\b)?|(\d+)\s*(?:minuti|min\b|mins\b)""", RegexOption.IGNORE_CASE)
            .find(text)?.let { m -> (m.groupValues[1].ifBlank { m.groupValues[2] }).toIntOrNull() } ?: 25

        // 4. Ingredients Parsing & Normalization
        val ingredients = parseIngredientsOffline(lines, title)

        // 5. Steps Parsing & Normalization
        val steps = parseStepsOffline(lines, title, ingredients)

        // 6. Allergens Detection
        val detectedAllergens = mutableListOf<Allergen>()
        if (lowerText.contains("farina") || lowerText.contains("pasta") || lowerText.contains("pane") || lowerText.contains("lievito") || lowerText.contains("grano") || lowerText.contains("semola") || lowerText.contains("flour")) {
            detectedAllergens.add(Allergen.GLUTINE)
        }
        if (lowerText.contains("latte") || lowerText.contains("burro") || lowerText.contains("formaggio") || lowerText.contains("parmigiano") || lowerText.contains("panna") || lowerText.contains("pecorino") || lowerText.contains("ricotta") || lowerText.contains("mozzarella") || lowerText.contains("milk") || lowerText.contains("butter") || lowerText.contains("cream")) {
            detectedAllergens.add(Allergen.LATTE)
        }
        if (lowerText.contains("uovo") || lowerText.contains("uova") || lowerText.contains("tuorlo") || lowerText.contains("albume") || lowerText.contains("egg")) {
            detectedAllergens.add(Allergen.UOVA)
        }
        if (lowerText.contains("pesce") || lowerText.contains("spigola") || lowerText.contains("salmone") || lowerText.contains("orata") || lowerText.contains("tonno") || lowerText.contains("baccalà") || lowerText.contains("salmon") || lowerText.contains("fish")) {
            detectedAllergens.add(Allergen.PESCE)
        }
        if (lowerText.contains("gamber") || lowerText.contains("scampi") || lowerText.contains("aragosta") || lowerText.contains("crostace") || lowerText.contains("shrimp")) {
            detectedAllergens.add(Allergen.CROSTACEI)
        }
        if (lowerText.contains("noci") || lowerText.contains("mandorl") || lowerText.contains("pistacchi") || lowerText.contains("nocciole") || lowerText.contains("pinoli") || lowerText.contains("almond") || lowerText.contains("walnut")) {
            detectedAllergens.add(Allergen.FRUTTA_GUSCIO)
        }
        if (lowerText.contains("sedano") || lowerText.contains("celery")) {
            detectedAllergens.add(Allergen.SEDANO)
        }

        return RecipeEnhancementResult(
            title = title,
            category = category,
            station = station,
            servings = servings,
            prepTimeMinutes = prepTime,
            description = "Scheda tecnica essenziale.",
            miseEnPlace = "Pesare e predisporre gli ingredienti.",
            ingredients = if (ingredients.isNotEmpty()) ingredients else listOf(
                RecipeIngredient("Ingredienti da definire", 1.0, "q.b.")
            ),
            steps = if (steps.isNotEmpty()) steps else listOf(
                RecipeStep(1, "Eseguire la preparazione seguendo le dosi indicate.", prepTime)
            ),
            allergens = detectedAllergens,
            notes = "",
            isAiGenerated = false
        )
    }

    private fun inferCategoryAndStation(text: String, title: String): Pair<RecipeCategory, KitchenStation> {
        val t = "$text $title".lowercase(Locale.ITALY)
        return when {
            t.contains("pasta") || t.contains("risotto") || t.contains("gnocchi") || t.contains("ravioli") || t.contains("spaghetti") || t.contains("lasagn") || t.contains("tortell") || t.contains("tagliatelle") || t.contains("penne") -> {
                Pair(RecipeCategory.PRIMI, KitchenStation.PRIMI)
            }
            t.contains("manzo") || t.contains("maiale") || t.contains("filetto") || t.contains("tagliata") || t.contains("pollo") || t.contains("pesce") || t.contains("spigola") || t.contains("orata") || t.contains("salmone") || t.contains("arrosto") || t.contains("bistecca") -> {
                Pair(RecipeCategory.SECONDI, KitchenStation.SECONDI)
            }
            t.contains("torta") || t.contains("dolce") || t.contains("tiramis") || t.contains("crema") || t.contains("cioccolato") || t.contains("biscott") || t.contains("mousse") || t.contains("panna cotta") || t.contains("crostata") || t.contains("cake") -> {
                Pair(RecipeCategory.DOLCI, KitchenStation.PASTICCERIA)
            }
            t.contains("pane") || t.contains("pizza") || t.contains("focaccia") || t.contains("lievit") || t.contains("grissin") || t.contains("brioche") || t.contains("bread") -> {
                Pair(RecipeCategory.LIEVITATI, KitchenStation.LIEVITATI_FORNO)
            }
            t.contains("insalata") || t.contains("carpaccio") || t.contains("tartare") || t.contains("bruschett") || t.contains("battuta") || t.contains("antipast") || t.contains("crostini") -> {
                Pair(RecipeCategory.ANTIPASTI, KitchenStation.ANTIPASTI_GARDE_MANGER)
            }
            t.contains("salsa") || t.contains("fondo") || t.contains("brodo") || t.contains("maionese") || t.contains("crema base") || t.contains("sauce") -> {
                Pair(RecipeCategory.BASI, KitchenStation.BASI_FONDI)
            }
            t.contains("patate") || t.contains("verdure") || t.contains("contorno") || t.contains("spinaci") || t.contains("peperonata") -> {
                Pair(RecipeCategory.CONTORNI, KitchenStation.SECONDI)
            }
            else -> Pair(RecipeCategory.PRIMI, KitchenStation.PRIMI)
        }
    }

    private val recognizedUnits = setOf(
        "g", "gr", "kg", "ml", "cl", "dl", "l", "lt", "pz", "pezzi", "uova", "uovo",
        "cucchiai", "cucchiaio", "cucchiaini", "cucchiaino", "spicchi", "spicchio",
        "fette", "fetta", "foglie", "foglia", "bustina", "bustine", "bicchiere", "bicchieri",
        "tazza", "tazze", "pizzico", "q.b.", "qb", "tbsp", "tsp", "cup", "cups", "oz", "lb"
    )

    private fun parseIngredientsOffline(lines: List<String>, detectedTitle: String): List<RecipeIngredient> {
        val list = mutableListOf<RecipeIngredient>()

        // Expand comma-separated ingredient lines if they contain multiple quantity+ingredient pairs
        val expandedLines = mutableListOf<String>()
        for (line in lines) {
            val commaParts = line.split(",")
            if (commaParts.size >= 2 && commaParts.count { Regex("""\d+\s*(?:g|kg|ml|cl|l|cucchia|uov|pz)""", RegexOption.IGNORE_CASE).containsMatchIn(it) } >= 2) {
                expandedLines.addAll(commaParts.map { it.trim() })
            } else {
                expandedLines.add(line)
            }
        }

        val qtyFirstRegex = Regex("""^[-•*]?\s*(\d+(?:[.,]\d+)?)\s*(g|gr|kg|ml|cl|dl|l|lt|pz|pezzi|cucchiai[o]?|cucchiain[oi]|spicchi[o]?|fett[ae]|fogli[ae]|bustin[ae]|bicchier[ei]|tazz[ae]|tbsp|tsp|oz|lb|%)?\s+(?:di\s+|d'|of\s+|de\s+)?([A-Za-zÀ-ÿ0-9\s'’\-]+?)(?:\s*\((.*?)\))?$""", RegexOption.IGNORE_CASE)
        val nameFirstRegex = Regex("""^[-•*]?\s*([A-Za-zÀ-ÿ0-9\s'’\-]+?)\s*[:\-–]\s*(\d+(?:[.,]\d+)?)\s*([a-zA-Z%.]+)?(?:\s*\((.*?)\))?$""")
        val nameNumAtEndRegex = Regex("""^[-•*]?\s*([A-Za-zÀ-ÿ\s'’\-]+?)\s+(\d+(?:[.,]\d+)?)\s*(g|gr|kg|ml|cl|dl|l|lt|pz|cucchiai[o]?|cucchiain[oi]|tbsp|tsp|%)?(?:\s*\((.*?)\))?$""", RegexOption.IGNORE_CASE)

        var inIngSection = false
        var inStepSection = false

        for (line in expandedLines) {
            if (line.equals(detectedTitle, ignoreCase = true) || line.startsWith("Titolo:", ignoreCase = true) || line.startsWith("Porzioni:", ignoreCase = true)) {
                continue
            }
            val upper = line.uppercase(Locale.ITALY)
            if (upper.startsWith("INGREDIENT") || upper.startsWith("DOSI") || upper.startsWith("OCCORRENTE") || upper.startsWith("INGRÉDIENT") || upper.startsWith("ZUTATEN")) {
                inIngSection = true
                inStepSection = false
                continue
            }
            if (upper.startsWith("PROCEDIMENTO") || upper.startsWith("PREPARAZIONE") || upper.startsWith("PASSAGGI") || upper.startsWith("ESECUZIONE") || upper.startsWith("METODO") || upper.startsWith("ISTRUZIONI") || upper.startsWith("INSTRUCTION") || upper.startsWith("DIRECTION") || upper.startsWith("PRÉPARATION") || upper.startsWith("ZUBEREITUNG")) {
                inIngSection = false
                inStepSection = true
                continue
            }

            if (inStepSection) continue
            // Skip explicitly numbered step lines like "1. Tagliare..."
            if (Regex("""^\d{1,2}[\.\)]\s+[A-Za-zÀ-ÿ]{3,}""").containsMatchIn(line) && !inIngSection) continue

            val clean = line.removePrefix("-").removePrefix("•").removePrefix("*").trim()
            if (clean.isBlank()) continue

            // Handle "q.b." lines directly (e.g. "Sale e pepe q.b." or "q.b. Sale")
            if (Regex("""\bq\.?\s*b\.?\b|\ba\s+piacere\b|\bto\s+taste\b""", RegexOption.IGNORE_CASE).containsMatchIn(clean) && clean.length <= 48) {
                val ingName = clean
                    .replace(Regex("""\bq\.?\s*b\.?\b|\ba\s+piacere\b|\bto\s+taste\b""", RegexOption.IGNORE_CASE), "")
                    .replace(":", "").trim()
                if (ingName.length in 2..42) {
                    list.add(RecipeIngredient(name = ingName.replaceFirstChar { it.titlecase(Locale.ITALY) }, amount = 1.0, unit = "q.b."))
                    continue
                }
            }

            val matchQtyFirst = qtyFirstRegex.find(clean)
            if (matchQtyFirst != null) {
                val amt = matchQtyFirst.groupValues[1].replace(",", ".").toDoubleOrNull() ?: 1.0
                val unitRaw = normalizeUnit(matchQtyFirst.groupValues[2])
                val name = matchQtyFirst.groupValues[3].trim()
                val note = matchQtyFirst.groupValues.getOrNull(4)?.trim()?.ifBlank { null }
                if (isValidIngredientName(name)) {
                    list.add(RecipeIngredient(name = name.replaceFirstChar { it.titlecase(Locale.ITALY) }, amount = amt, unit = unitRaw, note = note))
                    continue
                }
            }

            val matchNameFirst = nameFirstRegex.find(clean)
            if (matchNameFirst != null) {
                val name = matchNameFirst.groupValues[1].trim()
                val amt = matchNameFirst.groupValues[2].replace(",", ".").toDoubleOrNull() ?: 1.0
                val unitRaw = normalizeUnit(matchNameFirst.groupValues[3].ifBlank { "g" })
                val note = matchNameFirst.groupValues.getOrNull(4)?.trim()?.ifBlank { null }
                if (isValidIngredientName(name)) {
                    list.add(RecipeIngredient(name = name.replaceFirstChar { it.titlecase(Locale.ITALY) }, amount = amt, unit = unitRaw, note = note))
                    continue
                }
            }

            val matchNameNum = nameNumAtEndRegex.find(clean)
            if (matchNameNum != null) {
                val name = matchNameNum.groupValues[1].trim()
                val amt = matchNameNum.groupValues[2].replace(",", ".").toDoubleOrNull() ?: 1.0
                val unitRaw = normalizeUnit(matchNameNum.groupValues[3].ifBlank { "g" })
                val note = matchNameNum.groupValues.getOrNull(4)?.trim()?.ifBlank { null }
                if (isValidIngredientName(name)) {
                    list.add(RecipeIngredient(name = name.replaceFirstChar { it.titlecase(Locale.ITALY) }, amount = amt, unit = unitRaw, note = note))
                    continue
                }
            }

            if (inIngSection && clean.length in 2..45 && isValidIngredientName(clean)) {
                list.add(RecipeIngredient(name = clean.replaceFirstChar { it.titlecase(Locale.ITALY) }, amount = 1.0, unit = "q.b."))
            }
        }
        return list
    }

    private fun normalizeUnit(raw: String): String {
        val u = raw.trim().lowercase(Locale.ROOT).removeSuffix(".")
        return when (u) {
            "", "pz", "pezzo", "pezzi" -> "pz"
            "gr", "grammi", "g" -> "g"
            "kg", "chili" -> "kg"
            "lt", "litro", "litri", "l" -> "l"
            "cucchiaio", "cucchiai" -> "cucchiai"
            "cucchiaino", "cucchiaini" -> "cucchiaini"
            "qb", "q.b" -> "q.b."
            else -> if (u in recognizedUnits) u else "g"
        }
    }

    private fun isValidIngredientName(name: String): Boolean {
        val lower = name.lowercase(Locale.ITALY).trim()
        if (lower.length !in 2..55) return false
        val badTokens = listOf("minuti", "min ", "porzioni", "persone", "forno", "gradi", "°c", "passo", "fase", "procedimento", "preparazione")
        return badTokens.none { lower.contains(it) }
    }

    private fun parseStepsOffline(
        lines: List<String>,
        detectedTitle: String,
        extractedIngredients: List<RecipeIngredient>
    ): List<RecipeStep> {
        val rawStepStrings = mutableListOf<String>()
        var inStepSection = false
        var inIngSection = false

        val actionVerbs = listOf(
            "cuocere", "tagliare", "impastare", "rosolare", "infornare", "mescolare", "portare",
            "unire", "aggiungere", "versare", "tritare", "sbattere", "stendere", "saltare",
            "soffriggere", "disporre", "servire", "lasciare", "montare", "scolare", "mantecare",
            "setacciare", "sfumare", "friggere", "bollire", "sbucciare", "preriscaldare", "bollire",
            "mix", "stir", "bake", "cook", "add", "pour", "chop", "slice", "whisk", "preheat",
            "mélanger", "cuire", "ajouter", "verser", "couper", "mezclar", "cocinar", "añadir", "hornear"
        )

        val ingredientNamesLower = extractedIngredients.map { it.name.lowercase(Locale.ITALY) }.toSet()

        for (line in lines) {
            if (line.equals(detectedTitle, ignoreCase = true) ||
                line.startsWith("Titolo:", ignoreCase = true) ||
                line.startsWith("Porzioni:", ignoreCase = true)
            ) continue

            val upper = line.uppercase(Locale.ITALY)
            if (upper.startsWith("PROCEDIMENTO") || upper.startsWith("PREPARAZIONE") || upper.startsWith("PASSAGGI") || upper.startsWith("ESECUZIONE") || upper.startsWith("METODO") || upper.startsWith("ISTRUZIONI") || upper.startsWith("COME SI FA") || upper.startsWith("INSTRUCTION") || upper.startsWith("DIRECTION") || upper.startsWith("PRÉPARATION") || upper.startsWith("ZUBEREITUNG")) {
                inStepSection = true
                inIngSection = false
                continue
            }
            if (upper.startsWith("INGREDIENT") || upper.startsWith("DOSI") || upper.startsWith("INGRÉDIENT") || upper.startsWith("ZUTATEN")) {
                inIngSection = true
                inStepSection = false
                continue
            }

            val clean = line.trim()
            if (clean.isBlank()) continue

            val isExplicitlyNumbered = Regex("""^(?:[0-9]{1,2}[\.\)\-]|passo\s*\d+|fase\s*\d+|step\s*\d+)""", RegexOption.IGNORE_CASE).containsMatchIn(clean)
            val containsAction = actionVerbs.any { Regex("""\b$it""", RegexOption.IGNORE_CASE).containsMatchIn(clean) }
            val isBulletIngredient = clean.startsWith("-") || clean.startsWith("•") ||
                ingredientNamesLower.any { clean.lowercase(Locale.ITALY).contains(it) && clean.length < 32 && !containsAction }

            if (inIngSection && !isExplicitlyNumbered && !containsAction) continue
            if (isBulletIngredient && !inStepSection && !isExplicitlyNumbered) continue

            if (inStepSection || isExplicitlyNumbered || (containsAction && clean.length > 16)) {
                val textWithoutNum = clean
                    .replaceFirst(Regex("""^(?:[0-9]{1,2}[\.\)\-]|passo\s*\d+[:\-]?|fase\s*\d+[:\-]?|step\s*\d+[:\-]?)\s*""", RegexOption.IGNORE_CASE), "")
                    .removePrefix("-").removePrefix("•").removePrefix("*").trim()

                if (textWithoutNum.isNotBlank()) {
                    // Merge wrapped lines from a multi-line paragraph if the previous step didn't end with punctuation and this line wasn't explicitly numbered
                    if (!isExplicitlyNumbered && rawStepStrings.isNotEmpty()) {
                        val prev = rawStepStrings.last()
                        if (!prev.endsWith(".") && !prev.endsWith("!") && !prev.endsWith(":") && prev.length < 180) {
                            rawStepStrings[rawStepStrings.lastIndex] = "$prev $textWithoutNum"
                            continue
                        }
                    }
                    rawStepStrings.add(textWithoutNum)
                }
            }
        }

        // Split overly long blocks containing multiple sentences into concise numbered steps
        val finalSentences = mutableListOf<String>()
        for (block in rawStepStrings) {
            if (block.length > 160 && block.contains(". ")) {
                block.split(Regex("""(?<=\.)\s+""")).map { it.trim() }.filter { it.length > 5 }.forEach {
                    finalSentences.add(it)
                }
            } else if (block.length > 5) {
                finalSentences.add(block)
            }
        }

        return finalSentences.mapIndexed { idx, s ->
            val timer = Regex("""(\d+)\s*(?:minuti|min\b|mins\b|minutes\b)""", RegexOption.IGNORE_CASE)
                .find(s)?.groupValues?.get(1)?.toIntOrNull()
            val formattedInstr = s.replaceFirstChar { it.titlecase(Locale.ITALY) }
                .let { if (!it.endsWith(".") && !it.endsWith("!")) "$it." else it }
            RecipeStep(
                stepNumber = idx + 1,
                instruction = formattedInstr,
                timerMinutes = timer
            )
        }
    }

    data class SocialRecipeExtractionResult(
        val enhancement: RecipeEnhancementResult,
        val imageUrl: String? = null,
        val sourceUrl: String? = null,
        val essentialText: String
    )

    /**
     * Extracts a structured essential recipe (ingredients with exact doses + numbered concise steps,
     * zero anecdotes or social fluff) from an Instagram post/reel URL, recipe blog/website URL,
     * or shared social caption text.
     */
    suspend fun extractRecipeFromUrlOrSocial(rawInput: String): SocialRecipeExtractionResult = withContext(Dispatchers.IO) {
        val trimmed = rawInput.trim()
        val urlRegex = Regex("""https?://[^\s"'<>]+""", RegexOption.IGNORE_CASE)
        val foundUrl = urlRegex.find(trimmed)?.value?.trimEnd('.', ',', ';', ')')
        val extraCaptionText = if (foundUrl != null) trimmed.replace(foundUrl, "").trim() else trimmed

        var extractedTitle = ""
        var extractedImageUrl: String? = null
        var extractedServings = 4
        var extractedPrepMinutes = 25
        val structuredLines = StringBuilder()

        if (foundUrl != null) {
            val isInstagram = foundUrl.contains("instagram.com/", ignoreCase = true) ||
                foundUrl.contains("instagr.am/", ignoreCase = true)

            if (isInstagram) {
                val igShortcode = Regex("""instagram\.com/(?:[^/]+/)?(?:p|reel|reels|tv)/([A-Za-z0-9_-]+)""", RegexOption.IGNORE_CASE)
                    .find(foundUrl)?.groupValues?.get(1)

                var igCaption = ""
                if (!igShortcode.isNullOrBlank()) {
                    val embedUrl = "https://www.instagram.com/p/$igShortcode/embed/captioned/"
                    val embedHtml = fetchUrlContent(embedUrl)
                    if (embedHtml.isNotBlank()) {
                        // Extract image from EmbeddedMediaImage
                        val imgMatch = Regex("""class="EmbeddedMediaImage"[^>]*src="([^"]+)"""", RegexOption.IGNORE_CASE).find(embedHtml)
                        if (imgMatch != null) {
                            extractedImageUrl = decodeHtmlEntities(imgMatch.groupValues[1])
                        }
                        // Extract caption block
                        val captionMatch = Regex("""class="Caption"[^>]*>(.*?)</div>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)).find(embedHtml)
                        if (captionMatch != null) {
                            val rawCapHtml = captionMatch.groupValues[1]
                                .replace(Regex("""<a[^>]*class="CaptionUsername"[^>]*>.*?</a>""", RegexOption.IGNORE_CASE), "")
                                .replace(Regex("""<br\s*/?>""", RegexOption.IGNORE_CASE), "\n")
                                .replace(Regex("""<[^>]+>"""), " ")
                            igCaption = decodeHtmlEntities(rawCapHtml).trim()
                        }
                    }
                }

                if (igCaption.isBlank()) {
                    val pageHtml = fetchUrlContent(foundUrl)
                    if (pageHtml.isNotBlank()) {
                        val ogDesc = extractMetaContent(pageHtml, "og:description")
                            ?: extractMetaContent(pageHtml, "description")
                            ?: extractMetaContent(pageHtml, "twitter:description")
                        val ogTitle = extractMetaContent(pageHtml, "og:title")
                        val ogImg = extractMetaContent(pageHtml, "og:image")
                        if (!ogImg.isNullOrBlank() && extractedImageUrl == null) {
                            extractedImageUrl = decodeHtmlEntities(ogImg)
                        }
                        if (!ogDesc.isNullOrBlank()) {
                            // Instagram og:description often has: '1,234 likes, 56 comments - user on Date: "Caption text..."'
                            igCaption = stripInstagramOgWrapper(decodeHtmlEntities(ogDesc))
                        } else if (!ogTitle.isNullOrBlank()) {
                            igCaption = stripInstagramOgWrapper(decodeHtmlEntities(ogTitle))
                        }
                    }
                }

                if (igCaption.isBlank()) {
                    val jinaText = fetchUrlContent("https://r.jina.ai/$foundUrl")
                    if (jinaText.isNotBlank()) {
                        igCaption = cleanJinaReaderOutput(jinaText)
                    }
                }

                val combinedIg = listOf(extraCaptionText, igCaption).filter { it.isNotBlank() }.joinToString("\n")
                val cleanedCaption = cleanSocialCaptionAndNoise(combinedIg)
                if (cleanedCaption.isNotBlank()) {
                    structuredLines.append(cleanedCaption)
                }
            } else {
                // Standard recipe website / blog / TikTok / YouTube
                val html = fetchUrlContent(foundUrl)
                if (html.isNotBlank()) {
                    extractedImageUrl = extractMetaContent(html, "og:image")?.let { decodeHtmlEntities(it) }
                    val ogTitle = extractMetaContent(html, "og:title")?.let { decodeHtmlEntities(it) } ?: ""

                    // 1. Try Schema.org JSON-LD (@type: Recipe)
                    val jsonLdRecipe = parseSchemaOrgRecipeFromHtml(html)
                    if (jsonLdRecipe != null) {
                        extractedTitle = jsonLdRecipe.title.ifBlank { cleanWebTitle(ogTitle) }
                        if (!jsonLdRecipe.imageUrl.isNullOrBlank()) extractedImageUrl = jsonLdRecipe.imageUrl
                        if (jsonLdRecipe.servings > 0) extractedServings = jsonLdRecipe.servings
                        if (jsonLdRecipe.prepMinutes > 0) extractedPrepMinutes = jsonLdRecipe.prepMinutes

                        structuredLines.append("Titolo: ").append(extractedTitle).append("\n")
                        structuredLines.append("Porzioni: ").append(extractedServings)
                            .append(" | Tempo: ").append(extractedPrepMinutes).append(" min\n\n")
                        if (jsonLdRecipe.ingredients.isNotEmpty()) {
                            structuredLines.append("INGREDIENTI:\n")
                            jsonLdRecipe.ingredients.forEach { ingLine ->
                                structuredLines.append("- ").append(ingLine.trim()).append("\n")
                            }
                        }
                        if (jsonLdRecipe.steps.isNotEmpty()) {
                            structuredLines.append("\nPROCEDIMENTO:\n")
                            jsonLdRecipe.steps.forEachIndexed { i, stepLine ->
                                structuredLines.append("${i + 1}. ").append(stepLine.trim()).append("\n")
                            }
                        }
                    } else {
                        // 2. Fallback to HTML semantic recipe selectors + meta tags
                        val cleanT = cleanWebTitle(ogTitle.ifBlank { extractHtmlTagText(html, "title") })
                        if (cleanT.isNotBlank()) {
                            extractedTitle = cleanT
                            structuredLines.append("Titolo: ").append(cleanT).append("\n")
                        }
                        val bodyExtracted = extractRecipeTextFromHtmlDom(html)
                        if (bodyExtracted.isNotBlank()) {
                            structuredLines.append(cleanSocialCaptionAndNoise(bodyExtracted))
                        }
                    }
                }

                if (structuredLines.isBlank()) {
                    val jinaText = fetchUrlContent("https://r.jina.ai/$foundUrl")
                    if (jinaText.isNotBlank()) {
                        structuredLines.append(cleanSocialCaptionAndNoise(cleanJinaReaderOutput(jinaText)))
                    }
                }
            }
        }

        if (extraCaptionText.isNotBlank() && structuredLines.isBlank()) {
            structuredLines.append(cleanSocialCaptionAndNoise(extraCaptionText))
        }

        val finalRawText = structuredLines.toString().trim().ifBlank {
            cleanSocialCaptionAndNoise(trimmed)
        }

        val enhanced = enhanceRecipe(finalRawText).let { res ->
            val finalTitle = if (extractedTitle.isNotBlank() && (res.title.isBlank() || res.title == "Nuova Ricetta")) {
                extractedTitle
            } else {
                res.title
            }
            res.copy(
                title = finalTitle,
                description = "", // Rule #5: Only essential structured data, no superfluous text/anecdotes
                notes = if (foundUrl != null) "Fonte: $foundUrl" else ""
            )
        }

        val essentialTxt = formatStructuredAsEssentialText(enhanced)
        SocialRecipeExtractionResult(
            enhancement = enhanced,
            imageUrl = extractedImageUrl,
            sourceUrl = foundUrl,
            essentialText = essentialTxt
        )
    }

    private data class SchemaOrgRecipeData(
        val title: String,
        val servings: Int,
        val prepMinutes: Int,
        val imageUrl: String?,
        val ingredients: List<String>,
        val steps: List<String>
    )

    private fun fetchUrlContent(urlStr: String): String {
        return try {
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 9000
                readTimeout = 9000
                instanceFollowRedirects = true
                setRequestProperty(
                    "User-Agent",
                    "Mozilla/5.0 (iPhone; CPU iPhone OS 17_0 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/17.0 Mobile/15E148 Safari/604.1"
                )
                setRequestProperty("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                setRequestProperty("Accept-Language", "it-IT,it;q=0.9,en-US;q=0.8,en;q=0.7")
            }
            val code = conn.responseCode
            if (code in 200..299) {
                BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { it.readText() }
            } else {
                ""
            }
        } catch (_: Exception) {
            ""
        }
    }

    private fun parseSchemaOrgRecipeFromHtml(html: String): SchemaOrgRecipeData? {
        val scriptRegex = Regex("""<script[^>]*type=["']application/ld\+json["'][^>]*>(.*?)</script>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
        for (match in scriptRegex.findAll(html)) {
            val jsonRaw = match.groupValues[1].trim()
            if (jsonRaw.isBlank()) continue
            try {
                val recipeObj = findRecipeJsonObject(jsonRaw) ?: continue
                val title = decodeHtmlEntities(recipeObj.optString("name", "").trim())
                val yieldStr = recipeObj.opt("recipeYield")?.let {
                    when (it) {
                        is JSONArray -> it.optString(0, "")
                        else -> it.toString()
                    }
                } ?: ""
                val servings = Regex("""(\d+)""").find(yieldStr)?.groupValues?.get(1)?.toIntOrNull() ?: 4

                val totalTimeIso = recipeObj.optString("totalTime", "")
                    .ifBlank { recipeObj.optString("prepTime", "") }
                    .ifBlank { recipeObj.optString("cookTime", "") }
                val prepMinutes = parseIsoDurationMinutes(totalTimeIso)

                val imageField = recipeObj.opt("image")
                val imageUrl = when (imageField) {
                    is String -> imageField
                    is JSONArray -> {
                        val first = imageField.opt(0)
                        if (first is JSONObject) first.optString("url") else first?.toString()
                    }
                    is JSONObject -> imageField.optString("url")
                    else -> null
                }

                val ingredients = mutableListOf<String>()
                val ingArr = recipeObj.optJSONArray("recipeIngredient") ?: recipeObj.optJSONArray("ingredients")
                if (ingArr != null) {
                    for (i in 0 until ingArr.length()) {
                        val line = decodeHtmlEntities(ingArr.optString(i, "")).replace(Regex("""<[^>]+>"""), " ").trim()
                        if (line.isNotBlank()) ingredients.add(line)
                    }
                }

                val steps = mutableListOf<String>()
                val instrField = recipeObj.opt("recipeInstructions")
                extractStepsFromJsonLdNode(instrField, steps)

                if (ingredients.isNotEmpty() || steps.isNotEmpty()) {
                    return SchemaOrgRecipeData(
                        title = title,
                        servings = servings,
                        prepMinutes = if (prepMinutes > 0) prepMinutes else 25,
                        imageUrl = imageUrl,
                        ingredients = ingredients,
                        steps = steps
                    )
                }
            } catch (_: Exception) {
            }
        }
        return null
    }

    private fun findRecipeJsonObject(jsonRaw: String): JSONObject? {
        val trimmed = jsonRaw.trim()
        if (trimmed.startsWith("{")) {
            val obj = JSONObject(trimmed)
            if (isJsonRecipeType(obj)) return obj
            val graph = obj.optJSONArray("@graph")
            if (graph != null) {
                for (i in 0 until graph.length()) {
                    val item = graph.optJSONObject(i) ?: continue
                    if (isJsonRecipeType(item)) return item
                }
            }
        } else if (trimmed.startsWith("[")) {
            val arr = JSONArray(trimmed)
            for (i in 0 until arr.length()) {
                val item = arr.optJSONObject(i) ?: continue
                if (isJsonRecipeType(item)) return item
                val graph = item.optJSONArray("@graph")
                if (graph != null) {
                    for (j in 0 until graph.length()) {
                        val sub = graph.optJSONObject(j) ?: continue
                        if (isJsonRecipeType(sub)) return sub
                    }
                }
            }
        }
        return null
    }

    private fun isJsonRecipeType(obj: JSONObject): Boolean {
        val t = obj.opt("@type") ?: return false
        return when (t) {
            is String -> t.equals("Recipe", ignoreCase = true) || t.endsWith(":Recipe", ignoreCase = true)
            is JSONArray -> (0 until t.length()).any { t.optString(it).equals("Recipe", ignoreCase = true) }
            else -> false
        }
    }

    private fun extractStepsFromJsonLdNode(node: Any?, out: MutableList<String>) {
        when (node) {
            is String -> {
                decodeHtmlEntities(node).replace(Regex("""<[^>]+>"""), "\n")
                    .lines().map { it.trim() }.filter { it.length > 3 }.forEach { out.add(it) }
            }
            is JSONArray -> {
                for (i in 0 until node.length()) {
                    extractStepsFromJsonLdNode(node.opt(i), out)
                }
            }
            is JSONObject -> {
                val text = node.optString("text", "").ifBlank { node.optString("description", "") }
                if (text.isNotBlank()) {
                    val clean = decodeHtmlEntities(text).replace(Regex("""<[^>]+>"""), " ").replace(Regex("""\s+"""), " ").trim()
                    if (clean.length > 3) out.add(clean)
                }
                val itemList = node.optJSONArray("itemListElement")
                if (itemList != null) {
                    extractStepsFromJsonLdNode(itemList, out)
                }
            }
        }
    }

    private fun parseIsoDurationMinutes(iso: String): Int {
        if (iso.isBlank()) return 0
        val hours = Regex("""(\d+)\s*H""", RegexOption.IGNORE_CASE).find(iso)?.groupValues?.get(1)?.toIntOrNull() ?: 0
        val mins = Regex("""(\d+)\s*M""", RegexOption.IGNORE_CASE).find(iso)?.groupValues?.get(1)?.toIntOrNull() ?: 0
        val total = hours * 60 + mins
        return if (total > 0) total else (Regex("""(\d+)""").find(iso)?.groupValues?.get(1)?.toIntOrNull() ?: 0)
    }

    private fun extractMetaContent(html: String, propOrName: String): String? {
        val r1 = Regex("""<meta[^>]+(?:property|name)=["']${Regex.escape(propOrName)}["'][^>]+content=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
        val r2 = Regex("""<meta[^>]+content=["']([^"']+)["'][^>]+(?:property|name)=["']${Regex.escape(propOrName)}["']""", RegexOption.IGNORE_CASE)
        return (r1.find(html) ?: r2.find(html))?.groupValues?.get(1)
    }

    private fun extractHtmlTagText(html: String, tag: String): String {
        val m = Regex("""<$tag[^>]*>(.*?)</$tag>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)).find(html)
        return m?.groupValues?.get(1)?.replace(Regex("""<[^>]+>"""), " ")?.let { decodeHtmlEntities(it).trim() } ?: ""
    }

    private fun cleanWebTitle(rawTitle: String): String {
        return rawTitle
            .replace(Regex("""\s*[\|\-–—•]\s*(?:GialloZafferano|Il Cucchiaio d'Argento|Instagram|TikTok|YouTube|Fatto in casa da Benedetta|Misya|Ricette).*$""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""^Ricetta\s+""", RegexOption.IGNORE_CASE), "")
            .trim()
    }

    private fun stripInstagramOgWrapper(desc: String): String {
        // Matches: `12K likes, 100 comments - username on Month Day, Year: "Actual caption"`
        val m = Regex("""^.*?:\s*["“](.*)["”]\.?\s*$""", RegexOption.DOT_MATCHES_ALL).find(desc.trim())
        return (m?.groupValues?.get(1) ?: desc).trim()
    }

    private fun cleanJinaReaderOutput(raw: String): String {
        return raw.lines()
            .filterNot { line ->
                val l = line.trim()
                l.startsWith("URL Source:", true) ||
                    l.startsWith("Markdown Content:", true) ||
                    l.startsWith("![Image", true)
            }
            .joinToString("\n") { line ->
                if (line.trim().startsWith("Title:", true)) {
                    "Titolo: " + cleanWebTitle(line.substringAfter(":").trim())
                } else {
                    line
                }
            }
    }

    private fun extractRecipeTextFromHtmlDom(html: String): String {
        val noScripts = html
            .replace(Regex("""<script.*?</script>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), " ")
            .replace(Regex("""<style.*?</style>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), " ")
            .replace(Regex("""<nav.*?</nav>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), " ")
            .replace(Regex("""<footer.*?</footer>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), " ")
            .replace(Regex("""<(?:li|p|div|h1|h2|h3|h4|br)[^>]*>""", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("""<[^>]+>"""), " ")
        return decodeHtmlEntities(noScripts)
    }

    private fun decodeHtmlEntities(input: String): String {
        var s = input
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&apos;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&nbsp;", " ")
            .replace("&deg;", "°")
            .replace("&frac12;", "0.5")
            .replace("&frac14;", "0.25")
            .replace("&frac34;", "0.75")
        s = Regex("""&#x([0-9a-fA-F]+);""").replace(s) { m ->
            m.groupValues[1].toIntOrNull(16)?.toChar()?.toString() ?: ""
        }
        s = Regex("""&#(\d+);""").replace(s) { m ->
            m.groupValues[1].toIntOrNull()?.toChar()?.toString() ?: ""
        }
        return s
    }

    /**
     * Strips hashtags, @mentions, social media calls-to-action, and narrative fluff,
     * keeping only title, ingredients with doses, and preparation steps.
     */
    fun cleanSocialCaptionAndNoise(raw: String): String {
        if (raw.isBlank()) return ""
        val lines = raw.replace("\r\n", "\n").replace('\r', '\n').lines()
        val kept = mutableListOf<String>()
        val socialNoiseRegex = Regex(
            """(?:seguimi|follow\s+me|link\s+in\s+bio|salva\s+il\s+post|salva\s+la\s+ricetta|lascia\s+un\s+like|commenta\s+qui|iscriviti\s+al\s+canale|tagga\s+un|attiva\s+le\s+notifiche|codice\s+sconto|collab|adv\b|supplied\b)""",
            RegexOption.IGNORE_CASE
        )

        for (rawLine in lines) {
            var line = rawLine
                .replace(Regex("""#[a-zA-Z0-9_À-ÿ]+"""), " ")
                .replace(Regex("""@[a-zA-Z0-9_.]+"""), " ")
                .replace(Regex("""[\uD83C-\uDBFF\uDC00-\uDFFF]+"""), " ")
                .replace(Regex("""[✨🔥😍😋👇👆❤️💚🤍📌🎬📲🔔💡🛒]+"""), " ")
                .replace(Regex("""\s{2,}"""), " ")
                .trim()

            if (line.isBlank()) continue
            if (socialNoiseRegex.containsMatchIn(line) && !Regex("""\d+\s*(?:g|gr|kg|ml|l|cucchiai|pz)""", RegexOption.IGNORE_CASE).containsMatchIn(line)) {
                continue
            }
            kept.add(line)
        }
        return kept.joinToString("\n")
    }
}

