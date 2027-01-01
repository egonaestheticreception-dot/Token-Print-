package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.AppTab
import com.example.data.BluetoothStatus
import com.example.data.EscPosPrinter
import com.example.data.PairedPrinter
import com.example.data.TokenPreferencesStore
import com.example.data.TokenPrinterUiState
import com.example.data.TokenRecord
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface UiFeedbackEvent {
    data class Message(val text: String, val isError: Boolean = false) : UiFeedbackEvent
    data object RequestBluetoothPermission : UiFeedbackEvent
    data object TriggerHapticSuccess : UiFeedbackEvent
    data object FocusCustomerName : UiFeedbackEvent
}

class TokenPrinterViewModel(application: Application) : AndroidViewModel(application) {

    private val store = TokenPreferencesStore(application)
    private val printer = EscPosPrinter(application)

    private val _uiState = MutableStateFlow(
        TokenPrinterUiState(
            shopName = store.loadShopName(),
            nextToken = store.loadNextToken(),
            maxToken = store.loadMaxToken(),
            selectedPrinterName = store.loadPrinterName(),
            selectedPrinterAddress = store.loadPrinterAddress(),
            lastToken = store.loadLastToken(),
            history = store.loadHistory()
        )
    )
    val uiState: StateFlow<TokenPrinterUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<UiFeedbackEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<UiFeedbackEvent> = _events.asSharedFlow()

    init {
        refreshBluetoothState()
    }

    private fun str(resId: Int, vararg args: Any): String {
        return getApplication<Application>().getString(resId, *args)
    }

    fun setActiveTab(tab: AppTab) {
        _uiState.update { it.copy(activeTab = tab) }
        if (tab == AppTab.PRINTER) {
            refreshBluetoothState()
        }
    }

    fun onShopNameChange(value: String) {
        _uiState.update { it.copy(shopName = value) }
        store.saveShopName(value)
    }

    fun saveShopNameExplicitly() {
        val trimmed = _uiState.value.shopName.trim()
        _uiState.update { it.copy(shopName = trimmed) }
        store.saveShopName(trimmed)
        _events.tryEmit(UiFeedbackEvent.Message(str(R.string.msg_shop_saved)))
    }

    fun onCustomerNameChange(value: String) {
        _uiState.update { it.copy(customerName = value) }
    }

    fun onCustomerPhoneChange(value: String) {
        _uiState.update { it.copy(customerPhone = value) }
    }

    fun onSearchQueryChange(value: String) {
        _uiState.update { it.copy(historySearchQuery = value) }
    }

    fun refreshBluetoothState() {
        val status = printer.getBluetoothStatus()
        val paired = if (status == BluetoothStatus.Ready) {
            printer.getPairedPrinters().getOrDefault(emptyList())
        } else {
            emptyList()
        }
        _uiState.update {
            it.copy(
                bluetoothStatus = status,
                pairedPrinters = paired
            )
        }
    }

    fun openPrinterPicker() {
        refreshBluetoothState()
        when (_uiState.value.bluetoothStatus) {
            BluetoothStatus.Unavailable -> {
                _events.tryEmit(
                    UiFeedbackEvent.Message(str(R.string.msg_no_bluetooth_hardware), isError = true)
                )
            }
            BluetoothStatus.NoPermission -> {
                _events.tryEmit(UiFeedbackEvent.RequestBluetoothPermission)
            }
            BluetoothStatus.Disabled -> {
                _events.tryEmit(
                    UiFeedbackEvent.Message(str(R.string.msg_bluetooth_off), isError = true)
                )
            }
            BluetoothStatus.Ready -> {
                if (_uiState.value.pairedPrinters.isEmpty()) {
                    _events.tryEmit(
                        UiFeedbackEvent.Message(
                            str(R.string.msg_no_paired_printers),
                            isError = true
                        )
                    )
                } else {
                    _uiState.update { it.copy(showPrinterDialog = true) }
                }
            }
        }
    }

    fun dismissPrinterDialog() {
        _uiState.update { it.copy(showPrinterDialog = false) }
    }

    fun selectPrinter(device: PairedPrinter) {
        store.savePrinter(device.name, device.address)
        _uiState.update {
            it.copy(
                selectedPrinterName = device.name,
                selectedPrinterAddress = device.address,
                showPrinterDialog = false
            )
        }
        _events.tryEmit(
            UiFeedbackEvent.Message(str(R.string.msg_printer_saved, device.name))
        )
    }

    fun openResetDialog() {
        _uiState.update { it.copy(showResetDialog = true) }
    }

    fun dismissResetDialog() {
        _uiState.update { it.copy(showResetDialog = false) }
    }

    fun confirmResetCounter() {
        store.saveNextToken(1)
        _uiState.update {
            it.copy(
                nextToken = 1,
                showResetDialog = false
            )
        }
        _events.tryEmit(UiFeedbackEvent.Message(str(R.string.msg_reset_done)))
    }

    fun openClearHistoryDialog() {
        _uiState.update { it.copy(showClearHistoryDialog = true) }
    }

    fun dismissClearHistoryDialog() {
        _uiState.update { it.copy(showClearHistoryDialog = false) }
    }

    fun confirmClearHistory() {
        store.clearHistory()
        _uiState.update {
            it.copy(
                history = emptyList(),
                historySearchQuery = "",
                showClearHistoryDialog = false
            )
        }
    }

    fun updateMaxToken(limit: Int) {
        store.saveMaxToken(limit)
        _uiState.update {
            it.copy(
                maxToken = store.loadMaxToken(),
                nextToken = store.loadNextToken()
            )
        }
    }

    fun printNewToken() {
        val state = _uiState.value
        if (state.isPrinting) return

        val name = state.customerName.trim()
        val phone = state.customerPhone.trim()
        if (name.isEmpty() || phone.isEmpty()) {
            _events.tryEmit(
                UiFeedbackEvent.Message(str(R.string.msg_fill_name_phone), isError = true)
            )
            return
        }

        val tokenNumber = state.nextToken
        val nowMs = System.currentTimeMillis()
        val formattedDate = EscPosPrinter.formatTimestamp(nowMs)
        val record = TokenRecord(
            tokenNumber = tokenNumber,
            customerName = name,
            customerPhone = phone,
            formattedDate = formattedDate,
            timestampMs = nowMs
        )

        executePrint(
            tokenNumber = tokenNumber,
            customerName = name,
            customerPhone = phone,
            formattedDate = formattedDate,
            successMessage = str(R.string.msg_print_success, tokenNumber),
            onSuccess = {
                val max = _uiState.value.maxToken
                val nextValue = if (tokenNumber >= max) 1 else tokenNumber + 1
                store.recordPrintedToken(record, nextValue)
                _uiState.update { current ->
                    current.copy(
                        nextToken = nextValue,
                        lastToken = record,
                        history = store.loadHistory(),
                        customerName = "",
                        customerPhone = "",
                        printSuccessPulse = current.printSuccessPulse + 1
                    )
                }
                _events.tryEmit(UiFeedbackEvent.FocusCustomerName)
            }
        )
    }

    fun reprintLastToken() {
        val last = _uiState.value.lastToken
        if (last == null || last.tokenNumber <= 0) {
            _events.tryEmit(
                UiFeedbackEvent.Message(str(R.string.msg_no_last_token), isError = true)
            )
            return
        }
        reprintToken(last)
    }

    fun reprintToken(record: TokenRecord) {
        if (_uiState.value.isPrinting) return
        executePrint(
            tokenNumber = record.tokenNumber,
            customerName = record.customerName,
            customerPhone = record.customerPhone,
            formattedDate = record.formattedDate,
            successMessage = str(R.string.msg_reprint_success, record.tokenNumber),
            onSuccess = {
                _uiState.update { it.copy(printSuccessPulse = it.printSuccessPulse + 1) }
            }
        )
    }

    fun testPrint() {
        if (_uiState.value.isPrinting) return
        val formattedDate = EscPosPrinter.formatTimestamp()
        executePrint(
            tokenNumber = _uiState.value.nextToken,
            customerName = "Test Receipt",
            customerPhone = "0000000000",
            formattedDate = formattedDate,
            successMessage = str(R.string.msg_test_print_success),
            onSuccess = {
                _uiState.update { it.copy(printSuccessPulse = it.printSuccessPulse + 1) }
            }
        )
    }

    private fun executePrint(
        tokenNumber: Int,
        customerName: String,
        customerPhone: String,
        formattedDate: String,
        successMessage: String,
        onSuccess: () -> Unit
    ) {
        refreshBluetoothState()
        val state = _uiState.value
        val address = state.selectedPrinterAddress
        if (address.isNullOrBlank() || !printer.hasConnectPermission() || state.bluetoothStatus != BluetoothStatus.Ready) {
            openPrinterPicker()
            return
        }

        val shopTitle = state.shopName.trim()
        store.saveShopName(shopTitle)

        viewModelScope.launch {
            _uiState.update { it.copy(isPrinting = true) }
            val result = printer.printReceipt(
                printerAddress = address,
                shopTitle = shopTitle,
                tokenNumber = tokenNumber,
                customerName = customerName,
                customerPhone = customerPhone,
                formattedDate = formattedDate
            )
            _uiState.update { it.copy(isPrinting = false) }

            result.fold(
                onSuccess = {
                    onSuccess()
                    _events.tryEmit(UiFeedbackEvent.TriggerHapticSuccess)
                    _events.tryEmit(UiFeedbackEvent.Message(successMessage, isError = false))
                },
                onFailure = { error ->
                    val errText = error.message ?: "Connection failed"
                    _events.tryEmit(
                        UiFeedbackEvent.Message(
                            str(R.string.msg_print_failed, errText),
                            isError = true
                        )
                    )
                }
            )
        }
    }
}
