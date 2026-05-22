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
    get() = when (code.lowercase()) {
        "ar" -> "ar"
        "bg" -> "bg"
        "ca" -> "ca"
        "zh-hans" -> "zh-Hans"
        "zh-hant" -> "zh-Hant"
        "cs" -> "cs"
        "da" -> "da"
        "nl" -> "nl"
        "en" -> "en"
        "et" -> "et"
        "fi" -> "fi"
        "fr" -> "fr"
        "de" -> "de"
        "el" -> "el"
        "he" -> "he"
        "hi" -> "hi"
        "hu" -> "hu"
        "id" -> "id"
        "it" -> "it"
        "ja" -> "ja"
        "ko" -> "ko"
        "lv" -> "lv"
        "lt" -> "lt"
        "ms" -> "ms"
        "nb" -> "nb"
        "pl" -> "pl"
        "pt" -> "pt"
        "ro" -> "ro"
        "ru" -> "ru"
        "sk" -> "sk"
        "sl" -> "sl"
        "es" -> "es"
        "sv" -> "sv"
        "th" -> "th"
        "tr" -> "tr"
        "uk" -> "uk"
        "vi" -> "vi"
        else -> code
    }

private val AppLanguage.locale: String
    get() = when (code.lowercase()) {
        "ar" -> "ar-SA"
        "bg" -> "bg-BG"
        "ca" -> "ca-ES"
        "zh-hans" -> "zh-CN"
        "zh-hant" -> "zh-TW"
        "cs" -> "cs-CZ"
        "da" -> "da-DK"
        "nl" -> "nl-NL"
        "en" -> "en-US"
        "et" -> "et-EE"
        "fi" -> "fi-FI"
        "fr" -> "fr-FR"
        "de" -> "de-DE"
        "el" -> "el-GR"
        "he" -> "he-IL"
        "hi" -> "hi-IN"
        "hu" -> "hu-HU"
        "id" -> "id-ID"
        "it" -> "it-IT"
        "ja" -> "ja-JP"
        "ko" -> "ko-KR"
        "lv" -> "lv-LV"
        "lt" -> "lt-LT"
        "ms" -> "ms-MY"
        "nb" -> "nb-NO"
        "pl" -> "pl-PL"
        "pt" -> "pt-PT"
        "ro" -> "ro-RO"
        "ru" -> "ru-RU"
        "sk" -> "sk-SK"
        "sl" -> "sl-SI"
        "es" -> "es-ES"
        "sv" -> "sv-SE"
        "th" -> "th-TH"
        "tr" -> "tr-TR"
        "uk" -> "uk-UA"
        "vi" -> "vi-VN"
        else -> "en-US"
    }

private val AppLanguage.voiceName: String
    get() = when (code.lowercase()) {
        "ar" -> "ar-EG-SalmaNeural"
        "bg" -> "bg-BG-KalinaNeural"
        "ca" -> "ca-ES-JoanaNeural"
        "zh-hans" -> "zh-CN-XiaoxiaoNeural"
        "zh-hant" -> "zh-TW-HsiaoChenNeural"
        "cs" -> "cs-CZ-VlastaNeural"
        "da" -> "da-DK-ChristelNeural"
        "nl" -> "nl-NL-ColetteNeural"
        "en" -> "en-US-JennyNeural"
        "et" -> "et-EE-AnuNeural"
        "fi" -> "fi-FI-NooraNeural"
        "fr" -> "fr-FR-DeniseNeural"
        "de" -> "de-DE-KatjaNeural"
        "el" -> "el-GR-AthinaNeural"
        "he" -> "he-IL-HilaNeural"
        "hi" -> "hi-IN-SwaraNeural"
        "hu" -> "hu-HU-NoemiNeural"
        "id" -> "id-ID-GadisNeural"
        "it" -> "it-IT-ElsaNeural"
        "ja" -> "ja-JP-NanamiNeural"
        "ko" -> "ko-KR-SunHiNeural"
        "lv" -> "lv-LV-EveritaNeural"
        "lt" -> "lt-LT-OnaNeural"
        "ms" -> "ms-MY-YasminNeural"
        "nb" -> "nb-NO-PernilleNeural"
        "pl" -> "pl-PL-ZofiaNeural"
        "pt" -> "pt-PT-RaquelNeural"
        "ro" -> "ro-RO-AlinaNeural"
        "ru" -> "ru-RU-DariyaNeural"
        "sk" -> "sk-SK-ViktoriaNeural"
        "sl" -> "sl-SI-PetraNeural"
        "es" -> "es-ES-ElviraNeural"
        "sv" -> "sv-SE-SofieNeural"
        "th" -> "th-TH-PremwadeeNeural"
        "tr" -> "tr-TR-EmelNeural"
        "uk" -> "uk-UA-PolinaNeural"
        "vi" -> "vi-VN-HoaiMyNeural"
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
