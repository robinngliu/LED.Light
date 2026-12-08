package com.example

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.ini.IniConfigRepository
import com.example.data.sysfs.SysfsLedWriter
import com.example.ui.LedStudioViewModel
import com.example.ui.StudioTab
import com.example.ui.components.AuthorizationPromptDialog
import com.example.ui.screens.IniConfigScreen
import com.example.ui.screens.StudioControlScreen
import com.example.ui.theme.LumaSysTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        setContent {
            LumaSysTheme {
                LumaSysApp()
            }
        }
    }
}

@Composable
fun LumaSysApp() {
    val context = LocalContext.current
    val factory = remember(context) {
        LedStudioViewModel.Factory(
            iniRepository = IniConfigRepository(context.applicationContext),
            sysfsWriter = SysfsLedWriter()
        )
    }
    val viewModel: LedStudioViewModel = viewModel(factory = factory)
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    fun showToast(message: String) {
        coroutineScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
        }
    }

    fun copyToClipboard(text: String, label: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
        showToast("已复制$label")
    }

    val importIniLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importIniFromUri(uri)
        }
    }

    val exportIniLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        if (uri != null) {
            viewModel.exportIniToUri(uri)
        }
    }

    BackHandler(enabled = uiState.selectedTab != StudioTab.CONTROL) {
        viewModel.selectTab(StudioTab.CONTROL)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 720.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useNavigationRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp
                    ) {
                        NavigationBarItem(
                            selected = uiState.selectedTab == StudioTab.CONTROL,
                            onClick = { viewModel.selectTab(StudioTab.CONTROL) },
                            icon = {
                                Icon(
                                    imageVector = if (uiState.selectedTab == StudioTab.CONTROL) {
                                        Icons.Rounded.Palette
                                    } else {
                                        Icons.Outlined.Palette
                                    },
                                    contentDescription = stringResource(R.string.tab_studio)
                                )
                            },
                            label = { Text(stringResource(R.string.tab_studio)) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer
                            ),
                            modifier = Modifier.testTag("nav_tab_studio")
                        )
                        NavigationBarItem(
                            selected = uiState.selectedTab == StudioTab.INI_CONFIG,
                            onClick = { viewModel.selectTab(StudioTab.INI_CONFIG) },
                            icon = {
                                Icon(
                                    imageVector = if (uiState.selectedTab == StudioTab.INI_CONFIG) {
                                        Icons.Rounded.Tune
                                    } else {
                                        Icons.Outlined.Tune
                                    },
                                    contentDescription = stringResource(R.string.tab_ini_config)
                                )
                            },
                            label = { Text(stringResource(R.string.tab_ini_config)) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer
                            ),
                            modifier = Modifier.testTag("nav_tab_ini_config")
                        )
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavigationRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxHeight()
                            .statusBarsPadding()
                    ) {
                        NavigationRailItem(
                            selected = uiState.selectedTab == StudioTab.CONTROL,
                            onClick = { viewModel.selectTab(StudioTab.CONTROL) },
                            icon = {
                                Icon(
                                    imageVector = if (uiState.selectedTab == StudioTab.CONTROL) {
                                        Icons.Rounded.Palette
                                    } else {
                                        Icons.Outlined.Palette
                                    },
                                    contentDescription = stringResource(R.string.tab_studio)
                                )
                            },
                            label = { Text(stringResource(R.string.tab_studio)) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer
                            ),
                            modifier = Modifier.testTag("rail_tab_studio")
                        )
                        NavigationRailItem(
                            selected = uiState.selectedTab == StudioTab.INI_CONFIG,
                            onClick = { viewModel.selectTab(StudioTab.INI_CONFIG) },
                            icon = {
                                Icon(
                                    imageVector = if (uiState.selectedTab == StudioTab.INI_CONFIG) {
                                        Icons.Rounded.Tune
                                    } else {
                                        Icons.Outlined.Tune
                                    },
                                    contentDescription = stringResource(R.string.tab_ini_config)
                                )
                            },
                            label = { Text(stringResource(R.string.tab_ini_config)) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer
                            ),
                            modifier = Modifier.testTag("rail_tab_ini_config")
                        )
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    when (uiState.selectedTab) {
                        StudioTab.CONTROL -> {
                            StudioControlScreen(
                                state = uiState,
                                onSelectPantoneSwatch = viewModel::selectPantoneSwatch,
                                onRedChange = viewModel::updateRed,
                                onGreenChange = viewModel::updateGreen,
                                onBlueChange = viewModel::updateBlue,
                                onHexRgbApply = viewModel::applyHexRgbInput,
                                onBrightnessChange = viewModel::updateBrightness,
                                onHexBrightnessApply = viewModel::applyHexBrightnessInput,
                                onTogglePower = viewModel::togglePower,
                                onOpenAuthDialog = viewModel::openAuthorizationDialog,
                                onResendNow = viewModel::resendCurrentValues,
                                onClearLogs = viewModel::clearLogs,
                                onCopyText = ::copyToClipboard
                            )
                        }

                        StudioTab.INI_CONFIG -> {
                            IniConfigScreen(
                                state = uiState,
                                onSelectProfile = viewModel::selectProfile,
                                onSaveProfileForm = viewModel::saveEditedProfile,
                                onDeleteActiveProfile = viewModel::deleteActiveProfile,
                                onSaveRawIni = viewModel::saveRawIniText,
                                onImportIniClick = {
                                    importIniLauncher.launch(arrayOf("*/*"))
                                },
                                onExportIniClick = {
                                    exportIniLauncher.launch(IniConfigRepository.CONFIG_FILE_NAME)
                                },
                                onResetDefault = viewModel::resetIniToDefault,
                                onCheckPermission = viewModel::recheckPermissions,
                                onOpenAuthDialog = viewModel::openAuthorizationDialog
                            )
                        }
                    }
                }
            }
        }
    }

    if (uiState.showAuthDialog) {
        val adbCmd = viewModel.getAdbChmodCommand()
        AuthorizationPromptDialog(
            reason = uiState.authDialogReason,
            rgbNodePath = uiState.activeProfile.normalizedRgbNodePath,
            brightnessNodePath = uiState.activeProfile.normalizedBrightnessNodePath,
            adbCommand = adbCmd,
            isRequestingRoot = uiState.isRequestingRoot,
            statusMessage = uiState.authStatusMessage,
            onRequestRoot = viewModel::requestRootAuthorization,
            onCopyAdbCommand = { copyToClipboard(adbCmd, "ADB 授权命令") },
            onRecheckPermission = viewModel::recheckPermissions,
            onContinuePreviewOnly = viewModel::dismissAuthorizationToPreviewMode
        )
    }
}
