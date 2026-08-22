package com.icelegendsadventure.icelegendsgame.rime.wire

import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder

/**
 * Flattens AppsFlyer values and fills the `sub_id_*` / `extra_param_*`
 * ladder the backend echoes onto the WebView URL. Matches the QA overlay
 * on web.team-s.club (sub_id_1..11, extra_param_2..8).
 */
internal object RimePayload {

    private val SKIP_QUERY = setOf(
        "push_token",
        "firebase_project_id",
        "extra_param_7",
    )

    fun flatten(raw: Map<String, Any?>): Map<String, Any?> {
        val out = linkedMapOf<String, Any?>()
        raw.forEach { (key, value) ->
            val scalar = asScalar(value) ?: return@forEach
            out[key] = scalar
        }
        return out
    }

    fun stamp(body: JSONObject) {
        alias(body, "pid", "media_source")
        alias(body, "c", "campaign")
        alias(body, "af_c_id", "campaign_id")
        unpackDeepLinkValue(body)
        fillSubIds(body)
        fillExtras(body)
    }

    /**
     * If the destination already has sub/extra query — leave it alone
     * (backend echo). Otherwise stamp our ladder so the overlay is not empty.
     */
    fun carry(url: String, body: JSONObject): String {
        val parsed = runCatching { Uri.parse(url) }.getOrNull() ?: return url
        if (!parsed.getQueryParameter("sub_id_1").isNullOrEmpty() ||
            !parsed.getQueryParameter("extra_param_2").isNullOrEmpty()
        ) {
            return url
        }
        val builder = parsed.buildUpon().clearQuery()
        parsed.queryParameterNames.forEach { name ->
            parsed.getQueryParameters(name).forEach { value ->
                builder.appendQueryParameter(name, value)
            }
        }
        for (i in 1..11) copyQuery(builder, body, "sub_id_$i")
        for (i in 2..8) copyQuery(builder, body, "extra_param_$i")
        return builder.build().toString()
    }

    private fun copyQuery(builder: Uri.Builder, body: JSONObject, key: String) {
        val value = body.opt(key) ?: return
        val text = asScalar(value)?.toString() ?: return
        if (text.isEmpty()) return
        builder.appendQueryParameter(key, text)
    }

    private fun alias(body: JSONObject, from: String, to: String) {
        if (body.has(to) && !body.optString(to).isNullOrEmpty()) return
        val value = body.opt(from) ?: return
        val text = asScalar(value)?.toString() ?: return
        if (text.isNotEmpty()) body.put(to, text)
    }

    private fun unpackDeepLinkValue(body: JSONObject) {
        val raw = body.optString("deep_link_value")
        if (raw.isEmpty() || !raw.contains('=')) return
        for (pair in raw.split('&')) {
            val eq = pair.indexOf('=')
            if (eq <= 0) continue
            val key = runCatching { Uri.decode(pair.substring(0, eq)) }.getOrNull() ?: continue
            val value = runCatching { Uri.decode(pair.substring(eq + 1)) }.getOrNull() ?: continue
            if (key.isEmpty() || value.isEmpty()) continue
            if (!body.optString(key).isNullOrEmpty()) continue
            body.put(key, value)
        }
    }

    private fun fillSubIds(body: JSONObject) {
        val campaign = body.optString("campaign").ifEmpty { body.optString("c") }
        val tokens = campaign.substringBefore('#').trim().split('_').filter { it.isNotEmpty() }

        for (i in 1..11) {
            val slot = "sub_id_$i"
            if (nonEmpty(body.opt(slot))) continue

            val picked = when {
                i <= 5 && nonEmpty(body.opt("af_sub$i")) -> body.opt("af_sub$i")
                i <= 10 && nonEmpty(body.opt("deep_link_sub$i")) -> body.opt("deep_link_sub$i")
                i == 1 && tokens.isNotEmpty() -> tokens.last().substringBefore(' ').trim()
                i == 2 && tokens.size >= 2 -> tokens[1]
                i == 3 && nonEmpty(body.opt("af_adset")) -> body.opt("af_adset")
                i == 3 && nonEmpty(body.opt("adset")) -> body.opt("adset")
                i == 4 && nonEmpty(body.opt("campaign_id")) -> body.opt("campaign_id")
                i == 4 && nonEmpty(body.opt("af_c_id")) -> body.opt("af_c_id")
                i == 5 -> body.opt("bundle_id")
                i == 7 -> body.opt("push_token")
                i == 10 -> body.opt("af_id")
                i == 11 -> body.opt("media_source") ?: body.opt("pid")
                else -> null
            }
            if (nonEmpty(picked)) body.put(slot, asScalar(picked))
        }
    }

    private fun fillExtras(body: JSONObject) {
        putIfEmpty(body, "extra_param_2", body.opt("af_sub1"))
        putIfEmpty(body, "extra_param_3", body.opt("af_sub2"))
        putIfEmpty(body, "extra_param_4", body.opt("af_sub3"))
        putIfEmpty(body, "extra_param_5", body.opt("af_sub4"))
        putIfEmpty(body, "extra_param_6", body.opt("af_sub5"))
        putIfEmpty(body, "extra_param_8", body.opt("campaign") ?: body.opt("c"))
        if (!nonEmpty(body.opt("extra_param_7"))) {
            body.put("extra_param_7", packQuery(body))
        }
    }

    private fun packQuery(body: JSONObject): String {
        val parts = ArrayList<String>()
        val names = body.keys().asSequence().toList().sorted()
        for (key in names) {
            if (key in SKIP_QUERY || key.startsWith("sub_id_") || key.startsWith("extra_param_")) continue
            val value = asScalar(body.opt(key))?.toString() ?: continue
            if (value.isEmpty()) continue
            parts += "${enc(key)}=${enc(value)}"
        }
        return parts.joinToString("&")
    }

    private fun putIfEmpty(body: JSONObject, key: String, value: Any?) {
        if (nonEmpty(body.opt(key))) return
        val scalar = asScalar(value) ?: return
        if (scalar.toString().isNotEmpty()) body.put(key, scalar)
    }

    private fun asScalar(value: Any?): Any? = when (value) {
        null, JSONObject.NULL -> null
        is String -> value
        is Number, is Boolean -> value
        is JSONArray -> {
            if (value.length() == 0) null
            else if (value.length() == 1) asScalar(value.opt(0))
            else (0 until value.length()).mapNotNull { asScalar(value.opt(it))?.toString() }
                .filter { it.isNotEmpty() }
                .joinToString(",")
        }
        is Collection<*> -> {
            if (value.isEmpty()) null
            else if (value.size == 1) asScalar(value.first())
            else value.mapNotNull { asScalar(it)?.toString() }.filter { it.isNotEmpty() }.joinToString(",")
        }
        is JSONObject -> value.toString()
        else -> value.toString()
    }

    private fun nonEmpty(value: Any?): Boolean {
        val text = asScalar(value)?.toString() ?: return false
        return text.isNotEmpty() && text != "null"
    }

    private fun enc(raw: String): String =
        URLEncoder.encode(raw, "UTF-8").replace("+", "%20")
}
