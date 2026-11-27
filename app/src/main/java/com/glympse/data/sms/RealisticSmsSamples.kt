package com.glympse.data.sms

data class RawSmsSample(
    val senderHeader: String,
    val body: String,
    val hoursAgo: Int,
    val description: String
)

object RealisticSmsSamples {

    /**
     * 18 realistic Indian bank, UPI, Credit Card, ATM, Self-Transfer, and Trap (OTP/Failed/Due/Promo)
     * SMS messages for testing the 3-Stage TRAI DLT pipeline, UTR deduplication, and self-transfers.
     */
    val batchSamples: List<RawSmsSample> = listOf(
        // 1. HDFC UPI Debit (Swiggy)
        RawSmsSample(
            senderHeader = "AD-HDFCBK-S",
            body = "Rs.485.00 debited from A/c **1234 on 13-11-26 to VPA swiggy@icici (Swiggy). UPI Ref No 631814298011. Avl Bal: Rs.48,515.00. Not you? Call 18002586161",
            hoursAgo = 2,
            description = "HDFC UPI Food & Dining Debit"
        ),
        // 2. Duplicate UPI App Notification for the SAME UTR 631814298011 (Must merge & deduplicate!)
        RawSmsSample(
            senderHeader = "VM-PAYTMB-S",
            body = "Paid Rs. 485.00 to swiggy@icici via UPI. UTR: 631814298011.",
            hoursAgo = 2,
            description = "Duplicate UPI Alert (Same UTR 631814298011 - Deduplicated)"
        ),
        // 3. SBI UPI Groceries (Blinkit)
        RawSmsSample(
            senderHeader = "JX-SBIUPI-S",
            body = "Dear UPI user A/C X9876 debited by Rs. 740.00 on date 13Nov26 trf to blinkit.payu@hdfcbank Refno 631822091844. Avl Bal Rs. 29,410.50 -SBI",
            hoursAgo = 6,
            description = "SBI UPI Groceries Debit"
        ),
        // 4. ICICI Credit Card Swipe (Shopping - Amazon)
        RawSmsSample(
            senderHeader = "VM-ICICIT-S",
            body = "INR 3,499.00 spent on ICICI Bank Card XX4321 on 12-Nov-26 at AMAZON PAY INDIA. Avl Credit Limit: INR 1,85,000.00.",
            hoursAgo = 20,
            description = "ICICI Credit Card Shopping"
        ),
        // 5. Self-Transfer Pair Part A: Debit from HDFC **1234
        RawSmsSample(
            senderHeader = "AD-HDFCBK-S",
            body = "Rs.10,000.00 debited from A/c **1234 on 11-11-26 to VPA self.transfer@sbi. UPI Ref No 631699887766. Avl Bal: Rs.49,000.00.",
            hoursAgo = 44,
            description = "Self-Transfer Leg 1 (HDFC Debit)"
        ),
        // 6. Self-Transfer Pair Part B: Credit to SBI **9876 within 1 minute sharing UTR 631699887766
        RawSmsSample(
            senderHeader = "JX-SBIUPI-S",
            body = "Your A/C X9876 is credited by Rs.10,000.00 on 11Nov26 by VPA self.transfer@okhdfcbank. UPI Ref No 631699887766. Avl Bal Rs.30,150.50.",
            hoursAgo = 44,
            description = "Self-Transfer Leg 2 (SBI Credit - Auto-linked as Self-Transfer)"
        ),
        // 7. Transport & Fuel (Uber via HDFC UPI)
        RawSmsSample(
            senderHeader = "AD-HDFCBK-S",
            body = "Rs.320.00 debited from A/c **1234 on 10-11-26 to VPA uberindia@axisbank (Uber India). UPI Ref: 631510293847. Avl Bal: Rs.59,000.00",
            hoursAgo = 68,
            description = "Uber Ride UPI Debit"
        ),
        // 8. Fuel Station POS Card Swipe (HPCL)
        RawSmsSample(
            senderHeader = "AX-AXISBK-S",
            body = "Rs. 2,150.00 spent on Card ending 7788 at HPCL HIGHWAY FUEL STATION on 09-11-26. Ref No 631490817263. Avl Bal: Rs. 34,200.00",
            hoursAgo = 90,
            description = "Axis Card Fuel Spend"
        ),
        // 9. Subscriptions (Netflix AutoPay)
        RawSmsSample(
            senderHeader = "VM-ICICIT-S",
            body = "Rs. 649.00 debited from Card XX4321 towards NETFLIX COM on 08-Nov-26. UTR 631388273645.",
            hoursAgo = 115,
            description = "Netflix Subscription"
        ),
        // 10. Bills & Utilities (Airtel Broadband)
        RawSmsSample(
            senderHeader = "JX-SBIUPI-S",
            body = "Rs. 1,178.82 paid from A/c XX9876 to VPA airtelbroadband@icici on 07-11-26. UPI Ref 631277665544. Avl Bal: Rs. 20,150.50",
            hoursAgo = 140,
            description = "Airtel Broadband Bill"
        ),
        // 11. Investments (Zerodha Mutual Fund SIP)
        RawSmsSample(
            senderHeader = "AD-HDFCBK-S",
            body = "Rs. 5,000.00 debited from A/c **1234 towards ZERODHA COIN SIP via ACH on 05-11-26. Ref 631055443322. Avl Bal: Rs. 59,320.00",
            hoursAgo = 185,
            description = "Zerodha Coin SIP Investment"
        ),
        // 12. Health & Pharmacy (Apollo Pharmacy)
        RawSmsSample(
            senderHeader = "AX-AXISBK-S",
            body = "INR 680.00 debited from A/c XX7788 on 04-11-26 to VPA apollopharmacy@hdfcbank. UTR: 630944332211. Avl Bal: Rs. 36,350.00",
            hoursAgo = 210,
            description = "Apollo Pharmacy UPI Debit"
        ),
        // 13. Salary / Income Credit (NEFT)
        RawSmsSample(
            senderHeader = "AD-HDFCBK-S",
            body = "Update: Your A/c XX1234 is credited with INR 92,500.00 on 01-11-26 by NEFT from TECHCORP INDIA SALARY. Ref No 630111223344. Avl Bal: Rs. 64,320.00",
            hoursAgo = 280,
            description = "Monthly Salary Credit (NEFT)"
        ),
        // 14. ATM Cash Withdrawal
        RawSmsSample(
            senderHeader = "JX-SBIINB-S",
            body = "Rs. 2,000.00 withdrawn at SBI ATM KORAMANGALA from A/c XX9876 on 03-11-26. Ref 630833221100. Avl Bal: Rs. 21,329.32",
            hoursAgo = 235,
            description = "SBI ATM Cash Withdrawal"
        ),
        // 15. TRAP 1: Bank OTP containing "debit" and "Rs." (Must be REJECTED by Stage 2!)
        RawSmsSample(
            senderHeader = "AD-HDFCBK-T",
            body = "849201 is your OTP for debit transaction of Rs. 4,999.00 on HDFC Bank Card XX1234 at Flipkart. Do not share this OTP with anyone.",
            hoursAgo = 1,
            description = "TRAP: Transactional (-T) OTP with 'debit' & 'Rs.' (Rejected by Stage 2)"
        ),
        // 16. TRAP 2: Failed UPI Transaction (Must be REJECTED by Stage 2!)
        RawSmsSample(
            senderHeader = "JX-SBIUPI-S",
            body = "UPI transaction of Rs. 1,250.00 from A/c XX9876 to zomato@hdfcbank has failed due to technical decline. Ref 631899001122.",
            hoursAgo = 3,
            description = "TRAP: Service (-S) Failed UPI Transaction (Rejected by Stage 2)"
        ),
        // 17. TRAP 3: Credit Card Statement Due Alert (Must be REJECTED by Stage 2!)
        RawSmsSample(
            senderHeader = "VM-ICICIT-S",
            body = "Statement is ready for ICICI Credit Card XX4321. Total Amount Due: Rs. 18,450.00. Minimum Amount Due: Rs. 920.00.",
            hoursAgo = 12,
            description = "TRAP: Credit Card Statement Due Alert (Rejected by Stage 2)"
        ),
        // 18. TRAP 4: Promotional (-P) Loan Spam with "credited" & "Rs." (Must be REJECTED by Stage 1!)
        RawSmsSample(
            senderHeader = "BZ-HDFCLN-P",
            body = "Pre-approved loan of Rs. 5,00,000 can be credited to your A/c XX1234 in 10 seconds! Click bit.ly/loan",
            hoursAgo = 5,
            description = "TRAP: Promotional (-P) Header Spam (Rejected by Stage 1)"
        )
    )
}
