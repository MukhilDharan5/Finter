package com.finter.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonShapes
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.finter.app.data.local.entity.CategoryEntity
import com.finter.app.data.local.entity.TransactionType
import com.finter.app.ui.theme.ExpressiveCatalog
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val DATE_PICKER_FORMATTER = DateTimeFormatter.ofPattern("MMM d")

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)
@Composable
fun CategoryPickerDeck(
    categories: List<CategoryEntity>,
    selectedCategoryId: Long?,
    transactionType: TransactionType,
    formattedAmount: String,
    noteText: String,
    selectedTimestampMs: Long,
    instantLogEnabled: Boolean,
    onNoteChanged: (String) -> Unit,
    onDatePicked: (Long) -> Unit,
    onCategoryTapped: (CategoryEntity) -> Unit,
    onOpenCreateCategory: () -> Unit,
    onSave: () -> Unit,
    onBackToCalculator: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    var showDatePicker by remember { mutableStateOf(false) }

    val selectedCategory = remember(categories, selectedCategoryId) {
        categories.firstOrNull { it.id == selectedCategoryId }
    }

    val dateLabel = remember(selectedTimestampMs) {
        val zone = ZoneId.systemDefault()
        val picked = Instant.ofEpochMilli(selectedTimestampMs).atZone(zone).toLocalDate()
        val today = LocalDate.now(zone)
        when (picked) {
            today -> "Today"
            today.minusDays(1) -> "Yesterday"
            else -> picked.format(DATE_PICKER_FORMATTER)
        }
    }

    val motion = MaterialTheme.motionScheme

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Minimal Header + Date Chip
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = if (transactionType == TransactionType.EXPENSE) {
                    "Category"
                } else {
                    "Income source"
                },
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )

            AssistChip(
                onClick = { showDatePicker = true },
                label = { Text(dateLabel) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.CalendarToday,
                        contentDescription = "Select date",
                        modifier = Modifier.size(15.dp),
                    )
                },
            )
        }

        // Airy 3-column Category Grid
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(vertical = 2.dp),
        ) {
            items(
                items = categories,
                key = { it.id },
                contentType = { "category_tile" },
            ) { category ->
                CategoryExpressiveTile(
                    category = category,
                    isSelected = category.id == selectedCategoryId,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onCategoryTapped(category)
                    },
                )
            }

            item(key = "create_new_category", contentType = "create_tile") {
                CreateCategoryTile(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onOpenCreateCategory()
                    },
                )
            }
        }

        // Soft Borderless Note Input
        TextField(
            value = noteText,
            onValueChange = onNoteChanged,
            placeholder = { Text("Optional note...") },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.EditNote,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            singleLine = true,
            shape = RoundedCornerShape(20.dp),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                disabledIndicatorColor = Color.Transparent,
            ),
            modifier = Modifier.fillMaxWidth(),
        )

        // Bottom Confirmation Dock
        AnimatedVisibility(
            visible = selectedCategory != null || !instantLogEnabled,
            enter = slideInVertically(motion.fastSpatialSpec()) { it / 2 } +
                fadeIn(motion.fastEffectsSpec()),
            exit = slideOutVertically(motion.fastSpatialSpec()) { it / 2 } +
                fadeOut(motion.fastEffectsSpec()),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    onClick = onBackToCalculator,
                    shape = CircleShape,
                    modifier = Modifier.height(54.dp),
                ) {
                    Text("Edit")
                }

                Button(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onSave()
                    },
                    enabled = selectedCategory != null,
                    shapes = ButtonShapes(
                        shape = RoundedCornerShape(24.dp),
                        pressedShape = CircleShape,
                    ),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (selectedCategory != null) {
                            "Log $formattedAmount • ${selectedCategory.name}"
                        } else {
                            "Select a category"
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = selectedTimestampMs,
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let(onDatePicked)
                        showDatePicker = false
                    },
                ) {
                    Text("Done")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun CategoryExpressiveTile(
    category: CategoryEntity,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val accent = remember(category.colorHex) { ExpressiveCatalog.colorFromHex(category.colorHex) }
    val badgeShape = ExpressiveCatalog.rememberShape(category.shapeKey)
    val motion = MaterialTheme.motionScheme
    val tileShape = remember { RoundedCornerShape(22.dp) }

    val scaleState = animateFloatAsState(
        targetValue = if (isSelected) 1.03f else 1f,
        animationSpec = motion.fastSpatialSpec(),
        label = "categoryTileScale",
    )
    val surfaceDefault = MaterialTheme.colorScheme.surfaceContainerLow
    val containerColorState = animateColorAsState(
        targetValue = if (isSelected) accent.copy(alpha = 0.16f) else surfaceDefault,
        animationSpec = motion.fastEffectsSpec(),
        label = "categoryContainerColor",
    )
    val badgeColorState = animateColorAsState(
        targetValue = if (isSelected) accent else accent.copy(alpha = 0.16f),
        animationSpec = motion.fastEffectsSpec(),
        label = "categoryBadgeColor",
    )

    val borderModifier = if (isSelected) {
        Modifier.border(width = 1.5.dp, color = accent, shape = tileShape)
    } else {
        Modifier
    }

    Column(
        modifier = Modifier
            .graphicsLayer {
                val s = scaleState.value
                scaleX = s
                scaleY = s
            }
            .clip(tileShape)
            .drawBehind {
                drawRect(containerColorState.value)
            }
            .then(borderModifier)
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(badgeShape)
                .drawBehind {
                    drawRect(badgeColorState.value)
                },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (isSelected) Icons.Rounded.Check else ExpressiveCatalog.iconFor(category.iconKey),
                contentDescription = category.name,
                tint = if (isSelected) MaterialTheme.colorScheme.surface else accent,
                modifier = Modifier.size(22.dp),
            )
        }

        Text(
            text = category.name,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun CreateCategoryTile(
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        modifier = Modifier
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Create new category",
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(22.dp),
                )
            }

            Text(
                text = "New",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                textAlign = TextAlign.Center,
            )
        }
    }
}
