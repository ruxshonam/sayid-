package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.model.CreativeMode
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

private const val TAG = "AiStudioEngine"
private const val IMAGE_TIMEOUT_MS = 60_000L
private const val PRIMARY_TEXT_TIMEOUT_MS = 25_000L
private const val FALLBACK_TEXT_TIMEOUT_MS = 35_000L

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

class AiStudioEngine {
    private val imageModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-nano-banana-2.1",
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
            }
        )
    }

    private val primaryPromptModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.LOW
                }
            }
        )
    }

    private val fallbackPromptModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            }
        )
    }

    private fun buildStudioPrompt(
        userPrompt: String,
        mode: CreativeMode,
        preserveFace: Boolean,
        hasInputImage: Boolean
    ): String {
        val parts = mutableListOf<String>()
        parts += "Creative Studio Style Directive: ${mode.promptDirective}"
        if (hasInputImage && preserveFace) {
            parts += "Identity Preservation Requirement: Strictly preserve the person's recognizable facial features, eyes, nose, mouth proportions, expression, and natural likeness from the source photo."
        }
        parts += "User Transformation Instruction: ${userPrompt.trim()}"
        parts += "Render at crisp, professional studio quality with cohesive lighting and zero artifacts or text watermarks."
        return parts.joinToString("\n")
    }

    suspend fun generateOrEditImage(
        inputBitmap: Bitmap?,
        userPrompt: String,
        mode: CreativeMode,
        preserveFace: Boolean
    ): Result<Bitmap> {
        return try {
            val fullPrompt = buildStudioPrompt(
                userPrompt = userPrompt,
                mode = mode,
                preserveFace = preserveFace,
                hasInputImage = inputBitmap != null
            )

            val resultBitmap = withTimeout(IMAGE_TIMEOUT_MS) {
                val response = if (inputBitmap != null) {
                    imageModel.generateContent(
                        content {
                            image(inputBitmap)
                            text(fullPrompt)
                        }
                    )
                } else {
                    imageModel.generateContent(fullPrompt)
                }
                response.candidates.firstOrNull()
                    ?.content?.parts?.filterIsInstance<ImagePart>()
                    ?.firstOrNull()
                    ?.image
            }

            if (resultBitmap != null) {
                Result.success(resultBitmap)
            } else {
                Result.failure(IllegalStateException("The AI model did not return an image. Please refine your prompt and try again."))
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Image generation timed out after ${IMAGE_TIMEOUT_MS}ms", e)
            Result.failure(IllegalStateException("AI generation timed out after 60 seconds. Please try again."))
        } catch (e: QuotaExceededException) {
            Log.e(TAG, "Image generation quota exceeded", e)
            Result.failure(IllegalStateException("Rate limit or quota exceeded. Please try again shortly."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Image generation failed", e)
            Result.failure(IllegalStateException(e.localizedMessage ?: "AI image generation failed."))
        }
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

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TEXT_TIMEOUT_MS) { block(primaryPromptModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary prompt model timed out; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary prompt model transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TEXT_TIMEOUT_MS) { block(fallbackPromptModel) }
    }

    suspend fun enhancePrompt(
        rawPrompt: String,
        mode: CreativeMode,
        languageCode: String
    ): Result<String> {
        return try {
            val langInstruction = when (languageCode) {
                "uz" -> "Write the enhanced prompt in natural Uzbek."
                "ru" -> "Write the enhanced prompt in natural Russian."
                else -> "Write the enhanced prompt in clear English."
            }
            val metaPrompt = """
                You are an expert AI photo studio prompt engineer.
                Refine and enrich the user's photo editing prompt for the "${mode.id}" mode so it specifies vivid lighting, style, composition, and details in 1-2 concise sentences (max 320 characters).
                $langInstruction
                Return ONLY the refined prompt text with no quotes or preamble.
                User prompt: "${rawPrompt.trim()}"
            """.trimIndent()

            val refined = runWithFallback { model ->
                val buffer = StringBuilder()
                model.generateContentStream(metaPrompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                    }
                }
                buffer.toString().trim()
            }

            if (refined.isNotBlank()) {
                Result.success(refined.take(900))
            } else {
                Result.failure(IllegalStateException("Could not enhance prompt."))
            }
        } catch (e: TimeoutCancellationException) {
            Result.failure(IllegalStateException("Prompt enhancement timed out."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Prompt enhancement failed", e)
            Result.failure(IllegalStateException(e.localizedMessage ?: "Prompt enhancement failed."))
        }
    }
}
