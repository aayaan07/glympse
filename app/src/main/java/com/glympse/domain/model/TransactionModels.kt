package com.glympse.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class TransactionType(val label: String) {
    DEBIT("Expense"),
    CREDIT("Income"),
    SELF_TRANSFER("Self-Transfer")
}

@Serializable
enum class PaymentChannel(val label: String, val shortBadge: String) {
    UPI("UPI", "UPI"),
    CARD("Card", "CARD"),
    BANK_TRANSFER("Bank Transfer", "BANK"),
    ATM("ATM Withdrawal", "ATM"),
    CASH("Cash", "CASH")
}

@Serializable
enum class AccountType(val label: String) {
    BANK("Bank Account"),
    CREDIT_CARD("Credit Card"),
    CASH("Cash Wallet")
}

enum class BuiltInCategory(
    val displayName: String,
    val colorHex: Long,
    val keywords: List<String>
) {
    FOOD_DINING(
        displayName = "Food & Dining",
        colorHex = 0xFFF43F5E,
        keywords = listOf(
            "swiggy", "zomato", "dominos", "mcdonald", "starbucks", "kfc", "burger",
            "pizza", "cafe", "restaurant", "bistro", "eatsure", "magicpin", "haldiram",
            "barbeque", "chaayos", "blue tokai", "third wave", "biryani", "bakery", "dining"
        )
    ),
    GROCERIES(
        displayName = "Groceries",
        colorHex = 0xFF10B981,
        keywords = listOf(
            "blinkit", "zepto", "instamart", "bigbasket", "dmart", "reliance fresh",
            "jiomart", "milk", "country delight", "more supermarket", "ratnadeep",
            "nature basket", "kirana", "grocery", "supermarket", "fresh", "vegetables", "dairy"
        )
    ),
    TRANSPORT_FUEL(
        displayName = "Transport & Fuel",
        colorHex = 0xFFF59E0B,
        keywords = listOf(
            "uber", "ola", "rapido", "roppen", "roppen transpor", "namma yatri", "irctc", "indigo", "air india",
            "vistara", "makemytrip", "redbus", "fastag", "hpcl", "bpcl", "iocl",
            "indian oil", "bharat petroleum", "shell", "petrol", "fuel", "metro", "parking", "toll", "transpor"
        )
    ),
    SHOPPING(
        displayName = "Shopping",
        colorHex = 0xFF8B5CF6,
        keywords = listOf(
            "amazon", "flipkart", "myntra", "ajio", "nykaa", "meesho", "tatacliq",
            "croma", "reliance digital", "decathlon", "ikea", "zara", "h&m", "uniqlo",
            "westside", "pantaloons", "lenskart", "firstcry", "lifestyle", "mall", "retail"
        )
    ),
    BILLS_UTILITIES(
        displayName = "Bills & Utilities",
        colorHex = 0xFF06B6D4,
        keywords = listOf(
            "jio", "airtel", "vi ", "vodafone", "bsnl", "act fibernet", "bescom",
            "tata power", "adani electricity", "mseb", "bwssb", "indane", "hp gas",
            "bharatgas", "bbps", "billdesk", "electricity", "broadband", "recharge", "water bill", "maintenance"
        )
    ),
    SUBSCRIPTIONS(
        displayName = "Subscriptions",
        colorHex = 0xFFEC4899,
        keywords = listOf(
            "netflix", "spotify", "youtube", "google play", "apple", "prime video",
            "hotstar", "jiocinema", "sonyliv", "chatgpt", "openai", "claude", "github",
            "icloud", "microsoft", "adobe", "notion", "canva", "cultfit"
        )
    ),
    INVESTMENTS(
        displayName = "Investments",
        colorHex = 0xFF14B8A6,
        keywords = listOf(
            "zerodha", "groww", "upstox", "kuvera", "coin", "indmoney", "smallcase",
            "angel one", "mutual fund", "sip", "nps", "ppf", "epfo", "cleartax", "SGB", "gold"
        )
    ),
    HEALTH(
        displayName = "Health",
        colorHex = 0xFFEF4444,
        keywords = listOf(
            "apollo", "pharmeasy", "1mg", "tata 1mg", "netmeds", "medplus", "practo",
            "hospital", "clinic", "pharmacy", "medical", "diagnostics", "dr lal", "metropolis", "dental"
        )
    ),
    TRANSFERS(
        displayName = "Transfers",
        colorHex = 0xFF38BDF8,
        keywords = listOf(
            "self transfer", "neft", "imps", "rtgs", "rent", "cred", "cheq", "nobroker"
        )
    ),
    SALARY_INCOME(
        displayName = "Salary & Income",
        colorHex = 0xFF22C55E,
        keywords = listOf(
            "salary", "payroll", "dividend", "interest", "refund", "cashback", "reimbursement", "stipend"
        )
    ),
    UNCATEGORIZED(
        displayName = "Uncategorized",
        colorHex = 0xFF71717A,
        keywords = emptyList()
    );

    companion object {
        val allNames: List<String> = entries.map { it.displayName }

        fun fromDisplayName(name: String): BuiltInCategory {
            return entries.firstOrNull { it.displayName.equals(name, ignoreCase = true) }
                ?: UNCATEGORIZED
        }

        fun inferCategory(
            merchantName: String,
            vpa: String?,
            rawBody: String,
            type: TransactionType,
            channel: PaymentChannel
        ): String {
            if (type == TransactionType.SELF_TRANSFER) return TRANSFERS.displayName
            val combined = "${merchantName.lowercase()} ${vpa?.lowercase().orEmpty()} ${rawBody.lowercase()}"

            if (type == TransactionType.CREDIT) {
                if (SALARY_INCOME.keywords.any { combined.contains(it) }) {
                    return SALARY_INCOME.displayName
                }
            }

            for (category in entries) {
                if (category == UNCATEGORIZED || category == SALARY_INCOME) continue
                if (category.keywords.any { keyword -> combined.contains(keyword) }) {
                    return category.displayName
                }
            }

            if (channel == PaymentChannel.ATM) return TRANSFERS.displayName
            if (type == TransactionType.CREDIT) return SALARY_INCOME.displayName
            return UNCATEGORIZED.displayName
        }
    }
}

data class ParsedSmsTransaction(
    val amount: Double,
    val type: TransactionType,
    val channel: PaymentChannel,
    val category: String,
    val merchantName: String,
    val vpa: String?,
    val bankName: String,
    val accountLast4: String?,
    val accountType: AccountType,
    val utrNumber: String?,
    val availableBalance: Double?,
    val timestamp: Long,
    val rawSmsBody: String,
    val senderHeader: String
)

data class PipelineInspectionResult(
    val senderHeader: String,
    val rawSmsBody: String,
    val stage1Passed: Boolean,
    val stage1HeaderClassification: String,
    val stage1BankCode: String?,
    val stage2Passed: Boolean,
    val stage2RejectedCategory: String?,
    val stage2MatchedPattern: String?,
    val stage3Transaction: ParsedSmsTransaction?,
    val stage3FailureReason: String?
)
