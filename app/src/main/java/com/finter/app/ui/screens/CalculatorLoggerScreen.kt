package com.finter.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Edit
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
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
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
    isCalculatorOnly: Boolean,
    uiState: CalculatorUiState,
    categories: List<CategoryEntity>,
    currencyCode: String,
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
    modifier: Modifier = Modifier,
    systemBarsPadding: PaddingValues = PaddingValues(0.dp),
) {
    var showCreateSheet by remember { mutableStateOf(false) }

    BackHandler(enabled = !isCalculatorOnly && uiState.stage == CalculatorStage.CATEGORY_PICKER) {
        onBackToCalculator()
    }

    val motion = MaterialTheme.motionScheme
    val currency = remember(currencyCode) { CurrencyCatalog.findByCode(currencyCode) }
    val layoutDirection = LocalLayoutDirection.current
    val density = LocalDensity.current

    val effectiveStage = if (isCalculatorOnly) CalculatorStage.CALCULATOR else uiState.stage
    val isCalculatorStage = effectiveStage == CalculatorStage.CALCULATOR

    // Animate dock clearance using pure GPU translationY so the 20 keypad buttons never re-layout
    val dockLiftFraction by animateFloatAsState(
        targetValue = if (!isCalculatorOnly && isCalculatorStage) 1f else 0f,
        animationSpec = spring(
            dampingRatio = 0.88f,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "keypadDockLift",
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .consumeWindowInsets(systemBarsPadding)
            .imePadding()
            .padding(
                start = systemBarsPadding.calculateStartPadding(layoutDirection) + 16.dp,
                end = systemBarsPadding.calculateEndPadding(layoutDirection) + 16.dp,
                top = systemBarsPadding.calculateTopPadding() + 68.dp,
                bottom = systemBarsPadding.calculateBottomPadding() + 14.dp,
            ),
    ) {
        // Compute a rock-solid keyHeight once from the outer viewport height
        val fixedKeyHeight = remember(maxHeight) {
            ((maxHeight * 0.48f - 40.dp) / 5f).coerceIn(52.dp, 68.dp)
        }
        val keypadTotalHeight = fixedKeyHeight * 5 + 40.dp
        val maxSafeLiftDp = (maxHeight - keypadTotalHeight - 210.dp).coerceIn(0.dp, 76.dp)
        val dockLiftPx = with(density) { maxSafeLiftDp.toPx() }

        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Hero Display Card — fixed top bar height & preview line prevent layout jumps
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = if (isCalculatorStage) {
                    MaterialTheme.colorScheme.surfaceContainerLow
                } else {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.50f)
                },
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // Fixed-height context row (Expense/Income in Tracker, formula history in Calc)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(40.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        AnimatedContent(
                            targetState = Pair(isCalculatorOnly, effectiveStage),
                            transitionSpec = {
                                fadeIn(motion.fastEffectsSpec())
                                    .togetherWith(fadeOut(motion.fastEffectsSpec()))
                            },
                            label = "heroContextRow",
                        ) { (calcOnly, stage) ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (calcOnly) {
                                    Text(
                                        text = uiState.evaluatedFormulaText ?: "Standard",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                } else if (stage == CalculatorStage.CALCULATOR) {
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

                                    if (stage == CalculatorStage.CATEGORY_PICKER) {
                                        TextButton(onClick = onBackToCalculator) {
                                            Icon(
                                                imageVector = Icons.Rounded.Edit,
                                                contentDescription = "Edit amount",
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Edit")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Amount / Expression read-out
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.End,
                    ) {
                        if (!isCalculatorOnly && !isCalculatorStage && uiState.pendingExpression != null) {
                            Text(
                                text = uiState.pendingExpression,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        val displayNumber = if (isCalculatorStage) {
                            uiState.expression
                        } else {
                            uiState.pendingFormattedAmount
                        }
                        val scrollState = rememberScrollState()
                        LaunchedEffect(displayNumber) {
                            scrollState.scrollTo(scrollState.maxValue)
                        }

                        val steppedFontSize = when {
                            displayNumber.length <= 10 -> 48.sp
                            displayNumber.length <= 14 -> 38.sp
                            else -> 30.sp
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(scrollState),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AnimatedVisibility(
                                visible = !isCalculatorOnly && isCalculatorStage,
                                enter = fadeIn(motion.fastEffectsSpec()) +
                                    expandHorizontally(motion.fastSpatialSpec()),
                                exit = fadeOut(motion.fastEffectsSpec()) +
                                    shrinkHorizontally(motion.fastSpatialSpec()),
                            ) {
                                Text(
                                    text = currency.symbol,
                                    style = MaterialTheme.typography.displayLarge.copy(
                                        fontSize = steppedFontSize,
                                        lineHeight = (steppedFontSize.value + 6f).sp,
                                    ),
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                )
                            }

                            Text(
                                text = displayNumber,
                                style = MaterialTheme.typography.displayLarge.copy(
                                    fontSize = steppedFontSize,
                                    lineHeight = (steppedFontSize.value + 6f).sp,
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                textAlign = TextAlign.End,
                            )
                        }

                        // Fixed 24.dp slot for live preview or error — avoids vertical bouncing while typing
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(24.dp),
                            contentAlignment = Alignment.CenterEnd,
                        ) {
                            val sublineText = if (isCalculatorStage) {
                                uiState.errorMessage ?: uiState.livePreviewText.orEmpty()
                            } else {
                                ""
                            }
                            if (sublineText.isNotEmpty()) {
                                Text(
                                    text = sublineText,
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
            }

            // Stage area: pure GPU transitions without SizeTransform layout thrashing
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) {
                AnimatedContent(
                    targetState = effectiveStage,
                    transitionSpec = {
                        val slideSpec = spring<IntOffset>(
                            dampingRatio = 0.88f,
                            stiffness = Spring.StiffnessMedium,
                        )
                        val floatSpec = spring<Float>(
                            dampingRatio = 0.88f,
                            stiffness = Spring.StiffnessMedium,
                        )
                        val effects = motion.fastEffectsSpec<Float>()

                        when {
                            initialState == CalculatorStage.CALCULATOR &&
                                targetState == CalculatorStage.CATEGORY_PICKER -> {
                                (
                                    fadeIn(effects) +
                                        scaleIn(initialScale = 0.96f, animationSpec = floatSpec) +
                                        slideInVertically(animationSpec = slideSpec) { it / 6 }
                                    ).togetherWith(
                                    slideOutVertically(animationSpec = slideSpec) { it / 3 } +
                                        fadeOut(effects),
                                )
                            }
                            initialState == CalculatorStage.CATEGORY_PICKER &&
                                targetState == CalculatorStage.CALCULATOR -> {
                                (
                                    slideInVertically(animationSpec = slideSpec) { it / 3 } +
                                        fadeIn(effects)
                                    ).togetherWith(
                                    fadeOut(effects) +
                                        scaleOut(targetScale = 0.96f, animationSpec = floatSpec) +
                                        slideOutVertically(animationSpec = slideSpec) { it / 6 },
                                )
                            }
                            else -> {
                                (
                                    fadeIn(effects) +
                                        scaleIn(initialScale = 0.94f, animationSpec = floatSpec)
                                    ).togetherWith(
                                    fadeOut(effects) +
                                        scaleOut(targetScale = 0.94f, animationSpec = floatSpec),
                                )
                            }
                        }
                    },
                    label = "calculatorToCategoryStage",
                    modifier = Modifier.fillMaxSize(),
                ) { stage ->
                    when (stage) {
                        CalculatorStage.CALCULATOR -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        translationY = -dockLiftPx * dockLiftFraction
                                    },
                                contentAlignment = Alignment.BottomCenter,
                            ) {
                                CalculatorKeypad(
                                    isCalculatorOnly = isCalculatorOnly,
                                    onDigit = onDigit,
                                    onDoubleZero = onDoubleZero,
                                    onDecimal = onDecimal,
                                    onOperator = onOperator,
                                    onPercent = onPercent,
                                    onBackspace = onBackspace,
                                    onClear = onClear,
                                    onEquals = onEquals,
                                    keyHeight = fixedKeyHeight,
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
            animationSpec = motion.defaultSpatialSpec(),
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
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier.size(112.dp),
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
                text = "Saved to Vault",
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
