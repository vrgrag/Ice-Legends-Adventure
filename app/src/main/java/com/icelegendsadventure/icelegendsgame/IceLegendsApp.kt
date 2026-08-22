package com.icelegendsadventure.icelegendsgame

import android.app.Application
import android.util.Log
import com.google.firebase.FirebaseApp
import com.icelegendsadventure.icelegendsgame.rime.wire.RimeAf

class IceLegendsApp : Application() {

    lateinit var trail: RimeAf
        private set

    override fun onCreate() {
        super.onCreate()
        GameStore.get(this)
        runCatching { FirebaseApp.initializeApp(this) }
            .onFailure { if (BuildConfig.DEBUG) Log.w("IceLegendsApp", "Firebase unavailable: ${it.message}") }
        trail = RimeAf(this)
        trail.prime()
    }
}
