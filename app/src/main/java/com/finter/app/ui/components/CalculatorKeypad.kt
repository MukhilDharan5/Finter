package com.finter.app.ui.components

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
    onDigit: (Char) -> Unit,
    onDoubleZero: () -> Unit,
    onDecimal: () -> Unit,
    onOperator: (CalcOperator) -> Unit,
    onPercent: () -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
    onEquals: () -> Unit,
    modifier: Modifier = Modifier,
    keyHeight: Dp = 66.dp,
) {
    val haptics = LocalHapticFeedback.current
    val spacing = 10.dp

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
                height = keyHeight,
                modifier = Modifier.weight(1f),
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onClear()
                },
            )
            KeypadIconButton(
                role = KeyRole.UTILITY,
                height = keyHeight,
                modifier = Modifier.weight(1f),
                contentDescription = "Backspace",
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onBackspace()
                },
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
                height = keyHeight,
                modifier = Modifier.weight(1f),
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onPercent()
                },
            )
            KeypadButton(
                label = "÷",
                role = KeyRole.OPERATOR,
                height = keyHeight,
                modifier = Modifier.weight(1f),
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onOperator(CalcOperator.DIVIDE)
                },
            )
        }

        // Row 2: 7, 8, 9, ×
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing),
        ) {
            listOf('7', '8', '9').forEach { digit ->
                KeypadButton(
                    label = digit.toString(),
                    role = KeyRole.NUMERIC,
                    height = keyHeight,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onDigit(digit)
                    },
                )
            }
            KeypadButton(
                label = "×",
                role = KeyRole.OPERATOR,
                height = keyHeight,
                modifier = Modifier.weight(1f),
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onOperator(CalcOperator.MULTIPLY)
                },
            )
        }

        // Row 3: 4, 5, 6, −
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing),
        ) {
            listOf('4', '5', '6').forEach { digit ->
                KeypadButton(
                    label = digit.toString(),
                    role = KeyRole.NUMERIC,
                    height = keyHeight,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onDigit(digit)
                    },
                )
            }
            KeypadButton(
                label = "−",
                role = KeyRole.OPERATOR,
                height = keyHeight,
                modifier = Modifier.weight(1f),
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onOperator(CalcOperator.SUBTRACT)
                },
            )
        }

        // Row 4: 1, 2, 3, +
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing),
        ) {
            listOf('1', '2', '3').forEach { digit ->
                KeypadButton(
                    label = digit.toString(),
                    role = KeyRole.NUMERIC,
                    height = keyHeight,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onDigit(digit)
                    },
                )
            }
            KeypadButton(
                label = "+",
                role = KeyRole.OPERATOR,
                height = keyHeight,
                modifier = Modifier.weight(1f),
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onOperator(CalcOperator.ADD)
                },
            )
        }

        // Row 5: 00, 0, ., = (Equals)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing),
        ) {
            KeypadButton(
                label = "00",
                role = KeyRole.NUMERIC,
                height = keyHeight,
                modifier = Modifier.weight(1f),
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onDoubleZero()
                },
            )
            KeypadButton(
                label = "0",
                role = KeyRole.NUMERIC,
                height = keyHeight,
                modifier = Modifier.weight(1f),
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onDigit('0')
                },
            )
            KeypadButton(
                label = ".",
                role = KeyRole.NUMERIC,
                height = keyHeight,
                modifier = Modifier.weight(1f),
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onDecimal()
                },
            )
            EqualsExpressiveButton(
                height = keyHeight,
                modifier = Modifier.weight(1f),
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onEquals()
                },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun KeypadButton(
    label: String,
    role: KeyRole,
    height: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val (container, content) = colorsForRole(role)
    val shapes = shapesForRole(role, height)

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
    height: Dp,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: @Composable () -> Unit,
) {
    val (container, content) = colorsForRole(role)
    Button(
        onClick = onClick,
        shapes = shapesForRole(role, height),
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
    height: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Button(
        onClick = onClick,
        shapes = ButtonShapes(
            shape = RoundedCornerShape(22.dp),
            pressedShape = CircleShape,
        ),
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
        Spacer(modifier = Modifier.size(2.dp))
        Icon(
            imageVector = Icons.Rounded.Check,
            contentDescription = "Evaluate and categorize",
            modifier = Modifier.size(16.dp),
        )
    }
}

@Composable
private fun colorsForRole(role: KeyRole): Pair<Color, Color> = when (role) {
    KeyRole.NUMERIC -> MaterialTheme.colorScheme.surfaceContainerHigh to MaterialTheme.colorScheme.onSurface
    KeyRole.UTILITY -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
    KeyRole.OPERATOR -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
    KeyRole.EQUALS -> MaterialTheme.colorScheme.primary to MaterialTheme.colorScheme.onPrimary
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun shapesForRole(role: KeyRole, height: Dp): ButtonShapes = when (role) {
    KeyRole.OPERATOR -> ButtonShapes(
        shape = CircleShape,
        pressedShape = RoundedCornerShape(18.dp),
    )
    KeyRole.UTILITY -> ButtonShapes(
        shape = RoundedCornerShape(22.dp),
        pressedShape = CircleShape,
    )
    else -> ButtonDefaults.shapesFor(height)
}
