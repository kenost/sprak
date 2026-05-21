package com.kenpat.sprak.data.service

import com.kenpat.sprak.data.config.AzureConfig
import com.kenpat.sprak.data.config.AzureConfigRepository
import com.kenpat.sprak.data.model.AppLanguage
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.UUID

class AzureRestConversationService(
    private val configRepository: AzureConfigRepository,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : AzureConversationService {
    override suspend fun translateText(request: TranslationRequest): TranslationResult = withContext(ioDispatcher) {
        val config = requireReadyConfig()
        val from = URLEncoder.encode(request.sourceLanguage.translatorLanguageCode, Charsets.UTF_8.name())
        val to = URLEncoder.encode(request.targetLanguage.translatorLanguageCode, Charsets.UTF_8.name())
        val url = URL(
            "https://api.cognitive.microsofttranslator.com/translate" +
                "?api-version=3.0&from=$from&to=$to"
        )
        val requestBody = "[{\"Text\":" + json.encodeToString(String.serializer(), request.sourceText) + "}]"
        val response = executeJsonPost(
            url = url,
            subscriptionKey = config.translatorKey,
            region = config.translatorRegion,
            contentType = "application/json; charset=UTF-8",
            accept = "application/json",
            requestBody = requestBody
        )

        val translatedText = json.parseToJsonElement(response)
            .jsonArray.firstOrNull()
            ?.jsonObject
            ?.get("translations")
            ?.jsonArray
            ?.firstOrNull()
            ?.jsonObject
            ?.get("text")
            ?.jsonPrimitive
            ?.content
            ?: throw IOException("Azure Translator response did not include translated text")

        TranslationResult(translatedText = translatedText)
    }

    override suspend fun synthesizeSpeech(text: String, language: AppLanguage): ByteArray = withContext(ioDispatcher) {
        val config = requireReadyConfig()
        val voice = language.voiceName
        val locale = language.locale
        val url = URL("https://${config.speechRegion}.tts.speech.microsoft.com/cognitiveservices/v1")
        val ssml = """
            <speak version="1.0" xml:lang="$locale">
                <voice name="$voice">${text.escapeForXml()}</voice>
            </speak>
        """.trimIndent()

        executeBinaryPost(
            url = url,
            subscriptionKey = config.speechKey,
            contentType = "application/ssml+xml",
            outputFormat = "audio-16khz-32kbitrate-mono-mp3",
            requestBody = ssml
        )
    }

    private fun requireReadyConfig(): AzureConfig {
        val config = configRepository.load()
        require(config.isReady()) { "Azure config is incomplete" }
        return config
    }

    private fun executeJsonPost(
        url: URL,
        subscriptionKey: String,
        region: String,
        contentType: String,
        accept: String,
        requestBody: String
    ): String {
        val connection = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            setRequestProperty("Content-Type", contentType)
            setRequestProperty("Accept", accept)
            setRequestProperty("Ocp-Apim-Subscription-Key", subscriptionKey)
            setRequestProperty("Ocp-Apim-Subscription-Region", region)
            setRequestProperty("X-ClientTraceId", UUID.randomUUID().toString())
        }

        connection.outputStream.use { it.write(requestBody.toByteArray(Charsets.UTF_8)) }
        return connection.readResponseText()
    }

    private fun executeBinaryPost(
        url: URL,
        subscriptionKey: String,
        contentType: String,
        outputFormat: String,
        requestBody: String
    ): ByteArray {
        val connection = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            setRequestProperty("Content-Type", contentType)
            setRequestProperty("X-Microsoft-OutputFormat", outputFormat)
            setRequestProperty("Ocp-Apim-Subscription-Key", subscriptionKey)
            setRequestProperty("User-Agent", "Sprak")
        }

        connection.outputStream.use { it.write(requestBody.toByteArray(Charsets.UTF_8)) }
        val responseCode = connection.responseCode
        if (responseCode !in 200..299) {
            throw IOException("Azure Speech TTS failed ($responseCode): ${connection.errorResponseText()}")
        }
        return connection.inputStream.use { it.readBytes() }
    }

    private fun HttpURLConnection.readResponseText(): String {
        val statusCode = responseCode
        val body = if (statusCode in 200..299) {
            inputStream.bufferedReader().use { it.readText() }
        } else {
            errorResponseText()
        }
        if (statusCode !in 200..299) {
            throw IOException("Azure Translator failed ($statusCode): $body")
        }
        return body
    }

    private fun HttpURLConnection.errorResponseText(): String {
        return errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
    }

    private companion object {
        val json = Json { ignoreUnknownKeys = true }
    }
}

private val AppLanguage.translatorLanguageCode: String
    get() = when (this) {
        AppLanguage.THAI -> "th"
        AppLanguage.ENGLISH -> "en"
        AppLanguage.FINNISH -> "fi"
        AppLanguage.SWEDISH -> "sv"
        else -> code
    }

private val AppLanguage.locale: String
    get() = when (this) {
        AppLanguage.THAI -> "th-TH"
        AppLanguage.ENGLISH -> "en-US"
        AppLanguage.FINNISH -> "fi-FI"
        AppLanguage.SWEDISH -> "sv-SE"
        else -> "en-US"
    }

private val AppLanguage.voiceName: String
    get() = when (this) {
        AppLanguage.THAI -> "th-TH-PremwadeeNeural"
        AppLanguage.ENGLISH -> "en-US-JennyNeural"
        AppLanguage.FINNISH -> "fi-FI-NooraNeural"
        AppLanguage.SWEDISH -> "sv-SE-SofieNeural"
        else -> "en-US-JennyNeural"
    }

private fun String.escapeForXml(): String {
    return this
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")
}
