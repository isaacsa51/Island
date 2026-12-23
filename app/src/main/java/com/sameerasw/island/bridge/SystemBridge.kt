package com.sameerasw.island.bridge

import com.sameerasw.island.utils.BluetoothBatteryUtils.BluetoothDeviceBattery

interface SystemBridge {
    val connected: Boolean

    fun hideStatusBar(flags: Set<String>)
    fun suppressHeadsUp(suppressed: Boolean)
    fun setBrightness(value: Float): Boolean
    fun setRingerMode(mode: Int): Boolean
    fun isChargeLimited(): Boolean
    fun bluetoothBatteries(): List<BluetoothDeviceBattery>
    fun isAppFrozen(packageName: String): Boolean
    fun unfreezeApp(packageName: String): Boolean
    fun openAsBubble(packageName: String): Boolean

    companion object {
        @Volatile
        var current: SystemBridge = NoBridge
    }
}

object NoBridge : SystemBridge {
    override val connected = false

    override fun hideStatusBar(flags: Set<String>) = Unit
    override fun suppressHeadsUp(suppressed: Boolean) = Unit
    override fun setBrightness(value: Float) = false
    override fun setRingerMode(mode: Int) = false
    override fun isChargeLimited() = false
    override fun bluetoothBatteries(): List<BluetoothDeviceBattery> = emptyList()
    override fun isAppFrozen(packageName: String) = false
    override fun unfreezeApp(packageName: String) = false
    override fun openAsBubble(packageName: String) = false
}
