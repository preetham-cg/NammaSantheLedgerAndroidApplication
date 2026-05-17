package com.example.nammasantheledger.data

data class TransactionWithCustomer(
    val id: Long,
    val customerId: Long,
    val customerName: String,
    val phone: String,
    val amount: Int,
    val type: String,
    val note: String,
    val createdAt: Long
)
