package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.URLEncoder

class OutlineRequestException(
    message: String,
    val status: Int,
) : Exception(message)

object OutlineApiClient {
    private const val TIMEOUT_MS = 60_000
    private const val GEMINI_MODEL = "gemini-3.1-pro-preview"
    private const val OPENAI_MODEL = "gpt-5-mini"

    private const val OUTLINE_INSTRUCTIONS =
        "Produce recording outlines for Off Task Podcast, a three-host show about culture, relationships, current events, and strange stories. The voice is funny, candid, bold, and relatable. Give the three hosts room for different perspectives and natural detours. Use plain text with clear headings and bullet points, and keep the outline under 450 words."

    suspend fun requestScriptOutline(
        method: OutlineMethod,
        apiKey: String,
        prompt: String,
    ): String = withContext(Dispatchers.IO) {
        require(method == OutlineMethod.GEMINI || method == OutlineMethod.OPENAI) {
            "Unsupported outline provider: $method"
        }

        val label = method.label
        val endpoint = when (method) {
            OutlineMethod.GEMINI -> {
                val encodedModel = URLEncoder.encode(GEMINI_MODEL, "UTF-8")
                "https://generativelanguage.googleapis.com/v1beta/models/$encodedModel:generateContent"
            }
            OutlineMethod.OPENAI -> "https://api.openai.com/v1/responses"
            OutlineMethod.TEMPLATE -> error("Unreachable")
        }

        val payload = when (method) {
            OutlineMethod.GEMINI -> JSONObject().apply {
                put(
                    "systemInstruction",
                    JSONObject().put(
                        "parts",
                        JSONArray().put(JSONObject().put("text", OUTLINE_INSTRUCTIONS)),
                    ),
                )
                put(
                    "contents",
                    JSONArray().put(
                        JSONObject()
                            .put("role", "user")
                            .put("parts", JSONArray().put(JSONObject().put("text", prompt))),
                    ),
                )
            }
            OutlineMethod.OPENAI -> JSONObject().apply {
                put("model", OPENAI_MODEL)
                put("instructions", OUTLINE_INSTRUCTIONS)
                put("input", prompt)
                put("max_output_tokens", 3000)
                put("store", false)
            }
            OutlineMethod.TEMPLATE -> error("Unreachable")
        }

        var connection: HttpURLConnection? = null
        try {
            connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = TIMEOUT_MS
                readTimeout = TIMEOUT_MS
                instanceFollowRedirects = false
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                if (method == OutlineMethod.GEMINI) {
                    setRequestProperty("x-goog-api-key", apiKey)
                } else {
                    setRequestProperty("Authorization", "Bearer $apiKey")
                }
            }

            connection.outputStream.use { os ->
                os.write(payload.toString().toByteArray(Charsets.UTF_8))
            }

            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val bodyText = stream?.use { input ->
                BufferedReader(InputStreamReader(input, Charsets.UTF_8)).readText()
            }.orEmpty()

            if (status !in 200..299) {
                throw buildErrorForStatus(method, status, bodyText)
            }

            val json = JSONObject(bodyText)
            val outline = when (method) {
                OutlineMethod.GEMINI -> extractGeminiText(json)
                OutlineMethod.OPENAI -> extractOpenAiText(json)
                OutlineMethod.TEMPLATE -> ""
            }
            if (outline.isEmpty()) {
                throw OutlineRequestException("$label returned no complete outline. Please try again.", 502)
            }
            outline
        } catch (e: OutlineRequestException) {
            throw e
        } catch (_: SocketTimeoutException) {
            throw OutlineRequestException("$label took too long to respond. Please try again.", 504)
        } catch (_: Exception) {
            throw OutlineRequestException("Couldn't reach $label. Check your connection and try again.", 502)
        } finally {
            connection?.disconnect()
        }
    }

    private fun extractGeminiText(json: JSONObject): String {
        val candidates = json.optJSONArray("candidates") ?: return ""
        if (candidates.length() == 0) return ""
        val first = candidates.optJSONObject(0) ?: return ""
        val finishReason = first.optString("finishReason", "")
        if (finishReason.isNotEmpty() && finishReason != "STOP") return ""
        val parts = first.optJSONObject("content")?.optJSONArray("parts") ?: return ""
        val sb = StringBuilder()
        for (i in 0 until parts.length()) {
            val part = parts.optJSONObject(i) ?: continue
            if (!part.optBoolean("thought", false)) {
                sb.append(part.optString("text", ""))
            }
        }
        return sb.toString().trim()
    }

    private fun extractOpenAiText(json: JSONObject): String {
        if (json.optString("status", "") != "completed") return ""
        val output = json.optJSONArray("output") ?: return ""
        val chunks = mutableListOf<String>()
        for (i in 0 until output.length()) {
            val item = output.optJSONObject(i) ?: continue
            if (item.optString("type") != "message") continue
            val content = item.optJSONArray("content") ?: continue
            for (j in 0 until content.length()) {
                val part = content.optJSONObject(j) ?: continue
                if (part.optString("type") == "output_text") {
                    val text = part.optString("text", "")
                    if (text.isNotEmpty()) chunks += text
                }
            }
        }
        return chunks.joinToString("\n").trim()
    }

    private fun buildErrorForStatus(
        method: OutlineMethod,
        status: Int,
        bodyText: String,
    ): OutlineRequestException {
        val label = method.label
        val errorObj = runCatching { JSONObject(bodyText).optJSONObject("error") }.getOrNull()

        if (status == 401 || status == 403) {
            return OutlineRequestException(
                "$label denied the request. Check the API key and your project's model access.",
                403,
            )
        }
        if (status == 400 && method == OutlineMethod.GEMINI) {
            val details = errorObj?.optJSONArray("details")
            if (details != null) {
                for (i in 0 until details.length()) {
                    if (details.optJSONObject(i)?.optString("reason") == "API_KEY_INVALID") {
                        return OutlineRequestException(
                            "$label rejected the API key. Check the saved key and try again.",
                            403,
                        )
                    }
                }
            }
        }
        if (status == 429) {
            return OutlineRequestException(buildUsageLimitMessage(method, errorObj), 429)
        }
        if (status == 404) {
            return OutlineRequestException(
                "The configured $label model is unavailable to this API project.",
                502,
            )
        }
        return OutlineRequestException("$label couldn't generate an outline. Please try again.", 502)
    }

    private fun buildUsageLimitMessage(method: OutlineMethod, errorObj: JSONObject?): String {
        if (method == OutlineMethod.OPENAI) {
            val code = errorObj?.optString("code", "")
            val type = errorObj?.optString("type", "")
            return when {
                code == "insufficient_quota" || type == "insufficient_quota" ->
                    "This OpenAI API project has no available quota. Check its API usage and billing limits."
                code == "rate_limit_exceeded" ->
                    "OpenAI is limiting how quickly this project can send requests. Wait a bit before retrying."
                else ->
                    "OpenAI reached an API usage limit. Check your API project’s limits and usage."
            }
        }

        val details = errorObj?.optJSONArray("details")
        if (details != null) {
            for (i in 0 until details.length()) {
                val detail = details.optJSONObject(i) ?: continue
                if (detail.optString("@type") == "type.googleapis.com/google.rpc.QuotaFailure") {
                    val violations = detail.optJSONArray("violations") ?: continue
                    for (j in 0 until violations.length()) {
                        val quotaValue = violations.optJSONObject(j)?.opt("quotaValue")
                        if (quotaValue == 0 || quotaValue == "0") {
                            return "This Gemini API project has zero quota for this request. Check the model’s limits in Google AI Studio."
                        }
                    }
                }
            }
        }
        return "Gemini reached an API usage limit. Check your project’s quota and reset time in Google AI Studio."
    }
}
