package com.sameerasw.island.ui.screens

import android.app.StatusBarManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.core.net.toUri
import com.sameerasw.island.BuildConfig
import com.sameerasw.island.R
import com.sameerasw.island.bridge.BridgeState
import com.sameerasw.island.bridge.EssentialsBridge
import com.sameerasw.island.data.config.ConfigError
import com.sameerasw.island.tiles.IslandTileService
import com.sameerasw.island.ui.core.cards.IconToggleItem
import com.sameerasw.island.ui.core.cards.PermissionCard
import com.sameerasw.island.ui.core.containers.RoundedCardContainer
import com.sameerasw.island.utils.HapticUtil
import com.sameerasw.island.utils.IslandPermission
import com.sameerasw.island.viewmodels.IslandViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val SOURCE_URL = "https://github.com/sameerasw/island"
private const val PRIVACY_URL = "https://www.sameerasw.com/island/privacy"
private const val CONFIG_FILE_NAME = "island-config.json"
private const val CONFIG_MIME = "application/json"

@Composable
fun AppSettingsContent(viewModel: IslandViewModel, onOpenPermissions: () -> Unit, onOpenAbout: () -> Unit) {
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

    SettingsGroup {
        IconToggleItem(
            iconRes = R.drawable.rounded_shield_24,
            title = stringResource(R.string.settings_section_permissions),
            showToggle = false,
            onClick = onOpenPermissions,
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            IconToggleItem(
                iconRes = R.drawable.rounded_widgets_24,
                title = stringResource(R.string.feat_qs_tiles_title),
                showToggle = false,
                onClick = { requestTile(context) },
            )
        }
    }
    SettingsGroup {
        IconToggleItem(
            iconRes = R.drawable.rounded_save_24,
            title = stringResource(R.string.btn_export_config),
            showToggle = false,
            onClick = { runCatching { exporter.launch(CONFIG_FILE_NAME) } },
        )
        IconToggleItem(
            iconRes = R.drawable.rounded_download_24,
            title = stringResource(R.string.btn_import_config),
            showToggle = false,
            onClick = { runCatching { importer.launch(arrayOf(CONFIG_MIME, "text/plain", "application/octet-stream")) } },
        )
    }
    SettingsGroup {
        IconToggleItem(
            iconRes = R.drawable.rounded_info_24,
            title = stringResource(R.string.about_title),
            showToggle = false,
            onClick = onOpenAbout,
        )
    }

    if (bridge.state != BridgeState.UNAVAILABLE) {
        SettingsGroup {
            IconToggleItem(
                iconRes = R.drawable.essentials_logo_24,
                title = stringResource(R.string.bridge_essentials_title),
                description = stringResource(
                    if (bridge.state == BridgeState.CONNECTED) R.string.island_devices_connected else R.string.island_devices_disconnected,
                ),
                showToggle = false,
                onClick = {
                    if (bridge.state == BridgeState.NOT_APPROVED) {
                        EssentialsBridge.approvalIntent()?.let { runCatching { approval.launch(it) } }
                    }
                },
            )
            if (bridge.state == BridgeState.CONNECTED) {
                IconToggleItem(
                    iconRes = R.drawable.rounded_download_24,
                    title = stringResource(R.string.bridge_import_title),
                    showToggle = false,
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
    SettingsGroup {
        IslandPermission.entries.filter { it.isNeeded }.forEach { permission ->
            PermissionCard(
                permission = permission,
                isGranted = viewModel.has(permission),
                onChanged = viewModel::refreshPermissions,
            )
        }
    }
}

@Composable
fun AboutContent() {
    val context = LocalContext.current
    SettingsGroup {
        IconToggleItem(
            iconRes = R.drawable.rounded_info_24,
            title = "${stringResource(R.string.app_name)} ${BuildConfig.VERSION_NAME}",
            showToggle = false,
        )
        IconToggleItem(
            iconRes = R.drawable.rounded_code_24,
            title = stringResource(R.string.action_source_code),
            showToggle = false,
            onClick = { openUrl(context, SOURCE_URL) },
        )
        IconToggleItem(
            iconRes = R.drawable.rounded_policy_24,
            title = stringResource(R.string.setup_privacy_policy),
            showToggle = false,
            onClick = { openUrl(context, PRIVACY_URL) },
        )
    }
}

@Composable
private fun SettingsGroup(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        RoundedCardContainer { content() }
    }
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

private fun openUrl(context: Context, url: String) {
    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri())) }
}

private suspend fun write(context: Context, uri: Uri, text: String): Boolean = withContext(Dispatchers.IO) {
    runCatching {
        checkNotNull(context.contentResolver.openOutputStream(uri, "wt")).use { it.write(text.toByteArray()) }
    }.isSuccess
}

private suspend fun read(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
    runCatching { context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } }.getOrNull()
}
