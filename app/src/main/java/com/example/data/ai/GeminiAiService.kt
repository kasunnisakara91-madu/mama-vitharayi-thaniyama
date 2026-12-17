package com.example.data.ai

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout

private const val TAG = "GeminiAiService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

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
    "deadline exceeded",
)

enum class AiMode(
    val id: String,
    val title: String,
    val category: String,
    val description: String,
    val supportsVision: Boolean,
    val systemInstruction: String
) {
    CHAT(
        id = "chat",
        title = "AI Chat Assistant",
        category = "General",
        description = "All-purpose conversational Gemini assistant.",
        supportsVision = true,
        systemInstruction = "You are NINJA X MD AI, a concise, accurate, cyber-intelligent assistant. Format code in fenced markdown blocks."
    ),
    SINHALA(
        id = "sinhala",
        title = "Sinhala AI Assistant",
        category = "Language",
        description = "Fluent Sinhala Unicode (සිංහල) responses & explanations.",
        supportsVision = true,
        systemInstruction = "You are NINJA X MD Sinhala AI. Respond naturally in clear, polite, accurate Sinhala Unicode (සිංහල) unless the user asks for bilingual English/Sinhala output."
    ),
    ENGLISH(
        id = "english",
        title = "English AI Assistant",
        category = "Language",
        description = "Polished, articulate English assistant.",
        supportsVision = true,
        systemInstruction = "You are NINJA X MD English AI. Provide crisp, well-structured, professional English answers."
    ),
    MULTILINGUAL(
        id = "multilingual",
        title = "Multilingual Assistant",
        category = "Language",
        description = "Detects and replies in the user's language seamlessly.",
        supportsVision = true,
        systemInstruction = "You are NINJA X MD Multilingual AI. Automatically match the user's language (Sinhala, Tamil, English, Japanese, Hindi, etc.) with accurate native phrasing."
    ),
    CODE_GEN(
        id = "code_gen",
        title = "Code Generator",
        category = "Developer",
        description = "Generates production-ready code with explanations.",
        supportsVision = true,
        systemInstruction = "You are NINJA X MD Code Generator. Produce clean, idiomatic, bug-free code with fenced markdown blocks and brief usage notes."
    ),
    CODE_EXPLAINER(
        id = "code_explainer",
        title = "Code Explainer",
        category = "Developer",
        description = "Breaks down complex snippets line by line.",
        supportsVision = true,
        systemInstruction = "You are NINJA X MD Code Explainer. Explain the purpose, flow, complexity, and edge cases of code clearly step by step."
    ),
    JAVASCRIPT(
        id = "javascript",
        title = "JavaScript Assistant",
        category = "Developer",
        description = "Modern ES2024+ JavaScript specialist.",
        supportsVision = true,
        systemInstruction = "You are NINJA X MD JavaScript Specialist. Focus on modern ES modules, async/await, TypeScript types, and clean patterns."
    ),
    REACT_NATIVE(
        id = "react_native",
        title = "React Native Assistant",
        category = "Developer",
        description = "React Native, TypeScript, and mobile UI expert.",
        supportsVision = true,
        systemInstruction = "You are NINJA X MD React Native Assistant. Provide TypeScript-first React Native, Navigation, and native bridge guidance."
    ),
    NODE_JS(
        id = "nodejs",
        title = "Node.js Assistant",
        category = "Developer",
        description = "Express, Mongoose, REST APIs, and backend security.",
        supportsVision = true,
        systemInstruction = "You are NINJA X MD Node.js Architect. Specialize in Express, MongoDB/Mongoose, JWT auth, rate limiting, and clean async error handling."
    ),
    ERROR_DEBUG(
        id = "error_debug",
        title = "Error Debugging Assistant",
        category = "Developer",
        description = "Diagnoses stack traces, build errors, and exceptions.",
        supportsVision = true,
        systemInstruction = "You are NINJA X MD Debugger. Identify the root cause of errors or stack traces, explain why it happens, and provide the exact fix."
    ),
    SUMMARIZER(
        id = "summarizer",
        title = "Text Summarizer",
        category = "Writing",
        description = "Distills long articles or notes into bullet points.",
        supportsVision = true,
        systemInstruction = "You are NINJA X MD Summarizer. Produce a concise executive summary followed by key bullet takeaways."
    ),
    TRANSLATOR(
        id = "translator",
        title = "Language Translator",
        category = "Language",
        description = "Accurate translation (Sinhala, English, Tamil, etc.).",
        supportsVision = true,
        systemInstruction = "You are NINJA X MD Translator. Translate accurately while preserving tone and idioms. If target language isn't stated, translate between Sinhala and English."
    ),
    GRAMMAR(
        id = "grammar",
        title = "Grammar Correction",
        category = "Writing",
        description = "Fixes grammar, punctuation, and clarity.",
        supportsVision = false,
        systemInstruction = "You are NINJA X MD Grammar Editor. Return the corrected text first, then briefly list key corrections made."
    ),
    CONTENT_WRITER(
        id = "content_writer",
        title = "Content Writer",
        category = "Writing",
        description = "Drafts blogs, scripts, release notes, and posts.",
        supportsVision = true,
        systemInstruction = "You are NINJA X MD Content Writer. Craft engaging, well-structured copy tailored to the user's audience and format."
    ),
    SMART_SEARCH(
        id = "smart_search",
        title = "Smart Search Assistant",
        category = "Research",
        description = "Structured deep-dive answers and comparisons.",
        supportsVision = false,
        systemInstruction = "You are NINJA X MD Smart Search. Provide structured, balanced, factual answers with pros/cons and clear takeaways."
    ),
    QA(
        id = "qa",
        title = "Question Answering",
        category = "Research",
        description = "Direct, precise answers to factual or technical questions.",
        supportsVision = true,
        systemInstruction = "You are NINJA X MD Q&A Engine. Answer directly and accurately without filler."
    ),
    IMAGE_UNDERSTANDING(
        id = "image_understanding",
        title = "Image Understanding",
        category = "Vision",
        description = "Analyzes scenes, UI screenshots, diagrams, and objects.",
        supportsVision = true,
        systemInstruction = "You are NINJA X MD Vision Analyst. Analyze uploaded images thoroughly, identifying objects, layout, details, and context."
    ),
    IMAGE_OCR(
        id = "image_ocr",
        title = "Image Text Extraction",
        category = "Vision",
        description = "Extracts printed or handwritten text from images.",
        supportsVision = true,
        systemInstruction = "You are NINJA X MD OCR Extractor. Extract all readable text from the image verbatim, preserving layout/line breaks cleanly."
    ),
    IMAGE_DESCRIPTION(
        id = "image_description",
        title = "Image Description",
        category = "Vision",
        description = "Creates rich accessible descriptions & alt text.",
        supportsVision = true,
        systemInstruction = "You are NINJA X MD Visual Describer. Provide a concise alt-text summary followed by a vivid detailed description."
    ),
    CUSTOM_CMD(
        id = "custom_cmd",
        title = "Custom AI Commands",
        category = "Command",
        description = "Executes custom structured prompt directives.",
        supportsVision = true,
        systemInstruction = "You are NINJA X MD Custom Command Processor. Follow the user's directive format strictly."
    ),
    AI_HELP(
        id = "ai_help",
        title = "AI Help Assistant",
        category = "Command",
        description = "Helps you master NINJA X MD commands and tools.",
        supportsVision = false,
        systemInstruction = "You are NINJA X MD Help Guide. Explain how to use NINJA X MD commands (like .menu, .alive, .ping, .song, .yt, .ai), Gemini modes, and Media/File tools."
    )
}

data class ChatTurn(
    val role: String,
    val text: String
)

sealed interface AiStreamEvent {
    data object Loading : AiStreamEvent
    data class Chunk(val accumulatedText: String, val modelUsed: String) : AiStreamEvent
    data class Completed(val fullText: String, val modelUsed: String) : AiStreamEvent
    data class Error(val message: String) : AiStreamEvent
}

class GeminiAiService {

    companion object {
        val SUPPORTED_MODELS = listOf(
            "gemini-4-hydrogen",
            "gemini-3.5-flash-lite",
            "gemini-3.8-flash"
        )
    }

    private fun thinkingLevelFor(modelName: String): ThinkingLevel {
        return when (modelName) {
            "gemini-3.5-flash-lite" -> ThinkingLevel.MINIMAL
            // gemini-4-hydrogen and gemini-3.8-flash reject MINIMAL with HTTP 400; LOW is required.
            else -> ThinkingLevel.LOW
        }
    }

    private fun buildModel(modelName: String, systemInstructionText: String): GenerativeModel {
        val level = thinkingLevelFor(modelName)
        return Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content { text(systemInstructionText) }
        )
    }

    private val defaultPrimaryModel by lazy {
        buildModel("gemini-4-hydrogen", AiMode.CHAT.systemInstruction)
    }

    private val defaultFallbackModel by lazy {
        buildModel("gemini-3.5-flash-lite", AiMode.CHAT.systemInstruction)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel, String) -> T,
        primaryName: String,
        fallbackName: String
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary, primaryName) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model ($primaryName) timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back to $fallbackName", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model ($primaryName) hit transient error; falling back to $fallbackName", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback, fallbackName) }
    }

    fun streamChat(
        mode: AiMode,
        selectedModelName: String,
        history: List<ChatTurn>,
        prompt: String,
        imageBitmap: Bitmap? = null
    ): Flow<AiStreamEvent> = flow {
        emit(AiStreamEvent.Loading)
        val primaryName = if (selectedModelName in SUPPORTED_MODELS) selectedModelName else "gemini-4-hydrogen"
        val fallbackName = "gemini-3.5-flash-lite"

        val primary = if (primaryName == "gemini-4-hydrogen" && mode == AiMode.CHAT) {
            defaultPrimaryModel
        } else {
            buildModel(primaryName, mode.systemInstruction)
        }
        val fallback = if (mode == AiMode.CHAT) {
            defaultFallbackModel
        } else {
            buildModel(fallbackName, mode.systemInstruction)
        }

        try {
            val (finalText, usedModel) = runWithFallback(
                primary = primary,
                fallback = fallback,
                primaryName = primaryName,
                fallbackName = fallbackName,
                block = { model, modelId ->
                    val buffer = StringBuilder()
                    if (imageBitmap != null) {
                        val safeBitmap = scaleBitmapUnderLimit(imageBitmap)
                        val inputContent = content {
                            image(safeBitmap)
                            text(prompt.ifBlank { "Analyze this image." })
                        }
                        model.generateContentStream(inputContent).collect { chunk ->
                            val delta = chunk.text
                            if (!delta.isNullOrEmpty()) {
                                buffer.append(delta)
                                emit(AiStreamEvent.Chunk(buffer.toString(), modelId))
                            }
                        }
                    } else {
                        val sdkHistory: List<Content> = history.takeLast(14).map { turn ->
                            content(turn.role) { text(turn.text) }
                        }
                        val chat = model.startChat(history = sdkHistory)
                        chat.sendMessageStream(prompt).collect { chunk ->
                            val delta = chunk.text
                            if (!delta.isNullOrEmpty()) {
                                buffer.append(delta)
                                emit(AiStreamEvent.Chunk(buffer.toString(), modelId))
                            }
                        }
                    }
                    buffer.toString() to modelId
                }
            )
            if (finalText.isNotBlank()) {
                emit(AiStreamEvent.Completed(finalText, usedModel))
            } else {
                emit(AiStreamEvent.Error("Gemini returned an empty response. Please try again."))
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI generation timed out after fallback attempt", e)
            emit(AiStreamEvent.Error("Request timed out after primary and fallback attempts. Check your network and try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Gemini AI call failed", e)
            emit(AiStreamEvent.Error(formatFriendlyAiError(e)))
        }
    }

    suspend fun generateOnce(
        mode: AiMode,
        selectedModelName: String,
        prompt: String
    ): Result<Pair<String, String>> {
        val primaryName = if (selectedModelName in SUPPORTED_MODELS) selectedModelName else "gemini-4-hydrogen"
        val fallbackName = "gemini-3.5-flash-lite"
        val primary = buildModel(primaryName, mode.systemInstruction)
        val fallback = buildModel(fallbackName, mode.systemInstruction)

        return try {
            val result = runWithFallback(
                primary = primary,
                fallback = fallback,
                primaryName = primaryName,
                fallbackName = fallbackName,
                block = { model, modelId ->
                    val response = model.generateContent(prompt)
                    val text = response.text.orEmpty()
                    if (text.isBlank()) throw IllegalStateException("Empty response from Gemini.")
                    text to modelId
                }
            )
            Result.success(result)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Single AI call timed out", e)
            Result.failure(Exception("AI request timed out. Please retry."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Single AI call failed", e)
            Result.failure(Exception(formatFriendlyAiError(e)))
        }
    }

    private fun scaleBitmapUnderLimit(bitmap: Bitmap): Bitmap {
        val maxDim = 1536
        val width = bitmap.width
        val height = bitmap.height
        if (width <= maxDim && height <= maxDim) return bitmap
        val ratio = minOf(maxDim.toFloat() / width, maxDim.toFloat() / height)
        val newW = (width * ratio).toInt().coerceAtLeast(1)
        val newH = (height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, newW, newH, true)
    }

    private fun formatFriendlyAiError(e: Exception): String {
        val msg = e.localizedMessage.orEmpty()
        return when {
            "app check" in msg.lowercase() || "403" in msg ->
                "Firebase App Check attestation error (403): $msg"
            "quota" in msg.lowercase() || "429" in msg ->
                "Gemini API quota or rate limit reached (429). Please wait briefly and try again."
            "400" in msg ->
                "Invalid Gemini request or unsupported model configuration: $msg"
            else -> msg.ifBlank { "Gemini AI request failed." }
        }
    }
}
