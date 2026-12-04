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
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Lock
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.finter.app.domain.CurrencyCatalog
import com.finter.app.security.BiometricLockHelper
import com.finter.app.ui.AppDestination
import com.finter.app.ui.AppMode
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

private enum class ShellView {
    CALC_OR_LOGGER,
    LEDGER,
    VAULT,
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun FinterMainShell(
    viewModel: MainViewModel,
    onEnableBiometric: (Boolean) -> Unit,
    onExportCsvComplete: (String) -> Unit,
) {
    val appMode by viewModel.appMode.collectAsStateWithLifecycle()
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
    val isLoggerSubStage = appMode == AppMode.TRACKER &&
        destination == AppDestination.CALCULATOR &&
        calculatorState.stage != CalculatorStage.CALCULATOR

    val showTopBar = !isLoggerSubStage
    val showFloatingToolbar = appMode == AppMode.TRACKER && !isLoggerSubStage

    // Keep CalculatorLoggerScreen mounted as a single view across Calc <-> Tracker switches
    val activeShellView = when {
        appMode == AppMode.CALCULATOR -> ShellView.CALC_OR_LOGGER
        destination == AppDestination.CALCULATOR -> ShellView.CALC_OR_LOGGER
        destination == AppDestination.LEDGER -> ShellView.LEDGER
        else -> ShellView.VAULT
    }

    val todayFormatted = remember(todaySpent, settings.currencyCode) {
        CurrencyCatalog.formatMinorUnits(todaySpent, settings.currencyCode)
    }

    Scaffold(
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(bottom = if (showFloatingToolbar) 80.dp else 16.dp),
            )
        },
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize()) {
            AnimatedContent(
                targetState = activeShellView,
                transitionSpec = {
                    val effects = motion.fastEffectsSpec<Float>()
                    fadeIn(effects).togetherWith(fadeOut(effects))
                },
                label = "mainShellTransition",
                modifier = Modifier.fillMaxSize(),
            ) { currentView ->
                when (currentView) {
                    ShellView.CALC_OR_LOGGER -> {
                        CalculatorLoggerScreen(
                            isCalculatorOnly = appMode == AppMode.CALCULATOR,
                            uiState = calculatorState,
                            categories = activeCategories,
                            currencyCode = settings.currencyCode,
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
                        )
                    }

                    ShellView.LEDGER -> {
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

                    ShellView.VAULT -> {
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

            TopHeaderScrim(showExtended = showTopBar)

            // Persistent Top Bar with Top-Right Calculator / Financial Tracker Toggle
            AnimatedVisibility(
                visible = showTopBar,
                enter = fadeIn(motion.fastEffectsSpec()),
                exit = fadeOut(motion.fastEffectsSpec()),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Clean context header on the left
                    AnimatedContent(
                        targetState = Pair(appMode, destination),
                        transitionSpec = {
                            fadeIn(motion.fastEffectsSpec())
                                .togetherWith(fadeOut(motion.fastEffectsSpec()))
                        },
                        label = "topLeftContext",
                    ) { (mode, dest) ->
                        when {
                            mode == AppMode.CALCULATOR -> {
                                Text(
                                    text = "Calculator",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            dest == AppDestination.LEDGER -> {
                                Text(
                                    text = "Ledger",
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            dest == AppDestination.VAULT -> {
                                Text(
                                    text = "Vault",
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            else -> {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable { viewModel.navigateTo(AppDestination.LEDGER) },
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                                            contentDescription = "Today's spend",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(15.dp),
                                        )
                                        Text(
                                            text = "Today $todayFormatted",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    CalcTrackerToggle(
                        mode = appMode,
                        onModeSelected = viewModel::setAppMode,
                    )
                }
            }

            // Clean 3-tab Floating Toolbar Dock (Tracker mode only)
            AnimatedVisibility(
                visible = showFloatingToolbar,
                enter = slideInVertically(
                    spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow),
                ) { it } + fadeIn(motion.fastEffectsSpec()),
                exit = slideOutVertically(
                    spring(dampingRatio = 0.9f, stiffness = Spring.StiffnessMedium),
                ) { it } + fadeOut(motion.fastEffectsSpec()),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = innerPadding.calculateBottomPadding() + 12.dp),
            ) {
                val toolbarColors = FloatingToolbarDefaults.vibrantFloatingToolbarColors()
                HorizontalFloatingToolbar(
                    expanded = true,
                    colors = toolbarColors,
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
                            contentDescription = "Logger",
                        )
                    }

                    Spacer(modifier = Modifier.width(4.dp))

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
                            imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                            contentDescription = "Ledger",
                        )
                    }

                    Spacer(modifier = Modifier.width(4.dp))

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
                            contentDescription = "Vault",
                        )
                    }
                }
            }
        }
    }
}

/**
 * Fluid top-right mode toggle switching between pure Calculator and Financial Tracker.
 * Indicator slides purely in the draw phase for 120fps responsiveness.
 */
@Composable
private fun CalcTrackerToggle(
    mode: AppMode,
    onModeSelected: (AppMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val slideFraction = animateFloatAsState(
        targetValue = if (mode == AppMode.CALCULATOR) 0f else 1f,
        animationSpec = spring(
            dampingRatio = 0.85f,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "modeToggleSlide",
    )
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val pillColor = MaterialTheme.colorScheme.primary
    val activeContent = MaterialTheme.colorScheme.onPrimary
    val inactiveContent = MaterialTheme.colorScheme.onSurfaceVariant

    Row(
        modifier = modifier
            .height(38.dp)
            .clip(CircleShape)
            .background(trackColor)
            .drawBehind {
                val inset = 3.dp.toPx()
                val pillWidth = (size.width - inset * 2f) / 2f
                val pillHeight = size.height - inset * 2f
                val x = inset + pillWidth * slideFraction.value
                drawRoundRect(
                    color = pillColor,
                    topLeft = Offset(x, inset),
                    size = Size(pillWidth, pillHeight),
                    cornerRadius = CornerRadius(pillHeight / 2f, pillHeight / 2f),
                )
            }
            .padding(3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val calcSelected = mode == AppMode.CALCULATOR
        Row(
            modifier = Modifier
                .width(78.dp)
                .height(32.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) {
                    if (!calcSelected) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onModeSelected(AppMode.CALCULATOR)
                    }
                },
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.Calculate,
                contentDescription = "Calculator mode",
                tint = if (calcSelected) activeContent else inactiveContent,
                modifier = Modifier.size(15.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "Calc",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (calcSelected) activeContent else inactiveContent,
            )
        }

        val trackerSelected = mode == AppMode.TRACKER
        Row(
            modifier = Modifier
                .width(78.dp)
                .height(32.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) {
                    if (!trackerSelected) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onModeSelected(AppMode.TRACKER)
                    }
                },
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.AccountBalanceWallet,
                contentDescription = "Financial tracker mode",
                tint = if (trackerSelected) activeContent else inactiveContent,
                modifier = Modifier.size(15.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "Tracker",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (trackerSelected) activeContent else inactiveContent,
            )
        }
    }
}

@Composable
private fun TopHeaderScrim(
    showExtended: Boolean,
    color: Color = MaterialTheme.colorScheme.surface,
) {
    val statusBarHeight = with(LocalDensity.current) {
        WindowInsets.statusBars.getTop(this).toDp()
    }
    val scrimHeight = if (showExtended) statusBarHeight + 66.dp else statusBarHeight * 1.15f
    if (scrimHeight > 0.dp) {
        Spacer(
            modifier = Modifier
                .fillMaxWidth()
                .height(scrimHeight)
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            color.copy(alpha = 0.96f),
                            color.copy(alpha = 0.84f),
                            Color.Transparent,
                        ),
                    ),
                ),
        )
    }
}
