package com.finter.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.finter.app.data.local.entity.CategoryEntity
import com.finter.app.data.local.entity.TransactionType
import com.finter.app.data.preferences.VaultSettings
import com.finter.app.domain.CurrencyCatalog
import com.finter.app.security.HardwareBacking
import com.finter.app.security.VaultSecurityInfo
import com.finter.app.ui.components.CreateCategorySheet
import com.finter.app.ui.theme.ExpressiveCatalog
import java.util.Locale

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)
@Composable
fun VaultSecurityScreen(
    settings: VaultSettings,
    securityInfo: VaultSecurityInfo,
    categories: List<CategoryEntity>,
    canUseBiometrics: Boolean,
    onToggleBiometric: (Boolean) -> Unit,
    onToggleScreenPrivacy: (Boolean) -> Unit,
    onToggleInstantLog: (Boolean) -> Unit,
    onSelectCurrency: (String) -> Unit,
    onCreateCategory: (
        name: String,
        iconKey: String,
        shapeKey: String,
        colorHex: Long,
        type: TransactionType,
    ) -> Unit,
    onArchiveCategory: (Long) -> Unit,
    onRequestCsvExport: () -> Unit,
    onClearAllTransactions: () -> Unit,
    modifier: Modifier = Modifier,
    systemBarsPadding: PaddingValues = PaddingValues(0.dp),
) {
    var showSecurityDetails by remember { mutableStateOf(false) }
    var showCurrencySheet by remember { mutableStateOf(false) }
    var showCategoriesSheet by remember { mutableStateOf(false) }
    var showCreateCategorySheet by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }
    var showExportWarning by remember { mutableStateOf(false) }

    val shieldShape = MaterialShapes.SoftBurst.toShape()
    val backingLabel = when (securityInfo.hardwareBacking) {
        HardwareBacking.STRONGBOX -> "StrongBox HSM"
        HardwareBacking.TRUSTED_ENVIRONMENT -> "Hardware TEE Keystore"
        HardwareBacking.SOFTWARE_OR_UNKNOWN -> "Android Keystore"
    }
    val sizeKb = String.format(Locale.getDefault(), "%.1f KB", securityInfo.databaseSizeBytes / 1024f)
    val currentCurrency = remember(settings.currencyCode) {
        CurrencyCatalog.findByCode(settings.currencyCode)
    }

    val layoutDirection = LocalLayoutDirection.current

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .consumeWindowInsets(systemBarsPadding),
        contentPadding = PaddingValues(
            start = systemBarsPadding.calculateStartPadding(layoutDirection) + 16.dp,
            end = systemBarsPadding.calculateEndPadding(layoutDirection) + 16.dp,
            top = systemBarsPadding.calculateTopPadding() + 68.dp,
            bottom = systemBarsPadding.calculateBottomPadding() + 104.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Compact Vault Status Card (expandable telemetry keeps default view clean)
        item(key = "encryption_card") {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(shieldShape)
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(24.dp),
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Local Vault Active",
                                style = MaterialTheme.typography.titleLarge,
                            )
                            Text(
                                text = "Offline • AES-256 • $sizeKb",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        IconButton(onClick = { showSecurityDetails = !showSecurityDetails }) {
                            Icon(
                                imageVector = if (showSecurityDetails) {
                                    Icons.Rounded.ExpandLess
                                } else {
                                    Icons.Rounded.ExpandMore
                                },
                                contentDescription = "Toggle encryption details",
                            )
                        }
                    }

                    AnimatedVisibility(visible = showSecurityDetails) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(top = 4.dp),
                        ) {
                            TelemetryRow(
                                icon = Icons.Rounded.Security,
                                label = "Database Cipher",
                                value = securityInfo.databaseCipherSuite,
                            )
                            TelemetryRow(
                                icon = Icons.Rounded.Key,
                                label = "Key Wrap",
                                value = "${securityInfo.keyWrapAlgorithm} ($backingLabel)",
                            )
                        }
                    }
                }
            }
        }

        // Clean Protection Toggles
        item(key = "security_toggles") {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SettingToggleRow(
                        icon = Icons.Rounded.Fingerprint,
                        title = "Biometric / PIN Lock",
                        subtitle = if (canUseBiometrics) {
                            "Lock vault when leaving app"
                        } else {
                            "Set a screen lock in Android Settings first"
                        },
                        checked = settings.biometricLockEnabled,
                        enabled = canUseBiometrics,
                        onCheckedChange = onToggleBiometric,
                    )

                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 18.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                    )

                    SettingToggleRow(
                        icon = Icons.Rounded.VisibilityOff,
                        title = "Hide in Recents",
                        subtitle = "Block screenshots and switcher previews",
                        checked = settings.screenPrivacyEnabled,
                        enabled = true,
                        onCheckedChange = onToggleScreenPrivacy,
                    )

                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 18.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                    )

                    SettingToggleRow(
                        icon = Icons.Rounded.FlashOn,
                        title = "1-Tap Instant Log",
                        subtitle = "Save immediately on category tap",
                        checked = settings.instantLogOnCategoryTap,
                        enabled = true,
                        onCheckedChange = onToggleInstantLog,
                    )
                }
            }
        }

        // Clean Preferences Rows (Currency & Categories open sheets on tap)
        item(key = "preferences_rows") {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    ActionPreferenceRow(
                        icon = Icons.Rounded.CurrencyExchange,
                        title = "Currency",
                        valueLabel = "${currentCurrency.symbol} ${currentCurrency.code}",
                        onClick = { showCurrencySheet = true },
                    )

                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 18.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                    )

                    ActionPreferenceRow(
                        icon = Icons.Rounded.Category,
                        title = "Categories",
                        valueLabel = "${categories.size} active",
                        onClick = { showCategoriesSheet = true },
                    )
                }
            }
        }

        // Data Actions
        item(key = "vault_actions") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(
                    onClick = { showExportWarning = true },
                    shape = CircleShape,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Export CSV")
                }

                Button(
                    onClick = { showClearConfirm = true },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteForever,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Clear Ledger")
                }
            }
        }
    }

    if (showCurrencySheet) {
        CurrencyPickerSheet(
            selectedCode = settings.currencyCode,
            onSelect = { code ->
                onSelectCurrency(code)
                showCurrencySheet = false
            },
            onDismiss = { showCurrencySheet = false },
        )
    }

    if (showCategoriesSheet) {
        ManageCategoriesSheet(
            categories = categories,
            onDismiss = { showCategoriesSheet = false },
            onArchiveCategory = onArchiveCategory,
            onRequestCreate = {
                showCategoriesSheet = false
                showCreateCategorySheet = true
            },
        )
    }

    if (showCreateCategorySheet) {
        CreateCategorySheet(
            initialType = TransactionType.EXPENSE,
            onDismiss = { showCreateCategorySheet = false },
            onCreate = { name, iconKey, shapeKey, colorHex, type ->
                onCreateCategory(name, iconKey, shapeKey, colorHex, type)
                showCreateCategorySheet = false
            },
        )
    }

    if (showExportWarning) {
        AlertDialog(
            onDismissRequest = { showExportWarning = false },
            title = { Text("Export Plaintext CSV?") },
            text = {
                Text(
                    "Your Finter vault is encrypted locally, but an exported CSV file is readable plaintext. Store or delete the exported file safely.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showExportWarning = false
                        onRequestCsvExport()
                    },
                ) {
                    Text("Export")
                }
            },
            dismissButton = {
                TextButton(onClick = { showExportWarning = false }) {
                    Text("Cancel")
                }
            },
        )
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("Clear all transactions?") },
            text = {
                Text("This permanently removes all logged expenses and income from the encrypted SQLCipher database. Categories stay intact.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onClearAllTransactions()
                        showClearConfirm = false
                    },
                ) {
                    Text(
                        text = "Delete All",
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text("Cancel")
                }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CurrencyPickerSheet(
    selectedCode: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "Currency",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(bottom = 6.dp),
            )
            CurrencyCatalog.supported.forEach { option ->
                val isSelected = option.code == selectedCode
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onSelect(option.code) },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "${option.symbol}  ${option.code} — ${option.name}",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        )
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Selected",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ManageCategoriesSheet(
    categories: List<CategoryEntity>,
    onDismiss: () -> Unit,
    onArchiveCategory: (Long) -> Unit,
    onRequestCreate: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Categories",
                    style = MaterialTheme.typography.titleLarge,
                )
                TextButton(onClick = onRequestCreate) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("New")
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                categories.forEach { category ->
                    val shape = ExpressiveCatalog.rememberShape(category.shapeKey)
                    val color = ExpressiveCatalog.colorFromHex(category.colorHex)
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, color.copy(alpha = 0.3f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 10.dp, end = 8.dp, top = 7.dp, bottom = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(shape)
                                    .background(color.copy(alpha = 0.22f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = ExpressiveCatalog.iconFor(category.iconKey),
                                    contentDescription = null,
                                    tint = color,
                                    modifier = Modifier.size(12.dp),
                                )
                            }
                            Text(
                                text = category.name,
                                style = MaterialTheme.typography.labelMedium,
                            )
                            if (!category.isDefault) {
                                IconButton(
                                    onClick = { onArchiveCategory(category.id) },
                                    modifier = Modifier.size(22.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Archive,
                                        contentDescription = "Archive ${category.name}",
                                        modifier = Modifier.size(14.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TelemetryRow(
    icon: ImageVector,
    label: String,
    value: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
        )
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}

@Composable
private fun SettingToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
        )
    }
}

@Composable
private fun ActionPreferenceRow(
    icon: ImageVector,
    title: String,
    valueLabel: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp),
        )
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = valueLabel,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
    }
}
