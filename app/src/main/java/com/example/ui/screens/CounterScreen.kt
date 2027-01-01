package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothDisabled
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BluetoothStatus
import com.example.data.TokenPrinterUiState
import com.example.ui.components.ReceiptPreviewCard
import com.example.ui.theme.LocalTokenStatusColors

@Composable
fun CounterScreen(
    state: TokenPrinterUiState,
    nameFocusRequester: FocusRequester,
    onShopNameChange: (String) -> Unit,
    onCustomerNameChange: (String) -> Unit,
    onCustomerPhoneChange: (String) -> Unit,
    onPrintClick: () -> Unit,
    onReprintLastClick: () -> Unit,
    onSelectPrinterClick: () -> Unit,
    onResetTokenClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
    ) {
        val isWide = maxWidth >= 680.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = if (isWide) 960.dp else 560.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                PrinterStatusStrip(
                    selectedPrinterName = state.selectedPrinterName,
                    bluetoothStatus = state.bluetoothStatus,
                    onClick = onSelectPrinterClick
                )

                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        ReceiptPreviewCard(
                            shopName = state.shopName,
                            nextToken = state.nextToken,
                            maxToken = state.maxToken,
                            customerName = state.customerName,
                            customerPhone = state.customerPhone,
                            isPrinting = state.isPrinting,
                            printSuccessPulse = state.printSuccessPulse,
                            modifier = Modifier.weight(0.92f)
                        )
                        CounterFormPanel(
                            state = state,
                            nameFocusRequester = nameFocusRequester,
                            onShopNameChange = onShopNameChange,
                            onCustomerNameChange = onCustomerNameChange,
                            onCustomerPhoneChange = onCustomerPhoneChange,
                            onPrintClick = onPrintClick,
                            onReprintLastClick = onReprintLastClick,
                            onResetTokenClick = onResetTokenClick,
                            modifier = Modifier.weight(1.08f)
                        )
                    }
                } else {
                    ReceiptPreviewCard(
                        shopName = state.shopName,
                        nextToken = state.nextToken,
                        maxToken = state.maxToken,
                        customerName = state.customerName,
                        customerPhone = state.customerPhone,
                        isPrinting = state.isPrinting,
                        printSuccessPulse = state.printSuccessPulse
                    )
                    CounterFormPanel(
                        state = state,
                        nameFocusRequester = nameFocusRequester,
                        onShopNameChange = onShopNameChange,
                        onCustomerNameChange = onCustomerNameChange,
                        onCustomerPhoneChange = onCustomerPhoneChange,
                        onPrintClick = onPrintClick,
                        onReprintLastClick = onReprintLastClick,
                        onResetTokenClick = onResetTokenClick
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun PrinterStatusStrip(
    selectedPrinterName: String,
    bluetoothStatus: BluetoothStatus,
    onClick: () -> Unit
) {
    val statusColors = LocalTokenStatusColors.current
    val isReady = selectedPrinterName.isNotBlank() && bluetoothStatus == BluetoothStatus.Ready
    val displayName = selectedPrinterName.ifBlank { stringResource(R.string.printer_not_selected) }

    val badgeContainer = if (isReady) statusColors.successContainer else statusColors.warningContainer
    val badgeAccent = if (isReady) statusColors.success else statusColors.warning

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("printer_status_strip"),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .background(color = badgeContainer, shape = CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isReady) Icons.Rounded.Bluetooth else Icons.Rounded.BluetoothDisabled,
                    contentDescription = null,
                    tint = badgeAccent,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.printer_status_label, displayName),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = when (bluetoothStatus) {
                        BluetoothStatus.Ready -> if (selectedPrinterName.isNotBlank()) {
                            stringResource(R.string.bt_status_ready)
                        } else {
                            stringResource(R.string.select_printer_button)
                        }
                        BluetoothStatus.Disabled -> stringResource(R.string.bt_status_off)
                        BluetoothStatus.NoPermission -> stringResource(R.string.bt_status_no_permission)
                        BluetoothStatus.Unavailable -> stringResource(R.string.bt_status_unavailable)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = badgeAccent
                )
            }
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(
                    text = if (selectedPrinterName.isNotBlank()) {
                        stringResource(R.string.change_printer)
                    } else {
                        "Select"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun CounterFormPanel(
    state: TokenPrinterUiState,
    nameFocusRequester: FocusRequester,
    onShopNameChange: (String) -> Unit,
    onCustomerNameChange: (String) -> Unit,
    onCustomerPhoneChange: (String) -> Unit,
    onPrintClick: () -> Unit,
    onReprintLastClick: () -> Unit,
    onResetTokenClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = MaterialTheme.colorScheme.surface,
        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
        focusedBorderColor = MaterialTheme.colorScheme.secondary,
        unfocusedBorderColor = MaterialTheme.colorScheme.outline
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Entry card
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = state.shopName,
                    onValueChange = onShopNameChange,
                    label = { Text(stringResource(R.string.shop_name_label)) },
                    placeholder = { Text(stringResource(R.string.shop_name_placeholder)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Storefront,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = { focusManager.moveFocus(FocusDirection.Down) }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("shop_name_input")
                )

                OutlinedTextField(
                    value = state.customerName,
                    onValueChange = onCustomerNameChange,
                    label = { Text(stringResource(R.string.customer_name_label)) },
                    placeholder = { Text(stringResource(R.string.customer_name_placeholder)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    trailingIcon = {
                        if (state.customerName.isNotEmpty()) {
                            IconButton(
                                onClick = { onCustomerNameChange("") },
                                modifier = Modifier.testTag("clear_name_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Clear name",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = { focusManager.moveFocus(FocusDirection.Down) }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(nameFocusRequester)
                        .testTag("customer_name_input")
                )

                OutlinedTextField(
                    value = state.customerPhone,
                    onValueChange = onCustomerPhoneChange,
                    label = { Text(stringResource(R.string.customer_phone_label)) },
                    placeholder = { Text(stringResource(R.string.customer_phone_placeholder)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Phone,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    trailingIcon = {
                        if (state.customerPhone.isNotEmpty()) {
                            IconButton(
                                onClick = { onCustomerPhoneChange("") },
                                modifier = Modifier.testTag("clear_phone_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Clear phone",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Phone,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            focusManager.clearFocus()
                            onPrintClick()
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("customer_phone_input")
                )
            }
        }

        // Primary CTA: PRINT TOKEN
        Button(
            onClick = {
                focusManager.clearFocus()
                onPrintClick()
            },
            enabled = !state.isPrinting,
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ),
            elevation = ButtonDefaults.buttonElevation(
                defaultElevation = 4.dp,
                pressedElevation = 1.dp
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .testTag("print_token_button")
        ) {
            if (state.isPrinting) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    strokeWidth = 2.5.dp,
                    color = MaterialTheme.colorScheme.onPrimary
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.printing_in_progress),
                    style = MaterialTheme.typography.labelLarge
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Print,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.print_token_button),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        // Secondary action: Reprint last token
        FilledTonalButton(
            onClick = onReprintLastClick,
            enabled = !state.isPrinting,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.filledTonalButtonColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 50.dp)
                .testTag("reprint_last_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.Replay,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (state.lastToken != null) {
                    "${stringResource(R.string.reprint_last_button)} (#${state.lastToken.tokenNumber})"
                } else {
                    stringResource(R.string.reprint_last_button)
                },
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Reset token counter button
        OutlinedButton(
            onClick = onResetTokenClick,
            enabled = !state.isPrinting,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("reset_token_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.RestartAlt,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.reset_token_button),
                style = MaterialTheme.typography.labelMedium
            )
        }
    }
}
