package com.finter.app.ui.screens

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
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)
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

    val layoutDirection = LocalLayoutDirection.current

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .consumeWindowInsets(systemBarsPadding),
        contentPadding = PaddingValues(
            start = systemBarsPadding.calculateStartPadding(layoutDirection) + 16.dp,
            end = systemBarsPadding.calculateEndPadding(layoutDirection) + 16.dp,
            top = systemBarsPadding.calculateTopPadding() + 12.dp,
            bottom = systemBarsPadding.calculateBottomPadding() + 108.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "vault_title") {
            Text(
                text = "Vault & Preferences",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }

        // Encryption Telemetry Card
        item(key = "encryption_card") {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(shieldShape)
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(26.dp),
                            )
                        }

                        Column {
                            Text(
                                text = "Local Vault Active",
                                style = MaterialTheme.typography.titleLarge,
                            )
                            Text(
                                text = "100% offline • Zero cloud sync • Encrypted at rest",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    TelemetryRow(
                        icon = Icons.Rounded.Security,
                        label = "Database Cipher",
                        value = securityInfo.databaseCipherSuite,
                    )
                    TelemetryRow(
                        icon = Icons.Rounded.Key,
                        label = "Key Protection",
                        value = "${securityInfo.keyWrapAlgorithm} ($backingLabel)",
                    )
                    TelemetryRow(
                        icon = Icons.Rounded.Shield,
                        label = "Encrypted Store Size",
                        value = sizeKb,
                    )
                }
            }
        }

        // Privacy & Workflow Toggles
        item(key = "security_toggles") {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "Protection & Flow",
                        style = MaterialTheme.typography.titleMedium,
                    )

                    SettingToggleRow(
                        icon = Icons.Rounded.Fingerprint,
                        title = "Biometric / PIN App Lock",
                        subtitle = if (canUseBiometrics) {
                            "Require fingerprint, face, or device PIN on launch"
                        } else {
                            "Configure a screen lock in Android Settings to enable"
                        },
                        checked = settings.biometricLockEnabled,
                        enabled = canUseBiometrics,
                        onCheckedChange = onToggleBiometric,
                    )

                    SettingToggleRow(
                        icon = Icons.Rounded.VisibilityOff,
                        title = "Hide Screen in Recents",
                        subtitle = "Blocks screenshots and blurs task-switcher preview",
                        checked = settings.screenPrivacyEnabled,
                        enabled = true,
                        onCheckedChange = onToggleScreenPrivacy,
                    )

                    SettingToggleRow(
                        icon = Icons.Rounded.FlashOn,
                        title = "1-Tap Instant Log",
                        subtitle = "Save immediately on category tap without pressing Log",
                        checked = settings.instantLogOnCategoryTap,
                        enabled = true,
                        onCheckedChange = onToggleInstantLog,
                    )
                }
            }
        }

        // Currency Selector
        item(key = "currency_picker") {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "Currency",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        CurrencyCatalog.supported.forEach { option ->
                            FilterChip(
                                selected = settings.currencyCode == option.code,
                                onClick = { onSelectCurrency(option.code) },
                                label = { Text("${option.symbol} ${option.code}") },
                            )
                        }
                    }
                }
            }
        }

        // Categories Manager
        item(key = "categories_manager") {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Categories",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        TextButton(onClick = { showCreateCategorySheet = true }) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Create")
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
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(1.dp, color.copy(alpha = 0.35f)),
                            ) {
                                Row(
                                    modifier = Modifier.padding(start = 10.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clip(shape)
                                            .background(color.copy(alpha = 0.25f)),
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

        // Export & Danger Zone
        item(key = "vault_actions") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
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
            .clip(RoundedCornerShape(16.dp))
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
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
