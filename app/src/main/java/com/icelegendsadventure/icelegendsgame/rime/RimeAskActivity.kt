package com.icelegendsadventure.icelegendsgame.rime

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import com.icelegendsadventure.icelegendsgame.rime.face.RimeAskFace
import com.icelegendsadventure.icelegendsgame.rime.wire.RimeVault

class RimeAskActivity : ComponentActivity() {

    private lateinit var vault: RimeVault
    private var targetUrl: String? = null

    private val askOs = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            vault.markPushAllowed(true)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)
        ) {
            vault.markPushBlockedByOs()
        }
        proceed()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        hideSystemBars()
        vault = RimeVault(this)
        targetUrl = intent.getStringExtra(EXTRA_TARGET_URL)
        setContentView(
            RimeAskFace(
                this,
                onAccept = ::onAccept,
                onSkip = {
                    vault.armInviteCooldown()
                    proceed()
                },
            ),
        )
    }

    private fun onAccept() {
        vault.markPushAllowed(true)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            proceed()
            return
        }
        if (vault.osGranted()) {
            proceed()
            return
        }
        vault.markOsAsked()
        askOs.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    private fun proceed() {
        startActivity(
            Intent(this, RimePaneActivity::class.java)
                .putExtra(RimePaneActivity.EXTRA_TARGET_URL, targetUrl)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP),
        )
        finish()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemBars()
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

    companion object {
        const val EXTRA_TARGET_URL = "rime_ask_href"
    }
}
