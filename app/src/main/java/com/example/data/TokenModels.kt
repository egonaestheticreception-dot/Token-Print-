package com.example.data

import androidx.compose.runtime.Immutable

@Immutable
data class TokenRecord(
    val tokenNumber: Int,
    val customerName: String,
    val customerPhone: String,
    val formattedDate: String,
    val timestampMs: Long
)

@Immutable
data class PairedPrinter(
    val name: String,
    val address: String
)

sealed interface BluetoothStatus {
    data object Unavailable : BluetoothStatus
    data object NoPermission : BluetoothStatus
    data object Disabled : BluetoothStatus
    data object Ready : BluetoothStatus
}

enum class AppTab(val route: String) {
    COUNTER("counter"),
    HISTORY("history"),
    PRINTER("printer")
}

@Immutable
data class TokenPrinterUiState(
    val activeTab: AppTab = AppTab.COUNTER,
    val shopName: String = "",
    val nextToken: Int = 1,
    val maxToken: Int = TokenPreferencesStore.DEFAULT_MAX_TOKEN,
    val customerName: String = "",
    val customerPhone: String = "",
    val selectedPrinterName: String = "",
    val selectedPrinterAddress: String? = null,
    val lastToken: TokenRecord? = null,
    val history: List<TokenRecord> = emptyList(),
    val historySearchQuery: String = "",
    val bluetoothStatus: BluetoothStatus = BluetoothStatus.Unavailable,
    val pairedPrinters: List<PairedPrinter> = emptyList(),
    val isPrinting: Boolean = false,
    val showPrinterDialog: Boolean = false,
    val showResetDialog: Boolean = false,
    val showClearHistoryDialog: Boolean = false,
    val printSuccessPulse: Int = 0
) {
    val hasLastToken: Boolean
        get() = lastToken != null && lastToken.tokenNumber > 0

    val filteredHistory: List<TokenRecord>
        get() {
            val query = historySearchQuery.trim()
            if (query.isEmpty()) return history
            return history.filter { record ->
                record.tokenNumber.toString().contains(query, ignoreCase = true) ||
                    record.customerName.contains(query, ignoreCase = true) ||
                    record.customerPhone.contains(query, ignoreCase = true)
            }
        }
}
