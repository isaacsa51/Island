package com.sameerasw.island.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.sameerasw.island.R
import com.sameerasw.island.data.IslandSettings
import com.sameerasw.island.utils.AccessibilityAccess
import com.sameerasw.island.utils.HapticUtil
import com.sameerasw.island.utils.NotificationAccess

private const val ACCESS_LOCAL_NETWORK = "android.permission.ACCESS_LOCAL_NETWORK"
private const val LOCAL_NETWORK_SDK = 37

private class SetupToggle(@StringRes val title: Int, val checked: Boolean, val onChange: (Boolean) -> Unit)

private class ContentFeature(
    @StringRes val title: Int,
    val isEnabled: IslandSettings.() -> Boolean,
    val setEnabled: IslandSettings.(Boolean) -> Unit,
    val permission: String? = null,
)

private val NOTIFICATION_FEATURES = listOf(
    ContentFeature(R.string.island_section_notifications, { isIslandShowNotificationsEnabled() }, { setIslandShowNotificationsEnabled(it) }),
    ContentFeature(R.string.notification_report_media, { isIslandShowMediaEnabled() }, { setIslandShowMediaEnabled(it) }),
    ContentFeature(R.string.island_show_calls_title, { isIslandShowCallsEnabled() }, { setIslandShowCallsEnabled(it) }),
    ContentFeature(R.string.island_show_timers_title, { isIslandShowTimersEnabled() }, { setIslandShowTimersEnabled(it) }),
    ContentFeature(R.string.island_show_navigation_title, { isIslandShowNavigationEnabled() }, { setIslandShowNavigationEnabled(it) }),
)

private val DEVICE_FEATURES = listOf(
    ContentFeature(R.string.setup_time_battery_title, { isIslandShowTimeBatteryEnabled() }, { setIslandShowTimeBatteryEnabled(it) }),
    ContentFeature(R.string.feat_flashlight_title, { isIslandShowFlashlightEnabled() }, { setIslandShowFlashlightEnabled(it) }),
    ContentFeature(
        R.string.perm_calendar_title,
        { isIslandShowCalendarEnabled() },
        { setIslandShowCalendarEnabled(it) },
        Manifest.permission.READ_CALENDAR,
    ),
    ContentFeature(R.string.island_show_alarm_title, { isIslandShowAlarmEnabled() }, { setIslandShowAlarmEnabled(it) }),
    ContentFeature(
        R.string.island_show_devices_title,
        { isIslandShowDevicesEnabled() },
        { setIslandShowDevicesEnabled(it) },
        Manifest.permission.BLUETOOTH_CONNECT.takeIf { Build.VERSION.SDK_INT >= Build.VERSION_CODES.S },
    ),
    ContentFeature(R.string.island_show_sound_mode_title, { isIslandShowSoundModeEnabled() }, { setIslandShowSoundModeEnabled(it) }),
    ContentFeature(R.string.island_show_network_title, { isIslandShowNetworkEnabled() }, { setIslandShowNetworkEnabled(it) }),
    ContentFeature(R.string.island_show_signal_title, { isIslandShowSignalEnabled() }, { setIslandShowSignalEnabled(it) }),
    ContentFeature(R.string.island_show_hotspot_title, { isIslandShowHotspotEnabled() }, { setIslandShowHotspotEnabled(it) }),
    ContentFeature(R.string.island_show_device_state_title, { isIslandShowDeviceStateEnabled() }, { setIslandShowDeviceStateEnabled(it) }),
    ContentFeature(
        R.string.island_show_starlink_title,
        { isIslandShowStarlinkEnabled() },
        { setIslandShowStarlinkEnabled(it) },
        ACCESS_LOCAL_NETWORK.takeIf { Build.VERSION.SDK_INT >= LOCAL_NETWORK_SDK },
    ),
)

@Composable
fun SetupScreen() {
    val context = LocalContext.current
    val view = LocalView.current
    val settings = remember { IslandSettings(context) }
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    var accessibilityGranted by remember { mutableStateOf(AccessibilityAccess.isGranted(context)) }
    var notificationsGranted by remember { mutableStateOf(NotificationAccess.isGranted(context)) }
    var enabled by remember { mutableStateOf(settings.isIslandEnabled()) }
    var brief by remember { mutableStateOf(settings.isIslandBriefEnabled()) }
    var showAccessibility by rememberSaveable { mutableStateOf(false) }
    var showNotifications by rememberSaveable { mutableStateOf(false) }
    var pendingFeature by rememberSaveable { mutableStateOf<Int?>(null) }
    val features = remember { mutableStateMapOf<Int, Boolean>() }

    fun hasPermission(feature: ContentFeature): Boolean =
        feature.permission == null || ContextCompat.checkSelfPermission(context, feature.permission) == PackageManager.PERMISSION_GRANTED

    fun reload() {
        accessibilityGranted = AccessibilityAccess.isGranted(context)
        notificationsGranted = NotificationAccess.isGranted(context)
        (NOTIFICATION_FEATURES + DEVICE_FEATURES).forEach { features[it.title] = it.isEnabled(settings) && hasPermission(it) }
    }

    LifecycleResumeEffect(Unit) {
        reload()
        onPauseOrDispose {}
    }

    // A feature that is already on needs an off and on again for its plugin to notice the new permission
    fun turnOn(feature: ContentFeature) {
        if (feature.isEnabled(settings)) feature.setEnabled(settings, false)
        feature.setEnabled(settings, true)
        features[feature.title] = true
    }

    val permissionRequest = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val feature = DEVICE_FEATURES.firstOrNull { it.title == pendingFeature }
        pendingFeature = null
        if (granted && feature != null) turnOn(feature)
    }

    fun enable() {
        if (!settings.contains(IslandSettings.KEY_ISLAND_SHOW_TIME_BATTERY)) settings.setIslandShowTimeBatteryEnabled(true)
        if (!settings.contains(IslandSettings.KEY_ISLAND_BRIEF_ENABLED)) {
            settings.setIslandBriefEnabled(true)
            brief = true
        }
        settings.setIslandEnabled(true)
        enabled = true
        reload()
    }

    fun toggleOf(feature: ContentFeature) = SetupToggle(feature.title, features[feature.title] == true) { on ->
        when {
            !on -> {
                feature.setEnabled(settings, false)
                features[feature.title] = false
            }
            hasPermission(feature) -> turnOn(feature)
            else -> {
                pendingFeature = feature.title
                feature.permission?.let(permissionRequest::launch)
            }
        }
    }

    val groups = listOf(
        listOf(
            SetupToggle(R.string.island_enable_title, enabled && accessibilityGranted) { on ->
                when {
                    !on -> {
                        settings.setIslandEnabled(false)
                        enabled = false
                    }
                    accessibilityGranted -> enable()
                    else -> showAccessibility = true
                }
            },
            SetupToggle(R.string.setup_notification_access_title, notificationsGranted) { on ->
                if (on) showNotifications = true else NotificationAccess.openSettings(context)
            },
            SetupToggle(R.string.island_brief_title, brief) {
                settings.setIslandBriefEnabled(it)
                brief = it
            },
        ),
        if (notificationsGranted) NOTIFICATION_FEATURES.map(::toggleOf) else emptyList(),
        DEVICE_FEATURES.map(::toggleOf),
    ).filter { it.isNotEmpty() }

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LargeFlexibleTopAppBar(
                title = { Text(stringResource(R.string.app_name)) },
                scrollBehavior = scrollBehavior,
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            groups.forEach { toggles ->
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    toggles.forEachIndexed { index, toggle ->
                        ToggleRow(toggle, segmentShape(index, toggles.size)) {
                            HapticUtil.performUIHaptic(view)
                            toggle.onChange(it)
                        }
                    }
                }
            }
        }
    }

    if (showAccessibility) {
        DisclosureDialog(
            title = R.string.perm_accessibility_title,
            text = R.string.setup_accessibility_disclosure,
            onDismiss = { showAccessibility = false },
            onContinue = {
                enable()
                AccessibilityAccess.openSettings(context)
            },
        )
    }
    if (showNotifications) {
        DisclosureDialog(
            title = R.string.setup_notification_access_title,
            text = R.string.setup_notification_disclosure,
            onDismiss = { showNotifications = false },
            onContinue = { NotificationAccess.openSettings(context) },
        )
    }
}

@Composable
private fun DisclosureDialog(@StringRes title: Int, @StringRes text: Int, onDismiss: () -> Unit, onContinue: () -> Unit) {
    val view = LocalView.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(title)) },
        text = { Text(stringResource(text)) },
        confirmButton = {
            Button(
                onClick = {
                    HapticUtil.performUIHaptic(view)
                    onDismiss()
                    onContinue()
                },
            ) { Text(stringResource(R.string.action_continue)) }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    HapticUtil.performUIHaptic(view)
                    onDismiss()
                },
            ) { Text(stringResource(R.string.mode_confirm_decline)) }
        },
    )
}

@Composable
private fun ToggleRow(toggle: SetupToggle, shape: Shape, onChange: (Boolean) -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .toggleable(value = toggle.checked, role = Role.Switch, onValueChange = onChange),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = 64.dp)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(toggle.title),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f),
            )
            Switch(checked = toggle.checked, onCheckedChange = null)
        }
    }
}

private fun segmentShape(index: Int, count: Int): Shape {
    val top = if (index == 0) 24.dp else 4.dp
    val bottom = if (index == count - 1) 24.dp else 4.dp
    return RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom)
}
