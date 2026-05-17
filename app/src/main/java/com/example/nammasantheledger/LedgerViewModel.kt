package com.example.nammasantheledger

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.nammasantheledger.data.CustomerBalance
import com.example.nammasantheledger.data.DailySummary
import com.example.nammasantheledger.data.LedgerRepository
import com.example.nammasantheledger.data.LedgerTransaction
import com.example.nammasantheledger.data.TYPE_CREDIT
import com.example.nammasantheledger.data.TYPE_PAYMENT
import com.example.nammasantheledger.data.TransactionWithCustomer
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class LedgerUiState(
    val query: String = "",
    val selectedCustomerId: Long? = null,
    val selectedCustomerName: String = "",
    val selectedPhone: String = "",
    val amountText: String = "",
    val totalOutstanding: Int = 0,
    val todayCredit: Int = 0,
    val todayPayments: Int = 0,
    val customers: List<CustomerBalance> = emptyList(),
    val selectedTransactions: List<LedgerTransaction> = emptyList(),
    val allTransactions: List<TransactionWithCustomer> = emptyList(),
    val message: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class LedgerViewModel(private val repository: LedgerRepository) : ViewModel() {
    private val query = MutableStateFlow("")
    private val selectedCustomerName = MutableStateFlow("")
    private val selectedPhone = MutableStateFlow("")
    private val selectedCustomerId = MutableStateFlow<Long?>(null)
    private val amountText = MutableStateFlow("")
    private val message = MutableStateFlow<String?>(null)

    private val customers = query.flatMapLatest(repository::observeCustomerBalances)
    private val outstanding = repository.observeTotalOutstanding()
    private val todaySummary = repository.observeTodaySummary()
    private val allTransactions = repository.observeAllTransactions()
    private val selectedTransactions = selectedCustomerId.flatMapLatest { customerId ->
        if (customerId == null) flowOf(emptyList()) else repository.observeRecentTransactions(customerId)
    }

    val uiState: StateFlow<LedgerUiState> = combine(
        query,
        selectedCustomerName,
        selectedPhone,
        amountText,
        outstanding,
        todaySummary,
        customers,
        selectedTransactions,
        allTransactions,
        message
    ) { values ->
        val daily = values[5] as DailySummary
        @Suppress("UNCHECKED_CAST")
        LedgerUiState(
            query = values[0] as String,
            selectedCustomerId = selectedCustomerId.value,
            selectedCustomerName = values[1] as String,
            selectedPhone = values[2] as String,
            amountText = values[3] as String,
            totalOutstanding = values[4] as Int,
            todayCredit = daily.creditTotal,
            todayPayments = daily.paymentTotal,
            customers = values[6] as List<CustomerBalance>,
            selectedTransactions = values[7] as List<LedgerTransaction>,
            allTransactions = values[8] as List<TransactionWithCustomer>,
            message = values[9] as String?
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LedgerUiState())

    fun updateSearch(value: String) {
        query.value = value
    }

    fun selectCustomer(customer: CustomerBalance) {
        selectedCustomerId.value = customer.customerId
        selectedCustomerName.value = customer.name
        selectedPhone.value = customer.phone
        message.value = null
    }

    fun updateCustomerName(value: String) {
        selectedCustomerName.value = value
    }

    fun updatePhone(value: String) {
        selectedPhone.value = value
    }

    fun pressKey(key: String) {
        when (key) {
            "C" -> amountText.value = ""
            "DEL" -> amountText.value = amountText.value.dropLast(1)
            else -> if (amountText.value.length < 7) amountText.value += key
        }
    }

    fun addCredit() = save(TYPE_CREDIT)

    fun recordPayment() = save(TYPE_PAYMENT)

    fun clearMessage() {
        message.value = null
    }

    fun clearSelectedCustomer() {
        selectedCustomerId.value = null
        selectedCustomerName.value = ""
        selectedPhone.value = ""
        amountText.value = ""
    }

    fun updateSelectedCustomer() {
        val customerId = selectedCustomerId.value
        if (customerId == null) {
            message.value = "Select a customer first"
            return
        }

        viewModelScope.launch {
            runCatching {
                repository.updateCustomer(
                    customerId = customerId,
                    name = selectedCustomerName.value,
                    phone = selectedPhone.value
                )
            }.onSuccess {
                message.value = "Customer updated"
            }.onFailure {
                message.value = it.message ?: "Could not update customer"
            }
        }
    }

    fun deleteCustomer(customer: CustomerBalance) {
        viewModelScope.launch {
            runCatching {
                repository.deleteCustomer(customer.customerId)
            }.onSuccess {
                if (selectedCustomerId.value == customer.customerId) {
                    selectedCustomerId.value = null
                    selectedCustomerName.value = ""
                    selectedPhone.value = ""
                    amountText.value = ""
                }
                message.value = "Customer deleted"
            }.onFailure {
                message.value = it.message ?: "Could not delete customer"
            }
        }
    }

    private fun save(type: String) {
        val amount = amountText.value.toIntOrNull() ?: 0
        viewModelScope.launch {
            runCatching {
                repository.addTransaction(
                    customerName = selectedCustomerName.value,
                    phone = selectedPhone.value,
                    amount = amount,
                    type = type
                )
            }.onSuccess { customerId ->
                selectedCustomerId.value = customerId
                amountText.value = ""
                message.value = if (type == TYPE_CREDIT) "Udari Added Successfully" else "Payment Recorded"
            }.onFailure {
                message.value = it.message ?: "Could not save transaction"
            }
        }
    }
}

class LedgerViewModelFactory(
    private val repository: LedgerRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return LedgerViewModel(repository) as T
    }
}
