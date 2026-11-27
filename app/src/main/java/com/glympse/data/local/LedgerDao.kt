package com.glympse.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface LedgerDao {

    // ========================================================================
    // Transactions Reactive Queries & Lookups
    // ========================================================================
    @Query("SELECT * FROM transactions ORDER BY timestamp DESC, id DESC")
    fun observeAllTransactions(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions ORDER BY timestamp DESC, id DESC")
    suspend fun getAllTransactionsSnapshot(): List<TransactionEntity>

    @Query("SELECT * FROM transactions WHERE id = :id LIMIT 1")
    suspend fun getTransactionById(id: Long): TransactionEntity?

    @Query("SELECT * FROM transactions WHERE utrNumber = :utr LIMIT 1")
    suspend fun findByUtrNumber(utr: String): TransactionEntity?

    @Query("SELECT * FROM transactions WHERE utrNumber = :utr")
    suspend fun findAllByUtrNumber(utr: String): List<TransactionEntity>

    @Query(
        """
        SELECT * FROM transactions 
        WHERE amount = :amount 
          AND timestamp BETWEEN :minTimestamp AND :maxTimestamp
        """
    )
    suspend fun findTransactionsByAmountInWindow(
        amount: Double,
        minTimestamp: Long,
        maxTimestamp: Long
    ): List<TransactionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(transaction: TransactionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransactions(transactions: List<TransactionEntity>)

    @Update
    suspend fun updateTransaction(transaction: TransactionEntity)

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteTransactionById(id: Long)

    @Query("DELETE FROM transactions")
    suspend fun deleteAllTransactions()

    @Query(
        """
        UPDATE transactions 
        SET category = :categoryName,
            merchantName = CASE WHEN :customDisplayName IS NOT NULL AND :customDisplayName != '' THEN :customDisplayName ELSE merchantName END
        WHERE UPPER(merchantName) = UPPER(:pattern)
           OR (vpa IS NOT NULL AND UPPER(vpa) = UPPER(:pattern))
        """
    )
    suspend fun applyMerchantRuleRetroactively(
        pattern: String,
        categoryName: String,
        customDisplayName: String?
    ): Int

    // ========================================================================
    // Accounts Queries
    // ========================================================================
    @Query("SELECT * FROM accounts ORDER BY lastUpdatedTimestamp DESC")
    fun observeAllAccounts(): Flow<List<AccountEntity>>

    @Query("SELECT * FROM accounts ORDER BY lastUpdatedTimestamp DESC")
    suspend fun getAllAccountsSnapshot(): List<AccountEntity>

    @Query("SELECT * FROM accounts WHERE id = :id LIMIT 1")
    suspend fun getAccountById(id: String): AccountEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAccount(account: AccountEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAccounts(accounts: List<AccountEntity>)

    @Query("DELETE FROM accounts")
    suspend fun deleteAllAccounts()

    // ========================================================================
    // Merchant Rules Queries
    // ========================================================================
    @Query("SELECT * FROM merchant_rules ORDER BY merchantPattern ASC")
    fun observeMerchantRules(): Flow<List<MerchantRuleEntity>>

    @Query("SELECT * FROM merchant_rules")
    suspend fun getAllMerchantRulesSnapshot(): List<MerchantRuleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMerchantRule(rule: MerchantRuleEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMerchantRules(rules: List<MerchantRuleEntity>)

    @Query("DELETE FROM merchant_rules WHERE merchantPattern = :pattern")
    suspend fun deleteMerchantRule(pattern: String)

    @Query("UPDATE transactions SET category = :newCategoryName WHERE UPPER(category) = UPPER(:oldCategoryName)")
    suspend fun renameCategoryAcrossTransactions(oldCategoryName: String, newCategoryName: String): Int

    @Query("UPDATE merchant_rules SET categoryName = :newCategoryName WHERE UPPER(categoryName) = UPPER(:oldCategoryName)")
    suspend fun renameCategoryAcrossMerchantRules(oldCategoryName: String, newCategoryName: String): Int

    // ========================================================================
    // Budgets Queries
    // ========================================================================
    @Query("SELECT * FROM budgets WHERE monthYear = :monthYear LIMIT 1")
    fun observeBudgetForMonth(monthYear: String): Flow<BudgetEntity?>

    @Query("SELECT * FROM budgets WHERE monthYear = :monthYear LIMIT 1")
    suspend fun getBudgetForMonthSnapshot(monthYear: String): BudgetEntity?

    @Query("SELECT * FROM budgets")
    suspend fun getAllBudgetsSnapshot(): List<BudgetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBudget(budget: BudgetEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBudgets(budgets: List<BudgetEntity>)
}
