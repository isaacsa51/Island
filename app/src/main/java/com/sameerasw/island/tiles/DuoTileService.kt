package com.sameerasw.island.tiles

import com.sameerasw.island.R

class DuoTileService : SwitchTileService(R.string.duo_title) {
    override var isOn: Boolean
        get() = settings.isDuoEnabled()
        set(value) = settings.setDuoEnabled(value)
}
