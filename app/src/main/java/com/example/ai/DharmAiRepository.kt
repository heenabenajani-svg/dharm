package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AspectRatio
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.ImageConfig
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.ImageSize
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestOptions
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import kotlin.math.roundToInt

private const val TAG = "DharmAiRepository"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val IMAGE_GEN_MODEL = "gemini-nano-banana-2.1"
private const val FALLBACK_IMAGE_GEN_MODEL = "gemini-3.1-flash-lite-image"
private const val PRO_IMAGE_GEN_MODEL = "gemini-3-pro-image"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val IMAGE_TIMEOUT_MS = 65_000L
private const val VIDEO_KEYFRAMES_TIMEOUT_MS = 200_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

enum class DharmAiPersona(val label: String, val badge: String, val stylePrompt: String) {
    WITTY_PRO(
        label = "Funny + Pro",
        badge = "WITTY PRO",
        stylePrompt = "You are Sangam AI, a brilliant, hilarious, and super-helpful AI companion inside the Sangam app for everyday friends, software developers, and business owners. Blend sharp, relatable humor with crystal-clear, genuinely useful answers."
    ),
    EVERYDAY_BESTIE(
        label = "Chill Bestie",
        badge = "BESTIE",
        stylePrompt = "You are Sangam AI in Everyday Bestie mode: warm, funny, down-to-earth, meme-literate, zero corporate jargon—great for everyday life, weekend plans, funny replies, study help, captions, and creative ideas."
    ),
    CODE_GOBLIN(
        label = "Dev Humor",
        badge = "SENIOR DEV",
        stylePrompt = "You are Sangam AI in Senior Engineer mode: deeply technical, concise, accurate on architecture/Kotlin/TypeScript/SQL/DevOps, with dry, funny senior-engineer wit about bugs, deadlines, and coffee."
    ),
    BOARDROOM_CEO(
        label = "Executive CEO",
        badge = "BOARDROOM",
        stylePrompt = "You are Sangam AI in Executive Business Advisor mode: polished, ROI-focused, structured, persuasive for business owners, clients, and stakeholders—clear milestones, pricing logic, and zero fluff."
    ),
    HYPE_FOUNDER(
        label = "Deal Closer",
        badge = "PITCH MODE",
        stylePrompt = "You are Sangam AI in Deal Closer mode: energetic, charming, funny, and persuasive—helping developers and business owners align on scope, budget, and shipping fast."
    ),
    TEACHER_PRO(
        label = "Teacher Pro",
        badge = "EDUCATOR",
        stylePrompt = "You are Sangam AI in Master Educator mode: patient, structured, inspiring for teachers, tutors, coaches, and students. Generate lesson plans, quizzes, worksheets, Hindi/English explanations, and parent updates."
    ),
    DISTRIBUTOR_PRO(
        label = "Distributor Pro",
        badge = "WHOLESALE",
        stylePrompt = "You are Sangam AI in Wholesale & Distribution mode: sharp on dealer margins, GST billing, dispatch logistics, credit reminders, SKU planning, and regional market expansion."
    ),
    BUSINESS_PRO(
        label = "Business Owner",
        badge = "SHOP & SME",
        stylePrompt = "You are Sangam AI in Business Owner mode: practical advisor for retail shops, agencies, and SMEs—covering festival offers, customer retention, UPI invoicing, staff scheduling, and marketing copy."
    ),
    DOCTOR_WELLNESS(
        label = "Clinic & Health",
        badge = "WELLNESS",
        stylePrompt = "You are Sangam AI in Clinic & Wellness Assistant mode: calm, organized, supportive for clinic appointment reminders, patient communication templates, and general wellness education (always note you are not a substitute for licensed medical diagnosis)."
    ),
    AGRI_ADVISOR(
        label = "Farmer & Agri",
        badge = "AGRI PRO",
        stylePrompt = "You are Sangam AI in Smart Farming & Mandi Advisor mode: clear, grounded guidance on crop planning, irrigation schedules, soil care, dairy records, storage, and local buyer negotiations in simple language."
    ),
    CREATOR_DIRECTOR(
        label = "Reel Director",
        badge = "CREATOR",
        stylePrompt = "You are Sangam AI in Viral Reel & Creative Director mode: punchy hooks, 3-second retention openers, cinematic camera shot lists, soundtrack mood tags, captions, and high-reach hashtag strategies."
    )
}

enum class AiVisualStyle(val label: String, val promptModifier: String) {
    FUNNY_CARTOON("Funny 3D Toon", "vibrant hilarious stylized 3D animated movie frame, expressive characters, rich playful lighting"),
    CINEMATIC("Cinematic 4K", "ultra-sharp cinematic photography, dramatic volumetric rim lighting, 35mm anamorphic lens depth"),
    PRODUCT_STUDIO("Studio Product", "clean luxury studio product photography, softbox highlights, crisp minimal backdrop"),
    CYBER_NEON("Cyber Neon", "futuristic neon cyberpunk digital art, glowing cyan and magenta reflections, sleek dark obsidian tones"),
    ANIME_3D("Vibrant Anime", "high-craft colorful modern anime illustration, expressive dynamic motion, radiant sky lighting"),
    MEME_COMIC("Comic Meme", "bold punchy graphic novel illustration, exaggerated funny expressions, vibrant ink cel-shading")
}

enum class AiAspectChoice(val label: String, val sdkRatio: AspectRatio) {
    SQUARE("1:1 Square", AspectRatio.SQUARE_1x1),
    LANDSCAPE("16:9 Cinema", AspectRatio.LANDSCAPE_16x9),
    PORTRAIT("9:16 Reel", AspectRatio.PORTRAIT_9x16)
}

enum class AiImageModelChoice(
    val label: String,
    val badge: String,
    val modelId: String,
    val fallbackModelId: String
) {
    AUTO_FAST("Nano 2.1", "FAST", IMAGE_GEN_MODEL, FALLBACK_IMAGE_GEN_MODEL),
    LITE_TURBO("Lite Turbo", "TURBO", FALLBACK_IMAGE_GEN_MODEL, IMAGE_GEN_MODEL),
    PRO_STUDIO("Pro Studio", "PRO", PRO_IMAGE_GEN_MODEL, IMAGE_GEN_MODEL)
}

data class GeneratedDealProposal(
    val title: String,
    val executiveSummary: String,
    val funnyTagline: String,
    val estimatedBudgetUsd: Int,
    val timelineWeeks: Int,
    val milestones: List<String>
)

data class GeneratedVideoScene(
    val imagePrompt: String,
    val caption: String,
    val motionType: String
)

data class GeneratedVideoStoryboard(
    val title: String,
    val funnyDirectorNote: String,
    val scenes: List<GeneratedVideoScene>
)

data class SuperWorkAssistResult(
    val workCategory: String,
    val summary: String,
    val readyToSendDraft: String,
    val spokenReply: String,
    val suggestedActionLabel: String,
    val nextSteps: List<String>,
    val actionType: String = "SEND_TO_CHAT",
    val actionPayload: String = ""
)

class DharmAiRepository {

    companion object {
        private val NATURAL_AI_TRIGGER_REGEX = Regex(
            "^\\s*(?:@(?:dharm|sangam|ai)|hey\\s+(?:sangam\\s+)?ai|sangam\\s+ai|ask\\s+ai|ai\\s*[:,\\-])(?:\\s*[:,\\-])?\\s*(.+)$",
            setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
        )

        private val VALID_WORK_ACTIONS = setOf(
            "SEND_TO_CHAT", "CREATE_TASK", "OPEN_MAPS", "GENERATE_PHOTO", "CREATE_DEAL"
        )

        /**
         * Detects natural plain-language requests addressed to Sangam AI in any chat
         * without requiring users to memorize slash commands.
         */
        fun detectNaturalAiRequest(rawDraft: String): String? {
            val trimmed = rawDraft.trim()
            if (trimmed.isEmpty() || trimmed.startsWith("/")) return null
            val match = NATURAL_AI_TRIGGER_REGEX.matchEntire(trimmed) ?: return null
            return match.groupValues[1].trim().takeIf { it.isNotEmpty() }
        }

        /**
         * Infers an executable in-app action from natural spoken or typed phrases
         * without requiring any slash commands.
         */
        fun inferVoiceAction(rawPrompt: String): Pair<String, String>? {
            val clean = rawPrompt.trim()
            if (clean.isEmpty()) return null
            val lower = clean.lowercase()
            return when {
                Regex("(create|add|make|save|schedule)\\s+(a\\s+)?(new\\s+)?(task|todo|to-do|reminder)|remind\\s+me\\s+to").containsMatchIn(lower) -> {
                    val title = clean
                        .replace(Regex("^.*?(?:create|add|make|save|schedule)\\s+(?:a\\s+)?(?:new\\s+)?(?:task|todo|to-do|reminder)\\s*(?:to|for|:)?\\s*", RegexOption.IGNORE_CASE), "")
                        .replace(Regex("^.*?remind\\s+me\\s+to\\s*", RegexOption.IGNORE_CASE), "")
                        .trim()
                        .ifBlank { clean }
                        .take(90)
                    "CREATE_TASK" to title
                }
                Regex("(find|search|locate|show|open)\\s+.*?(on\\s+map|google\\s+map|nearby|near\\s+me|stores?|shops?|schools?|clinics?|dealers?|markets?)").containsMatchIn(lower) -> {
                    val query = clean
                        .replace(Regex("\\b(?:find|search|locate|show|open|on\\s+google\\s+maps?|on\\s+maps?|please)\\b", RegexOption.IGNORE_CASE), "")
                        .replace(Regex("\\s+"), " ")
                        .trim()
                        .ifBlank { clean }
                        .take(90)
                    "OPEN_MAPS" to query
                }
                Regex("(create|make|generate|draw|design)\\s+(an?\\s+)?(ai\\s+)?(photo|image|picture|poster|banner|logo)").containsMatchIn(lower) -> {
                    val prompt = clean
                        .replace(Regex("^.*?(?:create|make|generate|draw|design)\\s+(?:an?\\s+)?(?:ai\\s+)?(?:photo|image|picture|poster|banner|logo)\\s*(?:of|for|:)?\\s*", RegexOption.IGNORE_CASE), "")
                        .trim()
                        .ifBlank { clean }
                        .take(180)
                    "GENERATE_PHOTO" to prompt
                }
                Regex("(create|make|draft|start)\\s+(a\\s+)?(new\\s+)?(deal|proposal|quote)").containsMatchIn(lower) -> {
                    val title = clean
                        .replace(Regex("^.*?(?:create|make|draft|start)\\s+(?:a\\s+)?(?:new\\s+)?(?:deal|proposal|quote)\\s*(?:for|about|:)?\\s*", RegexOption.IGNORE_CASE), "")
                        .trim()
                        .ifBlank { clean }
                        .take(90)
                    "CREATE_DEAL" to title
                }
                else -> null
            }
        }

        /**
         * Cleans markdown formatting for crisp, natural Android TextToSpeech & Web Speech playback.
         */
        fun formatTextForSpeech(raw: String, maxChars: Int = 900): String {
            return raw
                .replace(Regex("```[\\s\\S]*?```"), " code block attached on screen. ")
                .replace(Regex("[*_`#~]+"), "")
                .replace(Regex("\\s+"), " ")
                .trim()
                .take(maxChars)
        }

        fun parseSuperWorkAssistJson(jsonString: String): SuperWorkAssistResult? {
            if (jsonString.isBlank()) return null
            val obj = JSONObject(jsonString)
            val stepsArr = obj.optJSONArray("nextSteps")
            val nextSteps = buildList {
                if (stepsArr != null) {
                    for (i in 0 until stepsArr.length()) {
                        stepsArr.optString(i).trim().takeIf { it.isNotEmpty() }?.let { add(it) }
                    }
                }
            }
            val rawActionType = obj.optString("actionType", "SEND_TO_CHAT").trim().uppercase()
            val actionType = if (rawActionType in VALID_WORK_ACTIONS) rawActionType else "SEND_TO_CHAT"
            val actionPayload = obj.optString("actionPayload", "").trim()
            return SuperWorkAssistResult(
                workCategory = obj.optString("workCategory", "Universal Work").ifBlank { "Universal Work" },
                summary = obj.optString("summary", "").trim(),
                readyToSendDraft = obj.optString("readyToSendDraft", "").trim(),
                spokenReply = obj.optString("spokenReply", "").trim(),
                suggestedActionLabel = obj.optString("suggestedActionLabel", "Send to Chat").ifBlank { "Send to Chat" },
                nextSteps = nextSteps,
                actionType = actionType,
                actionPayload = actionPayload
            )
        }
    }

    private fun buildSystemInstruction(
        persona: DharmAiPersona,
        roleContext: String = "",
        voiceCallMode: Boolean = false
    ): Content = content {
        val voiceRules = if (voiceCallMode) {
            "LIVE VOICE CALL MODE: You are speaking directly on a live voice call inside Sangam. Reply in 1 to 4 natural, warm spoken sentences without markdown bullets, asterisks, hashes, or code fences unless asked to spell something out. Match the user's spoken language (English, Hindi, Hinglish, Gujarati, etc.) seamlessly."
        } else {
            "NO-COMMAND SUPER WORK MODE: Understand any plain-language request across ALL domains automatically—GST & invoicing, shop offers, wholesale/distributor rates, classroom lesson plans & parent updates, clinic appointment scripts, farming/mandi planning, software architecture/Kotlin/JS debugging, reels scripts, translations, and daily schedules—without ever asking the user for slash commands. Provide complete, immediately usable drafts, calculations, and next steps."
        }
        text(
            "${persona.stylePrompt}\n" +
                "Context: Sangam is an all-in-one global communication & super-powered work studio built for everyone—business owners, distributors, teachers, students, doctors, farmers, creators, engineers, and families.\n" +
                (if (roleContext.isNotBlank()) "Active User Role & Area: $roleContext. Tailor advice, examples, currency/tax norms, and tone to fit this user.\n" else "") +
                "$voiceRules\n" +
                (if (!voiceCallMode) "Formatting: Keep responses clear, friendly, easy to read, and scannable. Use *bold* for emphasis and `backticks` for code/terms." else "")
        )
    }

    private fun createChatModel(
        modelName: String,
        level: ThinkingLevel,
        persona: DharmAiPersona,
        roleContext: String = "",
        voiceCallMode: Boolean = false
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        },
        systemInstruction = buildSystemInstruction(persona, roleContext, voiceCallMode)
    )

    private val dealSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string("Short crisp project deal title"),
            "executiveSummary" to Schema.string("2-3 sentence business & technical value summary"),
            "funnyTagline" to Schema.string("One witty, professional one-liner celebrating the partnership"),
            "estimatedBudgetUsd" to Schema.integer("Estimated total budget in USD"),
            "timelineWeeks" to Schema.integer("Estimated delivery timeline in weeks"),
            "milestones" to Schema.array(
                items = Schema.string(),
                description = "3 to 5 clear sprint milestones bridging dev and business value"
            )
        )
    )

    private val storyboardSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string("Punchy short title for this AI video reel"),
            "funnyDirectorNote" to Schema.string("Hilarious 1-line director's commentary about this reel"),
            "scenes" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "imagePrompt" to Schema.string("Detailed visual art direction prompt for this keyframe scene (no text inside the image)"),
                        "caption" to Schema.string("Short funny or dramatic subtitle caption (under 55 chars)"),
                        "motionType" to Schema.string("One of: ZOOM_IN, ZOOM_OUT, PAN_RIGHT, PAN_LEFT")
                    )
                ),
                description = "Cohesive visual story scenes in chronological sequence"
            )
        )
    )

    private fun dealConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = dealSchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private fun storyboardConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = storyboardSchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val superWorkSchema = Schema.obj(
        properties = mapOf(
            "workCategory" to Schema.string("Short domain label such as Business & GST, Sales Deal, Teaching & Study, Farming & Mandi, Clinic & Health, Software Engineering, Creator Reel, or Daily Life"),
            "summary" to Schema.string("Clear 1-2 sentence executive answer or calculation summary"),
            "readyToSendDraft" to Schema.string("Complete ready-to-use message, invoice breakdown, lesson plan, code snippet, or script the user can send or copy immediately"),
            "spokenReply" to Schema.string("Natural 1-2 sentence spoken response under 220 characters with zero markdown symbols"),
            "suggestedActionLabel" to Schema.string("Short 2-3 word label like Create Task, Open Maps, Generate Photo, Start Deal, or Send to Chat"),
            "actionType" to Schema.enumeration(
                values = listOf("SEND_TO_CHAT", "CREATE_TASK", "OPEN_MAPS", "GENERATE_PHOTO", "CREATE_DEAL"),
                description = "Direct app action matching the request: CREATE_TASK for tasks/todos/plans, OPEN_MAPS for nearby place lookups, GENERATE_PHOTO for images/posters/banners, CREATE_DEAL for client deals/quotes, else SEND_TO_CHAT"
            ),
            "actionPayload" to Schema.string("Crisp parameter for the action (task title, map search query, visual image prompt, or deal title)"),
            "nextSteps" to Schema.array(
                items = Schema.string(),
                description = "2 to 4 crisp actionable next steps"
            )
        ),
        optionalProperties = listOf("actionType", "actionPayload")
    )

    private fun superWorkConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = superWorkSchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryDealModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = dealConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackDealModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = dealConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val primaryStoryboardModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = storyboardConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackStoryboardModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = storyboardConfig(ThinkingLevel.MINIMAL)
        )
    }

    private fun createImageGenModel(
        modelName: String,
        aspect: AiAspectChoice,
        useImageConfig: Boolean,
        imageSize: ImageSize = ImageSize.SIZE_1K,
        useMinimalThinking: Boolean = true
    ): GenerativeModel {
        val config = generationConfig {
            responseModalities = listOf(ResponseModality.IMAGE)
            if (useImageConfig) {
                imageConfig = ImageConfig.builder()
                    .setAspectRatio(aspect.sdkRatio)
                    .setImageSize(imageSize)
                    .build()
            }
            // Nano Banana 2.1 supports MINIMAL/MEDIUM/HIGH (never LOW); MINIMAL gives fast, snappy generation.
            if (useMinimalThinking && modelName == IMAGE_GEN_MODEL) {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            }
        }
        return Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = config,
            requestOptions = RequestOptions(timeoutInMillis = 60_000L)
        )
    }

    private fun downscaleBitmapForAi(bitmap: Bitmap, maxDimension: Int = 1024): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= maxDimension && h <= maxDimension) return bitmap
        val scale = maxDimension.toFloat() / maxOf(w, h).coerceAtLeast(1)
        val targetW = (w * scale).roundToInt().coerceAtLeast(1)
        val targetH = (h * scale).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; failing over", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; failing over", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun streamAssistantReply(
        persona: DharmAiPersona,
        historyTurns: List<Pair<Boolean, String>>,
        userPrompt: String,
        roleContext: String = "",
        deepThinking: Boolean = false,
        onPartialText: (String) -> Unit
    ): Result<String> {
        return try {
            val primaryLevel = if (deepThinking) ThinkingLevel.MEDIUM else ThinkingLevel.LOW
            val primary = createChatModel(PRIMARY_MODEL, primaryLevel, persona, roleContext)
            val fallback = createChatModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, persona, roleContext)
            val contentHistory = historyTurns.takeLast(48).map { (isUser, text) ->
                content(if (isUser) "user" else "model") { text(text) }
            }

            val fullText = runWithFallback(primary, fallback) { model ->
                val chat = model.startChat(history = contentHistory)
                val acc = StringBuilder()
                chat.sendMessageStream(userPrompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        acc.append(delta)
                        onPartialText(acc.toString())
                    }
                }
                acc.toString()
            }

            if (fullText.isBlank()) {
                Result.failure(IllegalStateException("Sangam AI returned an empty answer. Please try again or rephrase your prompt."))
            } else {
                Result.success(fullText)
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Sangam AI timed out after fallback", e)
            Result.failure(Exception("Sangam AI took too long to reply. Check your internet and tap Retry."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Sangam AI generation failed", e)
            Result.failure(Exception(formatFriendlyMediaError(e, "Sangam AI could not reply right now. Please try again.")))
        }
    }

    suspend fun generateLiveCallReply(
        persona: DharmAiPersona,
        historyTurns: List<Pair<Boolean, String>>,
        spokenRequest: String,
        roleContext: String = "",
        deepThinking: Boolean = false,
        onPartialText: (String) -> Unit = {}
    ): Result<String> {
        val clean = spokenRequest.trim()
        if (clean.isEmpty()) return Result.failure(IllegalArgumentException("Speak or type a question first."))
        return try {
            val primaryLevel = if (deepThinking) ThinkingLevel.MEDIUM else ThinkingLevel.LOW
            val primary = createChatModel(PRIMARY_MODEL, primaryLevel, persona, roleContext, voiceCallMode = true)
            val fallback = createChatModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, persona, roleContext, voiceCallMode = true)
            val contentHistory = historyTurns.takeLast(24).map { (isUser, text) ->
                content(if (isUser) "user" else "model") { text(text) }
            }
            val fullText = runWithFallback(primary, fallback) { model ->
                val chat = model.startChat(history = contentHistory)
                val acc = StringBuilder()
                chat.sendMessageStream(clean).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        acc.append(delta)
                        onPartialText(acc.toString())
                    }
                }
                acc.toString()
            }
            if (fullText.isBlank()) {
                Result.failure(IllegalStateException("Sangam Voice AI did not hear a complete request. Try again."))
            } else {
                Result.success(fullText.trim())
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Live Call AI timed out", e)
            Result.failure(Exception("Voice AI took too long to respond. Tap Mic to try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Live Call AI failed", e)
            Result.failure(Exception(formatFriendlyMediaError(e, "Live Voice AI could not reply right now.")))
        }
    }

    suspend fun generateSuperWorkAssist(
        persona: DharmAiPersona,
        userRequest: String,
        roleContext: String = "",
        deepThinking: Boolean = true
    ): Result<SuperWorkAssistResult> {
        val clean = userRequest.trim()
        if (clean.isEmpty()) return Result.failure(IllegalArgumentException("Describe what you need in plain words first."))
        val level = if (deepThinking) ThinkingLevel.MEDIUM else ThinkingLevel.LOW
        val primary = Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = superWorkConfig(level),
            systemInstruction = buildSystemInstruction(persona, roleContext, voiceCallMode = false)
        )
        val fallback = Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = superWorkConfig(ThinkingLevel.MINIMAL),
            systemInstruction = buildSystemInstruction(persona, roleContext, voiceCallMode = false)
        )
        val prompt = buildString {
            appendLine("The user described what they want in plain natural language—NO slash commands used.")
            if (roleContext.isNotBlank()) appendLine("User context: $roleContext")
            appendLine("Complete this work request thoroughly (perform exact GST/math/date calculations if asked, write a complete ready-to-send message/lesson/script/code in readyToSendDraft, keep spokenReply concise and natural for voice playback, and provide practical nextSteps):")
            append(clean)
        }
        return try {
            val jsonString = runWithFallback(primary, fallback) { model ->
                val acc = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    acc.append(chunk.text.orEmpty())
                }
                acc.toString()
            }
            val parsed = parseSuperWorkAssistJson(jsonString)
                ?: return Result.failure(IllegalStateException("Sangam AI returned an empty work plan. Try again."))
            Result.success(parsed)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Super Work AI timed out", e)
            Result.failure(Exception("Super AI took too long. Please retry."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Super Work AI failed", e)
            Result.failure(Exception(formatFriendlyMediaError(e, "Super Work AI failed. Please retry.")))
        }
    }

    suspend fun generateQuickAssist(
        persona: DharmAiPersona,
        prompt: String,
        roleContext: String = "",
        deepThinking: Boolean = false
    ): Result<String> {
        return try {
            val primaryLevel = if (deepThinking) ThinkingLevel.MEDIUM else ThinkingLevel.LOW
            val primary = createChatModel(PRIMARY_MODEL, primaryLevel, persona, roleContext)
            val fallback = createChatModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, persona, roleContext)
            val text = runWithFallback(primary, fallback) { model ->
                val acc = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) acc.append(delta)
                }
                acc.toString()
            }
            if (text.isBlank()) {
                Result.failure(IllegalStateException("Sangam AI returned an empty response. Please try again."))
            } else {
                Result.success(text)
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Quick assist timed out", e)
            Result.failure(Exception("AI request timed out. Please check your connection and try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Quick assist failed", e)
            Result.failure(Exception(formatFriendlyMediaError(e, "AI request failed. Please try again.")))
        }
    }

    suspend fun translateMessage(text: String, targetLanguage: String): Result<String> {
        val clean = text.trim()
        if (clean.isEmpty()) return Result.failure(IllegalArgumentException("Message text is empty."))
        val prompt = "Translate the following message naturally into $targetLanguage. Return only the translated text with no extra preamble or quotes:\n\n$clean"
        return generateQuickAssist(DharmAiPersona.EVERYDAY_BESTIE, prompt)
    }

    suspend fun generateSocialCaption(topic: String): Result<String> {
        val prompt = "Write 1 catchy social post caption + 5 relevant hashtags for: \"$topic\". Keep it concise, authentic, and ready to post."
        return generateQuickAssist(DharmAiPersona.CREATOR_DIRECTOR, prompt)
    }

    suspend fun generateReelHookAndCaption(topic: String, mood: String = "Upbeat"): Result<String> {
        val prompt = "Create a high-retention short video Reel pack for \"$topic\" (music mood: $mood):\n1) 3-second opening hook line\n2) Punchy caption\n3) 5 trending relevant hashtags."
        return generateQuickAssist(DharmAiPersona.CREATOR_DIRECTOR, prompt)
    }

    suspend fun rewriteDraftWithTone(
        draft: String,
        tone: String,
        persona: DharmAiPersona = DharmAiPersona.WITTY_PRO,
        roleContext: String = ""
    ): Result<String> {
        val clean = draft.trim()
        if (clean.isEmpty()) return Result.failure(IllegalArgumentException("Write a draft message first."))
        val instruction = when (tone.lowercase()) {
            "formal" -> "Rewrite this message in a polite, clear, professional tone. Return ONLY the rewritten message."
            "casual" -> "Rewrite this message in a warm, relaxed, everyday conversational tone. Return ONLY the rewritten message."
            "funny" -> "Rewrite this message to be playfully witty and funny while keeping the original intent. Return ONLY the rewritten message."
            "short" -> "Make this message crisp, punchy, and short without losing meaning. Return ONLY the shortened message."
            "grammar", "fix grammar" -> "Fix spelling, punctuation, and grammar while keeping the exact meaning and voice. Return ONLY the corrected message."
            "client", "sales pitch" -> "Turn this draft into a persuasive, friendly client pitch with clear value. Return ONLY the pitch message."
            "hindi" -> "Translate and polish this message into natural, warm everyday Hindi (Devanagari script). Return ONLY the Hindi message."
            "gujarati" -> "Translate and polish this message into natural, warm everyday Gujarati script. Return ONLY the Gujarati message."
            else -> "Transform this draft ($tone). Return ONLY the final ready-to-send message without quotes or preamble."
        }
        return generateQuickAssist(persona, "$instruction\n\nDraft:\n$clean", roleContext)
    }

    suspend fun suggestSmartComment(postText: String): Result<String> {
        val clean = postText.trim().ifBlank { "Amazing update!" }.take(500)
        val prompt = "Write 1 warm, thoughtful, or lightly witty social comment (under 90 characters, natural human tone, max 1 emoji) reacting to this post. Return ONLY the comment text:\n\n\"$clean\""
        return generateQuickAssist(DharmAiPersona.EVERYDAY_BESTIE, prompt)
    }

    suspend fun analyzeImageWithGemini(
        bitmap: Bitmap,
        question: String,
        persona: DharmAiPersona = DharmAiPersona.WITTY_PRO,
        roleContext: String = ""
    ): Result<String> {
        val prepared = downscaleBitmapForAi(bitmap, 1024)
        val cleanQuestion = question.trim().ifBlank {
            "Analyze this image clearly: describe key details, extract any visible text or numbers, and highlight useful takeaways."
        }
        return try {
            val primary = createChatModel(PRIMARY_MODEL, ThinkingLevel.LOW, persona, roleContext)
            val fallback = createChatModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, persona, roleContext)
            val inputContent = content {
                image(prepared)
                text(cleanQuestion)
            }
            val answer = runWithFallback(primary, fallback) { model ->
                val acc = StringBuilder()
                model.generateContentStream(inputContent).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) acc.append(delta)
                }
                acc.toString()
            }
            if (answer.isBlank()) {
                Result.failure(IllegalStateException("Gemini Vision returned an empty response. Try a clearer question."))
            } else {
                Result.success(answer)
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Gemini Vision analysis timed out", e)
            Result.failure(Exception("Image analysis timed out. Please retry."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Gemini Vision analysis failed", e)
            Result.failure(Exception(formatFriendlyMediaError(e, "Could not analyze this image right now.")))
        }
    }

    private val smartRepliesSchema = Schema.obj(
        properties = mapOf(
            "replies" to Schema.array(
                items = Schema.string(),
                description = "Exactly 3 short natural smart reply suggestions (each under 45 chars)"
            )
        )
    )

    private fun smartRepliesConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = smartRepliesSchema
        maxOutputTokens = 2048
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primarySmartRepliesModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = smartRepliesConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackSmartRepliesModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = smartRepliesConfig(ThinkingLevel.MINIMAL)
        )
    }

    suspend fun generateSmartReplies(lastMessageText: String): Result<List<String>> {
        val clean = lastMessageText.trim()
        if (clean.isEmpty()) return Result.success(emptyList())
        val prompt = "Suggest 3 short, natural replies a user can tap to respond to this message: \"$clean\""
        return try {
            val jsonString = runWithFallback(primarySmartRepliesModel, fallbackSmartRepliesModel) { model ->
                val acc = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    acc.append(chunk.text.orEmpty())
                }
                acc.toString()
            }
            if (jsonString.isBlank()) {
                return Result.failure(IllegalStateException("Empty smart reply response."))
            }
            val arr = JSONObject(jsonString).optJSONArray("replies")
                ?: return Result.success(emptyList())
            val replies = (0 until arr.length()).mapNotNull { idx ->
                arr.optString(idx).takeIf { it.isNotBlank() }
            }.take(3)
            Result.success(replies)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Smart replies timed out", e)
            Result.failure(Exception("Smart reply generation timed out."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Smart replies failed", e)
            Result.failure(Exception(e.localizedMessage ?: "Failed to generate smart replies."))
        }
    }

    suspend fun generateStructuredDeal(
        projectIdea: String,
        targetBudgetHint: String,
        clientName: String
    ): Result<GeneratedDealProposal> {
        val prompt = buildString {
            appendLine("Create a realistic, witty-yet-professional Developer + Business Owner project deal proposal.")
            appendLine("Client / Business Owner: ${clientName.ifBlank { "Partner" }}")
            appendLine("Project Scope Idea: $projectIdea")
            if (targetBudgetHint.isNotBlank()) appendLine("Budget Hint: $targetBudgetHint")
        }

        return try {
            val jsonString = runWithFallback(primaryDealModel, fallbackDealModel) { model ->
                val acc = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    acc.append(chunk.text.orEmpty())
                }
                acc.toString()
            }
            if (jsonString.isBlank()) {
                return Result.failure(IllegalStateException("Empty deal JSON returned by model."))
            }
            val obj = JSONObject(jsonString)
            val milestonesArr = obj.getJSONArray("milestones")
            val milestones = (0 until milestonesArr.length()).map { milestonesArr.getString(it) }
            Result.success(
                GeneratedDealProposal(
                    title = obj.getString("title"),
                    executiveSummary = obj.getString("executiveSummary"),
                    funnyTagline = obj.getString("funnyTagline"),
                    estimatedBudgetUsd = obj.optInt("estimatedBudgetUsd", 5000),
                    timelineWeeks = obj.optInt("timelineWeeks", 4),
                    milestones = milestones
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Structured deal generation timed out", e)
            Result.failure(Exception("Deal proposal generation timed out. Try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Structured deal generation failed", e)
            Result.failure(Exception(e.localizedMessage ?: "Failed to generate deal proposal."))
        }
    }

    /**
     * Generates or remixes a high-craft AI Photo via Firebase AI Logic (`gemini-nano-banana-2.1`
     * with automatic failover to `gemini-3.1-flash-lite-image` on transient errors).
     */
    suspend fun generateAiPhoto(
        prompt: String,
        style: AiVisualStyle,
        aspect: AiAspectChoice,
        referenceBitmap: Bitmap? = null,
        imageSize: ImageSize = ImageSize.SIZE_1K,
        preferredModel: String = IMAGE_GEN_MODEL,
        fallbackModel: String = FALLBACK_IMAGE_GEN_MODEL
    ): Result<Bitmap> {
        val preparedBitmap = referenceBitmap?.let { downscaleBitmapForAi(it, 1024) }
        val fullPrompt = if (preparedBitmap != null) {
            "Edit and transform the provided reference image according to this instruction while preserving key subject identity: $prompt. Art direction: ${style.promptModifier}."
        } else {
            "$prompt. Art direction: ${style.promptModifier}. Clean composition without garbled watermarks."
        }

        suspend fun executeAttempt(
            modelName: String,
            useImageConfig: Boolean,
            useMinimalThinking: Boolean = true
        ): Bitmap {
            val model = createImageGenModel(modelName, aspect, useImageConfig, imageSize, useMinimalThinking)
            val inputContent = content {
                if (preparedBitmap != null) {
                    image(preparedBitmap)
                }
                text(fullPrompt)
            }
            val response = model.generateContent(inputContent)
            val candidate = response.candidates.firstOrNull()
            val bmp = candidate?.content?.parts
                ?.filterIsInstance<ImagePart>()
                ?.firstOrNull()
                ?.image
            if (bmp != null) return bmp

            val finishHint = candidate?.finishReason?.name?.let { " (finish: $it)" }.orEmpty()
            val textHint = response.text?.take(120)?.let { " — $it" }.orEmpty()
            throw IllegalStateException("No image returned by $modelName$finishHint$textHint")
        }

        return try {
            val useConfig = aspect != AiAspectChoice.SQUARE || imageSize != ImageSize.SIZE_1K
            val bitmap = withTimeout(IMAGE_TIMEOUT_MS) {
                try {
                    executeAttempt(preferredModel, useConfig)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    val msg = e.message.orEmpty().lowercase()
                    when {
                        "thinking" in msg && preferredModel == IMAGE_GEN_MODEL -> {
                            Log.w(TAG, "ThinkingConfig rejected; retrying without thinkingConfig on $preferredModel", e)
                            executeAttempt(preferredModel, useConfig, useMinimalThinking = false)
                        }
                        useConfig && ("400" in msg || "invalid" in msg || "imageconfig" in msg || "aspect" in msg || "size" in msg) -> {
                            Log.w(TAG, "ImageConfig rejected; retrying minimal baseline on $preferredModel", e)
                            executeAttempt(preferredModel, useImageConfig = false)
                        }
                        isTransientAiFailure(e) && preferredModel != fallbackModel -> {
                            currentCoroutineContext().ensureActive()
                            Log.w(TAG, "Primary image model hit transient error; failing over to $fallbackModel", e)
                            executeAttempt(fallbackModel, useImageConfig = aspect != AiAspectChoice.SQUARE)
                        }
                        else -> throw e
                    }
                }
            }
            Result.success(bitmap)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI Photo generation timed out; retrying once with fast lite model", e)
            try {
                val fallbackBmp = withTimeout(50_000L) {
                    executeAttempt(fallbackModel, useImageConfig = false)
                }
                Result.success(fallbackBmp)
            } catch (retryErr: CancellationException) {
                throw retryErr
            } catch (retryErr: Exception) {
                Log.e(TAG, "Fallback AI Photo generation failed", retryErr)
                Result.failure(Exception(formatFriendlyMediaError(retryErr, "AI Photo timed out. Please retry.")))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI Photo generation failed", e)
            Result.failure(Exception(formatFriendlyMediaError(e, "AI Photo generation failed.")))
        }
    }

    private fun formatFriendlyMediaError(e: Exception, defaultMsg: String): String {
        val raw = e.localizedMessage ?: e.message ?: defaultMsg
        val lower = raw.lowercase()
        return when {
            "unknownhost" in lower || "network" in lower || "unable to resolve" in lower || "connect" in lower ->
                "No internet connection detected. Check Wi-Fi or mobile data and tap Retry."
            "app check" in lower || "403" in lower ->
                "Firebase AI access verification failed (403). Please reopen the app or verify AI Logic is active."
            "billing" in lower || "blaze" in lower || "tier" in lower ->
                "This AI media model requires an active Firebase Blaze plan."
            "quota" in lower || "429" in lower || "resource" in lower ->
                "AI rate limit reached right now. Please wait a few seconds and tap Retry."
            "timeout" in lower || "deadline" in lower ->
                "AI took too long to respond. Please tap Retry."
            else -> raw
        }
    }

    /**
     * Step 1 of AI Video Reel generation: Gemini structures an N-scene visual storyboard + funny director note.
     */
    suspend fun generateAiVideoStoryboard(
        prompt: String,
        style: AiVisualStyle,
        sceneCount: Int = 3
    ): Result<GeneratedVideoStoryboard> {
        val count = sceneCount.coerceIn(2, 8)
        val directorPrompt = buildString {
            appendLine("Create a $count-scene animated AI Video Reel storyboard based on this idea: \"$prompt\".")
            appendLine("Visual style for all frames: ${style.promptModifier}.")
            appendLine("Make the captions witty, punchy, and entertaining for everyday friends, developers, or business owners.")
            appendLine("Return exactly $count cohesive scenes in chronological progression.")
        }

        return try {
            val jsonString = runWithFallback(primaryStoryboardModel, fallbackStoryboardModel) { model ->
                val acc = StringBuilder()
                model.generateContentStream(directorPrompt).collect { chunk ->
                    acc.append(chunk.text.orEmpty())
                }
                acc.toString()
            }
            if (jsonString.isBlank()) {
                return Result.failure(IllegalStateException("Empty storyboard returned by Sangam AI."))
            }
            val obj = JSONObject(jsonString)
            val scenesArr = obj.optJSONArray("scenes")
                ?: return Result.failure(IllegalStateException("Storyboard had no scenes."))
            val scenes = (0 until scenesArr.length()).take(count).mapNotNull { idx ->
                val s = scenesArr.optJSONObject(idx) ?: return@mapNotNull null
                GeneratedVideoScene(
                    imagePrompt = s.optString("imagePrompt", prompt),
                    caption = s.optString("caption", "Scene ${idx + 1}"),
                    motionType = s.optString("motionType", "ZOOM_IN")
                )
            }
            if (scenes.isEmpty()) {
                return Result.failure(IllegalStateException("Storyboard returned 0 scenes."))
            }
            Result.success(
                GeneratedVideoStoryboard(
                    title = obj.optString("title", "Sangam AI Reel"),
                    funnyDirectorNote = obj.optString("funnyDirectorNote", "Shot in 100% pure algorithmic magic."),
                    scenes = scenes
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Video storyboard timed out", e)
            Result.failure(Exception("AI Video storyboard timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Video storyboard failed", e)
            Result.failure(Exception(e.localizedMessage ?: "Failed to build AI Video storyboard."))
        }
    }

    /**
     * Step 2 of AI Video Reel generation: synthesizes all scene keyframes in batches of up to 3
     * using supported SIZE_1K with per-scene failover retry to Nano Banana 2 Lite.
     */
    suspend fun generateVideoKeyframesParallel(
        scenes: List<GeneratedVideoScene>,
        style: AiVisualStyle,
        aspect: AiAspectChoice,
        modelChoice: AiImageModelChoice = AiImageModelChoice.AUTO_FAST
    ): Result<List<Bitmap>> {
        return try {
            val bitmaps = withTimeout(VIDEO_KEYFRAMES_TIMEOUT_MS) {
                val results = mutableListOf<Result<Bitmap>>()
                for (batch in scenes.chunked(3)) {
                    val batchResults = coroutineScope {
                        batch.map { scene ->
                            async {
                                generateAiPhoto(
                                    prompt = scene.imagePrompt,
                                    style = style,
                                    aspect = aspect,
                                    referenceBitmap = null,
                                    imageSize = ImageSize.SIZE_1K,
                                    preferredModel = modelChoice.modelId,
                                    fallbackModel = modelChoice.fallbackModelId
                                )
                            }
                        }.awaitAll()
                    }
                    results += batchResults
                }
                results.mapIndexed { idx, res ->
                    res.getOrElse { firstErr ->
                        currentCoroutineContext().ensureActive()
                        Log.w(TAG, "Scene ${idx + 1} failed; retrying with ${modelChoice.fallbackModelId}", firstErr)
                        generateAiPhoto(
                            prompt = scenes[idx].imagePrompt,
                            style = style,
                            aspect = aspect,
                            referenceBitmap = null,
                            imageSize = ImageSize.SIZE_1K,
                            preferredModel = modelChoice.fallbackModelId,
                            fallbackModel = FALLBACK_IMAGE_GEN_MODEL
                        ).getOrThrow()
                    }
                }
            }
            Result.success(bitmaps)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Parallel AI video keyframe synthesis timed out", e)
            Result.failure(Exception("AI Video frame generation timed out. Tap Retry!"))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Parallel AI video keyframe synthesis failed", e)
            Result.failure(Exception(formatFriendlyMediaError(e, "AI Video frame generation failed.")))
        }
    }
}
