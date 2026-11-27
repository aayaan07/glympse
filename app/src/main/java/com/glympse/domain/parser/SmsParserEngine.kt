package com.glympse.domain.parser

import android.annotation.SuppressLint
import com.glympse.domain.model.AccountType
import com.glympse.domain.model.BuiltInCategory
import com.glympse.domain.model.ParsedSmsTransaction
import com.glympse.domain.model.PaymentChannel
import com.glympse.domain.model.PipelineInspectionResult
import com.glympse.domain.model.TransactionType
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Deterministic, 100% offline 3-Stage SMS Filtering & Parsing Engine for Indian Bank & UPI alerts.
 *
 * Stage 1: TRAI DLT Header Gate (strictly permits only headers ending with `-S` or `-T`)
 * Stage 2: Negative Keyword Shield (OTPs, Failed/Declined/Pending, Statements/Mandates/Collects)
 * Stage 3: Prioritized Entity Extraction Engine (Amount, Verb Tie-Breaker, Channel, Account, Merchant/VPA, 12-Digit UTR, Balance)
 */
object SmsParserEngine {

    // Stage 1 Regexes
    private val DLT_HEADER_REGEX = Regex(
        pattern = "^[A-Z]{2,3}-[A-Z0-9]{2,11}(?:-[A-Z0-9]{1,8})?-[ST]$",
        option = RegexOption.IGNORE_CASE
    )
    private val PROMO_OR_GOVT_HEADER_REGEX = Regex(
        pattern = ".*-[PG]$",
        option = RegexOption.IGNORE_CASE
    )
    private val PERSONAL_NUMBER_REGEX = Regex(
        pattern = "^\\+?\\d{10,14}$"
    )

    // Stage 2 Negative Keyword Shield Regexes
    private val OTP_AUTH_REGEX = Regex(
        pattern = "\\b(otp|one[\\s-]?time[\\s-]?password|verification code|auth code|do not share)\\b",
        option = RegexOption.IGNORE_CASE
    )
    private val FAILED_PENDING_REGEX = Regex(
        pattern = "\\b(failed|declined|unsuccessful|reversed|could not be processed|pending)\\b",
        option = RegexOption.IGNORE_CASE
    )
    private val NON_EXPENSE_ALERT_REGEX = Regex(
        pattern = "\\b(statement is ready|bill is ready|bill is generated|bill generated|a bill of|bill of rs|bill of inr|total amount due|minimum amount due|amount due|due date|is due on|payment due|payment is due|is overdue|overdue|pay it now|pay now|click to pay|to avoid service interruption|avoid disconnection|ignore if already paid|if already paid|(?<!avl\\s|available\\s)credit limit|e-mandate|mandate registered|collect request|requested money|will be debited|auto-debit mandate|recharge now|plan expiring|pack expiring|validity expired)\\b",
        option = RegexOption.IGNORE_CASE
    )

    // Stage 3 Entity Extraction Regexes
    // 1. Amount: Match (?:Rs\.?|INR|₹)\s*([0-9,]+(?:\.\d{1,2})?)
    private val AMOUNT_PRIMARY_REGEX = Regex(
        pattern = "(?:Rs\\.?|INR|₹)[\\s:.-]*([0-9,]+(?:\\.\\d{1,2})?)",
        option = RegexOption.IGNORE_CASE
    )
    private val AMOUNT_CONTEXTUAL_REGEX = Regex(
        pattern = "(?:debited|credited|spent|paid|sent|withdrawn|deducted|received)\\s+(?:by|for|with|of)?[\\s:]*(?:Rs\\.?|INR|₹)?[\\s:]*([0-9,]+\\.\\d{1,2})\\b",
        option = RegexOption.IGNORE_CASE
    )

    // 2. Transaction Type Verbs & Tie-Breakers
    // Guard "paid" with negative lookbehind so "Ignore if already paid" or "if not paid" never triggers a DEBIT
    private val DEBIT_VERB_REGEX = Regex(
        pattern = "\\b(debited|spent|(?<!already\\s|if\\s|not\\s|be\\s)paid|sent|deducted|withdrawn|purchase of|txn of|transferred|trf\\s+to|dr\\.?)\\b",
        option = RegexOption.IGNORE_CASE
    )
    private val CREDIT_VERB_REGEX = Regex(
        pattern = "\\b(credited|received|refunded|deposited|cashback|cr\\.?)\\b",
        option = RegexOption.IGNORE_CASE
    )
    private val ACCOUNT_DEBIT_TIEBREAKER_REGEX = Regex(
        pattern = "(?:debited\\s+(?:from|in|for|by)|has\\s+been\\s+debited|is\\s+debited|sent\\s+from|paid\\s+from|withdrawn\\s+from|spent\\s+on|from\\s+(?:your\\s+)?(?:a/c|acct|account|card))",
        option = RegexOption.IGNORE_CASE
    )
    private val ACCOUNT_CREDIT_TIEBREAKER_REGEX = Regex(
        pattern = "(?:credited\\s+(?:to|in|with)|is\\s+credited\\s+(?:with|by|to)|has\\s+been\\s+credited|deposited\\s+(?:in|to)\\s+(?:your\\s+)?(?:a/c|acct|account)|received\\s+in\\s+(?:your\\s+)?(?:a/c|acct|account)|to\\s+(?:your\\s+)?(?:a/c|acct|account)\\s*[xX*#\\.\\-\\s]*\\d{2,4})",
        option = RegexOption.IGNORE_CASE
    )
    private val CREDITED_TO_VPA_OR_BENEFICIARY_REGEX = Regex(
        pattern = "credited\\s+to\\s+(?:vpa|a/c\\s+of|beneficiary|[a-zA-Z0-9.\\-_]+@[a-zA-Z]+)",
        option = RegexOption.IGNORE_CASE
    )

    // 3. Payment Channel Regexes
    private val VPA_REGEX = Regex(
        pattern = "([a-zA-Z0-9.\\-_]{2,}@[a-zA-Z]{2,})"
    )
    private val UPI_KEYWORD_REGEX = Regex(
        pattern = "\\b(UPI|VPA|IMPS/P2A)\\b",
        option = RegexOption.IGNORE_CASE
    )
    private val ATM_KEYWORD_REGEX = Regex(
        pattern = "\\b(ATM|cash\\s+withdrawal|withdrawn\\s+at)\\b",
        option = RegexOption.IGNORE_CASE
    )
    private val CARD_KEYWORD_REGEX = Regex(
        pattern = "\\b(Credit\\s+Card|Debit\\s+Card|Card|POS|ECOM)\\b",
        option = RegexOption.IGNORE_CASE
    )
    private val BANK_TRANSFER_KEYWORD_REGEX = Regex(
        pattern = "\\b(NEFT|IMPS|RTGS|ACH|NACH|FT)\\b",
        option = RegexOption.IGNORE_CASE
    )

    // 4. Account / Card Identifier
    // Supports 4-digit masked (A/c **1234), 3-digit masked (acct XXX101), and full/zero-padded (Your A/c 000009101)
    private val ACCOUNT_LAST4_REGEX = Regex(
        pattern = "(?:A/c|Acct|Account|Card)\\s*(?:No\\.?|ending|with|ending\\s+with)?\\s*(?:[xX*#.\\-\\s]*\\d*(\\d{4})|[xX*#.\\-\\s]+(\\d{2,3}))\\b",
        option = RegexOption.IGNORE_CASE
    )
    private val FALLBACK_MASKED_LAST4_REGEX = Regex(
        pattern = "(?:[xX*]{2,})(\\d{2,4})\\b"
    )

    // 5. Merchant / Payee Extraction Patterns (Prioritized)
    private val MERCHANT_PATTERNS = listOf(
        // 1. "to VPA swiggy@icici" or "from VPA zomato@hdfcbank"
        Regex("(?:to|from|towards|by)\\s+VPA\\s+([a-zA-Z0-9.\\-_]+@[a-zA-Z]+)", RegexOption.IGNORE_CASE),
        // 2. Structured UPI/IMPS/NEFT slash strings: "Reason:UPI/900000000008/CREDIT/EXPRESS STORE,PANIPAT URBAN CO-OP BANK" or "Info: UPI/P2M/123456789012/SWIGGY"
        Regex("(?:Info|Remarks|Reason)[:.\\s\\-]*(?:UPI|IMPS|NEFT)(?:/[^/\\s,.;]+){1,3}/([A-Za-z0-9\\s.&'\\-]{2,35}?)(?=[,.;]|\\s+(?:Avl|Bal|Total|Ref|UTR)|$)", RegexOption.IGNORE_CASE),
        // 3. Co-op & UPI "towards linked <MERCHANT>. UPI Ref" or "to linked <MERCHANT>"
        Regex("(?:\\b(?:towards|to|from)\\s+(?:linked\\s+)?)([A-Za-z0-9&'\\-\\s]{2,40}?)(?=\\s*(?:[.;,]|\\b(?:on|via|ref|utr|upi|avl|bal)\\b|$))", RegexOption.IGNORE_CASE),
        // 4. "at <MERCHANT> on", "to <MERCHANT> on", "towards <MERCHANT> on", "from <MERCHANT>." (excludes "for" so "debited for Rs.49.00" is never matched as merchant)
        Regex("(?:\\b(?:to|at|towards|from|trf\\s+to)\\b)\\s+(?:linked\\s+)?([A-Za-z0-9&'.,\\-\\s]{2,40}?)(?=\\s*(?:\\b(?:on|via|ref|utr|upi|avl|bal|not\\s+you|call|if\\s+not|txn)\\b|\\.|;|\\(|\\d{2}[-/]))", RegexOption.IGNORE_CASE),
        // 5. Trailing "to <MERCHANT>." or "towards <MERCHANT>." at end of sentence
        Regex("(?:\\b(?:to|at|towards|from)\\b)\\s+(?:linked\\s+)?([A-Za-z0-9&'\\-\\s]{2,35}?)(?:[.;]|$)", RegexOption.IGNORE_CASE)
    )

    // 6. 10 to 12-Digit UTR / Reference Number
    private val LABELED_UTR_REGEX = Regex(
        pattern = "(?:Ref(?:\\s*No\\.?)?|UTR(?:\\s*No\\.?)?|UPI\\s*Ref(?:\\s*No\\.?)?|txn\\s*(?:id|no\\.?)|rrn|UPI)[:\\s\\-#/]*([A-Za-z0-9]{10,16})\\b",
        option = RegexOption.IGNORE_CASE
    )
    private val STANDALONE_UTR_REGEX = Regex(
        pattern = "\\b(\\d{12})\\b"
    )

    // 7. Available Balance (supports "Total Available Balance is Rs.2871.56" as well as "Avl Bal: Rs.48,515.00")
    private val AVAILABLE_BALANCE_REGEX = Regex(
        pattern = "(?:Total\\s+)?(?:Avl\\s*Bal(?:ance)?|Available\\s*Balance|Updated\\s*Balance|Clear\\s*Bal(?:ance)?|Bal(?:ance)?)(?:\\s+is)?[:\\s\\-]*(?:Rs\\.?|INR|₹)\\s*([0-9,]+(?:\\.\\d{1,2})?)",
        option = RegexOption.IGNORE_CASE
    )
    private val AVAILABLE_BALANCE_ALT_REGEX = Regex(
        pattern = "(?:Total\\s+)?(?:Avl\\s*Bal(?:ance)?|Available\\s*Balance)(?:\\s+is)?[:\\s\\-]*(?:Rs\\.?|INR|₹)?\\s*([0-9,]+(?:\\.\\d{1,2})?)",
        option = RegexOption.IGNORE_CASE
    )

    // 8. Transaction Date in SMS Body (e.g., "on 05-May-26", "on 11-Nov'25", "on 13/11/26", "on date 13Nov26", "Nov 11, 2025", "2025-11-11")
    private val SMS_DATE_ALPHA_MONTH_REGEX = Regex(
        pattern = "\\b(?:on(?:\\s+date)?\\s+|dated\\s+|date[:\\s]+)?([0-3]?\\d)[\\s\\-/]*(Jan|Feb|Mar|Apr|May|Jun|Jul|Aug|Sep|Sept|Oct|Nov|Dec)[a-z]*[\\s\\-/'’.,]*(\\d{2,4})\\b",
        option = RegexOption.IGNORE_CASE
    )
    private val SMS_DATE_MONTH_FIRST_REGEX = Regex(
        pattern = "\\b(?:on(?:\\s+date)?\\s+|dated\\s+|date[:\\s]+)?(Jan|Feb|Mar|Apr|May|Jun|Jul|Aug|Sep|Sept|Oct|Nov|Dec)[a-z]*[\\s\\-/]+([0-3]?\\d)[,\\s\\-/'’]+(\\d{2,4})\\b",
        option = RegexOption.IGNORE_CASE
    )
    private val SMS_DATE_ISO_REGEX = Regex(
        pattern = "\\b(?:on(?:\\s+date)?\\s+|dated\\s+|date[:\\s]+)?(19\\d{2}|20\\d{2})\\-([01]?\\d)\\-([0-3]?\\d)\\b",
        option = RegexOption.IGNORE_CASE
    )
    private val SMS_DATE_NUMERIC_REGEX = Regex(
        pattern = "\\b(?:on(?:\\s+date)?\\s+|dated\\s+|date[:\\s]+)([0-3]?\\d)[\\-/.]([01]?\\d)[\\-/.](\\d{2,4})\\b",
        option = RegexOption.IGNORE_CASE
    )

    private val MONTH_ABBR_MAP = mapOf(
        "JAN" to 1,
        "FEB" to 2,
        "MAR" to 3,
        "APR" to 4,
        "MAY" to 5,
        "JUN" to 6,
        "JUL" to 7,
        "AUG" to 8,
        "SEP" to 9,
        "SEPT" to 9,
        "OCT" to 10,
        "NOV" to 11,
        "DEC" to 12
    )

    private val BANK_CODE_MAP = mapOf(
        "HDFCBK" to "HDFC",
        "HDFCBN" to "HDFC",
        "HDFCCC" to "HDFC",
        "SBIINB" to "SBI",
        "SBIUPI" to "SBI",
        "SBIPSG" to "SBI",
        "SBICRD" to "SBI Card",
        "SBMSMS" to "SBI",
        "ICICIB" to "ICICI",
        "ICICIT" to "ICICI",
        "AXISBK" to "Axis",
        "AXISBM" to "Axis",
        "KOTAKB" to "Kotak",
        "KOTAKM" to "Kotak",
        "IDFCFB" to "IDFC First",
        "INDUSB" to "IndusInd",
        "PNBSMS" to "PNB",
        "BOBTXN" to "Bank of Baroda",
        "BOIIND" to "Bank of India",
        "CANBNK" to "Canara",
        "UNIONB" to "Union Bank",
        "YESBNK" to "Yes Bank",
        "FEDBNK" to "Federal",
        "RBLBNK" to "RBL",
        "RBLCRD" to "RBL Card",
        "AUFBNK" to "AU Bank",
        "PAYTMB" to "Paytm",
        "AIRBNK" to "Airtel Bank",
        "JIOPAY" to "JioPay",
        "AMZPAY" to "Amazon Pay",
        "HSBCIN" to "HSBC",
        "SCBANK" to "Standard Chartered",
        "CITIBK" to "Citi",
        "ONECARD" to "OneCard",
        "SLICEIT" to "Slice"
    )

    /**
     * Parses a single SMS message through the 3-Stage Pipeline.
     * Returns null if rejected by Stage 1, Stage 2, or missing mandatory Stage 3 fields (amount + type).
     */
    fun parseSms(
        senderAddress: String,
        body: String,
        timestamp: Long,
        customRules: Map<String, Pair<String, String?>> = emptyMap(),
        useSmsBodyDate: Boolean = true
    ): ParsedSmsTransaction? {
        val inspection = inspectPipeline(
            senderAddress = senderAddress,
            body = body,
            timestamp = timestamp,
            customRules = customRules,
            useSmsBodyDate = useSmsBodyDate
        )
        return inspection.stage3Transaction
    }

    /**
     * Runs the full 3-Stage Pipeline and returns detailed diagnostic output for transaction
     * parsing and pipeline inspection.
     */
    fun inspectPipeline(
        senderAddress: String,
        body: String,
        timestamp: Long = System.currentTimeMillis(),
        customRules: Map<String, Pair<String, String?>> = emptyMap(),
        useSmsBodyDate: Boolean = true
    ): PipelineInspectionResult {
        val trimmedSender = senderAddress.trim()
        val trimmedBody = body.trim()

        // ====================================================================
        // STAGE 1: TRAI DLT Header Gate
        // ====================================================================
        val stage1Result = evaluateHeaderGate(trimmedSender)
        if (!stage1Result.passed) {
            return PipelineInspectionResult(
                senderHeader = trimmedSender,
                rawSmsBody = trimmedBody,
                stage1Passed = false,
                stage1HeaderClassification = stage1Result.classification,
                stage1BankCode = null,
                stage2Passed = false,
                stage2RejectedCategory = null,
                stage2MatchedPattern = null,
                stage3Transaction = null,
                stage3FailureReason = "Blocked at Stage 1 (${stage1Result.classification})"
            )
        }

        // ====================================================================
        // STAGE 2: Negative Keyword Shield (False-Positive Filter)
        // ====================================================================
        OTP_AUTH_REGEX.find(trimmedBody)?.let { match ->
            return PipelineInspectionResult(
                senderHeader = trimmedSender,
                rawSmsBody = trimmedBody,
                stage1Passed = true,
                stage1HeaderClassification = stage1Result.classification,
                stage1BankCode = stage1Result.bankName,
                stage2Passed = false,
                stage2RejectedCategory = "OTP & Authentication Shield",
                stage2MatchedPattern = match.value,
                stage3Transaction = null,
                stage3FailureReason = "Rejected by Stage 2: OTP/Auth keyword '${match.value}'"
            )
        }

        FAILED_PENDING_REGEX.find(trimmedBody)?.let { match ->
            return PipelineInspectionResult(
                senderHeader = trimmedSender,
                rawSmsBody = trimmedBody,
                stage1Passed = true,
                stage1HeaderClassification = stage1Result.classification,
                stage1BankCode = stage1Result.bankName,
                stage2Passed = false,
                stage2RejectedCategory = "Failed / Reversed / Pending Shield",
                stage2MatchedPattern = match.value,
                stage3Transaction = null,
                stage3FailureReason = "Rejected by Stage 2: Non-completed status '${match.value}'"
            )
        }

        NON_EXPENSE_ALERT_REGEX.find(trimmedBody)?.let { match ->
            return PipelineInspectionResult(
                senderHeader = trimmedSender,
                rawSmsBody = trimmedBody,
                stage1Passed = true,
                stage1HeaderClassification = stage1Result.classification,
                stage1BankCode = stage1Result.bankName,
                stage2Passed = false,
                stage2RejectedCategory = "Bill / Due Reminder / Statement / Mandate Shield",
                stage2MatchedPattern = match.value,
                stage3Transaction = null,
                stage3FailureReason = "Rejected by Stage 2: Non-expense or bill reminder '${match.value}'"
            )
        }

        val resolvedBankName = resolveBankNameWithBodyFallback(stage1Result.bankName, trimmedBody)

        // ====================================================================
        // STAGE 3: Entity Extraction Engine
        // ====================================================================
        // 1. Extract Amount (strip balance section first so we never accidentally match Avl Bal as transaction amount)
        val amount = extractTransactionAmount(trimmedBody)
            ?: return PipelineInspectionResult(
                senderHeader = trimmedSender,
                rawSmsBody = trimmedBody,
                stage1Passed = true,
                stage1HeaderClassification = stage1Result.classification,
                stage1BankCode = resolvedBankName,
                stage2Passed = true,
                stage2RejectedCategory = null,
                stage2MatchedPattern = null,
                stage3Transaction = null,
                stage3FailureReason = "Stage 3: No valid INR/Rs./₹ transaction amount found"
            )

        // 2. Extract Transaction Type with Tie-Breaker
        val transactionType = extractTransactionType(trimmedBody)
            ?: return PipelineInspectionResult(
                senderHeader = trimmedSender,
                rawSmsBody = trimmedBody,
                stage1Passed = true,
                stage1HeaderClassification = stage1Result.classification,
                stage1BankCode = resolvedBankName,
                stage2Passed = true,
                stage2RejectedCategory = null,
                stage2MatchedPattern = null,
                stage3Transaction = null,
                stage3FailureReason = "Stage 3: No transaction verb (debited/spent/paid/credited/received) detected"
            )

        // 3. Extract VPA & Payment Channel
        val vpa = extractVpa(trimmedBody)
        val channel = extractPaymentChannel(trimmedBody, vpa)

        // 4. Extract Account / Card Last 3-4 Digits & Bank Name
        val accountLast4 = extractAccountLast4(trimmedBody)
        val bankName = resolvedBankName
        val accountType = if (
            channel == PaymentChannel.CARD &&
            (trimmedBody.contains("credit card", ignoreCase = true) ||
                bankName.contains("Card", ignoreCase = true) ||
                trimmedBody.contains("spent on card", ignoreCase = true) ||
                trimmedBody.contains("spent on your", ignoreCase = true))
        ) {
            AccountType.CREDIT_CARD
        } else {
            AccountType.BANK
        }

        // 5. Extract Merchant / Payee
        val rawMerchant = extractMerchantName(trimmedBody, vpa, channel, bankName)

        // 6. Extract 12-Digit UTR / Reference Number
        val utrNumber = extractUtrNumber(trimmedBody)

        // 7. Extract Available Balance
        val availableBalance = extractAvailableBalance(trimmedBody, amount)

        // 8. Apply Custom Merchant Rules or Built-in Dictionary Categorization
        val normalizedMerchantKey = (vpa ?: rawMerchant).trim().uppercase()
        val matchedRule = customRules[normalizedMerchantKey]
            ?: customRules[rawMerchant.trim().uppercase()]

        val finalMerchantName = matchedRule?.second?.takeIf { it.isNotBlank() } ?: rawMerchant
        val finalCategory = matchedRule?.first ?: BuiltInCategory.inferCategory(
            merchantName = finalMerchantName,
            vpa = vpa,
            rawBody = trimmedBody,
            type = transactionType,
            channel = channel
        )

        val resolvedTimestamp = if (useSmsBodyDate) {
            extractTransactionTimestamp(trimmedBody, timestamp)
        } else {
            timestamp
        }

        val parsed = ParsedSmsTransaction(
            amount = amount,
            type = transactionType,
            channel = channel,
            category = finalCategory,
            merchantName = finalMerchantName,
            vpa = vpa,
            bankName = bankName,
            accountLast4 = accountLast4,
            accountType = accountType,
            utrNumber = utrNumber,
            availableBalance = availableBalance,
            timestamp = resolvedTimestamp,
            rawSmsBody = trimmedBody,
            senderHeader = trimmedSender.uppercase()
        )

        return PipelineInspectionResult(
            senderHeader = trimmedSender.uppercase(),
            rawSmsBody = trimmedBody,
            stage1Passed = true,
            stage1HeaderClassification = stage1Result.classification,
            stage1BankCode = bankName,
            stage2Passed = true,
            stage2RejectedCategory = null,
            stage2MatchedPattern = null,
            stage3Transaction = parsed,
            stage3FailureReason = null
        )
    }

    private data class HeaderGateOutcome(
        val passed: Boolean,
        val classification: String,
        val bankName: String
    )

    private fun evaluateHeaderGate(sender: String): HeaderGateOutcome {
        if (sender.isBlank()) {
            return HeaderGateOutcome(false, "Empty Sender", "Unknown")
        }

        // Normalize spaces or underscores inside carrier/DLT sender headers (e.g. "AX-PANIPT-S", "AX -PANIPT-S", "AD_HDFCBK_S")
        val normalizedSender = sender.trim().replace(Regex("\\s+"), "").replace("_", "-")

        if (PERSONAL_NUMBER_REGEX.matches(normalizedSender)) {
            return HeaderGateOutcome(false, "Personal Phone Number (Dropped)", "Unknown")
        }
        if (PROMO_OR_GOVT_HEADER_REGEX.matches(normalizedSender)) {
            val suffix = normalizedSender.takeLast(2).uppercase()
            val label = if (suffix == "-P") "Promotional (-P) Dropped" else "Government (-G) Dropped"
            return HeaderGateOutcome(false, label, "Unknown")
        }

        if (DLT_HEADER_REGEX.matches(normalizedSender)) {
            val upper = normalizedSender.uppercase()
            val parts = upper.split("-")
            val suffix = parts.last()
            val coreCode = parts.subList(1, parts.size - 1).joinToString("")
            val classification = when (suffix) {
                "S" -> "TRAI DLT Service Implicit (-S)"
                "T" -> "TRAI DLT Transactional (-T)"
                else -> "TRAI DLT Header (-$suffix)"
            }
            return HeaderGateOutcome(
                passed = true,
                classification = classification,
                bankName = resolveBankName(coreCode)
            )
        }

        return HeaderGateOutcome(false, "Missing -S/-T DLT Suffix (Dropped)", "Unknown")
    }

    fun resolveBankName(coreCode: String): String {
        val upper = coreCode.uppercase()
        BANK_CODE_MAP[upper]?.let { return it }
        return when {
            upper.startsWith("HDFC") -> "HDFC"
            upper.startsWith("SBI") -> "SBI"
            upper.startsWith("ICIC") -> "ICICI"
            upper.startsWith("AXIS") -> "Axis"
            upper.startsWith("KOTK") || upper.startsWith("KOTA") -> "Kotak"
            upper.startsWith("IDFC") -> "IDFC First"
            upper.startsWith("INDU") -> "IndusInd"
            upper.startsWith("PNB") -> "PNB"
            upper.startsWith("BOB") || upper.startsWith("BARB") -> "Bank of Baroda"
            upper.startsWith("CANB") -> "Canara"
            upper.startsWith("YESB") -> "Yes Bank"
            upper.startsWith("FEDB") -> "Federal"
            upper.startsWith("PAYT") -> "Paytm"
            upper.startsWith("AIRT") || upper.startsWith("AIRB") -> "Airtel"
            upper.startsWith("PUCB") || upper.startsWith("PUCO") || upper.startsWith("PANI") -> "Panipat Urban Co-op"
            else -> upper
        }
    }

    private val PANIPAT_COOP_BODY_REGEX = Regex(
        pattern = "\\bPANIPATH?\\s+URBAN\\s+CO-?OP(?:ERATIVE)?\\s+BANK\\b",
        option = RegexOption.IGNORE_CASE
    )
    private val GENERIC_COOP_OR_BANK_BODY_REGEX = Regex(
        pattern = "\\b([A-Za-z]{3,15}\\s+(?:Urban\\s+)?Co-?op(?:erative)?\\s+Bank)\\b",
        option = RegexOption.IGNORE_CASE
    )

    private fun resolveBankNameWithBodyFallback(headerBankName: String, body: String): String {
        // Unify "PANIPATH URBAN CO-OP BANK" and "PANIPAT URBAN CO-OP BANK" to "Panipat Urban Co-op"
        if (PANIPAT_COOP_BODY_REGEX.containsMatchIn(body)) {
            return "Panipat Urban Co-op"
        }
        GENERIC_COOP_OR_BANK_BODY_REGEX.find(body)?.groupValues?.getOrNull(1)?.let { matchedCoop ->
            return matchedCoop
                .replace(Regex("(?i)\\s+bank$"), "")
                .trim()
                .split(Regex("\\s+"))
                .joinToString(" ") { word ->
                    if (word.contains("-")) {
                        "Co-op"
                    } else {
                        word.lowercase().replaceFirstChar { it.uppercase() }
                    }
                }
        }
        return headerBankName
    }

    private fun extractTransactionAmount(body: String): Double? {
        // Remove balance phrases first so balance amounts aren't mistaken if transaction amount is formatted unusually
        val allMatches = AMOUNT_PRIMARY_REGEX.findAll(body).toList()
        if (allMatches.isNotEmpty()) {
            // Prefer the first currency match that is not immediately preceded by "Bal" / "Avl Bal" / "Balance"
            for (match in allMatches) {
                val prefixStart = (match.range.first - 25).coerceAtLeast(0)
                val prefix = body.substring(prefixStart, match.range.first).lowercase()
                if (!prefix.contains("bal") && !prefix.contains("limit")) {
                    val rawNum = match.groupValues[1].replace(",", "")
                    val parsed = rawNum.toDoubleOrNull()
                    if (parsed != null && parsed > 0.0) {
                        return parsed
                    }
                }
            }

            val fallbackRaw = allMatches.first().groupValues[1].replace(",", "")
            fallbackRaw.toDoubleOrNull()?.takeIf { it > 0.0 }?.let { return it }
        }

        // Contextual fallback for SMS where Rs/INR is omitted after "debited for 26.00" or "debited by 26.00"
        AMOUNT_CONTEXTUAL_REGEX.find(body)?.groupValues?.getOrNull(1)?.replace(",", "")?.toDoubleOrNull()
            ?.takeIf { it > 0.0 }
            ?.let { return it }

        return null
    }

    private fun extractTransactionType(body: String): TransactionType? {
        val debitMatch = DEBIT_VERB_REGEX.find(body)
        val creditMatch = CREDIT_VERB_REGEX.find(body)

        return when {
            debitMatch != null && creditMatch == null -> TransactionType.DEBIT
            creditMatch != null && debitMatch == null -> TransactionType.CREDIT
            debitMatch != null && creditMatch != null -> {
                // Tie-breaker: Both DEBIT and CREDIT verbs appear in the message
                // Example 1: "Rs.450.00 debited from A/c XX1234 and credited to VPA swiggy@icici" -> DEBIT
                // Example 2: "Your A/c XX1234 is credited with Rs.1200.00 (debited from sender A/c)" -> CREDIT
                val hasCreditedToVpa = CREDITED_TO_VPA_OR_BENEFICIARY_REGEX.containsMatchIn(body)
                val debitAccountMatch = ACCOUNT_DEBIT_TIEBREAKER_REGEX.find(body)
                val creditAccountMatch = ACCOUNT_CREDIT_TIEBREAKER_REGEX.find(body)

                when {
                    hasCreditedToVpa && debitAccountMatch != null -> TransactionType.DEBIT
                    debitAccountMatch != null && creditAccountMatch == null -> TransactionType.DEBIT
                    creditAccountMatch != null && debitAccountMatch == null -> TransactionType.CREDIT
                    debitAccountMatch != null && creditAccountMatch != null -> {
                        if (debitAccountMatch.range.first <= creditAccountMatch.range.first) {
                            TransactionType.DEBIT
                        } else {
                            TransactionType.CREDIT
                        }
                    }
                    else -> {
                        if (debitMatch.range.first <= creditMatch.range.first) {
                            TransactionType.DEBIT
                        } else {
                            TransactionType.CREDIT
                        }
                    }
                }
            }
            else -> null
        }
    }

    private fun extractVpa(body: String): String? {
        return VPA_REGEX.find(body)?.groupValues?.getOrNull(1)?.lowercase()
    }

    private fun extractPaymentChannel(body: String, vpa: String?): PaymentChannel {
        return when {
            ATM_KEYWORD_REGEX.containsMatchIn(body) -> PaymentChannel.ATM
            vpa != null || UPI_KEYWORD_REGEX.containsMatchIn(body) -> PaymentChannel.UPI
            BANK_TRANSFER_KEYWORD_REGEX.containsMatchIn(body) -> PaymentChannel.BANK_TRANSFER
            CARD_KEYWORD_REGEX.containsMatchIn(body) -> PaymentChannel.CARD
            else -> PaymentChannel.BANK_TRANSFER
        }
    }

    private fun extractAccountLast4(body: String): String? {
        ACCOUNT_LAST4_REGEX.find(body)?.let { match ->
            val fourDigits = match.groupValues.getOrNull(1)?.takeIf { it.isNotBlank() }
            if (fourDigits != null) return fourDigits
            val threeDigits = match.groupValues.getOrNull(2)?.takeIf { it.isNotBlank() }
            if (threeDigits != null) return threeDigits
        }
        FALLBACK_MASKED_LAST4_REGEX.find(body)?.groupValues?.getOrNull(1)?.takeIf { it.isNotBlank() }?.let {
            return it
        }
        return null
    }

    private val INVALID_MERCHANT_EXACT_TOKENS = setOf(
        "VPA", "UPI", "TFR", "TO TFR", "SELF", "LINKED", "BANK", "CUSTOMER",
        "TRANSFER", "NEFT", "IMPS", "RTGS", "POS", "ATM", "CASH", "PAY",
        "CREDIT", "DEBIT", "YOUR", "ACCOUNT", "ACCT", "A/C", "CARD"
    )

    private fun isValidMerchantCandidate(normalized: String): Boolean {
        if (normalized.length < 2) return false
        if (normalized.none { it.isLetter() }) return false
        val upper = normalized.uppercase().trim()
        if (upper in INVALID_MERCHANT_EXACT_TOKENS) return false
        if (upper.startsWith("RS.") || upper.startsWith("RS ") || upper.matches(Regex("^RS\\d.*"))) return false
        if (upper.startsWith("INR ") || upper.startsWith("INR.") || upper.startsWith("₹")) return false
        if (upper.startsWith("A/C") || upper.startsWith("ACCT") || upper.startsWith("ACCOUNT") || upper.startsWith("YOUR ")) return false
        if (upper.startsWith("AVOID ") || upper.contains("SERVICE INTERRUPTION")) return false
        return true
    }

    private fun extractMerchantName(
        body: String,
        vpa: String?,
        channel: PaymentChannel,
        bankName: String
    ): String {
        // Check if there is a parenthesized merchant name right after a VPA, e.g. "swiggy@icici (Swiggy Instamart)"
        if (vpa != null) {
            val vpaParenRegex = Regex(
                Regex.escape(vpa) + "\\s*\\(([^)]{2,35})\\)",
                RegexOption.IGNORE_CASE
            )
            vpaParenRegex.find(body)?.groupValues?.getOrNull(1)?.let { cleaned ->
                val norm = normalizeMerchantString(cleaned)
                if (isValidMerchantCandidate(norm)) return norm
            }
        }

        for (pattern in MERCHANT_PATTERNS) {
            for (match in pattern.findAll(body)) {
                val candidate = match.groupValues.getOrNull(1)?.trim().orEmpty()
                val normalized = normalizeMerchantString(candidate)
                if (isValidMerchantCandidate(normalized)) {
                    return normalized
                }
            }
        }

        if (vpa != null) {
            val handlePrefix = vpa.substringBefore("@")
                .replace(".", " ")
                .replace("_", " ")
                .replace("-", " ")
                .replace(Regex("\\d{4,}"), "")
                .trim()
            if (handlePrefix.length >= 2) {
                return handlePrefix.split(Regex("\\s+")).joinToString(" ") { word ->
                    word.lowercase().replaceFirstChar { it.uppercase() }
                }
            }
            return vpa
        }

        return when (channel) {
            PaymentChannel.ATM -> "$bankName ATM Withdrawal"
            PaymentChannel.CARD -> "$bankName Card Merchant"
            PaymentChannel.UPI -> "UPI Merchant"
            PaymentChannel.BANK_TRANSFER -> "$bankName Transfer"
            PaymentChannel.CASH -> "Cash Transaction"
        }
    }

    private fun normalizeMerchantString(raw: String): String {
        var cleaned = raw
            .replace(Regex("(?i)^(?:VPA|linked)\\s+"), "")
            .replace(Regex("(?i),?\\s*PANIPATH?\\s+URBAN\\s+CO-?OP(?:ERATIVE)?\\s+BANK.*$"), "")
            .replace(Regex("(?i)\\b(?:UPI|Ref|UTR|Txn|Info|Reason|Avl|Bal|Total\\s+Available)\\b.*$"), "")
            .replace(Regex("(?i)\\s+on\\s+\\d{1,2}[-/A-Za-z0-9]+.*$"), "")
            .replace(Regex("[*#]+"), "")
            .trim(' ', '.', ',', '-', ':', ';', '/', '(', ')')

        if (cleaned.contains("@")) {
            val beforeAt = cleaned.substringBefore("@")
                .replace(".", " ")
                .replace("_", " ")
                .replace(Regex("\\d{4,}"), "")
                .trim()
            if (beforeAt.length >= 2) {
                cleaned = beforeAt
            }
        }

        if (cleaned.length > 32) {
            cleaned = cleaned.take(32).trim()
        }

        // Convert ALL CAPS merchant/person names into clean Title Case while preserving short 2-3 char acronyms
        if (cleaned == cleaned.uppercase() && cleaned.length >= 4 && cleaned.any { it.isLetter() }) {
            cleaned = cleaned.split(Regex("\\s+")).joinToString(" ") { word ->
                if (word.length <= 3 && word.all { it.isLetter() }) {
                    word
                } else {
                    word.lowercase().replaceFirstChar { it.uppercase() }
                }
            }
        }
        return cleaned
    }

    private fun extractUtrNumber(body: String): String? {
        LABELED_UTR_REGEX.find(body)?.groupValues?.getOrNull(1)?.let { return it }
        STANDALONE_UTR_REGEX.find(body)?.groupValues?.getOrNull(1)?.let { return it }
        return null
    }

    private fun extractAvailableBalance(body: String, transactionAmount: Double): Double? {
        val match = AVAILABLE_BALANCE_REGEX.find(body) ?: AVAILABLE_BALANCE_ALT_REGEX.find(body)
        val raw = match?.groupValues?.getOrNull(1)?.replace(",", "") ?: return null
        val parsed = raw.toDoubleOrNull() ?: return null
        // Guard against accidentally matching a 12-digit UTR in the unlabelled alt regex
        if (raw.length >= 11 && !raw.contains(".")) return null
        return parsed
    }

    /**
     * Extracts the transaction date explicitly stated inside the SMS body (e.g., "on 05-May-26",
     * "on 14-Nov-26", "on 13/11/26", "on date 13Nov26") so old or restored SMS messages
     * are assigned their actual transaction date rather than a newer inbox/restore timestamp.
     */
    @SuppressLint("NewApi")
    fun extractTransactionTimestamp(body: String, fallbackTimestamp: Long): Long {
        val parsedTriple: Triple<Int, Int, Int>? = SMS_DATE_ALPHA_MONTH_REGEX.find(body)?.let { m ->
            val d = m.groupValues.getOrNull(1)?.toIntOrNull()
            val monStr = m.groupValues.getOrNull(2)?.uppercase()?.take(4)
            val mon = MONTH_ABBR_MAP[monStr] ?: MONTH_ABBR_MAP[monStr?.take(3)]
            val y = m.groupValues.getOrNull(3)?.toIntOrNull()
            if (d != null && mon != null && y != null) Triple(d, mon, y) else null
        } ?: SMS_DATE_MONTH_FIRST_REGEX.find(body)?.let { m ->
            val monStr = m.groupValues.getOrNull(1)?.uppercase()?.take(4)
            val mon = MONTH_ABBR_MAP[monStr] ?: MONTH_ABBR_MAP[monStr?.take(3)]
            val d = m.groupValues.getOrNull(2)?.toIntOrNull()
            val y = m.groupValues.getOrNull(3)?.toIntOrNull()
            if (d != null && mon != null && y != null) Triple(d, mon, y) else null
        } ?: SMS_DATE_ISO_REGEX.find(body)?.let { m ->
            val y = m.groupValues.getOrNull(1)?.toIntOrNull()
            val mon = m.groupValues.getOrNull(2)?.toIntOrNull()
            val d = m.groupValues.getOrNull(3)?.toIntOrNull()
            if (d != null && mon != null && y != null) Triple(d, mon, y) else null
        } ?: SMS_DATE_NUMERIC_REGEX.find(body)?.let { m ->
            val d = m.groupValues.getOrNull(1)?.toIntOrNull()
            val mon = m.groupValues.getOrNull(2)?.toIntOrNull()
            val y = m.groupValues.getOrNull(3)?.toIntOrNull()
            if (d != null && mon != null && y != null) Triple(d, mon, y) else null
        }

        val (day, month, rawYear) = parsedTriple ?: return fallbackTimestamp
        if (day !in 1..31 || month !in 1..12) return fallbackTimestamp

        val fullYear = when {
            rawYear < 100 -> 2000 + rawYear
            rawYear in 1990..2100 -> rawYear
            else -> return fallbackTimestamp
        }

        return runCatching {
            val zone = ZoneId.systemDefault()
            val fallbackZoned = Instant.ofEpochMilli(fallbackTimestamp).atZone(zone)
            val fallbackDate = fallbackZoned.toLocalDate()
            val nowDate = LocalDate.now(zone)
            val ceilingDate = maxOf(fallbackDate, nowDate)

            var smsDate = LocalDate.of(fullYear, month, day)
            // Never place a 2-digit year SMS transaction in the future relative to the device clock
            while (rawYear < 100 && smsDate.isAfter(ceilingDate.plusDays(1))) {
                smsDate = smsDate.minusYears(1)
            }

            if (smsDate == fallbackDate) {
                fallbackTimestamp
            } else {
                smsDate.atTime(fallbackZoned.toLocalTime()).atZone(zone).toInstant().toEpochMilli()
            }
        }.getOrDefault(fallbackTimestamp)
    }
}
