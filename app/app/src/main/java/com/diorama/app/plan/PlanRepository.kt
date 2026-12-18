package com.diorama.app.plan

import com.diorama.app.scene.ScenePlan
import com.diorama.app.scene.ScenePlanParser
import com.diorama.app.scene.ScenePlanResult
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject

/** Where an answered plan came from. */
enum class PlanOrigin {
    /** Written live by Claude through the proxy. */
    LIVE,
    /** Bundled example plan: no proxy configured. */
    OFFLINE_NO_PROXY,
    /** Bundled example plan: the proxy was configured but failed or returned an invalid plan. */
    OFFLINE_PROXY_FAILED,
    /** A curated, voiced documentary tour the question named (used even when a proxy is configured). */
    CURATED,
}

data class PlanAnswer(val plan: ScenePlan, val origin: PlanOrigin, val bundled: BundledPlan?)

/**
 * Answers a question with a scene plan. With a proxy URL, the question is POSTed to the proxy and the
 * returned plan is validated; on any error (or without a proxy) the best-matching bundled plan is used.
 *
 * Blocking: call from a background dispatcher. [fetch] and [readAsset] are injectable for tests.
 */
class PlanRepository(
    private val proxyUrl: String,
    private val readAsset: (String) -> String,
    private val fetch: (url: String, question: String) -> String = ::postQuestion,
    private val log: (String) -> Unit = {},
) {
    fun answer(question: String): PlanAnswer {
        PlanMatcher.curatedMatch(question)?.let { return PlanAnswer(loadBundled(it), PlanOrigin.CURATED, it) }
        if (proxyUrl.isNotBlank()) {
            try {
                when (val result = ScenePlanParser.parse(fetch(proxyUrl, question))) {
                    is ScenePlanResult.Valid -> return PlanAnswer(result.plan, PlanOrigin.LIVE, null)
                    is ScenePlanResult.Invalid -> log("Proxy plan invalid: ${result.errors.take(5)}")
                }
            } catch (e: Exception) {
                log("Proxy failed: ${e.javaClass.simpleName}: ${e.message}")
            }
        }
        val origin = if (proxyUrl.isBlank()) PlanOrigin.OFFLINE_NO_PROXY else PlanOrigin.OFFLINE_PROXY_FAILED
        val match = PlanMatcher.bestMatch(question)
        return PlanAnswer(loadBundled(match), origin, match)
    }

    /** Loads a bundled plan; falls back to the default plan if it is unreadable or invalid. */
    fun loadBundled(plan: BundledPlan): ScenePlan {
        val result = try {
            ScenePlanParser.parse(readAsset(plan.asset))
        } catch (e: IOException) {
            ScenePlanResult.Invalid(listOf("Could not read ${plan.asset}: ${e.message}"))
        }
        return when (result) {
            is ScenePlanResult.Valid -> result.plan
            is ScenePlanResult.Invalid -> {
                check(plan != BundledPlans.DEFAULT) { "Default plan is invalid: ${result.errors}" }
                log("Bundled plan ${plan.asset} invalid: ${result.errors}")
                loadBundled(BundledPlans.DEFAULT)
            }
        }
    }

    companion object {
        private const val CONNECT_TIMEOUT_MS = 10_000
        /** Claude may take a while to write a full plan. */
        private const val READ_TIMEOUT_MS = 180_000
        private const val MAX_RESPONSE_CHARS = 200_000

        /** POSTs `{"question": ...}` as JSON and returns the response body. Throws on HTTP errors. */
        fun postQuestion(url: String, question: String): String {
            val body = Json.encodeToString(
                kotlinx.serialization.json.JsonObject.serializer(),
                buildJsonObject { put("question", JsonPrimitive(question)) },
            )
            val connection = URL(url).openConnection() as HttpURLConnection
            try {
                connection.requestMethod = "POST"
                connection.connectTimeout = CONNECT_TIMEOUT_MS
                connection.readTimeout = READ_TIMEOUT_MS
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
                val code = connection.responseCode
                if (code !in 200..299) throw IOException("Proxy returned HTTP $code")
                val text = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                if (text.length > MAX_RESPONSE_CHARS) throw IOException("Proxy response too large")
                return text
            } finally {
                connection.disconnect()
            }
        }
    }
}
