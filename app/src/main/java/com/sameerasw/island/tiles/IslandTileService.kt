package com.sameerasw.island.tiles

import com.sameerasw.island.R

class IslandTileService : SwitchTileService(R.string.island_title) {
    override var isOn: Boolean
        get() = settings.isIslandEnabled()
        set(value) = settings.setIslandEnabled(value)
}
