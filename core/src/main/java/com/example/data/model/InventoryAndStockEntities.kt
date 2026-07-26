package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "inventory_categories")
data class InventoryCategoryEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val categoryName: String,
    val description: String = ""
)

@Entity(tableName = "stock_transactions")
data class StockTransactionEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val productId: Int,
    val partName: String = "",
    val quantity: Double,
    val transactionType: String, // PURCHASE, SALE, JOB_USAGE, ADJUSTMENT, RETURN, TRANSFER, DAMAGE, OPENING_BALANCE
    val referenceType: String = "", // JOB_CARD, INVOICE, PURCHASE_ORDER, MANUAL
    val referenceId: String = "",
    val userId: String = "SYSTEM",
    val timestamp: Long = System.currentTimeMillis(),
    val notes: String = ""
)
