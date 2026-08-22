package com.icelegendsadventure.icelegendsgame.rime

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowInsets
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import com.icelegendsadventure.icelegendsgame.rime.face.RimeStillFace
import com.icelegendsadventure.icelegendsgame.rime.wire.RimePing
import com.icelegendsadventure.icelegendsgame.rime.wire.RimeReach
import com.icelegendsadventure.icelegendsgame.rime.wire.RimeVault
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

class RimeStillActivity : ComponentActivity() {

    private lateinit var link: RimeReach
    private lateinit var stillView: RimeStillFace
    private var resumeUrl: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        hideSystemBars()
        link = RimeReach(this)
        resumeUrl = intent.getStringExtra(EXTRA_RESUME_URL)
        stillView = RimeStillFace(this) {
            if (!stillView.busy) {
                stillView.busy = true
                lifecycleScope.launch {
                    if (!attemptResume()) stillView.busy = false
                }
            }
        }
        setContentView(stillView)
        lifecycleScope.launch {
            link.statusStream().collect { status ->
                if (status == RimeReach.Status.Online) attemptResume()
            }
        }
    }

    private suspend fun attemptResume(): Boolean {
        if (!link.isReachable()) return false
        withTimeoutOrNull(2_650L) { RimePing.fetchToken() }
            ?.also { RimeVault(this).writePushToken(it) }
        val saved = resumeUrl
        val next = if (!saved.isNullOrEmpty()) {
            Intent(this, RimePaneActivity::class.java)
                .putExtra(RimePaneActivity.EXTRA_TARGET_URL, saved)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
        } else {
            Intent(this, RimeBootActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        startActivity(next)
        finish()
        return true
    }

    private fun hideSystemBars() {
        if (Build.VERSION.SDK_INT >= 28) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        window.setDecorFitsSystemWindows(false)
        window.decorView.windowInsetsController?.hide(WindowInsets.Type.systemBars())
    }

    companion object {
        const val EXTRA_RESUME_URL = "rime_still_href"
    }
}
