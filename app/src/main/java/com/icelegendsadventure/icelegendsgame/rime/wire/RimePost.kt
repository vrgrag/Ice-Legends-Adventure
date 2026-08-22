package com.icelegendsadventure.icelegendsgame.rime.wire

import android.content.Context
import android.util.Log
import com.icelegendsadventure.icelegendsgame.BuildConfig
import com.icelegendsadventure.icelegendsgame.rime.core.RimeMark
import com.icelegendsadventure.icelegendsgame.rime.core.RimeReply
import com.icelegendsadventure.icelegendsgame.rime.lock.RimeHref
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.Locale

internal class RimePost {

    suspend fun query(body: JSONObject): RimeReply = withContext(Dispatchers.IO) {
        val endpoint = RimeMark.configEndpoint
        if (endpoint.isEmpty()) return@withContext RimeReply.mute("no endpoint")
        val serialized = body.toString()
        debug { "request (${body.length()} fields): $serialized" }

        val request = Request.Builder()
            .url(endpoint)
            .header("Accept", "application/json")
            .header("Content-Type", "application/json")
            .post(serialized.toRequestBody(JSON))
            .build()

        val outcome = withTimeoutOrNull(RimeMark.GATE_TIMEOUT_MS) {
            runCatching {
                RimeChrome.http.newCall(request).execute().use { resp ->
                    val payload = resp.body?.string().orEmpty()
                    debug { "response ${resp.code}: $payload" }
                    interpret(resp.code, payload)
                }
            }.getOrElse { RimeReply.mute("io: ${it.message}") }
        }
        outcome ?: RimeReply.mute("timeout")
    }

    suspend fun decorate(
        body: JSONObject,
        ctx: Context,
        tracker: RimeAf,
        forcedToken: String? = null,
    ) {
        body.put("af_id", tracker.deviceId().orEmpty())
        body.put("bundle_id", RimeMark.PACKAGE_ID)
        body.put("os", "Android")
        body.put("store_id", RimeMark.PACKAGE_ID)
        body.put("locale", localeTag())

        val vault = RimeVault(ctx)
        val token = forcedToken?.takeIf { it.isNotEmpty() }
            ?: vault.readPushToken()
            ?: withTimeoutOrNull(RimeMark.TOKEN_WAIT_MS) { RimePing.fetchToken() }
                ?.also(vault::writePushToken)
        val project = RimeMark.messagingProject
        if (!token.isNullOrEmpty() && project.isNotEmpty()) {
            body.put("push_token", token)
            body.put("firebase_project_id", project)
        }
        RimePayload.stamp(body)
        tracker.remember(body)
    }

    /**
     * 404 / ok:false = real "no". Timeout / DNS / 403 / 5xx = silence.
     */
    private fun interpret(code: Int, payload: String): RimeReply {
        when (code) {
            404 -> return RimeReply.locked("http 404")
            in 200..299 -> Unit
            403, 408, 429 -> return RimeReply.mute("http $code")
            in 500..599 -> return RimeReply.mute("http $code")
            else -> return RimeReply.mute("http $code")
        }
        if (payload.isBlank()) return RimeReply.locked("empty body")
        val parsed = RimeReply.parse(payload)
        if (!parsed.allowed || !parsed.hasLink) {
            return RimeReply.locked(parsed.note ?: "ok=false")
        }
        if (!RimeHref.accepts(parsed.link)) {
            debug { "url rejected by href guard" }
            return RimeReply.mute("destination rejected")
        }
        return parsed
    }

    private fun localeTag(): String {
        val tag = Locale.getDefault().toLanguageTag()
        if (tag.isEmpty() || tag == "und") return "en"
        return tag.replace('-', '_')
    }

    private inline fun debug(message: () -> String) {
        if (BuildConfig.DEBUG) Log.d(TAG, message())
    }

    private companion object {
        val JSON = "application/json; charset=utf-8".toMediaType()
        const val TAG = "RimePost"
    }
}
