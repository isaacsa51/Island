package com.sameerasw.island.ui.screens

import android.app.StatusBarManager
import android.content.ComponentName
import android.content.Context
import android.graphics.drawable.Icon
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresApi
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.sameerasw.island.R
import com.sameerasw.island.bridge.BridgeState
import com.sameerasw.island.bridge.EssentialsBridge
import com.sameerasw.island.data.IslandSettings
import com.sameerasw.island.data.config.ConfigError
import com.sameerasw.island.tiles.IslandTileService
import com.sameerasw.island.ui.components.AboutCard
import com.sameerasw.island.ui.components.TranslatableText
import com.sameerasw.island.ui.components.openUrl
import com.sameerasw.island.ui.core.cards.FeatureCard
import com.sameerasw.island.ui.core.cards.IconToggleItem
import com.sameerasw.island.ui.core.cards.LocalPastelIcons
import com.sameerasw.island.ui.core.cards.PermissionCard
import com.sameerasw.island.ui.core.containers.RoundedCardContainer
import com.sameerasw.island.ui.modifiers.AppRipple
import com.sameerasw.island.ui.state.AppAppearance
import com.sameerasw.island.utils.HapticUtil
import com.sameerasw.island.utils.IslandPermission
import com.sameerasw.island.viewmodels.IslandViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val PRIVACY_URL = "https://www.sameerasw.com/island/privacy"
private const val CONFIG_FILE_NAME = "island-config.json"
private const val CONFIG_MIME = "application/json"

@Composable
fun SettingsTab(viewModel: IslandViewModel, onOpenPermissions: () -> Unit) {
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    var pendingImport by remember { mutableStateOf<String?>(null) }
    val bridge by EssentialsBridge.status.collectAsState()
    val approval = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { EssentialsBridge.connect() }

    val exporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(CONFIG_MIME)) { uri ->
        if (uri != null) {
            scope.launch {
                val saved = write(context, uri, viewModel.exportJson())
                toast(context, if (saved) R.string.setup_config_exported else R.string.settings_config_export_failed)
            }
        }
    }
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val json = read(context, uri)
                if (json == null) toast(context, R.string.settings_config_import_failed) else pendingImport = json
            }
        }
    }

    SettingsColumn {
        RoundedCardContainer {
            FeatureCard(
                title = stringResource(R.string.settings_section_permissions),
                iconRes = R.drawable.rounded_shield_24,
                onClick = onOpenPermissions,
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                FeatureCard(
                    title = stringResource(R.string.feat_qs_tiles_title),
                    iconRes = R.drawable.rounded_widgets_24,
                    onClick = { requestTile(context) },
                )
            }
        }
        CompositionLocalProvider(LocalPastelIcons provides true) {
            RoundedCardContainer {
                IconToggleItem(
                    iconRes = R.drawable.rounded_duo_24,
                    title = stringResource(R.string.duo_title),
                    isChecked = AppAppearance.settings.duo,
                    onCheckedChange = {
                        HapticUtil.performVirtualKeyHaptic(view)
                        AppAppearance.edit { putBoolean(IslandSettings.KEY_SHOW_DUO, it) }
                    },
                )
            }
        }
        if (bridge.state != BridgeState.UNAVAILABLE) {
            RoundedCardContainer {
                FeatureCard(
                    title = stringResource(R.string.bridge_essentials_title),
                    iconRes = R.drawable.essentials_logo_24,
                    description = stringResource(
                        if (bridge.state == BridgeState.CONNECTED) R.string.island_devices_connected else R.string.island_devices_disconnected,
                    ),
                    onClick = {
                        if (bridge.state == BridgeState.NOT_APPROVED) {
                            EssentialsBridge.approvalIntent()?.let { runCatching { approval.launch(it) } }
                        }
                    },
                )
                if (bridge.state == BridgeState.CONNECTED) {
                    FeatureCard(
                        title = stringResource(R.string.bridge_import_title),
                        iconRes = R.drawable.rounded_download_24,
                        onClick = {
                            scope.launch {
                                val json = withContext(Dispatchers.IO) { EssentialsBridge.exportConfig() }
                                if (json == null) toast(context, R.string.settings_config_import_failed) else pendingImport = json
                            }
                        },
                    )
                }
            }
        }
        TranslatableText(
            stringResId = R.string.settings_section_customizations,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 8.dp),
        )
        CustomizationSettings()
        RoundedCardContainer {
            FeatureCard(
                title = stringResource(R.string.btn_export_config),
                iconRes = R.drawable.rounded_save_24,
                onClick = { runCatching { exporter.launch(CONFIG_FILE_NAME) } },
            )
            FeatureCard(
                title = stringResource(R.string.btn_import_config),
                iconRes = R.drawable.rounded_download_24,
                onClick = { runCatching { importer.launch(arrayOf(CONFIG_MIME, "text/plain", "application/octet-stream")) } },
            )
        }
        RoundedCardContainer {
            FeatureCard(
                title = stringResource(R.string.setup_privacy_policy),
                iconRes = R.drawable.rounded_policy_24,
                onClick = { openUrl(context, PRIVACY_URL) },
            )
        }
        RoundedCardContainer {
            AboutCard(
                onAvatarLongClick = { center ->
                    val enabled = !viewModel.isDeveloperModeEnabled.value
                    HapticUtil.performHeavyHaptic(view)
                    AppRipple.fire(center)
                    viewModel.setDeveloperModeEnabled(enabled)
                    toast(context, if (enabled) R.string.developer_options_enabled_toast else R.string.developer_options_disabled_toast)
                },
            )
        }
        if (viewModel.isDeveloperModeEnabled.value) {
            TranslatableText(
                stringResId = R.string.label_developer_options,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 8.dp),
            )
            RoundedCardContainer {
                FeatureCard(
                    title = stringResource(R.string.btn_reset_onboarding),
                    iconRes = R.drawable.rounded_refresh_24,
                    onClick = viewModel::resetOnboarding,
                )
                FeatureCard(
                    title = stringResource(R.string.btn_clear_search_history),
                    iconRes = R.drawable.rounded_search_24,
                    onClick = {
                        viewModel.clearRecentApps()
                        toast(context, R.string.toast_search_history_cleared)
                    },
                )
            }
        }
    }

    pendingImport?.let { json ->
        AlertDialog(
            onDismissRequest = { pendingImport = null },
            title = { Text(stringResource(R.string.config_import_confirm_title)) },
            confirmButton = {
                Button(
                    onClick = {
                        HapticUtil.performUIHaptic(view)
                        pendingImport = null
                        toast(context, importMessage(viewModel.importJson(json)))
                    },
                ) { Text(stringResource(R.string.config_import_apply)) }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        HapticUtil.performUIHaptic(view)
                        pendingImport = null
                    },
                ) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }
}

@Composable
fun PermissionsContent(viewModel: IslandViewModel) {
    SettingsColumn {
        RoundedCardContainer {
            IslandPermission.entries.filter { it.isNeeded }.forEach { permission ->
                PermissionCard(
                    permission = permission,
                    isGranted = viewModel.has(permission),
                    onChanged = viewModel::refreshPermissions,
                )
            }
        }
    }
}

@Composable
private fun SettingsColumn(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        content = content,
    )
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun requestTile(context: Context) {
    context.getSystemService(StatusBarManager::class.java).requestAddTileService(
        ComponentName(context, IslandTileService::class.java),
        context.getString(R.string.island_title),
        Icon.createWithResource(context, R.drawable.ic_island_24),
        context.mainExecutor,
    ) { result ->
        if (result == StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED) toast(context, R.string.qs_tile_already_added)
    }
}

@StringRes
private fun importMessage(error: ConfigError?): Int = when (error) {
    null -> R.string.config_import_done
    ConfigError.INVALID -> R.string.config_import_error_invalid
    ConfigError.WRONG_FEATURE -> R.string.config_import_error_wrong_feature
    ConfigError.NEWER_SCHEMA -> R.string.config_import_error_newer_schema
    ConfigError.EMPTY -> R.string.config_import_error_empty
}

private fun toast(context: Context, @StringRes message: Int) = Toast.makeText(context, message, Toast.LENGTH_SHORT).show()

private suspend fun write(context: Context, uri: Uri, text: String): Boolean = withContext(Dispatchers.IO) {
    runCatching {
        checkNotNull(context.contentResolver.openOutputStream(uri, "wt")).use { it.write(text.toByteArray()) }
    }.isSuccess
}

private suspend fun read(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
    runCatching { context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } }.getOrNull()
}
