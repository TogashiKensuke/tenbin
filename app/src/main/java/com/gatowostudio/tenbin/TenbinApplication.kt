package com.gatowostudio.tenbin

import android.app.Application
import com.gatowostudio.tenbin.di.AppContainer

class TenbinApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        // 注: MVP は完全オフライン。AdMob SDK / MobileAds.initialize() はここで呼ばない（公開判断時に追加）。
    }
}
