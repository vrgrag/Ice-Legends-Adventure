package com.icelegendsadventure.icelegendsgame.audio

import android.content.Context
import android.media.MediaPlayer

class Sfx(private val context: Context) {
    var enabled: Boolean = true
    private var player: MediaPlayer? = null

    fun click() = play("Button_Click_asset.mp3")
    fun primary() = play("Primary_Button_Click_asset.mp3")
    fun open() = play("Menu_Open_asset.mp3")
    fun close() = play("Menu_Close_asset.mp3")
    fun coin() = play("Coin_Collect_asset.mp3")
    fun reward() = play("Reward_Collect_asset.mp3")
    fun success() = play("Success_asset.mp3")
    fun error() = play("Error_asset.mp3")
    fun alert() = play("Notification_asset.mp3")
    fun unlock() = play("Unlock_asset.mp3")

    fun play(asset: String) {
        if (!enabled) return
        try {
            player?.release()
            val afd = context.assets.openFd(asset)
            player = MediaPlayer().apply {
                setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                afd.close()
                setOnCompletionListener { mp ->
                    mp.reset()
                    mp.release()
                    if (player === mp) player = null
                }
                prepare()
                start()
            }
        } catch (_: Exception) {
            // Keep the UI responsive if a device cannot decode an asset.
        }
    }

    fun release() {
        player?.release()
        player = null
    }
}
