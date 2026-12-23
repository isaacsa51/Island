package com.sameerasw.island

import android.app.Application
import com.sameerasw.island.bridge.EssentialsBridge
import com.sameerasw.island.link.AppProcess
import com.sameerasw.island.link.IslandLink
import com.sameerasw.island.link.IslandLinkProvider
import com.sameerasw.island.ui.state.AppAppearance
import com.sameerasw.island.ui.state.MarqueeSpeed
import com.sameerasw.island.ui.theme.SystemFontState
import com.sameerasw.island.utils.CarConnectionMonitor
import com.sameerasw.island.utils.HapticUtil
import com.sameerasw.island.utils.OwnAppForeground

class IslandApp : Application() {
    override fun onCreate() {
        super.onCreate()
        if (AppProcess.isSettingsApp) IslandLink.start(this) else IslandLinkProvider.publishState(this)
        EssentialsBridge.init(this)
        OwnAppForeground.register(this)
        SystemFontState.init(this)
        MarqueeSpeed.init(this)
        AppAppearance.init(this)
        HapticUtil.initialize(this)
        if (!AppProcess.isSettingsApp) CarConnectionMonitor.initialize(this)
    }
}
