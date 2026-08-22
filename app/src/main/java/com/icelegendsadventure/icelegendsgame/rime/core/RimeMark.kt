package com.icelegendsadventure.icelegendsgame.rime.core

import com.icelegendsadventure.icelegendsgame.rime.mix.RimeVeil

internal object RimeMark {

    const val PACKAGE_ID: String = "com.icelegendsadventure.icelegendsgame"
    const val DISPLAY_NAME: String = "Ice Legends Adventure"

    val configEndpoint: String get() = RimeVeil.configEndpoint()
    val attributionKey: String get() = RimeVeil.attributionKey()
    val messagingProject: String get() = RimeVeil.messagingProject()

    const val ASK_COOLDOWN_SECONDS: Long = 3L * 24L * 60L * 60L

    const val REACH_PROBE_TIMEOUT_MS: Int = 2_180
    const val OFFLINE_DEBOUNCE_MS: Long = 870L
    const val CONNECT_GRACE_MS: Long = 2_640L

    const val ATTRIBUTION_TIMEOUT_MS: Long = 30_800L
    const val ATTRIBUTION_TIMEOUT_MS_RESUME: Long = 10_350L
    const val ATTRIBUTION_TIMEOUT_MS_RETRACE: Long = 8_050L
    const val DEEP_LINK_TIMEOUT_MS: Long = 4_920L
    const val GATE_TIMEOUT_MS: Long = 15_350L
    const val TOKEN_WAIT_MS: Long = 7_620L
    const val ORGANIC_GCD_PAUSE_MS: Long = 5_150L
    const val GCD_TIMEOUT_MS: Long = 8_050L

    const val HEARTBEAT_MS: Long = 6_180L
    const val COVER_MAX_MS: Long = 16_800L
    const val REDIRECT_RETRY_MAX: Int = 6
    const val RENDERER_RECOVERY_MAX: Int = 2
    const val FROST_DELAY_MS: Long = 910L
}
