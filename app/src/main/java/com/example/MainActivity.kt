package com.example

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.PointOfSale
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PointOfSale
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AppTab
import com.example.data.BluetoothStatus
import com.example.ui.TokenPrinterViewModel
import com.example.ui.UiFeedbackEvent
import com.example.ui.components.ClearHistoryDialog
import com.example.ui.components.PrinterPickerDialog
import com.example.ui.components.ResetTokenDialog
import com.example.ui.screens.CounterScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.PrinterScreen
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalTokenStatusColors
import com.example.ui.theme.TokenPrinterTheme

class MainActivity : ComponentActivity() {

    private val viewModel: TokenPrinterViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TokenPrinterTheme {
                TokenPrinterApp(viewModel = viewModel)
            }
        }
    }
}

private data class NavDestination(
    val tab: AppTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val NAV_DESTINATIONS = listOf(
    NavDestination(
        tab = AppTab.COUNTER,
        labelRes = R.string.nav_counter,
        selectedIcon = Icons.Rounded.PointOfSale,
        unselectedIcon = Icons.Outlined.PointOfSale,
        testTag = "nav_counter_tab"
    ),
    NavDestination(
        tab = AppTab.HISTORY,
        labelRes = R.string.nav_history,
        selectedIcon = Icons.Rounded.History,
        unselectedIcon = Icons.Outlined.History,
        testTag = "nav_history_tab"
    ),
    NavDestination(
        tab = AppTab.PRINTER,
        labelRes = R.string.nav_printer,
        selectedIcon = Icons.Rounded.Print,
        unselectedIcon = Icons.Outlined.Print,
        testTag = "nav_printer_tab"
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TokenPrinterApp(viewModel: TokenPrinterViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbarHostState = remember { SnackbarHostState() }
    val nameFocusRequester = remember { FocusRequester() }
    var lastSnackbarIsError by remember { mutableStateOf(false) }

    val btPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.refreshBluetoothState()
        if (!granted) {
            // Leave status visibly updated so user can retry anytime
        }
    }

    val enableBtLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.refreshBluetoothState()
    }

    fun launchPermissionRequest() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            btPermissionLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
        }
    }

    fun launchEnableBluetooth() {
        if (state.bluetoothStatus == BluetoothStatus.NoPermission) {
            launchPermissionRequest()
            return
        }
        runCatching {
            enableBtLauncher.launch(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE))
        }.onFailure {
            runCatching {
                context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
            }
        }
    }

    fun openBluetoothSettings() {
        runCatching {
            context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
        }
    }

    // Request BLUETOOTH_CONNECT on Android 12+ on first launch (matching original behavior)
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            state.bluetoothStatus == BluetoothStatus.NoPermission
        ) {
            launchPermissionRequest()
        }
    }

    // Refresh Bluetooth state whenever the user returns from system settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshBluetoothState()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Collect one-shot UI feedback events
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is UiFeedbackEvent.Message -> {
                    lastSnackbarIsError = event.isError
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar(
                        message = event.text,
                        duration = SnackbarDuration.Short
                    )
                }
                UiFeedbackEvent.RequestBluetoothPermission -> launchPermissionRequest()
                UiFeedbackEvent.TriggerHapticSuccess -> {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                }
                UiFeedbackEvent.FocusCustomerName -> {
                    runCatching { nameFocusRequester.requestFocus() }
                }
            }
        }
    }

    // Return to Counter tab on system back when on a secondary tab
    BackHandler(enabled = state.activeTab != AppTab.COUNTER) {
        viewModel.setActiveTab(AppTab.COUNTER)
    }

    val statusColors = LocalTokenStatusColors.current

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val useNavRail = maxWidth >= 720.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        shape = RoundedCornerShape(14.dp),
                        containerColor = if (lastSnackbarIsError) {
                            MaterialTheme.colorScheme.error
                        } else {
                            statusColors.success
                        },
                        contentColor = androidx.compose.ui.graphics.Color.White
                    )
                }
            },
            topBar = {
                TopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .background(
                                        color = MaterialTheme.colorScheme.secondary,
                                        shape = RoundedCornerShape(10.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ConfirmationNumber,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    },
                    actions = {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.padding(end = 12.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.token_prefix, state.nextToken),
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        titleContentColor = MaterialTheme.colorScheme.onBackground
                    )
                )
            },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp
                    ) {
                        NAV_DESTINATIONS.forEach { dest ->
                            val selected = state.activeTab == dest.tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.setActiveTab(dest.tab) },
                                icon = {
                                    NavTabIcon(
                                        dest = dest,
                                        selected = selected,
                                        historyCount = state.history.size
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(modifier = Modifier.size(16.dp))
                        NAV_DESTINATIONS.forEach { dest ->
                            val selected = state.activeTab == dest.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.setActiveTab(dest.tab) },
                                icon = {
                                    NavTabIcon(
                                        dest = dest,
                                        selected = selected,
                                        historyCount = state.history.size
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }

                Crossfade(
                    targetState = state.activeTab,
                    label = "tab_crossfade",
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                ) { tab ->
                    when (tab) {
                        AppTab.COUNTER -> CounterScreen(
                            state = state,
                            nameFocusRequester = nameFocusRequester,
                            onShopNameChange = viewModel::onShopNameChange,
                            onCustomerNameChange = viewModel::onCustomerNameChange,
                            onCustomerPhoneChange = viewModel::onCustomerPhoneChange,
                            onPrintClick = viewModel::printNewToken,
                            onReprintLastClick = viewModel::reprintLastToken,
                            onSelectPrinterClick = viewModel::openPrinterPicker,
                            onResetTokenClick = viewModel::openResetDialog
                        )

                        AppTab.HISTORY -> HistoryScreen(
                            state = state,
                            onSearchQueryChange = viewModel::onSearchQueryChange,
                            onReprintToken = viewModel::reprintToken,
                            onClearHistoryClick = viewModel::openClearHistoryDialog
                        )

                        AppTab.PRINTER -> PrinterScreen(
                            state = state,
                            onShopNameChange = viewModel::onShopNameChange,
                            onSaveShopClick = viewModel::saveShopNameExplicitly,
                            onRequestPermission = ::launchPermissionRequest,
                            onEnableBluetooth = ::launchEnableBluetooth,
                            onOpenBluetoothSettings = ::openBluetoothSettings,
                            onRefreshClick = viewModel::refreshBluetoothState,
                            onSelectPrinter = viewModel::selectPrinter,
                            onTestPrintClick = viewModel::testPrint,
                            onMaxTokenChange = viewModel::updateMaxToken,
                            onResetTokenClick = viewModel::openResetDialog
                        )
                    }
                }
            }
        }
    }

    if (state.showPrinterDialog) {
        PrinterPickerDialog(
            printers = state.pairedPrinters,
            selectedAddress = state.selectedPrinterAddress,
            onSelectPrinter = viewModel::selectPrinter,
            onOpenBluetoothSettings = ::openBluetoothSettings,
            onDismiss = viewModel::dismissPrinterDialog
        )
    }

    if (state.showResetDialog) {
        ResetTokenDialog(
            onConfirm = viewModel::confirmResetCounter,
            onDismiss = viewModel::dismissResetDialog
        )
    }

    if (state.showClearHistoryDialog) {
        ClearHistoryDialog(
            onConfirm = viewModel::confirmClearHistory,
            onDismiss = viewModel::dismissClearHistoryDialog
        )
    }
}

@Composable
private fun NavTabIcon(
    dest: NavDestination,
    selected: Boolean,
    historyCount: Int
) {
    val icon = if (selected) dest.selectedIcon else dest.unselectedIcon
    if (dest.tab == AppTab.HISTORY && historyCount > 0) {
        BadgedBox(
            badge = {
                Badge(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Text(if (historyCount > 99) "99+" else historyCount.toString())
                }
            }
        ) {
            Icon(
                imageVector = icon,
                contentDescription = stringResource(dest.labelRes)
            )
        }
    } else {
        Icon(
            imageVector = icon,
            contentDescription = stringResource(dest.labelRes)
        )
    }
}
