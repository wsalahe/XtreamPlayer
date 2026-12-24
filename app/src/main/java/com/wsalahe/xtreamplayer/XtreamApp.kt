package com.wsalahe.xtreamplayer

import android.app.Application
import com.wsalahe.xtreamplayer.data.DiskCache
import com.wsalahe.xtreamplayer.ui.Images
import com.wsalahe.xtreamplayer.data.Http
import com.wsalahe.xtreamplayer.data.ServerStore

class XtreamApp : Application() {
    override fun onCreate() {
        super.onCreate()
        DiskCache.init(this)
        Images.init(this)
        Http.initIdentity(ServerStore(this).deviceId())
    }
}
