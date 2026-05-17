package com.example.nammasantheledger.data

import kotlinx.coroutines.flow.Flow
import java.util.Calendar

class LedgerRepository(private val dao: LedgerDao) {
    fun observeCustomerBalances(query: String): Flow<List<CustomerBalance>> =
        dao.observeCustomerBalances(query.trim())

    fun observeTotalOutstanding(): Flow<Int> = dao.observeTotalOutstanding()

    fun observeTodaySummary(): Flow<DailySummary> {
        val calendar = Calendar.getInstance()
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        val start = calendar.timeInMillis
        calendar.add(Calendar.DAY_OF_YEAR, 1)
        val end = calendar.timeInMillis - 1
        return dao.observeDailySummary(start, end)
    }

    fun observeRecentTransactions(customerId: Long): Flow<List<LedgerTransaction>> =
        dao.observeRecentTransactions(customerId)

    fun observeAllTransactions(): Flow<List<TransactionWithCustomer>> =
        dao.observeAllTransactions()

    suspend fun deleteCustomer(customerId: Long) {
        dao.deleteCustomer(customerId)
    }

    suspend fun updateCustomer(customerId: Long, name: String, phone: String) {
        val cleanName = name.trim()
        require(cleanName.isNotBlank()) { "Customer name required" }
        dao.updateCustomer(customerId, cleanName, phone.trim())
    }

    suspend fun addTransaction(customerName: String, phone: String, amount: Int, type: String): Long {
        val cleanName = customerName.trim()
        require(cleanName.isNotBlank()) { "Customer name required" }
        require(amount > 0) { "Amount must be above zero" }

        val cleanPhone = phone.trim()
        val existingCustomer = dao.getCustomerByName(cleanName)
        val customerId = existingCustomer?.id
            ?: dao.upsertCustomer(CustomerEntity(name = cleanName, phone = cleanPhone))

        if (existingCustomer != null && cleanPhone.isNotBlank() && cleanPhone != existingCustomer.phone) {
            dao.updateCustomerPhone(customerId, cleanPhone)
        }

        dao.insertTransaction(
            LedgerTransaction(
                customerId = customerId,
                amount = amount,
                type = type
            )
        )

        return customerId
    }
}
