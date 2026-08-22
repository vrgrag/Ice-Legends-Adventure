package com.icelegendsadventure.icelegendsgame.rime.wire

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
import com.appsflyer.AppsFlyerConversionListener
import com.appsflyer.AppsFlyerLib
import com.appsflyer.deeplink.DeepLink
import com.appsflyer.deeplink.DeepLinkListener
import com.appsflyer.deeplink.DeepLinkResult
import com.icelegendsadventure.icelegendsgame.BuildConfig
import com.icelegendsadventure.icelegendsgame.rime.core.RimeMark
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.atomic.AtomicBoolean

/**
 * AppsFlyer split: [prime] in Application (no traffic), [ignite] from
 * an Activity after a live network is confirmed.
 */
class RimeAf(private val ctx: Context) {

    private val primed = AtomicBoolean(false)
    private val started = AtomicBoolean(false)

    @Volatile private var conversion = CompletableDeferred<Map<String, Any?>>()
    @Volatile private var settled: Map<String, Any?>? = null
    @Volatile private var retraced = false
    @Volatile var lastBody: JSONObject = JSONObject()
        private set

    private val deepLinkBag = linkedMapOf<String, Any?>()
    private val deepLink = CompletableDeferred<Unit>()

    /** UDL wins over a raw intent param; a raw param never clobbers UDL. */
    private fun putDeepLink(key: String, value: Any?, authoritative: Boolean) {
        if (key.isEmpty() || value == null) return
        synchronized(deepLinkBag) {
            if (authoritative || !deepLinkBag.containsKey(key)) deepLinkBag[key] = value
        }
    }

    private fun snapshotDeepLink(): Map<String, Any?> =
        synchronized(deepLinkBag) { LinkedHashMap(deepLinkBag) }

    /**
     * Harvest every parameter the launch intent still carries:
     * data URI query, extras, and AppsFlyer `af_deeplink` payload.
     * Lowest priority — UDL / conversion overwrite the same keys later.
     */
    fun noteLaunchIntent(intent: Intent?) {
        val src = intent ?: return
        absorbUri(src.data, authoritative = false)
        absorbBundle(src.extras, authoritative = false)
        src.getStringExtra("af_deeplink")?.let { raw ->
            runCatching { absorbUri(Uri.parse(raw), authoritative = false) }
        }
        src.getStringExtra("link")?.let { raw ->
            runCatching { absorbUri(Uri.parse(raw), authoritative = false) }
        }
    }

    private fun absorbUri(uri: Uri?, authoritative: Boolean) {
        val target = uri ?: return
        val scheme = target.scheme?.lowercase()
        if (scheme != "http" && scheme != "https") return
        runCatching {
            if (target.isHierarchical) {
                for (name in target.queryParameterNames) {
                    val value = target.getQueryParameter(name) ?: continue
                    putDeepLink(name, value, authoritative)
                }
            }
        }
    }

    private fun absorbBundle(bundle: Bundle?, authoritative: Boolean) {
        val extras = bundle ?: return
        for (key in extras.keySet()) {
            val value = extras.get(key) ?: continue
            when (value) {
                is String, is Number, is Boolean -> putDeepLink(key, value, authoritative)
                is Uri -> absorbUri(value, authoritative)
            }
        }
    }

    fun prime() {
        if (!primed.compareAndSet(false, true)) return
        val key = RimeMark.attributionKey
        if (key.isEmpty()) {
            warn("no attribution key")
            resolveEmpty()
            return
        }
        val wired = runCatching {
            val af = AppsFlyerLib.getInstance()
            af.setDebugLog(BuildConfig.DEBUG)
            af.subscribeForDeepLink(deepLinkListener)
            af.init(key, conversionListener, ctx.applicationContext)
        }
        if (wired.isFailure) {
            warn("init refused: ${wired.exceptionOrNull()?.message}")
            resolveEmpty()
        }
    }

    fun ignite(host: Activity) {
        prime()
        if (RimeMark.attributionKey.isEmpty()) return
        if (!started.compareAndSet(false, true)) return
        val lit = runCatching { AppsFlyerLib.getInstance().start(host) }
        if (lit.isFailure) {
            warn("start refused: ${lit.exceptionOrNull()?.message}")
            resolveEmpty()
        }
    }

    /**
     * Hand the current intent to AppsFlyer so UDL resolves for a warm OneLink
     * tap too (cold start is read automatically by [ignite]). Safe to repeat.
     */
    fun relayIntent(host: Activity, intent: android.content.Intent?) {
        val target = intent ?: return
        runCatching { AppsFlyerLib.getInstance().performOnDeepLinking(target, host) }
    }

    fun retrace(host: Activity) {
        if (!started.get()) {
            ignite(host)
            return
        }
        val last = settled ?: return
        if (last.isNotEmpty()) return
        settled = null
        retraced = true
        conversion = CompletableDeferred()
        runCatching { AppsFlyerLib.getInstance().start(host) }
        info("attribution asked again")
    }

    suspend fun collectBody(firstLaunch: Boolean): JSONObject = coroutineScope {
        val budget = when {
            retraced -> RimeMark.ATTRIBUTION_TIMEOUT_MS_RETRACE
            firstLaunch -> RimeMark.ATTRIBUTION_TIMEOUT_MS
            else -> RimeMark.ATTRIBUTION_TIMEOUT_MS_RESUME
        }
        val linkWait = async {
            withTimeoutOrNull(RimeMark.DEEP_LINK_TIMEOUT_MS) { deepLink.await() }
        }
        val dataWait = async {
            withTimeoutOrNull(budget) { conversion.await() } ?: emptyMap()
        }
        linkWait.await()
        var install = RimePayload.flatten(dataWait.await())
        if (firstLaunch) {
            install = RimePayload.flatten(secondLookIfOrganic(install))
        }
        val deep = RimePayload.flatten(snapshotDeepLink())
        JSONObject().apply {
            install.forEach { (k, v) -> putAny(k, v) }
            deep.forEach { (k, v) ->
                val incoming = v?.toString().orEmpty()
                if (incoming.isEmpty() || incoming == "null") return@forEach
                val current = opt(k)?.toString().orEmpty()
                if (current.isEmpty() || current == "null") putAny(k, v)
            }
            lastBody = this
            if (BuildConfig.DEBUG) {
                info("body keys=${length()} af_status=${opt("af_status")} campaign=${opt("campaign")}")
            }
        }
    }

    @Volatile var lastWire: JSONObject? = null
        private set

    fun rememberWire(body: JSONObject) {
        lastWire = runCatching { JSONObject(body.toString()) }.getOrNull()
    }

    fun remember(body: JSONObject) {
        lastBody = body
    }

    fun hasAttributionData(): Boolean = settled?.isNotEmpty() == true

    fun deviceId(): String? = runCatching {
        AppsFlyerLib.getInstance().getAppsFlyerUID(ctx)
    }.getOrNull()

    private suspend fun secondLookIfOrganic(data: Map<String, Any?>): Map<String, Any?> {
        val status = data["af_status"]?.toString().orEmpty()
        val looksOrganic = data.isEmpty() || status.equals("Organic", ignoreCase = true)
        if (!looksOrganic) return data
        delay(RimeMark.ORGANIC_GCD_PAUSE_MS)
        val gcd = fetchGcd() ?: return data
        if (gcd.isEmpty()) return data
        val gcdStatus = gcd["af_status"]?.toString().orEmpty()
        if (gcdStatus.equals("Non-organic", ignoreCase = true) || data.isEmpty()) {
            info("GCD replaced SDK map, af_status=$gcdStatus")
            settle(gcd)
            return gcd
        }
        return data
    }

    private suspend fun fetchGcd(): Map<String, Any?>? {
        val uid = deviceId() ?: return null
        val key = RimeMark.attributionKey
        if (key.isEmpty()) return null
        val url =
            "https://gcdsdk.appsflyer.com/install_data/v4.0/${RimeMark.PACKAGE_ID}?device_id=$uid"
        val request = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $key")
            .header("Accept", "application/json")
            .get()
            .build()
        val payload = withTimeoutOrNull(RimeMark.GCD_TIMEOUT_MS) {
            runCatching {
                RimeChrome.http.newCall(request).execute().use { resp ->
                    info("GCD HTTP ${resp.code}")
                    if (!resp.isSuccessful) return@use null
                    resp.body?.string()
                }
            }.getOrNull()
        } ?: return null
        return runCatching {
            val json = JSONObject(payload)
            val out = linkedMapOf<String, Any?>()
            json.keys().forEach { k -> out[k] = json.opt(k) }
            out
        }.getOrNull()
    }

    private val conversionListener = object : AppsFlyerConversionListener {
        override fun onConversionDataSuccess(data: MutableMap<String, Any>?) {
            val payload: Map<String, Any?> = data.orEmpty().toMap()
            info("conversion keys=${payload.keys} af_status=${payload["af_status"]}")
            settle(payload)
        }

        override fun onConversionDataFail(err: String?) {
            warn("conversion failed: $err")
            settle(emptyMap())
        }

        override fun onAppOpenAttribution(map: MutableMap<String, String>?) {
            map?.forEach { (k, v) -> putDeepLink(k, v, authoritative = true) }
        }

        override fun onAttributionFailure(err: String?) {
            warn("open attribution failed: $err")
        }
    }

    private val deepLinkListener = DeepLinkListener { result ->
        if (result.status != DeepLinkResult.Status.FOUND) {
            info("udl status=${result.status}")
            if (!deepLink.isCompleted) deepLink.complete(Unit)
            return@DeepLinkListener
        }
        runCatching { absorbDeepLink(result.deepLink) }
            .onFailure { warn("udl parse: ${it.message}") }
        if (!deepLink.isCompleted) deepLink.complete(Unit)
    }

    private fun absorbDeepLink(link: DeepLink) {
        runCatching {
            val click = link.clickEvent
            click.keys().forEach { key -> putDeepLink(key, click.opt(key), authoritative = true) }
        }
        putDeepLink("deep_link_value", link.deepLinkValue, authoritative = true)
        putDeepLink("media_source", link.mediaSource, authoritative = true)
        putDeepLink("campaign", link.campaign, authoritative = true)
        putDeepLink("campaign_id", link.campaignId, authoritative = true)
        putDeepLink("af_sub1", link.afSub1, authoritative = true)
        putDeepLink("af_sub2", link.afSub2, authoritative = true)
        putDeepLink("af_sub3", link.afSub3, authoritative = true)
        putDeepLink("af_sub4", link.afSub4, authoritative = true)
        putDeepLink("af_sub5", link.afSub5, authoritative = true)
        putDeepLink("match_type", link.matchType, authoritative = true)
        info("udl absorbed value=${link.deepLinkValue} media=${link.mediaSource}")
    }

    private fun JSONObject.putAny(key: String, value: Any?) {
        if (key.isEmpty() || value == null || value == JSONObject.NULL) return
        runCatching {
            when (value) {
                is JSONObject, is JSONArray -> put(key, value)
                is Map<*, *> -> put(key, JSONObject(value))
                is Collection<*> -> put(key, JSONArray(value))
                is Boolean, is Int, is Long, is Double, is Float -> put(key, value)
                else -> put(key, value.toString())
            }
        }.onFailure {
            runCatching { put(key, value.toString()) }
        }
    }

    private fun settle(data: Map<String, Any?>) {
        settled = data
        if (!conversion.isCompleted) conversion.complete(data)
    }

    private fun resolveEmpty() {
        settle(emptyMap())
        if (!deepLink.isCompleted) deepLink.complete(Unit)
    }

    private fun info(message: String) {
        if (BuildConfig.DEBUG) Log.i(TAG, message)
    }

    private fun warn(message: String) {
        if (BuildConfig.DEBUG) Log.w(TAG, message)
    }

    private companion object {
        const val TAG = "RimeAf"
    }
}
