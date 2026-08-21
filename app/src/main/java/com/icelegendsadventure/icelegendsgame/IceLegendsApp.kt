package com.icelegendsadventure.icelegendsgame

import android.app.Application

class IceLegendsApp : Application() {
    override fun onCreate() {
        super.onCreate()
        GameStore.get(this)
    }
}
