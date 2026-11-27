package com.glympse.data.repository

import android.annotation.SuppressLint
import android.content.Context
import com.glympse.data.local.AccountEntity
import com.glympse.data.local.BudgetEntity
import com.glympse.data.local.LedgerDao
import com.glympse.data.local.MerchantRuleEntity
import com.glympse.data.local.TransactionEntity
import com.glympse.data.notification.BudgetNotificationHelper
import com.glympse.data.sms.RawSmsSample
import com.glympse.domain.model.AccountType
import com.glympse.domain.model.BuiltInCategory
import com.glympse.domain.model.ParsedSmsTransaction
import com.glympse.domain.model.PaymentChannel
import com.glympse.domain.model.PipelineInspectionResult
import com.glympse.domain.model.TransactionType
import com.glympse.domain.parser.SmsParserEngine
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

enum class IngestOutcome {
    INSERTED,
    MERGED_DUPLICATE,
    LINKED_SELF_TRANSFER,
    REJECTED
}

data class BatchIngestSummary(
    val totalScanned: Int,
    val dltMatched: Int,
    val insertedCount: Int,
    val mergedDuplicatesCount: Int,
    val selfTransfersLinkedCount: Int,
    val rejectedCount: Int
)

@Serializable
data class FullDatabaseBackup(
    val exportedAtEpochMs: Long,
    val version: Int = 1,
    val transactions: List<TransactionEntity>,
    val accounts: List<AccountEntity>,
    val merchantRules: List<MerchantRuleEntity>,
    val budgets: List<BudgetEntity>
)

class ExpenseRepository(
    private val dao: LedgerDao,
    private val appContext: Context? = null
) {
    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
        encodeDefaults = true
    }

    val allTransactions: Flow<List<TransactionEntity>> = dao.observeAllTransactions()
    val allAccounts: Flow<List<AccountEntity>> = dao.observeAllAccounts()
    val merchantRules: Flow<List<MerchantRuleEntity>> = dao.observeMerchantRules()

    fun observeBudgetForMonth(monthYear: String): Flow<BudgetEntity?> =
        dao.observeBudgetForMonth(monthYear)

    suspend fun getRulesMap(): Map<String, Pair<String, String?>> {
        return dao.getAllMerchantRulesSnapshot().associate { rule ->
            rule.merchantPattern.uppercase() to (rule.categoryName to rule.customDisplayName)
        }
    }

    /**
     * Ingests a raw SMS message through the 3-Stage pipeline, applies UTR & ±3min deduplication,
     * ±5min / shared-UTR cross-account Self-Transfer linking, Account balance updates, and
     * local budget notifications.
     */
    suspend fun ingestRawSms(
        senderAddress: String,
        body: String,
        timestamp: Long,
        rulesCache: Map<String, Pair<String, String?>>? = null,
        triggerNotifications: Boolean = false
    ): IngestOutcome = withContext(Dispatchers.IO) {
        val activeRules = rulesCache ?: getRulesMap()
        val inspection = SmsParserEngine.inspectPipeline(
            senderAddress = senderAddress,
            body = body,
            timestamp = timestamp,
            customRules = activeRules
        )
        val parsed = inspection.stage3Transaction ?: return@withContext IngestOutcome.REJECTED
        ingestParsedTransaction(parsed, triggerNotifications)
    }

    suspend fun ingestParsedTransaction(
        parsed: ParsedSmsTransaction,
        triggerNotifications: Boolean = false
    ): IngestOutcome = withContext(Dispatchers.IO) {
        // ====================================================================
        // 1. Check UTR-based Deduplication OR Self-Transfer Linking
        // ====================================================================
        val utr = parsed.utrNumber
        if (!utr.isNullOrBlank()) {
            val existingByUtr = dao.findAllByUtrNumber(utr)
            if (existingByUtr.isNotEmpty()) {
                // Case A: Exact duplicate (same transaction direction or same account)
                val sameDirectionMatch = existingByUtr.firstOrNull { existing ->
                    existing.type == parsed.type ||
                        (existing.accountLast4 != null && existing.accountLast4 == parsed.accountLast4) ||
                        existing.rawSmsBody == parsed.rawSmsBody
                }
                if (sameDirectionMatch != null) {
                    val merged = mergeTransactionMetadata(sameDirectionMatch, parsed)
                    dao.updateTransaction(merged)
                    upsertAccountFromParsed(parsed)
                    return@withContext IngestOutcome.MERGED_DUPLICATE
                }

                // Case B: Opposite transaction direction (DEBIT vs CREDIT) on different accounts sharing same UTR!
                val oppositeMatch = existingByUtr.firstOrNull { existing ->
                    isOppositeDirectionOnDifferentAccount(existing, parsed)
                }
                if (oppositeMatch != null) {
                    val updatedExisting = oppositeMatch.copy(
                        type = TransactionType.SELF_TRANSFER,
                        category = BuiltInCategory.TRANSFERS.displayName
                    )
                    dao.updateTransaction(updatedExisting)

                    val newSelfTransfer = parsed.toEntity().copy(
                        type = TransactionType.SELF_TRANSFER,
                        category = BuiltInCategory.TRANSFERS.displayName
                    )
                    dao.insertTransaction(newSelfTransfer)
                    upsertAccountFromParsed(parsed)
                    return@withContext IngestOutcome.LINKED_SELF_TRANSFER
                }
            }
        }

        // ====================================================================
        // 2. Check Time-Window (±3 minutes) Deduplication when UTR is missing/different
        // ====================================================================
        // Never deduplicate by time-window if BOTH transactions have non-blank UTR numbers and their UTRs differ!
        // Only deduplicate within ±3 minutes when at least one message lacks a UTR (e.g. a bank alert without UTR + a UPI app alert with UTR for the same transaction),
        // OR when the raw SMS body is identical (carrier double-delivery).
        val threeMinMs = 3 * 60 * 1000L
        val windowCandidates3m = dao.findTransactionsByAmountInWindow(
            amount = parsed.amount,
            minTimestamp = parsed.timestamp - threeMinMs,
            maxTimestamp = parsed.timestamp + threeMinMs
        )

        val duplicateIn3m = windowCandidates3m.firstOrNull { existing ->
            if (existing.isManualEntry) return@firstOrNull false
            val sameType = existing.type == parsed.type
            if (!sameType) return@firstOrNull false

            // Exact same SMS text delivered twice by the carrier within 3 minutes
            if (existing.rawSmsBody.trim() == parsed.rawSmsBody.trim()) return@firstOrNull true

            // If BOTH have UTR numbers and they are different, they are guaranteed to be two separate transactions!
            val existingUtr = existing.utrNumber?.takeIf { it.isNotBlank() }
            val incomingUtr = parsed.utrNumber?.takeIf { it.isNotBlank() }
            if (existingUtr != null && incomingUtr != null && existingUtr != incomingUtr) {
                return@firstOrNull false
            }

            // If at least one lacks a UTR, only merge if they are from DIFFERENT senders or one lacks an accountLast4
            // (e.g., Paytm UPI alert + Bank SMS alert for the same payment). Two distinct SMS from the SAME bank sender
            // with different bodies are separate transactions unless their UTRs match.
            val sameSender = existing.senderHeader.equals(parsed.senderHeader, ignoreCase = true)
            if (sameSender && existingUtr == null && incomingUtr == null &&
                !existing.merchantName.equals(parsed.merchantName, ignoreCase = true)
            ) {
                return@firstOrNull false
            }

            val sameAccount = existing.accountLast4 == parsed.accountLast4 ||
                existing.accountLast4 == null ||
                parsed.accountLast4 == null
            val utrCompatible = existingUtr == null || incomingUtr == null || existingUtr == incomingUtr
            sameAccount && utrCompatible
        }

        if (duplicateIn3m != null) {
            val merged = mergeTransactionMetadata(duplicateIn3m, parsed)
            dao.updateTransaction(merged)
            upsertAccountFromParsed(parsed)
            return@withContext IngestOutcome.MERGED_DUPLICATE
        }

        // ====================================================================
        // 3. Check Self-Transfer Detection within ±5 minutes across different accounts
        // ====================================================================
        val fiveMinMs = 5 * 60 * 1000L
        val windowCandidates5m = dao.findTransactionsByAmountInWindow(
            amount = parsed.amount,
            minTimestamp = parsed.timestamp - fiveMinMs,
            maxTimestamp = parsed.timestamp + fiveMinMs
        )

        val oppositeSelfTransferCandidate = windowCandidates5m.firstOrNull { existing ->
            val existingUtr = existing.utrNumber?.takeIf { it.isNotBlank() }
            val incomingUtr = parsed.utrNumber?.takeIf { it.isNotBlank() }
            val utrCompatible = existingUtr == null || incomingUtr == null || existingUtr == incomingUtr
            utrCompatible && isOppositeDirectionOnDifferentAccount(existing, parsed)
        }

        if (oppositeSelfTransferCandidate != null) {
            dao.updateTransaction(
                oppositeSelfTransferCandidate.copy(
                    type = TransactionType.SELF_TRANSFER,
                    category = BuiltInCategory.TRANSFERS.displayName
                )
            )
            val newSelfTransfer = parsed.toEntity().copy(
                type = TransactionType.SELF_TRANSFER,
                category = BuiltInCategory.TRANSFERS.displayName
            )
            dao.insertTransaction(newSelfTransfer)
            upsertAccountFromParsed(parsed)
            return@withContext IngestOutcome.LINKED_SELF_TRANSFER
        }

        // ====================================================================
        // 4. Insert New Transaction & Update Account Balance
        // ====================================================================
        dao.insertTransaction(parsed.toEntity())
        upsertAccountFromParsed(parsed)

        if (triggerNotifications && parsed.type == TransactionType.DEBIT) {
            checkAndNotifyBudgetThreshold(parsed.amount, parsed.category, parsed.timestamp)
        }

        IngestOutcome.INSERTED
    }

    private fun areSameBankAccountDigits(
        bankA: String,
        digitsA: String?,
        bankB: String,
        digitsB: String?
    ): Boolean {
        if (digitsA.isNullOrBlank() || digitsB.isNullOrBlank()) return false
        val cleanA = digitsA.filter { it.isDigit() }
        val cleanB = digitsB.filter { it.isDigit() }
        if (cleanA.isEmpty() || cleanB.isEmpty()) return digitsA.equals(digitsB, ignoreCase = true)
        if (cleanA == cleanB) return true
        // Handle banks that send "acct XXX101" (3 digits) on debit and "A/c 000009101" (4 digits) on credit
        val sameBank = bankA.equals(bankB, ignoreCase = true) ||
            bankA.contains(bankB, ignoreCase = true) ||
            bankB.contains(bankA, ignoreCase = true)
        if (sameBank && cleanA.length >= 3 && cleanB.length >= 3 && cleanA.takeLast(3) == cleanB.takeLast(3)) {
            return true
        }
        return false
    }

    private fun isOppositeDirectionOnDifferentAccount(
        existing: TransactionEntity,
        incoming: ParsedSmsTransaction
    ): Boolean {
        val isOpposite = (existing.type == TransactionType.DEBIT && incoming.type == TransactionType.CREDIT) ||
            (existing.type == TransactionType.CREDIT && incoming.type == TransactionType.DEBIT)
        if (!isOpposite) return false

        val sameAccount = areSameBankAccountDigits(
            existing.bankName,
            existing.accountLast4,
            incoming.bankName,
            incoming.accountLast4
        )
        if (sameAccount) return false

        val differentLast4 = existing.accountLast4 != null &&
            incoming.accountLast4 != null &&
            existing.accountLast4 != incoming.accountLast4
        val differentBank = !existing.bankName.equals(incoming.bankName, ignoreCase = true)
        return differentLast4 || differentBank
    }

    private fun mergeTransactionMetadata(
        existing: TransactionEntity,
        incoming: ParsedSmsTransaction
    ): TransactionEntity {
        val preferIncomingBank = (existing.bankName.equals("Paytm", ignoreCase = true) ||
            existing.bankName.equals("Unknown", ignoreCase = true)) &&
            !incoming.bankName.equals("Paytm", ignoreCase = true)

        return existing.copy(
            accountLast4 = existing.accountLast4 ?: incoming.accountLast4,
            availableBalanceAfter = existing.availableBalanceAfter ?: incoming.availableBalance,
            utrNumber = existing.utrNumber ?: incoming.utrNumber,
            vpa = existing.vpa ?: incoming.vpa,
            bankName = if (preferIncomingBank) incoming.bankName else existing.bankName,
            merchantName = if (existing.merchantName.contains("UPI Merchant", ignoreCase = true)) {
                incoming.merchantName
            } else {
                existing.merchantName
            }
        )
    }

    private suspend fun upsertAccountFromParsed(parsed: ParsedSmsTransaction) {
        val last4 = parsed.accountLast4 ?: return
        val accountId = "${parsed.bankName.uppercase()}_${last4}_${parsed.accountType.name}"
        val existingExact = dao.getAccountById(accountId)
        val existingCompatible = existingExact ?: dao.getAllAccountsSnapshot().firstOrNull { acc ->
            acc.accountType == parsed.accountType &&
                acc.bankName.equals(parsed.bankName, ignoreCase = true) &&
                areSameBankAccountDigits(acc.bankName, acc.accountLast4, parsed.bankName, last4)
        }

        if (existingCompatible == null) {
            dao.upsertAccount(
                AccountEntity(
                    id = accountId,
                    bankName = parsed.bankName,
                    accountLast4 = last4,
                    accountType = parsed.accountType,
                    lastKnownBalance = parsed.availableBalance,
                    lastUpdatedTimestamp = parsed.timestamp
                )
            )
        } else {
            val shouldUpdateBalance = parsed.availableBalance != null &&
                (existingCompatible.lastKnownBalance == null || parsed.timestamp >= existingCompatible.lastUpdatedTimestamp)
            dao.upsertAccount(
                existingCompatible.copy(
                    lastKnownBalance = if (shouldUpdateBalance) parsed.availableBalance else existingCompatible.lastKnownBalance,
                    lastUpdatedTimestamp = maxOf(existingCompatible.lastUpdatedTimestamp, parsed.timestamp)
                )
            )
        }
    }

    /**
     * Re-validates all existing SMS-parsed transactions in Room against the latest 3-Stage
     * SmsParserEngine rules so any previously ingested false-positive bill reminder (e.g. Airtel
     * Black overdue bill) is automatically purged and any improved merchant/account extractions
     * (e.g. Co-op Bank XXX101 / towards linked <Merchant>) are updated in place.
     */
    suspend fun reconcileStoredSmsTransactions() = withContext(Dispatchers.IO) {
        val rules = getRulesMap()
        val storedTxns = dao.getAllTransactionsSnapshot()
        var deletedCount = 0
        for (txn in storedTxns) {
            if (txn.isManualEntry) continue
            val inspection = SmsParserEngine.inspectPipeline(
                senderAddress = txn.senderHeader,
                body = txn.rawSmsBody,
                timestamp = txn.timestamp,
                customRules = rules
            )
            val reParsed = inspection.stage3Transaction
            if (!inspection.stage1Passed || !inspection.stage2Passed || reParsed == null) {
                // Purge false-positive SMS (such as overdue bill reminders or non -S/-T senders like JX-620016)
                dao.deleteTransactionById(txn.id)
                deletedCount++
            } else {
                val preserveSelfTransfer = txn.type == TransactionType.SELF_TRANSFER
                // Preserve any custom category assigned by the user if reParsed fell back to Uncategorized or if txn already has a custom non-Uncategorized category
                val resolvedCategory = when {
                    preserveSelfTransfer -> BuiltInCategory.TRANSFERS.displayName
                    reParsed.category != BuiltInCategory.UNCATEGORIZED.displayName -> reParsed.category
                    txn.category.isNotBlank() && txn.category != BuiltInCategory.UNCATEGORIZED.displayName -> txn.category
                    else -> reParsed.category
                }
                val updatedEntity = txn.copy(
                    type = if (preserveSelfTransfer) TransactionType.SELF_TRANSFER else reParsed.type,
                    channel = reParsed.channel,
                    category = resolvedCategory,
                    merchantName = reParsed.merchantName,
                    vpa = reParsed.vpa ?: txn.vpa,
                    bankName = reParsed.bankName,
                    accountLast4 = reParsed.accountLast4 ?: txn.accountLast4,
                    utrNumber = reParsed.utrNumber ?: txn.utrNumber,
                    availableBalanceAfter = reParsed.availableBalance ?: txn.availableBalanceAfter,
                    timestamp = reParsed.timestamp
                )
                if (updatedEntity != txn) {
                    dao.updateTransaction(updatedEntity)
                }
                upsertAccountFromParsed(reParsed)
            }
        }
        if (deletedCount > 0) {
            pruneOrphanedAccounts()
        }
    }

    private fun ParsedSmsTransaction.toEntity(): TransactionEntity {
        return TransactionEntity(
            amount = amount,
            type = type,
            channel = channel,
            category = category,
            merchantName = merchantName,
            vpa = vpa,
            bankName = bankName,
            accountLast4 = accountLast4,
            utrNumber = utrNumber,
            availableBalanceAfter = availableBalance,
            timestamp = timestamp,
            rawSmsBody = rawSmsBody,
            senderHeader = senderHeader,
            isManualEntry = false,
            notes = ""
        )
    }

    /**
     * Adds a manual Cash / offline transaction in <3 seconds.
     */
    suspend fun addManualTransaction(
        amount: Double,
        type: TransactionType,
        category: String,
        merchantName: String,
        channel: PaymentChannel = PaymentChannel.CASH,
        notes: String = "",
        timestamp: Long = System.currentTimeMillis()
    ): Long = withContext(Dispatchers.IO) {
        val cleanMerchant = merchantName.trim().ifBlank {
            if (channel == PaymentChannel.CASH) "Cash Expense" else category
        }
        val entity = TransactionEntity(
            amount = amount,
            type = type,
            channel = channel,
            category = category,
            merchantName = cleanMerchant,
            vpa = null,
            bankName = if (channel == PaymentChannel.CASH) "Cash Wallet" else "Manual",
            accountLast4 = if (channel == PaymentChannel.CASH) "CASH" else null,
            utrNumber = null,
            availableBalanceAfter = null,
            timestamp = timestamp,
            rawSmsBody = "Manual entry logged offline: $cleanMerchant (${channel.label})",
            senderHeader = "MANUAL-CASH",
            isManualEntry = true,
            notes = notes.trim()
        )
        val id = dao.insertTransaction(entity)

        if (channel == PaymentChannel.CASH) {
            val cashAccount = dao.getAccountById("CASH_WALLET")
            dao.upsertAccount(
                AccountEntity(
                    id = "CASH_WALLET",
                    bankName = "Cash Wallet",
                    accountLast4 = "CASH",
                    accountType = AccountType.CASH,
                    lastKnownBalance = cashAccount?.lastKnownBalance,
                    lastUpdatedTimestamp = timestamp
                )
            )
        }

        if (type == TransactionType.DEBIT) {
            checkAndNotifyBudgetThreshold(amount, category, timestamp)
        }
        id
    }

    /**
     * Updates a transaction's details and optionally saves a MerchantRuleEntity to retroactively
     * recategorize all historical transactions from that merchant or VPA.
     */
    suspend fun updateTransactionAndMerchantRule(
        transaction: TransactionEntity,
        newCategory: String,
        newMerchantName: String,
        newNotes: String,
        newType: TransactionType = transaction.type,
        saveRuleForMerchant: Boolean = true
    ): Int = withContext(Dispatchers.IO) {
        val updated = transaction.copy(
            category = newCategory,
            merchantName = newMerchantName.trim().ifBlank { transaction.merchantName },
            notes = newNotes.trim(),
            type = newType
        )
        dao.updateTransaction(updated)

        var retroactiveCount = 0
        if (saveRuleForMerchant) {
            val patternKey = (transaction.vpa ?: transaction.merchantName).trim().uppercase()
            if (patternKey.isNotBlank()) {
                dao.upsertMerchantRule(
                    MerchantRuleEntity(
                        merchantPattern = patternKey,
                        categoryName = newCategory,
                        customDisplayName = newMerchantName.trim().ifBlank { null }
                    )
                )
                retroactiveCount = dao.applyMerchantRuleRetroactively(
                    pattern = patternKey,
                    categoryName = newCategory,
                    customDisplayName = newMerchantName.trim().ifBlank { null }
                )
            }
        }
        retroactiveCount
    }

    suspend fun deleteTransaction(id: Long) = withContext(Dispatchers.IO) {
        dao.deleteTransactionById(id)
    }

    suspend fun deleteMerchantRule(pattern: String) = withContext(Dispatchers.IO) {
        dao.deleteMerchantRule(pattern)
    }

    /**
     * Renames or reassigns a category across all transactions, merchant rules, and monthly budget sub-limits.
     */
    suspend fun renameOrReassignCategoryAcrossDatabase(
        oldCategoryName: String,
        newCategoryName: String,
        removeFromBudgets: Boolean = false
    ) = withContext(Dispatchers.IO) {
        dao.renameCategoryAcrossTransactions(oldCategoryName, newCategoryName)
        dao.renameCategoryAcrossMerchantRules(oldCategoryName, newCategoryName)
        val allBudgets = dao.getAllBudgetsSnapshot()
        for (budget in allBudgets) {
            val currentLimits = parseCategoryLimits(budget.categoryLimitsJson).toMutableMap()
            val matchedKey = currentLimits.keys.firstOrNull { it.equals(oldCategoryName, ignoreCase = true) }
            if (matchedKey != null) {
                val limitVal = currentLimits.remove(matchedKey)
                if (!removeFromBudgets && limitVal != null) {
                    currentLimits[newCategoryName] = limitVal
                }
                dao.upsertBudget(
                    budget.copy(categoryLimitsJson = json.encodeToString(currentLimits))
                )
            }
        }
    }

    suspend fun saveBudget(
        monthYear: String,
        overallLimit: Double,
        categoryLimits: Map<String, Double>
    ) = withContext(Dispatchers.IO) {
        val serializedMap = json.encodeToString(categoryLimits)
        dao.upsertBudget(
            BudgetEntity(
                monthYear = monthYear,
                overallLimit = overallLimit,
                categoryLimitsJson = serializedMap
            )
        )
    }

    fun parseCategoryLimits(categoryLimitsJson: String): Map<String, Double> {
        if (categoryLimitsJson.isBlank() || categoryLimitsJson == "{}") return emptyMap()
        return runCatching {
            json.decodeFromString<Map<String, Double>>(categoryLimitsJson)
        }.getOrDefault(emptyMap())
    }

    /**
     * Loads the 18 realistic Indian SMS samples through the exact 3-stage pipeline and
     * deduplication/self-transfer engine.
     */
    suspend fun ingestSampleBatch(
        samples: List<RawSmsSample>,
        onProgress: (BatchIngestSummary) -> Unit = {}
    ): BatchIngestSummary = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val rules = getRulesMap()
        var scanned = 0
        var dltMatched = 0
        var inserted = 0
        var merged = 0
        var selfTransfers = 0
        var rejected = 0

        for (sample in samples) {
            scanned++
            val ts = now - (sample.hoursAgo * 3_600_000L)
            val inspection: PipelineInspectionResult = SmsParserEngine.inspectPipeline(
                senderAddress = sample.senderHeader,
                body = sample.body,
                timestamp = ts,
                customRules = rules,
                useSmsBodyDate = false
            )
            if (inspection.stage1Passed) {
                dltMatched++
            }
            val parsed = inspection.stage3Transaction
            if (parsed == null) {
                rejected++
            } else {
                when (ingestParsedTransaction(parsed, triggerNotifications = false)) {
                    IngestOutcome.INSERTED -> inserted++
                    IngestOutcome.MERGED_DUPLICATE -> merged++
                    IngestOutcome.LINKED_SELF_TRANSFER -> {
                        inserted++
                        selfTransfers++
                    }
                    IngestOutcome.REJECTED -> rejected++
                }
            }
            onProgress(
                BatchIngestSummary(
                    totalScanned = scanned,
                    dltMatched = dltMatched,
                    insertedCount = inserted,
                    mergedDuplicatesCount = merged,
                    selfTransfersLinkedCount = selfTransfers,
                    rejectedCount = rejected
                )
            )
        }

        // Ensure default monthly budget exists so dashboard progress bar is immediately interactive
        @SuppressLint("NewApi")
        val currentMonth = YearMonth.now().toString()
        if (dao.getBudgetForMonthSnapshot(currentMonth) == null) {
            saveBudget(
                monthYear = currentMonth,
                overallLimit = 45000.0,
                categoryLimits = mapOf(
                    BuiltInCategory.FOOD_DINING.displayName to 8000.0,
                    BuiltInCategory.GROCERIES.displayName to 6000.0,
                    BuiltInCategory.SHOPPING.displayName to 10000.0,
                    BuiltInCategory.TRANSPORT_FUEL.displayName to 5000.0
                )
            )
        }

        BatchIngestSummary(
            totalScanned = scanned,
            dltMatched = dltMatched,
            insertedCount = inserted,
            mergedDuplicatesCount = merged,
            selfTransfersLinkedCount = selfTransfers,
            rejectedCount = rejected
        )
    }

    /**
     * Removes the realistic sample SMS transactions loaded for testing and cleans up any
     * sample bank/card accounts that have no remaining transactions.
     */
    suspend fun removeSampleTransactions(
        samples: List<RawSmsSample>
    ): Int = withContext(Dispatchers.IO) {
        val sampleBodies = samples.map { it.body.trim() }.toSet()
        val sampleUtrs = samples.mapNotNull { sample ->
            val inspection = SmsParserEngine.inspectPipeline(
                senderAddress = sample.senderHeader,
                body = sample.body,
                timestamp = System.currentTimeMillis()
            )
            inspection.stage3Transaction?.utrNumber
        }.toSet()

        val allTxns = dao.getAllTransactionsSnapshot()
        var removedCount = 0
        for (txn in allTxns) {
            val matchesSampleBody = txn.rawSmsBody.trim() in sampleBodies
            val matchesSampleUtr = !txn.utrNumber.isNullOrBlank() && txn.utrNumber in sampleUtrs
            if (!txn.isManualEntry && (matchesSampleBody || matchesSampleUtr)) {
                dao.deleteTransactionById(txn.id)
                removedCount++
            }
        }

        // Reconcile accounts so accounts with zero remaining transactions are removed
        if (removedCount > 0) {
            pruneOrphanedAccounts()
        }

        removedCount
    }

    private suspend fun pruneOrphanedAccounts() {
        val remainingTxns = dao.getAllTransactionsSnapshot()
        val allAccounts = dao.getAllAccountsSnapshot()
        dao.deleteAllAccounts()
        for (acc in allAccounts) {
            val stillHasTxns = remainingTxns.any { txn ->
                if (acc.accountLast4 == "CASH") {
                    txn.channel == PaymentChannel.CASH || txn.accountLast4 == "CASH"
                } else {
                    areSameBankAccountDigits(txn.bankName, txn.accountLast4, acc.bankName, acc.accountLast4)
                }
            }
            if (stillHasTxns) {
                dao.upsertAccount(acc)
            }
        }
    }

    @SuppressLint("NewApi")
    private suspend fun checkAndNotifyBudgetThreshold(
        addedAmount: Double,
        category: String,
        timestamp: Long
    ) {
        val context = appContext ?: return
        val ym = Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()).let {
            YearMonth.of(it.year, it.month)
        }
        val monthYearKey = ym.toString()
        val budget = dao.getBudgetForMonthSnapshot(monthYearKey) ?: return
        if (budget.overallLimit <= 0.0) return

        val startOfMonth = ym.atDay(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val endOfMonth = ym.atEndOfMonth().atTime(23, 59, 59).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

        val monthTxns = dao.getAllTransactionsSnapshot().filter {
            it.timestamp in startOfMonth..endOfMonth && it.type == TransactionType.DEBIT
        }
        val totalSpend = monthTxns.sumOf { it.amount }
        val pct = ((totalSpend / budget.overallLimit) * 100.0).roundToInt()

        if (pct >= 100) {
            BudgetNotificationHelper.notifyBudgetThresholdIfPermitted(
                context = context,
                title = "Monthly Budget Exceeded ($pct%)",
                message = "Total spend is ₹${totalSpend.roundToInt()} against your ₹${budget.overallLimit.roundToInt()} monthly budget.",
                notificationId = 1001,
                category = category
            )
        } else if (pct >= 80) {
            BudgetNotificationHelper.notifyBudgetThresholdIfPermitted(
                context = context,
                title = "Approaching Monthly Budget ($pct%)",
                message = "You've used ₹${totalSpend.roundToInt()} of your ₹${budget.overallLimit.roundToInt()} budget after spending ₹${addedAmount.roundToInt()} on $category.",
                notificationId = 1002,
                category = category
            )
        }
    }

    // ========================================================================
    // Backup & Export (JSON & CSV)
    // ========================================================================
    suspend fun exportFullBackupJson(): String = withContext(Dispatchers.IO) {
        val backup = FullDatabaseBackup(
            exportedAtEpochMs = System.currentTimeMillis(),
            transactions = dao.getAllTransactionsSnapshot(),
            accounts = dao.getAllAccountsSnapshot(),
            merchantRules = dao.getAllMerchantRulesSnapshot(),
            budgets = dao.getAllBudgetsSnapshot()
        )
        json.encodeToString(backup)
    }

    suspend fun importFullBackupJson(rawJson: String): Int = withContext(Dispatchers.IO) {
        val backup = json.decodeFromString<FullDatabaseBackup>(rawJson)
        dao.upsertMerchantRules(backup.merchantRules)
        dao.upsertAccounts(backup.accounts)
        dao.upsertBudgets(backup.budgets)
        dao.insertTransactions(backup.transactions)
        backup.transactions.size
    }

    suspend fun exportTransactionsCsv(): String = withContext(Dispatchers.IO) {
        val txns = dao.getAllTransactionsSnapshot()
        val sb = StringBuilder()
        sb.appendLine("ID,Timestamp,Type,Amount,Channel,Category,Merchant,VPA,Bank,AccountLast4,UTR,AvailableBalance,SenderHeader,Notes")
        for (t in txns) {
            val safeMerchant = t.merchantName.replace("\"", "\"\"")
            val safeNotes = t.notes.replace("\"", "\"\"")
            sb.appendLine(
                "${t.id},${t.timestamp},${t.type.name},${t.amount},${t.channel.name},\"${t.category}\",\"$safeMerchant\",${t.vpa.orEmpty()},${t.bankName},${t.accountLast4.orEmpty()},${t.utrNumber.orEmpty()},${t.availableBalanceAfter ?: ""},${t.senderHeader},\"$safeNotes\""
            )
        }
        sb.toString()
    }
}
