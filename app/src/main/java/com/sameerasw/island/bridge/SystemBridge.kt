package com.sameerasw.island.bridge

import com.sameerasw.island.utils.BluetoothBatteryUtils.BluetoothDeviceBattery

data class ActiveMode(val name: String?, val type: Int, val iconRes: Int?)

data class HotspotUsage(val clients: Int?, val bytes: Long?)

interface SystemBridge {
    val connected: Boolean
    val longPressLabel: String?

    // Labels of the actions Essentials runs for Duo, by gesture
    val duoActions: Map<String, String>

    fun supports(feature: String): Boolean
    fun openMediaOutput(): Boolean
    fun runLongPressAction()
    fun runDuoAction(gesture: String)
    fun reportDuo(running: Boolean)
    fun hideStatusBar(flags: Set<String>)
    fun suppressHeadsUp(suppressed: Boolean)
    fun setBrightness(value: Float): Boolean
    fun setRingerMode(mode: Int): Boolean
    fun isChargeLimited(): Boolean
    fun bluetoothBatteries(): List<BluetoothDeviceBattery>
    fun isAppFrozen(packageName: String): Boolean
    fun unfreezeApp(packageName: String): Boolean
    fun openAsBubble(packageName: String): Boolean
    fun activeMode(): ActiveMode?
    fun isHotspotEnabled(): Boolean
    fun hotspotUsage(): HotspotUsage?
    fun vpnOwnerPackage(): String?

    companion object {
        @Volatile
        var current: SystemBridge = NoBridge
    }
}

object NoBridge : SystemBridge {
    override val connected = false
    override val longPressLabel: String? = null
    override val duoActions: Map<String, String> = emptyMap()

    override fun supports(feature: String) = false
    override fun openMediaOutput() = false
    override fun runLongPressAction() = Unit
    override fun runDuoAction(gesture: String) = Unit
    override fun reportDuo(running: Boolean) = Unit
    override fun hideStatusBar(flags: Set<String>) = Unit
    override fun suppressHeadsUp(suppressed: Boolean) = Unit
    override fun setBrightness(value: Float) = false
    override fun setRingerMode(mode: Int) = false
    override fun isChargeLimited() = false
    override fun bluetoothBatteries(): List<BluetoothDeviceBattery> = emptyList()
    override fun isAppFrozen(packageName: String) = false
    override fun unfreezeApp(packageName: String) = false
    override fun openAsBubble(packageName: String) = false
    override fun activeMode(): ActiveMode? = null
    override fun isHotspotEnabled() = false
    override fun hotspotUsage(): HotspotUsage? = null
    override fun vpnOwnerPackage(): String? = null
}
