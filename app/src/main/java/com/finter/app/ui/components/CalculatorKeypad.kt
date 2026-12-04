package com.finter.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonShapes
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.finter.app.domain.CalcOperator

private enum class KeyRole {
    NUMERIC,
    UTILITY,
    OPERATOR,
    EQUALS,
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CalculatorKeypad(
    isCalculatorOnly: Boolean,
    onDigit: (Char) -> Unit,
    onDoubleZero: () -> Unit,
    onDecimal: () -> Unit,
    onOperator: (CalcOperator) -> Unit,
    onPercent: () -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
    onEquals: () -> Unit,
    modifier: Modifier = Modifier,
    keyHeight: Dp = 64.dp,
) {
    val haptics = LocalHapticFeedback.current
    val spacing = 10.dp

    val operatorShape = remember {
        ButtonShapes(
            shape = CircleShape,
            pressedShape = RoundedCornerShape(18.dp),
        )
    }
    val utilityShape = remember {
        ButtonShapes(
            shape = RoundedCornerShape(22.dp),
            pressedShape = CircleShape,
        )
    }
    val equalsShape = remember {
        ButtonShapes(
            shape = RoundedCornerShape(22.dp),
            pressedShape = CircleShape,
        )
    }
    val numericShape = ButtonDefaults.shapesFor(keyHeight)

    val handleDigit: (Char) -> Unit = remember(haptics, onDigit) {
        { digit ->
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onDigit(digit)
        }
    }
    val handleOperator: (CalcOperator) -> Unit = remember(haptics, onOperator) {
        { op ->
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onOperator(op)
        }
    }
    val handleClear: () -> Unit = remember(haptics, onClear) {
        {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            onClear()
        }
    }
    val handleBackspace: () -> Unit = remember(haptics, onBackspace) {
        {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onBackspace()
        }
    }
    val handlePercent: () -> Unit = remember(haptics, onPercent) {
        {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onPercent()
        }
    }
    val handleDoubleZero: () -> Unit = remember(haptics, onDoubleZero) {
        {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onDoubleZero()
        }
    }
    val handleDecimal: () -> Unit = remember(haptics, onDecimal) {
        {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onDecimal()
        }
    }
    val handleEquals: () -> Unit = remember(haptics, onEquals) {
        {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            onEquals()
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(spacing),
    ) {
        // Row 1: AC, Backspace, %, ÷
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing),
        ) {
            KeypadButton(
                label = "AC",
                role = KeyRole.UTILITY,
                shapes = utilityShape,
                height = keyHeight,
                modifier = Modifier.weight(1f),
                onClick = handleClear,
            )
            KeypadIconButton(
                role = KeyRole.UTILITY,
                shapes = utilityShape,
                height = keyHeight,
                modifier = Modifier.weight(1f),
                onClick = handleBackspace,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Backspace,
                    contentDescription = "Backspace",
                    modifier = Modifier.size(24.dp),
                )
            }
            KeypadButton(
                label = "%",
                role = KeyRole.UTILITY,
                shapes = utilityShape,
                height = keyHeight,
                modifier = Modifier.weight(1f),
                onClick = handlePercent,
            )
            KeypadButton(
                label = "÷",
                role = KeyRole.OPERATOR,
                shapes = operatorShape,
                height = keyHeight,
                modifier = Modifier.weight(1f),
                onClick = { handleOperator(CalcOperator.DIVIDE) },
            )
        }

        // Row 2: 7, 8, 9, ×
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing),
        ) {
            KeypadButton("7", KeyRole.NUMERIC, numericShape, keyHeight, { handleDigit('7') }, Modifier.weight(1f))
            KeypadButton("8", KeyRole.NUMERIC, numericShape, keyHeight, { handleDigit('8') }, Modifier.weight(1f))
            KeypadButton("9", KeyRole.NUMERIC, numericShape, keyHeight, { handleDigit('9') }, Modifier.weight(1f))
            KeypadButton(
                label = "×",
                role = KeyRole.OPERATOR,
                shapes = operatorShape,
                height = keyHeight,
                modifier = Modifier.weight(1f),
                onClick = { handleOperator(CalcOperator.MULTIPLY) },
            )
        }

        // Row 3: 4, 5, 6, −
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing),
        ) {
            KeypadButton("4", KeyRole.NUMERIC, numericShape, keyHeight, { handleDigit('4') }, Modifier.weight(1f))
            KeypadButton("5", KeyRole.NUMERIC, numericShape, keyHeight, { handleDigit('5') }, Modifier.weight(1f))
            KeypadButton("6", KeyRole.NUMERIC, numericShape, keyHeight, { handleDigit('6') }, Modifier.weight(1f))
            KeypadButton(
                label = "−",
                role = KeyRole.OPERATOR,
                shapes = operatorShape,
                height = keyHeight,
                modifier = Modifier.weight(1f),
                onClick = { handleOperator(CalcOperator.SUBTRACT) },
            )
        }

        // Row 4: 1, 2, 3, +
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing),
        ) {
            KeypadButton("1", KeyRole.NUMERIC, numericShape, keyHeight, { handleDigit('1') }, Modifier.weight(1f))
            KeypadButton("2", KeyRole.NUMERIC, numericShape, keyHeight, { handleDigit('2') }, Modifier.weight(1f))
            KeypadButton("3", KeyRole.NUMERIC, numericShape, keyHeight, { handleDigit('3') }, Modifier.weight(1f))
            KeypadButton(
                label = "+",
                role = KeyRole.OPERATOR,
                shapes = operatorShape,
                height = keyHeight,
                modifier = Modifier.weight(1f),
                onClick = { handleOperator(CalcOperator.ADD) },
            )
        }

        // Row 5: 00, 0, ., = (Equals)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing),
        ) {
            KeypadButton("00", KeyRole.NUMERIC, numericShape, keyHeight, handleDoubleZero, Modifier.weight(1f))
            KeypadButton("0", KeyRole.NUMERIC, numericShape, keyHeight, { handleDigit('0') }, Modifier.weight(1f))
            KeypadButton(".", KeyRole.NUMERIC, numericShape, keyHeight, handleDecimal, Modifier.weight(1f))
            EqualsExpressiveButton(
                showCheckBadge = !isCalculatorOnly,
                shapes = equalsShape,
                height = keyHeight,
                modifier = Modifier.weight(1f),
                onClick = handleEquals,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun KeypadButton(
    label: String,
    role: KeyRole,
    shapes: ButtonShapes,
    height: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val (container, content) = colorsForRole(role)

    Button(
        onClick = onClick,
        shapes = shapes,
        colors = ButtonDefaults.buttonColors(
            containerColor = container,
            contentColor = content,
        ),
        contentPadding = PaddingValues(0.dp),
        modifier = modifier.height(height),
    ) {
        Text(
            text = label,
            fontSize = when (role) {
                KeyRole.OPERATOR -> 28.sp
                KeyRole.UTILITY -> 20.sp
                else -> 25.sp
            },
            fontWeight = if (role == KeyRole.UTILITY) FontWeight.SemiBold else FontWeight.Medium,
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun KeypadIconButton(
    role: KeyRole,
    shapes: ButtonShapes,
    height: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: @Composable () -> Unit,
) {
    val (container, content) = colorsForRole(role)
    Button(
        onClick = onClick,
        shapes = shapes,
        colors = ButtonDefaults.buttonColors(
            containerColor = container,
            contentColor = content,
        ),
        contentPadding = PaddingValues(0.dp),
        modifier = modifier.height(height),
    ) {
        icon()
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun EqualsExpressiveButton(
    showCheckBadge: Boolean,
    shapes: ButtonShapes,
    height: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val motion = MaterialTheme.motionScheme
    Button(
        onClick = onClick,
        shapes = shapes,
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
        ),
        contentPadding = PaddingValues(0.dp),
        modifier = modifier.height(height),
    ) {
        Text(
            text = "=",
            fontSize = 30.sp,
            fontWeight = FontWeight.Bold,
        )
        AnimatedVisibility(
            visible = showCheckBadge,
            enter = fadeIn(motion.fastEffectsSpec()) + scaleIn(motion.fastSpatialSpec()),
            exit = fadeOut(motion.fastEffectsSpec()) + scaleOut(motion.fastSpatialSpec()),
        ) {
            Row {
                Spacer(modifier = Modifier.size(2.dp))
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Evaluate and categorize",
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Composable
private fun colorsForRole(role: KeyRole): Pair<Color, Color> = when (role) {
    KeyRole.NUMERIC -> MaterialTheme.colorScheme.surfaceContainerHigh to MaterialTheme.colorScheme.onSurface
    KeyRole.UTILITY -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
    KeyRole.OPERATOR -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
    KeyRole.EQUALS -> MaterialTheme.colorScheme.primary to MaterialTheme.colorScheme.onPrimary
}
