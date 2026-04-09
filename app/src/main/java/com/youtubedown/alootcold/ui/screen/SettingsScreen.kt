package com.youtubedown.alootcold.ui.screen

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import android.os.LocaleList
import android.provider.DocumentsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Cookie
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Gesture
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.youtubedown.alootcold.R
import com.youtubedown.alootcold.data.preferences.SettingsPreferences
import com.youtubedown.alootcold.data.youtubedl.YoutubeDLManager
import com.youtubedown.alootcold.ui.components.ErrorDialog
import com.youtubedown.alootcold.ui.navigation.PredictiveBackManager
import com.youtubedown.alootcold.ui.theme.YouTubeDownTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    navController: NavController,
    settingsPreferences: SettingsPreferences,
    youtubeDLManager: YoutubeDLManager,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val predictiveBackEnabledFlow = settingsPreferences.isPredictiveBackEnabled()
    var predictiveBackEnabledState by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        predictiveBackEnabledFlow.collect { enabled ->
            predictiveBackEnabledState = enabled
        }
    }

    val downloadPath by settingsPreferences.getDownloadPath().collectAsState(initial = "")

    var engineVersion by remember { mutableStateOf<String?>(null) }
    var isUpdating by remember { mutableStateOf(false) }

    var showEngineError by remember { mutableStateOf(false) }
    var engineErrorMessage by remember { mutableStateOf("") }
    var showUpdateConfirmDialog by remember { mutableStateOf(false) }
    var newVersionAvailable by remember { mutableStateOf<String?>(null) }
    var showClearCookiesDialog by remember { mutableStateOf(false) }
    var hasCookiesFile by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        launch(Dispatchers.IO) {
            engineVersion = youtubeDLManager.getVersion()
            hasCookiesFile = youtubeDLManager.hasCookiesFile()
        }
    }

    val directoryPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        uri?.let { selectedUri ->
            context.contentResolver.takePersistableUriPermission(
                selectedUri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )
            val path = getAbsolutePathFromUri(context, selectedUri)
            coroutineScope.launch {
                settingsPreferences.setDownloadPath(path ?: selectedUri.toString())
            }
            coroutineScope.launch {
                snackbarHostState.showSnackbar(
                    message = context.getString(R.string.download_path_updated),
                    duration = SnackbarDuration.Short
                )
            }
        }
    }

    val cookiesPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let { selectedUri ->
            coroutineScope.launch(Dispatchers.IO) {
                try {
                    val cookiesContent = context.contentResolver.openInputStream(selectedUri)?.bufferedReader()?.use { it.readText() }
                    if (cookiesContent != null && cookiesContent.isNotEmpty()) {
                        val success = youtubeDLManager.saveCookies(cookiesContent)
                        withContext(Dispatchers.Main) {
                            hasCookiesFile = youtubeDLManager.hasCookiesFile()
                            snackbarHostState.showSnackbar(
                                message = if (success) context.getString(R.string.cookies_imported) else context.getString(R.string.cookies_import_failed),
                                duration = SnackbarDuration.Short
                            )
                        }
                    } else {
                        withContext(Dispatchers.Main) {
                            snackbarHostState.showSnackbar(
                                message = context.getString(R.string.cookies_import_failed),
                                duration = SnackbarDuration.Short
                            )
                        }
                    }
                } catch (e: Exception) {
                    withContext(Dispatchers.Main) {
                        snackbarHostState.showSnackbar(
                            message = context.getString(R.string.cookies_import_failed),
                            duration = SnackbarDuration.Short
                        )
                    }
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.settings_title),
                        fontWeight = FontWeight.SemiBold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = stringResource(R.string.back)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState, modifier = Modifier.offset(y = (-80).dp)) }
    ) { paddingValues ->
        val enabledMsg = stringResource(R.string.predictive_back_enabled)
        val disabledMsg = stringResource(R.string.predictive_back_disabled)
        val updateSuccessMsg = stringResource(R.string.update_success)
        val updateFailedMsg = stringResource(R.string.update_failed)
        val predictiveBackTitle = stringResource(R.string.predictive_back)
        val predictiveBackSubtitle = stringResource(R.string.predictive_back_desc)
        val aboutAppTitle = stringResource(R.string.about_app)
        val appVersion = stringResource(R.string.app_version, "2.0.0")
        val checkUpdateText = stringResource(R.string.check_update)
        val manualUpdateText = stringResource(R.string.manual_update)
        val updatingText = stringResource(R.string.updating)
        val latestVersionMsg = stringResource(R.string.is_latest_version)
        val downloadPathTitle = stringResource(R.string.download_path)
        val downloadPathDefault = stringResource(R.string.download_path_default)
        val engineInfoTitle = stringResource(R.string.engine_info)
        val checkingVersion = stringResource(R.string.checking_version)

        LazyColumn(
            modifier = modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                SettingItem(
                    icon = Icons.Default.Gesture,
                    title = predictiveBackTitle,
                    subtitle = predictiveBackSubtitle,
                    onClick = {
                        val newValue = !predictiveBackEnabledState
                        predictiveBackEnabledState = newValue
                        PredictiveBackManager.setEnabled(newValue)
                        coroutineScope.launch {
                            settingsPreferences.setPredictiveBackEnabled(newValue)
                            snackbarHostState.showSnackbar(
                                message = if (newValue) enabledMsg else disabledMsg,
                                duration = SnackbarDuration.Short
                            )
                        }
                    },
                    showSwitch = true,
                    switchChecked = predictiveBackEnabledState,
                    onSwitchChange = { newValue ->
                        predictiveBackEnabledState = newValue
                        PredictiveBackManager.setEnabled(newValue)
                        coroutineScope.launch {
                            settingsPreferences.setPredictiveBackEnabled(newValue)
                            snackbarHostState.showSnackbar(
                                message = if (newValue) enabledMsg else disabledMsg,
                                duration = SnackbarDuration.Short
                            )
                        }
                    }
                )
            }

            item {
                SettingItem(
                    icon = Icons.Default.Folder,
                    title = downloadPathTitle,
                    subtitle = if (downloadPath.isNotEmpty()) formatDownloadPath(downloadPath) else downloadPathDefault,
                    onClick = { directoryPickerLauncher.launch(null) },
                    showSwitch = false,
                    switchChecked = false,
                    onSwitchChange = {}
                )
            }

            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SettingItem(
                        icon = Icons.Default.Download,
                        title = engineInfoTitle,
                        subtitle = engineVersion?.let { "yt-dlp $it" } ?: checkingVersion,
                        onClick = {},
                        showSwitch = false,
                        switchChecked = false,
                        onSwitchChange = {}
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 56.dp, end = 16.dp, bottom = 8.dp),
                        horizontalAlignment = Alignment.Start,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = {
                                    coroutineScope.launch {
                                        val hasUpdate = youtubeDLManager.checkForUpdate()
                                        if (hasUpdate) {
                                            newVersionAvailable = youtubeDLManager.getVersion()
                                            showUpdateConfirmDialog = true
                                        } else {
                                            snackbarHostState.showSnackbar(
                                                message = latestVersionMsg,
                                                duration = SnackbarDuration.Short
                                            )
                                        }
                                    }
                                },
                                enabled = !isUpdating,
                                shape = MaterialTheme.shapes.small
                            ) {
                                Text(checkUpdateText)
                            }

                            OutlinedButton(
                                onClick = {
                                    coroutineScope.launch {
                                        isUpdating = true
                                        val result = youtubeDLManager.updateEngine()
                                        result.fold(
                                            onSuccess = {
                                                engineVersion = youtubeDLManager.getVersion()
                                                isUpdating = false
                                                snackbarHostState.showSnackbar(
                                                    message = updateSuccessMsg,
                                                    duration = SnackbarDuration.Short
                                                )
                                            },
                                            onFailure = { error ->
                                                isUpdating = false
                                                engineErrorMessage = error.message ?: updateFailedMsg
                                                showEngineError = true
                                            }
                                        )
                                    }
                                },
                                enabled = !isUpdating,
                                shape = MaterialTheme.shapes.small
                            ) {
                                if (isUpdating) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(updatingText)
                                } else {
                                    Text(manualUpdateText)
                                }
                            }
                        }
                    }
                }
            }

            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    val cookiesTitle = stringResource(R.string.cookies_setting)
                    val cookiesSubtitle = if (hasCookiesFile) stringResource(R.string.cookies_file_found) else stringResource(R.string.cookies_file_not_found)
                    SettingItem(
                        icon = Icons.Default.Cookie,
                        title = cookiesTitle,
                        subtitle = cookiesSubtitle,
                        onClick = { cookiesPickerLauncher.launch(arrayOf("text/plain", "*/*")) },
                        showSwitch = false,
                        switchChecked = false,
                        onSwitchChange = {}
                    )

                    if (hasCookiesFile) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 56.dp, end = 16.dp, bottom = 8.dp),
                            horizontalAlignment = Alignment.Start,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { cookiesPickerLauncher.launch(arrayOf("text/plain", "*/*")) },
                                shape = MaterialTheme.shapes.small
                            ) {
                                Text(stringResource(R.string.import_cookies))
                            }

                            OutlinedButton(
                                onClick = { showClearCookiesDialog = true },
                                shape = MaterialTheme.shapes.small
                            ) {
                                Text(
                                    text = stringResource(R.string.clear_cookies),
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }

            item {
                SettingItem(
                    icon = Icons.Default.Info,
                    title = aboutAppTitle,
                    subtitle = appVersion,
                    onClick = { navController.navigate("about") },
                    showSwitch = false,
                    switchChecked = false,
                    onSwitchChange = {}
                )
            }
        }
    }

    if (showClearCookiesDialog) {
        AlertDialog(
            onDismissRequest = { showClearCookiesDialog = false },
            title = {
                Text(
                    text = stringResource(R.string.clear_cookies_confirm_title),
                    fontWeight = FontWeight.SemiBold
                )
            },
            text = {
                Text(text = stringResource(R.string.clear_cookies_confirm_message))
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearCookiesDialog = false
                        coroutineScope.launch(Dispatchers.IO) {
                            val cookiesFile = File(context.filesDir, "cookies.txt")
                            if (cookiesFile.exists()) {
                                cookiesFile.delete()
                            }
                            withContext(Dispatchers.Main) {
                                hasCookiesFile = false
                                snackbarHostState.showSnackbar(
                                    message = context.getString(R.string.cookies_cleared),
                                    duration = SnackbarDuration.Short
                                )
                            }
                        }
                    }
                ) {
                    Text(
                        text = stringResource(R.string.confirm_clear),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearCookiesDialog = false }) {
                    Text(text = stringResource(R.string.cancel_text))
                }
            }
        )
    }

    if (showUpdateConfirmDialog && newVersionAvailable != null) {
        AlertDialog(
            onDismissRequest = { showUpdateConfirmDialog = false },
            title = {
                Text(
                    text = stringResource(R.string.new_version_found),
                    fontWeight = FontWeight.SemiBold
                )
            },
            text = {
                Text(text = stringResource(R.string.new_version_available, "yt-dlp $newVersionAvailable"))
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showUpdateConfirmDialog = false
                        val successMsg = context.getString(R.string.update_success)
                        val failedMsg = context.getString(R.string.update_failed)
                        coroutineScope.launch {
                            isUpdating = true
                            val result = youtubeDLManager.updateEngine()
                            result.fold(
                                onSuccess = {
                                    engineVersion = youtubeDLManager.getVersion()
                                    isUpdating = false
                                    snackbarHostState.showSnackbar(
                                        message = successMsg,
                                        duration = SnackbarDuration.Short
                                    )
                                },
                                onFailure = { error ->
                                    isUpdating = false
                                    engineErrorMessage = error.message ?: failedMsg
                                    showEngineError = true
                                }
                            )
                        }
                    }
                ) {
                    Text(text = stringResource(R.string.update_now))
                }
            },
            dismissButton = {
                TextButton(onClick = { showUpdateConfirmDialog = false }) {
                    Text(text = stringResource(R.string.later))
                }
            }
        )
    }

    if (showEngineError) {
        ErrorDialog(
            errorType = com.youtubedown.alootcold.ui.components.ErrorType.ERROR,
            title = stringResource(R.string.update_failed),
            message = engineErrorMessage,
            showRetryButton = true,
            onRetry = {
                val failedMsg = context.getString(R.string.update_failed)
                coroutineScope.launch {
                    isUpdating = true
                    val result = youtubeDLManager.updateEngine()
                    result.fold(
                        onSuccess = {
                            engineVersion = youtubeDLManager.getVersion()
                            isUpdating = false
                        },
                        onFailure = { error ->
                            isUpdating = false
                            engineErrorMessage = error.message ?: failedMsg
                            showEngineError = true
                        }
                    )
                }
            },
            onDismiss = { showEngineError = false }
        )
    }
}

@Composable
private fun SettingItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    showSwitch: Boolean,
    switchChecked: Boolean,
    onSwitchChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (showSwitch) {
            Switch(
                checked = switchChecked,
                onCheckedChange = onSwitchChange,
                colors = androidx.compose.material3.SwitchDefaults.colors(
                    checkedThumbColor = MaterialTheme.colorScheme.primary,
                    checkedTrackColor = MaterialTheme.colorScheme.primaryContainer
                )
            )
        }
    }
}

private fun formatDownloadPath(path: String): String {
    return try {
        if (path.startsWith("content://")) {
            val decoded = java.net.URLDecoder.decode(path, "UTF-8")
            if (decoded.contains("tree/primary:") || decoded.contains("tree/primary%3A")) {
                val cleanPath = decoded.substringAfter("tree/primary:").substringAfter("tree/primary%3A")
                "/storage/emulated/0/$cleanPath"
            } else if (decoded.contains("document/primary:")) {
                val cleanPath = decoded.substringAfter("document/primary:")
                "/storage/emulated/0/$cleanPath"
            } else {
                path
            }
        } else {
            path
        }
    } catch (e: Exception) {
        path
    }
}

private fun getAbsolutePathFromUri(context: Context, uri: Uri): String? {
    return try {
        val uriString = uri.toString()
        val decoded = java.net.URLDecoder.decode(uriString, "UTF-8")
        if (decoded.contains("tree/primary:") || decoded.contains("tree/primary%3A")) {
            val path = decoded.substringAfter("tree/primary:").substringAfter("tree/primary%3A")
            "/storage/emulated/0/$path"
        } else if (decoded.contains("document/primary:")) {
            val path = decoded.substringAfter("document/primary:")
            "/storage/emulated/0/$path"
        } else {
            null
        }
    } catch (_: Exception) {
        null
    }
}

@Preview(name = "Settings Screen", showBackground = true)
@Composable
fun SettingsScreenPreview() {
    YouTubeDownTheme(darkTheme = false) {
        Box(modifier = Modifier.padding(top = 48.dp)) {
            Column {
                SettingItem(
                    icon = Icons.Default.Gesture,
                    title = stringResource(R.string.predictive_back),
                    subtitle = stringResource(R.string.predictive_back_desc),
                    onClick = {},
                    showSwitch = true,
                    switchChecked = true,
                    onSwitchChange = {}
                )
                SettingItem(
                    icon = Icons.Default.Folder,
                    title = stringResource(R.string.download_path),
                    subtitle = "/storage/emulated/0/Download/YouTubeDown/",
                    onClick = {},
                    showSwitch = false,
                    switchChecked = false,
                    onSwitchChange = {}
                )
                SettingItem(
                    icon = Icons.Default.Download,
                    title = stringResource(R.string.engine_info),
                    subtitle = "yt-dlp 2024.01.15",
                    onClick = {},
                    showSwitch = false,
                    switchChecked = false,
                    onSwitchChange = {}
                )
                SettingItem(
                    icon = Icons.Default.DeleteSweep,
                    title = stringResource(R.string.clear_cache),
                    subtitle = "23.5 MB",
                    onClick = {},
                    showSwitch = false,
                    switchChecked = false,
                    onSwitchChange = {}
                )
                SettingItem(
                    icon = Icons.Default.Info,
                    title = stringResource(R.string.about_app),
                    subtitle = "v1.0.0",
                    onClick = {},
                    showSwitch = false,
                    switchChecked = false,
                    onSwitchChange = {}
                )
            }
        }
    }
}
