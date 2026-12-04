package com.finter.app

import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.finter.app.security.BiometricLockHelper
import com.finter.app.ui.AppDestination
import com.finter.app.ui.CalculatorStage
import com.finter.app.ui.MainViewModel
import com.finter.app.ui.components.VaultLockOverlay
import com.finter.app.ui.screens.CalculatorLoggerScreen
import com.finter.app.ui.screens.LedgerScreen
import com.finter.app.ui.screens.VaultSecurityScreen
import com.finter.app.ui.theme.FinterTheme
import java.time.LocalDate

class MainActivity : FragmentActivity() {

    private val viewModel: MainViewModel by viewModels {
        MainViewModel.Factory((application as FinterApplication).repository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(
                AndroidColor.TRANSPARENT,
                AndroidColor.TRANSPARENT,
            ),
            navigationBarStyle = SystemBarStyle.auto(
                AndroidColor.TRANSPARENT,
                AndroidColor.TRANSPARENT,
            ),
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }

        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val isUnlocked by viewModel.isVaultUnlocked.collectAsStateWithLifecycle()
            var biometricError by remember { mutableStateOf<String?>(null) }

            LaunchedEffect(settings.screenPrivacyEnabled) {
                if (settings.screenPrivacyEnabled) {
                    window.setFlags(
                        WindowManager.LayoutParams.FLAG_SECURE,
                        WindowManager.LayoutParams.FLAG_SECURE,
                    )
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }

            FinterTheme {
                if (settings.biometricLockEnabled && !isUnlocked) {
                    VaultLockOverlay(
                        errorMessage = biometricError,
                        onUnlockRequested = {
                            biometricError = null
                            BiometricLockHelper.authenticate(
                                activity = this@MainActivity,
                                title = "Unlock Finter Vault",
                                subtitle = "Authenticate to access your encrypted finances",
                                onSuccess = { viewModel.unlockVault() },
                                onError = { err -> biometricError = err },
                            )
                        },
                    )
                } else {
                    FinterMainShell(
                        viewModel = viewModel,
                        onEnableBiometric = { enable ->
                            if (!enable) {
                                viewModel.setBiometricLock(false)
                            } else {
                                BiometricLockHelper.authenticate(
                                    activity = this@MainActivity,
                                    title = "Enable Vault Lock",
                                    subtitle = "Confirm biometrics or PIN to lock Finter",
                                    onSuccess = { viewModel.setBiometricLock(true) },
                                    onError = { err ->
                                        Toast.makeText(
                                            this@MainActivity,
                                            "Could not enable lock: $err",
                                            Toast.LENGTH_SHORT,
                                        ).show()
                                    },
                                )
                            }
                        },
                        onExportCsvComplete = { message ->
                            Toast.makeText(this@MainActivity, message, Toast.LENGTH_SHORT).show()
                        },
                    )
                }
            }
        }
    }

    override fun onStop() {
        super.onStop()
        viewModel.lockVault()
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun FinterMainShell(
    viewModel: MainViewModel,
    onEnableBiometric: (Boolean) -> Unit,
    onExportCsvComplete: (String) -> Unit,
) {
    val destination by viewModel.destination.collectAsStateWithLifecycle()
    val calculatorState by viewModel.calculatorState.collectAsStateWithLifecycle()
    val activeCategories by viewModel.activeCategories.collectAsStateWithLifecycle()
    val allCategories by viewModel.allCategories.collectAsStateWithLifecycle()
    val todaySpent by viewModel.todaySpentMinorUnits.collectAsStateWithLifecycle()
    val ledgerState by viewModel.ledgerState.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val securityInfo by viewModel.securityInfo.collectAsStateWithLifecycle()
    val lastDeleted by viewModel.lastDeletedTransaction.collectAsStateWithLifecycle()

    val context = androidx.compose.ui.platform.LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val canUseBiometrics = remember(context) { BiometricLockHelper.canAuthenticate(context) }

    val csvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv"),
    ) { uri ->
        if (uri != null) {
            runCatching {
                val csvText = viewModel.buildCsvExportContent()
                context.contentResolver.openOutputStream(uri)?.use { stream ->
                    stream.write(csvText.toByteArray(Charsets.UTF_8))
                }
            }.onSuccess {
                onExportCsvComplete("Exported ledger to CSV")
            }.onFailure { err ->
                onExportCsvComplete("Export failed: ${err.localizedMessage}")
            }
        }
    }

    LaunchedEffect(lastDeleted) {
        val deleted = lastDeleted ?: return@LaunchedEffect
        val result = snackbarHostState.showSnackbar(
            message = "Entry deleted from vault",
            actionLabel = "Undo",
            duration = SnackbarDuration.Short,
        )
        if (result == SnackbarResult.ActionPerformed) {
            viewModel.undoDelete()
        }
    }

    val motion = MaterialTheme.motionScheme
    val showFloatingToolbar = !(
        destination == AppDestination.CALCULATOR &&
            calculatorState.stage == CalculatorStage.CATEGORY_PICKER
        )

    Scaffold(
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(bottom = 80.dp),
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier.fillMaxSize(),
        ) {
            AnimatedContent(
                targetState = destination,
                transitionSpec = {
                    val effects = motion.defaultEffectsSpec<Float>()
                    fadeIn(effects).togetherWith(fadeOut(effects))
                },
                label = "mainDestinationTransition",
                modifier = Modifier.fillMaxSize(),
            ) { currentDest ->
                when (currentDest) {
                    AppDestination.CALCULATOR -> {
                        CalculatorLoggerScreen(
                            uiState = calculatorState,
                            categories = activeCategories,
                            currencyCode = settings.currencyCode,
                            todaySpentMinorUnits = todaySpent,
                            instantLogEnabled = settings.instantLogOnCategoryTap,
                            systemBarsPadding = innerPadding,
                            onDigit = viewModel::onDigit,
                            onDoubleZero = viewModel::onDoubleZero,
                            onDecimal = viewModel::onDecimal,
                            onOperator = viewModel::onOperator,
                            onPercent = viewModel::onPercent,
                            onBackspace = viewModel::onBackspace,
                            onClear = viewModel::onClear,
                            onEquals = viewModel::onEqualsPressed,
                            onTransactionTypeChanged = viewModel::onTransactionTypeChanged,
                            onBackToCalculator = viewModel::onBackToCalculator,
                            onCategoryTapped = viewModel::onCategoryTapped,
                            onNoteChanged = viewModel::onNoteChanged,
                            onDatePicked = viewModel::onDateSelected,
                            onSavePending = viewModel::onSavePendingTransaction,
                            onCreateCategory = { name, iconKey, shapeKey, colorHex, type ->
                                viewModel.createCategory(name, iconKey, shapeKey, colorHex, type)
                            },
                            onOpenVaultSecurity = { viewModel.navigateTo(AppDestination.VAULT) },
                            onOpenLedger = { viewModel.navigateTo(AppDestination.LEDGER) },
                        )
                    }

                    AppDestination.LEDGER -> {
                        LedgerScreen(
                            uiState = ledgerState,
                            categories = allCategories,
                            currencyCode = settings.currencyCode,
                            systemBarsPadding = innerPadding,
                            onPreviousMonth = viewModel::previousMonth,
                            onNextMonth = viewModel::nextMonth,
                            onSearchQueryChanged = viewModel::onSearchQueryChanged,
                            onTypeFilterChanged = viewModel::onTypeFilterChanged,
                            onCategoryFilterChanged = viewModel::onCategoryFilterChanged,
                            onDeleteTransaction = viewModel::deleteTransaction,
                        )
                    }

                    AppDestination.VAULT -> {
                        VaultSecurityScreen(
                            settings = settings,
                            securityInfo = securityInfo,
                            categories = allCategories,
                            canUseBiometrics = canUseBiometrics,
                            systemBarsPadding = innerPadding,
                            onToggleBiometric = onEnableBiometric,
                            onToggleScreenPrivacy = viewModel::setScreenPrivacy,
                            onToggleInstantLog = viewModel::setInstantLog,
                            onSelectCurrency = viewModel::setCurrency,
                            onCreateCategory = { name, iconKey, shapeKey, colorHex, type ->
                                viewModel.createCategory(
                                    name = name,
                                    iconKey = iconKey,
                                    shapeKey = shapeKey,
                                    colorHex = colorHex,
                                    type = type,
                                    selectImmediately = false,
                                )
                            },
                            onArchiveCategory = viewModel::archiveCategory,
                            onRequestCsvExport = {
                                val fileName = "finter-vault-${LocalDate.now()}.csv"
                                csvLauncher.launch(fileName)
                            },
                            onClearAllTransactions = viewModel::clearAllTransactions,
                        )
                    }
                }
            }

            StatusBarProtection()

            // Expressive Floating Toolbar dock
            AnimatedVisibility(
                visible = showFloatingToolbar,
                enter = slideInVertically(motion.defaultSpatialSpec()) { it } +
                    fadeIn(motion.defaultEffectsSpec()),
                exit = slideOutVertically(motion.defaultSpatialSpec()) { it } +
                    fadeOut(motion.defaultEffectsSpec()),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = innerPadding.calculateBottomPadding() + 12.dp),
            ) {
                val toolbarColors = FloatingToolbarDefaults.vibrantFloatingToolbarColors()
                HorizontalFloatingToolbar(
                    expanded = true,
                    colors = toolbarColors,
                    floatingActionButton = {
                        FloatingToolbarDefaults.VibrantFloatingActionButton(
                            onClick = {
                                if (destination != AppDestination.CALCULATOR) {
                                    viewModel.navigateTo(AppDestination.CALCULATOR)
                                } else {
                                    viewModel.navigateTo(AppDestination.LEDGER)
                                }
                            },
                        ) {
                            Icon(
                                imageVector = if (destination == AppDestination.CALCULATOR) {
                                    Icons.Rounded.ReceiptLong
                                } else {
                                    Icons.Rounded.Calculate
                                },
                                contentDescription = if (destination == AppDestination.CALCULATOR) {
                                    "Open ledger"
                                } else {
                                    "Open calculator"
                                },
                            )
                        }
                    },
                ) {
                    IconButton(
                        onClick = { viewModel.navigateTo(AppDestination.CALCULATOR) },
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = if (destination == AppDestination.CALCULATOR) {
                                MaterialTheme.colorScheme.surface
                            } else {
                                toolbarColors.toolbarContainerColor
                            },
                            contentColor = if (destination == AppDestination.CALCULATOR) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                toolbarColors.toolbarContentColor
                            },
                        ),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Calculate,
                            contentDescription = "Calculator",
                        )
                    }

                    IconButton(
                        onClick = { viewModel.navigateTo(AppDestination.LEDGER) },
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = if (destination == AppDestination.LEDGER) {
                                MaterialTheme.colorScheme.surface
                            } else {
                                toolbarColors.toolbarContainerColor
                            },
                            contentColor = if (destination == AppDestination.LEDGER) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                toolbarColors.toolbarContentColor
                            },
                        ),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ReceiptLong,
                            contentDescription = "Ledger",
                        )
                    }

                    IconButton(
                        onClick = { viewModel.navigateTo(AppDestination.VAULT) },
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = if (destination == AppDestination.VAULT) {
                                MaterialTheme.colorScheme.surface
                            } else {
                                toolbarColors.toolbarContainerColor
                            },
                            contentColor = if (destination == AppDestination.VAULT) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                toolbarColors.toolbarContentColor
                            },
                        ),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = "Vault security",
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusBarProtection(
    color: Color = MaterialTheme.colorScheme.surface,
) {
    val height = with(LocalDensity.current) {
        (WindowInsets.statusBars.getTop(this) * 1.15f).toDp()
    }
    if (height > 0.dp) {
        Spacer(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            color.copy(alpha = 0.92f),
                            color.copy(alpha = 0.65f),
                            Color.Transparent,
                        ),
                    ),
                ),
        )
    }
}
