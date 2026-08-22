package com.icelegendsadventure.icelegendsgame.rime.lock

import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject

/**
 * Accepts only http/https with a host. Host/path from the backend stay
 * as returned; click/attribution keys are appended when the URL does
 * not already carry them.
 */
internal object RimeHref {

    private val WEB = setOf("http", "https")
    private val SKIP = setOf(
        "push_token",
        "firebase_project_id",
        "ok",
        "url",
        "expires",
        "message",
    )

    fun accepts(raw: String?): Boolean {
        val candidate = raw?.trim().orEmpty()
        if (candidate.isEmpty()) return false
        val parsed = runCatching { Uri.parse(candidate) }.getOrNull() ?: return false
        val scheme = parsed.scheme?.lowercase() ?: return false
        if (scheme !in WEB) return false
        return !parsed.host.isNullOrBlank()
    }

    fun pick(raw: String?): String? {
        val candidate = raw?.trim()
        return if (accepts(candidate)) candidate else null
    }

    /**
     * Forwards conversion / UDL / OneLink keys onto [raw] as query.
     * Existing keys on the URL win. Host and path are not rewritten.
     */
    fun withClick(raw: String, extras: JSONObject?): String {
        if (extras == null || extras.length() == 0 || !accepts(raw)) return raw
        val parsed = runCatching { Uri.parse(raw) }.getOrNull() ?: return raw
        val builder = parsed.buildUpon().clearQuery()
        parsed.queryParameterNames.forEach { name ->
            parsed.getQueryParameters(name).forEach { value ->
                builder.appendQueryParameter(name, value)
            }
        }
        extras.keys().forEach { key ->
            if (key in SKIP) return@forEach
            if (!parsed.getQueryParameter(key).isNullOrEmpty()) return@forEach
            val value = extras.opt(key) ?: return@forEach
            if (value == JSONObject.NULL || value is JSONObject || value is JSONArray) return@forEach
            val text = value.toString()
            if (text.isEmpty() || text == "null") return@forEach
            builder.appendQueryParameter(key, text)
        }
        return builder.build().toString()
    }
}
