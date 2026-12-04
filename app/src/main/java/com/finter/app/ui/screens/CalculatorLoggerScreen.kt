package com.finter.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.toPath
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.graphics.shapes.Morph
import com.finter.app.data.local.entity.CategoryEntity
import com.finter.app.data.local.entity.TransactionType
import com.finter.app.domain.CalcOperator
import com.finter.app.domain.CurrencyCatalog
import com.finter.app.ui.CalculatorStage
import com.finter.app.ui.CalculatorUiState
import com.finter.app.ui.components.CalculatorKeypad
import com.finter.app.ui.components.CategoryPickerDeck
import com.finter.app.ui.components.CreateCategorySheet
import com.finter.app.ui.theme.ExpressiveCatalog

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CalculatorLoggerScreen(
    uiState: CalculatorUiState,
    categories: List<CategoryEntity>,
    currencyCode: String,
    todaySpentMinorUnits: Long,
    instantLogEnabled: Boolean,
    onDigit: (Char) -> Unit,
    onDoubleZero: () -> Unit,
    onDecimal: () -> Unit,
    onOperator: (CalcOperator) -> Unit,
    onPercent: () -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
    onEquals: () -> Unit,
    onTransactionTypeChanged: (TransactionType) -> Unit,
    onBackToCalculator: () -> Unit,
    onCategoryTapped: (CategoryEntity) -> Unit,
    onNoteChanged: (String) -> Unit,
    onDatePicked: (Long) -> Unit,
    onSavePending: () -> Unit,
    onCreateCategory: (
        name: String,
        iconKey: String,
        shapeKey: String,
        colorHex: Long,
        type: TransactionType,
    ) -> Unit,
    onOpenVaultSecurity: () -> Unit,
    onOpenLedger: () -> Unit,
    modifier: Modifier = Modifier,
    systemBarsPadding: PaddingValues = PaddingValues(0.dp),
) {
    var showCreateSheet by remember { mutableStateOf(false) }

    BackHandler(enabled = uiState.stage == CalculatorStage.CATEGORY_PICKER) {
        onBackToCalculator()
    }

    val motion = MaterialTheme.motionScheme
    val currency = remember(currencyCode) { CurrencyCatalog.findByCode(currencyCode) }
    val todayFormatted = remember(todaySpentMinorUnits, currencyCode) {
        CurrencyCatalog.formatMinorUnits(todaySpentMinorUnits, currencyCode)
    }
    val bottomClearance by animateDpAsState(
        targetValue = if (uiState.stage == CalculatorStage.CATEGORY_PICKER) 12.dp else 92.dp,
        animationSpec = motion.defaultSpatialSpec(),
        label = "calculatorBottomClearance",
    )
    val layoutDirection = LocalLayoutDirection.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .consumeWindowInsets(systemBarsPadding)
            .imePadding()
            .padding(
                start = systemBarsPadding.calculateStartPadding(layoutDirection) + 16.dp,
                end = systemBarsPadding.calculateEndPadding(layoutDirection) + 16.dp,
                top = systemBarsPadding.calculateTopPadding() + 10.dp,
                bottom = systemBarsPadding.calculateBottomPadding() + bottomClearance,
            ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Top Status Row: Encrypted Vault badge + Today's spend summary
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onOpenVaultSecurity),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = "Encrypted storage active",
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = "AES-256 Vault",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onOpenLedger),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ReceiptLong,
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

        // Hero Display Card (smoothly morphs between Calculator & Category Picker summary)
        val isCalculatorStage = uiState.stage == CalculatorStage.CALCULATOR
        val displayFontSize by animateFloatAsState(
            targetValue = if (isCalculatorStage) 52f else 38f,
            animationSpec = motion.defaultSpatialSpec(),
            label = "heroDisplayFontSize",
        )

        Surface(
            shape = RoundedCornerShape(32.dp),
            color = if (isCalculatorStage) {
                MaterialTheme.colorScheme.surfaceContainerLow
            } else {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
            },
            tonalElevation = 2.dp,
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize(animationSpec = motion.defaultSpatialSpec()),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = if (isCalculatorStage) 18.dp else 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (isCalculatorStage) {
                        ButtonGroup(
                            overflowIndicator = {},
                            modifier = Modifier.fillMaxWidth(0.68f),
                        ) {
                            toggleableItem(
                                checked = uiState.transactionType == TransactionType.EXPENSE,
                                label = "Expense",
                                onCheckedChange = {
                                    if (it) onTransactionTypeChanged(TransactionType.EXPENSE)
                                },
                                weight = 1f,
                            )
                            toggleableItem(
                                checked = uiState.transactionType == TransactionType.INCOME,
                                label = "Income",
                                onCheckedChange = {
                                    if (it) onTransactionTypeChanged(TransactionType.INCOME)
                                },
                                weight = 1f,
                            )
                        }
                    } else {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                        ) {
                            Text(
                                text = if (uiState.transactionType == TransactionType.EXPENSE) {
                                    "Expense"
                                } else {
                                    "Income"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }

                        if (uiState.stage == CalculatorStage.CATEGORY_PICKER) {
                            TextButton(onClick = onBackToCalculator) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = "Edit amount",
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Edit amount")
                            }
                        }
                    }
                }

                // Amount / Expression read-out
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.End,
                ) {
                    if (!isCalculatorStage && uiState.pendingExpression != null) {
                        Text(
                            text = uiState.pendingExpression,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    val heroText = if (isCalculatorStage) {
                        "${currency.symbol}${uiState.expression}"
                    } else {
                        uiState.pendingFormattedAmount
                    }

                    Text(
                        text = heroText,
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = displayFontSize.sp,
                            lineHeight = (displayFontSize + 6f).sp,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.End,
                    )

                    AnimatedVisibility(
                        visible = isCalculatorStage &&
                            (uiState.livePreviewText != null || uiState.errorMessage != null),
                    ) {
                        Text(
                            text = uiState.errorMessage ?: uiState.livePreviewText.orEmpty(),
                            style = MaterialTheme.typography.titleMedium,
                            color = if (uiState.errorMessage != null) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        // Signature Transition Stage:
        // Keypad smoothly animates downward when `=` is pressed, revealing Category Selection.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            AnimatedContent(
                targetState = uiState.stage,
                transitionSpec = {
                    val spatial = motion.slowSpatialSpec<IntOffset>()
                    val floatSpatial = motion.slowSpatialSpec<Float>()
                    val effects = motion.defaultEffectsSpec<Float>()

                    when {
                        initialState == CalculatorStage.CALCULATOR &&
                            targetState == CalculatorStage.CATEGORY_PICKER -> {
                            (
                                fadeIn(effects) +
                                    scaleIn(initialScale = 0.94f, animationSpec = floatSpatial) +
                                    slideInVertically(animationSpec = spatial) { -it / 6 }
                                ).togetherWith(
                                slideOutVertically(animationSpec = spatial) { it } +
                                    fadeOut(effects),
                            ).using(SizeTransform(clip = false))
                        }
                        initialState == CalculatorStage.CATEGORY_PICKER &&
                            targetState == CalculatorStage.CALCULATOR -> {
                            (
                                slideInVertically(animationSpec = spatial) { it } +
                                    fadeIn(effects)
                                ).togetherWith(
                                fadeOut(effects) +
                                    scaleOut(targetScale = 0.94f, animationSpec = floatSpatial) +
                                    slideOutVertically(animationSpec = spatial) { -it / 6 },
                            ).using(SizeTransform(clip = false))
                        }
                        else -> {
                            (
                                fadeIn(effects) +
                                    scaleIn(initialScale = 0.92f, animationSpec = floatSpatial)
                                ).togetherWith(
                                fadeOut(effects) +
                                    scaleOut(targetScale = 0.92f, animationSpec = floatSpatial),
                            )
                        }
                    }
                },
                label = "calculatorToCategoryStage",
                modifier = Modifier.fillMaxSize(),
            ) { stage ->
                when (stage) {
                    CalculatorStage.CALCULATOR -> {
                        BoxWithConstraints(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.BottomCenter,
                        ) {
                            val spacingTotal = 10.dp * 4
                            val computedKeyHeight = ((maxHeight - spacingTotal) / 5f).coerceIn(54.dp, 74.dp)

                            CalculatorKeypad(
                                onDigit = onDigit,
                                onDoubleZero = onDoubleZero,
                                onDecimal = onDecimal,
                                onOperator = onOperator,
                                onPercent = onPercent,
                                onBackspace = onBackspace,
                                onClear = onClear,
                                onEquals = onEquals,
                                keyHeight = computedKeyHeight,
                            )
                        }
                    }

                    CalculatorStage.CATEGORY_PICKER -> {
                        CategoryPickerDeck(
                            categories = categories,
                            selectedCategoryId = uiState.selectedCategoryId,
                            transactionType = uiState.transactionType,
                            formattedAmount = uiState.pendingFormattedAmount,
                            noteText = uiState.noteText,
                            selectedTimestampMs = uiState.selectedTimestampMs,
                            instantLogEnabled = instantLogEnabled,
                            onNoteChanged = onNoteChanged,
                            onDatePicked = onDatePicked,
                            onCategoryTapped = onCategoryTapped,
                            onOpenCreateCategory = { showCreateSheet = true },
                            onSave = onSavePending,
                            onBackToCalculator = onBackToCalculator,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }

                    CalculatorStage.LOGGED_CELEBRATION -> {
                        LoggedCelebrationCard(
                            summary = uiState.lastLoggedSummary,
                            shapeKey = uiState.lastLoggedShapeKey,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }
        }
    }

    if (showCreateSheet) {
        CreateCategorySheet(
            initialType = uiState.transactionType,
            onDismiss = { showCreateSheet = false },
            onCreate = { name, iconKey, shapeKey, colorHex, type ->
                onCreateCategory(name, iconKey, shapeKey, colorHex, type)
                showCreateSheet = false
            },
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun LoggedCelebrationCard(
    summary: String,
    shapeKey: String,
    modifier: Modifier = Modifier,
) {
    val morph = remember(shapeKey) {
        Morph(
            start = MaterialShapes.Diamond,
            end = ExpressiveCatalog.polygonFor(shapeKey),
        )
    }
    val progress = remember { Animatable(0f) }
    val reusablePath = remember { Path() }
    val motion = MaterialTheme.motionScheme

    LaunchedEffect(summary) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = motion.slowSpatialSpec(),
        )
    }

    val badgeColor = MaterialTheme.colorScheme.primaryContainer
    val checkTint = MaterialTheme.colorScheme.onPrimaryContainer

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(
                modifier = Modifier.size(116.dp),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val path = morph.toPath(progress = progress.value, path = reusablePath)
                    val matrix = Matrix().apply {
                        scale(x = size.width, y = size.height)
                    }
                    path.transform(matrix)
                    drawPath(
                        path = path,
                        color = badgeColor,
                        style = Fill,
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Saved",
                    tint = checkTint,
                    modifier = Modifier.size(44.dp),
                )
            }

            Text(
                text = "Saved to Encrypted Vault",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = summary,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}
