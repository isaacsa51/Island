package com.sameerasw.island.ui.screens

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
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.sameerasw.island.R
import com.sameerasw.island.data.IslandSettings
import com.sameerasw.island.utils.AccessibilityAccess
import com.sameerasw.island.utils.HapticUtil

private class SetupToggle(@StringRes val title: Int, val checked: Boolean, val onChange: (Boolean) -> Unit)

@Composable
fun SetupScreen() {
    val context = LocalContext.current
    val view = LocalView.current
    val settings = remember { IslandSettings(context) }
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    var granted by remember { mutableStateOf(AccessibilityAccess.isGranted(context)) }
    var enabled by remember { mutableStateOf(settings.isIslandEnabled()) }
    var timeBattery by remember { mutableStateOf(settings.isIslandShowTimeBatteryEnabled()) }
    var flashlight by remember { mutableStateOf(settings.isIslandShowFlashlightEnabled()) }
    var brief by remember { mutableStateOf(settings.isIslandBriefEnabled()) }
    var showDisclosure by rememberSaveable { mutableStateOf(false) }

    LifecycleResumeEffect(Unit) {
        granted = AccessibilityAccess.isGranted(context)
        onPauseOrDispose {}
    }

    fun enable() {
        if (!settings.contains(IslandSettings.KEY_ISLAND_SHOW_TIME_BATTERY)) {
            settings.setIslandShowTimeBatteryEnabled(true)
            timeBattery = true
        }
        if (!settings.contains(IslandSettings.KEY_ISLAND_BRIEF_ENABLED)) {
            settings.setIslandBriefEnabled(true)
            brief = true
        }
        settings.setIslandEnabled(true)
        enabled = true
    }

    val toggles = listOf(
        SetupToggle(R.string.island_enable_title, enabled && granted) { on ->
            when {
                !on -> {
                    settings.setIslandEnabled(false)
                    enabled = false
                }
                granted -> enable()
                else -> showDisclosure = true
            }
        },
        SetupToggle(R.string.setup_time_battery_title, timeBattery) {
            settings.setIslandShowTimeBatteryEnabled(it)
            timeBattery = it
        },
        SetupToggle(R.string.feat_flashlight_title, flashlight) {
            settings.setIslandShowFlashlightEnabled(it)
            flashlight = it
        },
        SetupToggle(R.string.island_brief_title, brief) {
            settings.setIslandBriefEnabled(it)
            brief = it
        },
    )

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
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            toggles.forEachIndexed { index, toggle ->
                ToggleRow(toggle, segmentShape(index, toggles.size)) {
                    HapticUtil.performUIHaptic(view)
                    toggle.onChange(it)
                }
            }
        }
    }

    if (showDisclosure) {
        AlertDialog(
            onDismissRequest = { showDisclosure = false },
            title = { Text(stringResource(R.string.perm_accessibility_title)) },
            text = { Text(stringResource(R.string.setup_accessibility_disclosure)) },
            confirmButton = {
                Button(
                    onClick = {
                        HapticUtil.performUIHaptic(view)
                        showDisclosure = false
                        enable()
                        AccessibilityAccess.openSettings(context)
                    },
                ) { Text(stringResource(R.string.action_continue)) }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        HapticUtil.performUIHaptic(view)
                        showDisclosure = false
                    },
                ) { Text(stringResource(R.string.mode_confirm_decline)) }
            },
        )
    }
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
