package com.shyakdas.gully.android

import android.app.Application
import com.google.android.gms.games.PlayGamesSdk

class GullyApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        if (BuildConfig.HAS_PLAY_GAMES) PlayGamesSdk.initialize(this)
    }
}
