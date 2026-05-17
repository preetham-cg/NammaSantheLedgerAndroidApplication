package com.example.nammasantheledger.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface LedgerDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomer(customer: CustomerEntity): Long

    @Insert
    suspend fun insertTransaction(transaction: LedgerTransaction)

    @Query("SELECT * FROM customers WHERE name = :name LIMIT 1")
    suspend fun getCustomerByName(name: String): CustomerEntity?

    @Query("UPDATE customers SET phone = :phone WHERE id = :customerId AND :phone != ''")
    suspend fun updateCustomerPhone(customerId: Long, phone: String)

    @Query("UPDATE customers SET name = :name, phone = :phone WHERE id = :customerId")
    suspend fun updateCustomer(customerId: Long, name: String, phone: String)

    @Query("DELETE FROM customers WHERE id = :customerId")
    suspend fun deleteCustomer(customerId: Long)

    @Query(
        """
        SELECT
            c.id AS customerId,
            c.name AS name,
            c.phone AS phone,
            COALESCE(SUM(CASE
                WHEN t.type = 'CREDIT' THEN t.amount
                WHEN t.type = 'PAYMENT' THEN -t.amount
                ELSE 0
            END), 0) AS balance
        FROM customers c
        LEFT JOIN transactions t ON c.id = t.customerId
        WHERE c.name LIKE '%' || :query || '%'
        GROUP BY c.id
        ORDER BY balance DESC, c.name COLLATE NOCASE ASC
        """
    )
    fun observeCustomerBalances(query: String): Flow<List<CustomerBalance>>

    @Query(
        """
        SELECT COALESCE(SUM(CASE WHEN balance > 0 THEN balance ELSE 0 END), 0)
        FROM (
            SELECT COALESCE(SUM(CASE
                WHEN type = 'CREDIT' THEN amount
                WHEN type = 'PAYMENT' THEN -amount
                ELSE 0
            END), 0) AS balance
            FROM transactions
            GROUP BY customerId
        )
        """
    )
    fun observeTotalOutstanding(): Flow<Int>

    @Query(
        """
        SELECT
            COALESCE(SUM(CASE WHEN type = 'CREDIT' THEN amount ELSE 0 END), 0) AS creditTotal,
            COALESCE(SUM(CASE WHEN type = 'PAYMENT' THEN amount ELSE 0 END), 0) AS paymentTotal
        FROM transactions
        WHERE createdAt BETWEEN :startMillis AND :endMillis
        """
    )
    fun observeDailySummary(startMillis: Long, endMillis: Long): Flow<DailySummary>

    @Query(
        """
        SELECT * FROM transactions
        WHERE customerId = :customerId
        ORDER BY createdAt DESC
        """
    )
    fun observeRecentTransactions(customerId: Long): Flow<List<LedgerTransaction>>

    @Query(
        """
        SELECT
            t.id AS id,
            t.customerId AS customerId,
            c.name AS customerName,
            c.phone AS phone,
            t.amount AS amount,
            t.type AS type,
            t.note AS note,
            t.createdAt AS createdAt
        FROM transactions t
        INNER JOIN customers c ON c.id = t.customerId
        ORDER BY t.createdAt DESC
        """
    )
    fun observeAllTransactions(): Flow<List<TransactionWithCustomer>>
}
