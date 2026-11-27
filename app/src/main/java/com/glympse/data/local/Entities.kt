package com.glympse.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.glympse.domain.model.AccountType
import com.glympse.domain.model.PaymentChannel
import com.glympse.domain.model.TransactionType
import kotlinx.serialization.Serializable

@Serializable
@Entity(
    tableName = "transactions",
    indices = [
        Index(value = ["utrNumber"]),
        Index(value = ["timestamp"]),
        Index(value = ["category"]),
        Index(value = ["bankName", "accountLast4"])
    ]
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val amount: Double,
    val type: TransactionType,
    val channel: PaymentChannel,
    val category: String,
    val merchantName: String,
    val vpa: String? = null,
    val bankName: String,
    val accountLast4: String? = null,
    val utrNumber: String? = null,
    val availableBalanceAfter: Double? = null,
    val timestamp: Long,
    val rawSmsBody: String,
    val senderHeader: String,
    val isManualEntry: Boolean = false,
    val notes: String = ""
)

@Serializable
@Entity(tableName = "accounts")
data class AccountEntity(
    @PrimaryKey
    val id: String,
    val bankName: String,
    val accountLast4: String,
    val accountType: AccountType,
    val lastKnownBalance: Double? = null,
    val lastUpdatedTimestamp: Long
)

@Serializable
@Entity(tableName = "merchant_rules")
data class MerchantRuleEntity(
    @PrimaryKey
    val merchantPattern: String,
    val categoryName: String,
    val customDisplayName: String? = null
)

@Serializable
@Entity(tableName = "budgets")
data class BudgetEntity(
    @PrimaryKey
    val monthYear: String, // Format: YYYY-MM
    val overallLimit: Double,
    val categoryLimitsJson: String = "{}"
)
