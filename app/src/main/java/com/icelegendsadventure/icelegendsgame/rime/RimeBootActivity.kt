package com.icelegendsadventure.icelegendsgame.rime

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.WindowManager
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import com.icelegendsadventure.icelegendsgame.BuildConfig
import com.icelegendsadventure.icelegendsgame.IceLegendsApp
import com.icelegendsadventure.icelegendsgame.MainActivity
import com.icelegendsadventure.icelegendsgame.rime.core.RimeLane
import com.icelegendsadventure.icelegendsgame.rime.core.RimeMark
import com.icelegendsadventure.icelegendsgame.rime.core.RimeReply
import com.icelegendsadventure.icelegendsgame.rime.face.RimeLoadFace
import com.icelegendsadventure.icelegendsgame.rime.lock.RimeHref
import com.icelegendsadventure.icelegendsgame.rime.wire.RimeAf
import com.icelegendsadventure.icelegendsgame.rime.wire.RimePayload
import com.icelegendsadventure.icelegendsgame.rime.wire.RimePing
import com.icelegendsadventure.icelegendsgame.rime.wire.RimePost
import com.icelegendsadventure.icelegendsgame.rime.wire.RimeReach
import com.icelegendsadventure.icelegendsgame.rime.wire.RimeRelay
import com.icelegendsadventure.icelegendsgame.rime.wire.RimeVault
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

class RimeBootActivity : ComponentActivity() {

    private lateinit var vault: RimeVault
    private lateinit var link: RimeReach
    private lateinit var gate: RimePost
    private lateinit var loadView: RimeLoadFace

    private val tracker: RimeAf
        get() = (application as IceLegendsApp).trail

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        hideSystemBars()

        vault = RimeVault(this)
        link = RimeReach(this)
        gate = RimePost()
        RimePing.ensureChannel(this)

        val lane = vault.readLane()
        val pushUrl = RimePing.extractUrl(intent)

        // Capture OneLink / deep-link params from the launch intent itself,
        // so pid/c/af_sub*/deep_link_* reach the config even if UDL is silent.
        if (lane != RimeLane.Native) tracker.noteLaunchIntent(intent)

        if (pushUrl != null && lane == RimeLane.Web && RimeRelay.offer(pushUrl)) {
            info("warm push handed to live shell")
            finish()
            return
        }

        if (lane == RimeLane.Pending && pushUrl == null && !link.hasAnyAdapter()) {
            info("first run offline, still screen first frame")
            startActivity(Intent(this, RimeStillActivity::class.java))
            finish()
            return
        }

        if (pushUrl != null && lane != RimeLane.Native) vault.stashPushLink(pushUrl)

        loadView = RimeLoadFace(this)
        setContentView(loadView)
        lifecycleScope.launch { route(lane) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (vault.readLane() != RimeLane.Native) tracker.noteLaunchIntent(intent)
        val pushUrl = RimePing.extractUrl(intent) ?: return
        when (vault.readLane()) {
            RimeLane.Native -> info("push tap while native, game stays")
            RimeLane.Web -> {
                if (RimeRelay.offer(pushUrl)) finish()
                else openShell(pushUrl)
            }
            RimeLane.Pending -> vault.stashPushLink(pushUrl)
        }
    }

    private suspend fun route(lane: RimeLane) {
        if (lane == RimeLane.Native) {
            openGame()
            return
        }
        loadView.progress = 0.16f
        if (!awaitConnection(lane)) return
        when (lane) {
            RimeLane.Web -> resolveReturning()
            else -> resolveFirstLaunch()
        }
    }

    private suspend fun awaitConnection(lane: RimeLane): Boolean {
        if (link.hasAnyAdapter()) return true
        val arrived = withTimeoutOrNull(RimeMark.CONNECT_GRACE_MS) {
            link.statusStream().first { it == RimeReach.Status.Online }
        } != null
        if (arrived) return true
        val resume = if (lane == RimeLane.Web && vault.hasUsableLink()) {
            vault.readCachedLink()
        } else {
            null
        }
        startActivity(
            Intent(this, RimeStillActivity::class.java).apply {
                if (!resume.isNullOrEmpty()) putExtra(RimeStillActivity.EXTRA_RESUME_URL, resume)
            },
        )
        finish()
        return false
    }

    private suspend fun resolveFirstLaunch() {
        tracker.ignite(this)
        tracker.relayIntent(this, intent)
        tracker.retrace(this)
        loadView.progress = 0.38f
        val reply = askBackend(firstLaunch = true)
        loadView.progress = 0.94f
        if (reply.allowed && reply.hasLink) {
            commitWeb(reply)
            loadView.progress = 1f
            delay(160)
            openShell(reply.link)
            return
        }
        when {
            !reply.answered -> info("endpoint unreachable, game for now, lane left open")
            !tracker.hasAttributionData() -> info("empty attribution, game for now, lane left open")
            else -> {
                vault.writeLane(RimeLane.Native)
                info("backend ruled native (${reply.note})")
            }
        }
        loadView.progress = 1f
        delay(160)
        openGame()
    }

    private suspend fun resolveReturning() {
        val pushed = RimeHref.pick(vault.takePushLink())
        if (pushed != null) {
            loadView.progress = 1f
            delay(120)
            openShell(pushed)
            return
        }
        tracker.ignite(this)
        tracker.relayIntent(this, intent)
        tracker.retrace(this)
        loadView.progress = 0.48f
        val reply = askBackend(firstLaunch = false)
        loadView.progress = 0.94f
        val cached = vault.readCachedLink()
        when {
            reply.allowed && reply.hasLink -> {
                commitWeb(reply)
                loadView.progress = 1f
                delay(160)
                openShell(reply.link)
            }
            !cached.isNullOrEmpty() -> {
                loadView.progress = 1f
                delay(160)
                openShell(cached)
            }
            else -> {
                startActivity(Intent(this, RimeStillActivity::class.java))
                finish()
            }
        }
    }

    private suspend fun askBackend(firstLaunch: Boolean): RimeReply {
        val body = withContext(Dispatchers.IO) {
            tracker.collectBody(firstLaunch).also { raw ->
                gate.decorate(raw, this@RimeBootActivity, tracker)
                tracker.rememberWire(raw)
            }
        }
        loadView.progress = if (firstLaunch) 0.72f else 0.78f
        return gate.query(body)
    }

    private fun commitWeb(reply: RimeReply) {
        vault.writeLane(RimeLane.Web)
        reply.link?.let(vault::writeCachedLink)
        vault.writeLinkTtl(reply.ttl ?: 0L)
    }

    private fun openShell(url: String?) {
        val raw = url ?: return openGame()
        val carried = RimePayload.carry(raw, tracker.lastBody)
        val probe = BuildConfig.RIME_PROBE_HREF
        val dest = if (BuildConfig.DEBUG && probe.isNotBlank() && !RimeHref.accepts(raw)) {
            RimePayload.carry(probe, tracker.lastBody)
        } else {
            carried
        }
        val target = RimeHref.pick(dest)
        if (target == null) {
            openGame()
            return
        }
        val next = if (vault.shouldOfferInvite(this)) {
            Intent(this, RimeAskActivity::class.java)
                .putExtra(RimeAskActivity.EXTRA_TARGET_URL, target)
        } else {
            Intent(this, RimePaneActivity::class.java)
                .putExtra(RimePaneActivity.EXTRA_TARGET_URL, target)
        }
        startActivity(next.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP))
        finish()
    }

    private fun openGame() {
        startActivity(
            Intent(this, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK or Intent.FLAG_ACTIVITY_NEW_TASK),
        )
        finish()
    }

    private fun hideSystemBars() {
        if (Build.VERSION.SDK_INT >= 28) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        window.setDecorFitsSystemWindows(false)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemBars()
    }

    private fun info(message: String) {
        if (BuildConfig.DEBUG) Log.i(TAG, message)
    }

    private companion object {
        const val TAG = "RimeBoot"
    }
}
