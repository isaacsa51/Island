package com.sameerasw.island

import android.app.Application
import com.sameerasw.island.bridge.EssentialsBridge
import com.sameerasw.island.ui.state.AppAppearance
import com.sameerasw.island.ui.state.MarqueeSpeed
import com.sameerasw.island.ui.theme.SystemFontState
import com.sameerasw.island.utils.CarConnectionMonitor
import com.sameerasw.island.utils.HapticUtil
import com.sameerasw.island.utils.OwnAppForeground

class IslandApp : Application() {
    override fun onCreate() {
        super.onCreate()
        EssentialsBridge.init(this)
        OwnAppForeground.register(this)
        SystemFontState.init(this)
        MarqueeSpeed.init(this)
        AppAppearance.init(this)
        HapticUtil.initialize(this)
        CarConnectionMonitor.initialize(this)
    }
}
