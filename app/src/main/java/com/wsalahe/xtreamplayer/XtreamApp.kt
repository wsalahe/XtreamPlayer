package com.wsalahe.xtreamplayer

import android.app.Application
import com.wsalahe.xtreamplayer.data.Http
import com.wsalahe.xtreamplayer.data.ServerStore

class XtreamApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Http.initIdentity(ServerStore(this).deviceId())
    }
}
