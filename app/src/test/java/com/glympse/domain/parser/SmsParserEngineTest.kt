package com.glympse.domain.parser

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.glympse.data.local.GlympseDatabase
import com.glympse.data.repository.ExpenseRepository
import com.glympse.data.repository.IngestOutcome
import com.glympse.data.sms.RealisticSmsSamples
import com.glympse.domain.model.BuiltInCategory
import com.glympse.domain.model.PaymentChannel
import com.glympse.domain.model.TransactionType
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SmsParserEngineTest {

    private lateinit var database: GlympseDatabase
    private lateinit var repository: ExpenseRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, GlympseDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = ExpenseRepository(database.ledgerDao(), context)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `1 - HDFC UPI debit with both debited and credited verbs classifies as DEBIT and extracts fields`() {
        val sms = "Rs.485.00 debited from A/c **1234 on 13-11-26 to VPA swiggy@icici (Swiggy). UPI Ref No 631814298011. Avl Bal: Rs.48,515.00."
        val result = SmsParserEngine.parseSms("AD-HDFCBK-S", sms, 1700000000000L)

        assertNotNull(result)
        assertEquals(485.0, result!!.amount, 0.01)
        assertEquals(TransactionType.DEBIT, result.type)
        assertEquals(PaymentChannel.UPI, result.channel)
        assertEquals("HDFC", result.bankName)
        assertEquals("1234", result.accountLast4)
        assertEquals("swiggy@icici", result.vpa)
        assertEquals("Swiggy", result.merchantName)
        assertEquals("631814298011", result.utrNumber)
        assertEquals(48515.0, result.availableBalance ?: 0.0, 0.01)
        assertEquals(BuiltInCategory.FOOD_DINING.displayName, result.category)
    }

    @Test
    fun `2 - SBI UPI debit extracts amount, last4, VPA, UTR, and Groceries category`() {
        val sms = "Dear UPI user A/C X9876 debited by Rs. 740.00 on date 13Nov26 trf to blinkit.payu@hdfcbank Refno 631822091844. Avl Bal Rs. 29,410.50 -SBI"
        val result = SmsParserEngine.parseSms("JX-SBIUPI-S", sms, 1700000000000L)

        assertNotNull(result)
        assertEquals(740.0, result!!.amount, 0.01)
        assertEquals(TransactionType.DEBIT, result.type)
        assertEquals(PaymentChannel.UPI, result.channel)
        assertEquals("SBI", result.bankName)
        assertEquals("9876", result.accountLast4)
        assertEquals("blinkit.payu@hdfcbank", result.vpa)
        assertEquals("631822091844", result.utrNumber)
        assertEquals(29410.50, result.availableBalance ?: 0.0, 0.01)
        assertEquals(BuiltInCategory.GROCERIES.displayName, result.category)
    }

    @Test
    fun `3 - ICICI NEFT salary credit extracts CREDIT type, BANK_TRANSFER channel, and balance`() {
        val sms = "Update: Your A/c XX1234 is credited with INR 92,500.00 on 01-11-26 by NEFT from TECHCORP INDIA SALARY. Ref No 630111223344. Avl Bal: Rs. 64,320.00"
        val result = SmsParserEngine.parseSms("VM-ICICIT-S", sms, 1700000000000L)

        assertNotNull(result)
        assertEquals(92500.0, result!!.amount, 0.01)
        assertEquals(TransactionType.CREDIT, result.type)
        assertEquals(PaymentChannel.BANK_TRANSFER, result.channel)
        assertEquals("ICICI", result.bankName)
        assertEquals("1234", result.accountLast4)
        assertEquals("630111223344", result.utrNumber)
        assertEquals(BuiltInCategory.SALARY_INCOME.displayName, result.category)
    }

    @Test
    fun `4 - Credit card swipe extracts CARD channel, last4, and Shopping category`() {
        val sms = "INR 3,499.00 spent on ICICI Bank Card XX4321 on 12-Nov-26 at AMAZON PAY INDIA. Avl Credit Limit: INR 1,85,000.00."
        val result = SmsParserEngine.parseSms("VM-ICICIT-S", sms, 1700000000000L)

        assertNotNull(result)
        assertEquals(3499.0, result!!.amount, 0.01)
        assertEquals(TransactionType.DEBIT, result.type)
        assertEquals(PaymentChannel.CARD, result.channel)
        assertEquals("4321", result.accountLast4)
        assertEquals(BuiltInCategory.SHOPPING.displayName, result.category)
    }

    @Test
    fun `5 - Bank OTP message on -T header containing debit and Rs is REJECTED by Stage 2`() {
        val sms = "849201 is your OTP for debit transaction of Rs. 4,999.00 on HDFC Bank Card XX1234 at Flipkart. Do not share this OTP with anyone."
        val inspection = SmsParserEngine.inspectPipeline("AD-HDFCBK-T", sms)

        assertTrue(inspection.stage1Passed)
        assertFalse(inspection.stage2Passed)
        assertNull(inspection.stage3Transaction)
    }

    @Test
    fun `6 - Failed UPI transaction on -S header is REJECTED by Stage 2`() {
        val sms = "UPI transaction of Rs. 1,250.00 from A/c XX9876 to zomato@hdfcbank has failed due to technical decline. Ref 631899001122."
        val inspection = SmsParserEngine.inspectPipeline("JX-SBIUPI-S", sms)

        assertTrue(inspection.stage1Passed)
        assertFalse(inspection.stage2Passed)
        assertNull(inspection.stage3Transaction)
    }

    @Test
    fun `7 - Credit card statement due alert on -S header is REJECTED by Stage 2`() {
        val sms = "Statement is ready for ICICI Credit Card XX4321. Total Amount Due: Rs. 18,450.00. Minimum Amount Due: Rs. 920.00."
        val inspection = SmsParserEngine.inspectPipeline("VM-ICICIT-S", sms)

        assertTrue(inspection.stage1Passed)
        assertFalse(inspection.stage2Passed)
        assertNull(inspection.stage3Transaction)
    }

    @Test
    fun `8 - Promotional -P header and 10-digit personal numbers are REJECTED by Stage 1`() {
        val promoSms = "Pre-approved loan of Rs. 5,00,000 credited to your A/c XX1234!"
        val promoInspection = SmsParserEngine.inspectPipeline("BZ-HDFCLN-P", promoSms)
        assertFalse(promoInspection.stage1Passed)
        assertNull(promoInspection.stage3Transaction)

        val personalInspection = SmsParserEngine.inspectPipeline("+919876543210", "Rs. 500 paid to you on UPI")
        assertFalse(personalInspection.stage1Passed)
        assertNull(personalInspection.stage3Transaction)
    }

    @Test
    fun `9 - Non -S or -T headers including JX-620016 are REJECTED at Stage 1 while valid -S and -T variants pass`() = runTest {
        val jxPromoCreditSms =
            "Congratulations! Cashback of Rs. 500.00 credited to your Jio account XX1234. Claim now!"
        val jxInspection = SmsParserEngine.inspectPipeline("JX-620016", jxPromoCreditSms)
        assertFalse(jxInspection.stage1Passed)
        assertNull(jxInspection.stage3Transaction)

        val jxReceivedSms =
            "Thank you! Payment of Rs. 299.00 received for your account 9876543210 via UPI."
        assertNull(SmsParserEngine.parseSms("JX-620016", jxReceivedSms, 1700000000000L))

        val bankSms =
            "Rs. 2,000.00 withdrawn at SBI ATM KORAMANGALA from A/c XX9876 on 03-11-24. Ref 630833221100. Avl Bal: Rs. 21,329.32"
        // Headers without -S or -T suffix must be dropped (even if ending in S/T without hyphen separator)
        listOf("JX-620016", "AD-HDFCBK", "SBIINB", "AD-OFFERS", "VM-MYMART").forEach { header ->
            val inspection = SmsParserEngine.inspectPipeline(header, bankSms)
            assertFalse("Expected Stage 1 to reject $header", inspection.stage1Passed)
            assertNull(inspection.stage3Transaction)
        }

        // Valid -S and -T headers (including carrier space/underscore normalization and 3-char prefix) must pass
        listOf(
            "JX-SBIINB-S" to "SBI",
            "AD-HDFCBK-T" to "HDFC",
            "AX -SBIINB-S" to "SBI",
            "AD_SBIINB_S" to "SBI",
            "IND-SBIINB-T" to "SBI"
        ).forEach { (header, expectedBank) ->
            val result = SmsParserEngine.parseSms(header, bankSms, 1700000000000L)
            assertNotNull("Expected Stage 1 to accept $header", result)
            assertEquals(2000.0, result!!.amount, 0.01)
            assertEquals(PaymentChannel.ATM, result.channel)
            assertEquals(expectedBank, result.bankName)
        }

        // Verify previously ingested JX-620016 transactions and orphaned accounts are purged on reconcile
        database.ledgerDao().insertTransaction(
            com.glympse.data.local.TransactionEntity(
                amount = 500.0,
                type = TransactionType.CREDIT,
                channel = PaymentChannel.BANK_TRANSFER,
                category = BuiltInCategory.SALARY_INCOME.displayName,
                merchantName = "620016 Transfer",
                vpa = null,
                bankName = "620016",
                accountLast4 = "1234",
                utrNumber = null,
                availableBalanceAfter = null,
                timestamp = 1700000000000L,
                rawSmsBody = jxPromoCreditSms,
                senderHeader = "JX-620016",
                isManualEntry = false
            )
        )
        database.ledgerDao().upsertAccount(
            com.glympse.data.local.AccountEntity(
                id = "620016_1234_BANK",
                bankName = "620016",
                accountLast4 = "1234",
                accountType = com.glympse.domain.model.AccountType.BANK,
                lastKnownBalance = null,
                lastUpdatedTimestamp = 1700000000000L
            )
        )
        repository.reconcileStoredSmsTransactions()
        assertTrue(database.ledgerDao().getAllTransactionsSnapshot().isEmpty())
        assertTrue(database.ledgerDao().getAllAccountsSnapshot().isEmpty())
    }

    @Test
    fun `10 - Duplicate bank and UPI app SMS sharing the same 12-digit UTR deduplicate and merge metadata`() = runTest {
        val ts = 1700000000000L
        // First SMS from UPI app (missing accountLast4 and availableBalance)
        val upiAppSms = "Paid Rs. 485.00 to swiggy@icici via UPI. UTR: 631814298011."
        val outcome1 = repository.ingestRawSms("VM-PAYTMB-S", upiAppSms, ts)
        assertEquals(IngestOutcome.INSERTED, outcome1)

        // Second SMS from Bank with same UTR 631814298011 (contains accountLast4 = 1234 and Avl Bal = 48515)
        val bankSms = "Rs.485.00 debited from A/c **1234 on 13-11-26 to VPA swiggy@icici. UPI Ref No 631814298011. Avl Bal: Rs.48,515.00."
        val outcome2 = repository.ingestRawSms("AD-HDFCBK-S", bankSms, ts + 15_000L)
        assertEquals(IngestOutcome.MERGED_DUPLICATE, outcome2)

        val allTxns = database.ledgerDao().getAllTransactionsSnapshot()
        assertEquals(1, allTxns.size)
        val merged = allTxns.first()
        assertEquals("1234", merged.accountLast4)
        assertEquals(48515.0, merged.availableBalanceAfter ?: 0.0, 0.01)
        assertEquals("HDFC", merged.bankName)
    }

    @Test
    fun `11 - Cross-account Debit and Credit within 5 minutes are linked as SELF_TRANSFER`() = runTest {
        val ts = 1700000000000L
        val debitSms = "Rs.10,000.00 debited from A/c **1234 on 11-11-26 to VPA self.transfer@sbi. UPI Ref No 631699887766. Avl Bal: Rs.49,000.00."
        val creditSms = "Your A/C X9876 is credited by Rs.10,000.00 on 11Nov26 by VPA self.transfer@okhdfcbank. UPI Ref No 631699887766. Avl Bal Rs.30,150.50."

        val out1 = repository.ingestRawSms("AD-HDFCBK-S", debitSms, ts)
        val out2 = repository.ingestRawSms("JX-SBIUPI-S", creditSms, ts + 45_000L)

        assertEquals(IngestOutcome.INSERTED, out1)
        assertEquals(IngestOutcome.LINKED_SELF_TRANSFER, out2)

        val allTxns = database.ledgerDao().getAllTransactionsSnapshot()
        assertEquals(2, allTxns.size)
        assertTrue(allTxns.all { it.type == TransactionType.SELF_TRANSFER })
    }

    @Test
    fun `12 - Airtel Black overdue bill reminder with Ignore if already paid is REJECTED by Stage 2`() {
        val airtelBillReminder =
            "IMPORTANT! A bill of Rs. 2809.32 with due date 13-NOV-2026 for your Airtel Black connection 10000000000001 is overdue. Pay it now to avoid service interruption via i.airtel.in/blackpaybills to pay. Ignore if already paid."
        val inspection = SmsParserEngine.inspectPipeline("AD-AIRTEL-S", airtelBillReminder)

        assertTrue(inspection.stage1Passed)
        assertFalse(inspection.stage2Passed)
        assertNull(inspection.stage3Transaction)
    }

    @Test
    fun `13 - Co-op Bank UPI debits with 3-digit acct XXX101 and towards linked Merchant parse accurately`() {
        val smsBakery =
            "Dear Customer, acct XXX101 has been debited for Rs.49.00 on 05-May-26 towards linked LOCAL BAKERY. UPI Ref no 900000000001 PANIPATH URBAN CO-OP BANK."
        val resBakery = SmsParserEngine.parseSms("VM-PUCBNK-S", smsBakery, 1700000000000L)
        assertNotNull(resBakery)
        assertEquals(49.0, resBakery!!.amount, 0.01)
        assertEquals(TransactionType.DEBIT, resBakery.type)
        assertEquals(PaymentChannel.UPI, resBakery.channel)
        assertEquals("101", resBakery.accountLast4)
        assertEquals("Panipat Urban Co-op", resBakery.bankName)
        assertEquals("Local Bakery", resBakery.merchantName)
        assertEquals("900000000001", resBakery.utrNumber)

        val smsBlinkit =
            "Dear Customer, acct XXX101 has been debited for Rs.290.00 on 14-Nov-26 towards linked Blinkit. UPI Ref no 900000000002 PANIPATH URBAN CO-OP BANK."
        val resBlinkit = SmsParserEngine.parseSms("VM-PUCBNK-S", smsBlinkit, 1700000000000L)
        assertNotNull(resBlinkit)
        assertEquals(290.0, resBlinkit!!.amount, 0.01)
        assertEquals(TransactionType.DEBIT, resBlinkit.type)
        assertEquals("101", resBlinkit.accountLast4)
        assertEquals("Panipat Urban Co-op", resBlinkit.bankName)
        assertEquals("Blinkit", resBlinkit.merchantName)
        assertEquals(BuiltInCategory.GROCERIES.displayName, resBlinkit.category)
        assertEquals("900000000002", resBlinkit.utrNumber)

        val smsMart =
            "Dear Customer, acct XXX101 has been debited for Rs.25.00 on 13-Nov-26 towards linked CITY MART. UPI Ref no 900000000003 PANIPATH URBAN CO-OP BANK."
        val resMart = SmsParserEngine.parseSms("VM-PUCBNK-S", smsMart, 1700000000000L)
        assertNotNull(resMart)
        assertEquals(25.0, resMart!!.amount, 0.01)
        assertEquals(TransactionType.DEBIT, resMart.type)
        assertEquals("101", resMart.accountLast4)
        assertEquals("City Mart", resMart.merchantName)
        assertEquals("900000000003", resMart.utrNumber)

        // Verify that 05-May-26 resolves to its May timestamp and is strictly older than
        // 13-Nov-26 and 14-Nov-26
        assertTrue(resBakery.timestamp < resMart.timestamp)
        assertTrue(resMart.timestamp < resBlinkit.timestamp)
    }

    @Test
    fun `14 - Co-op Bank UPI credit with unmasked A-c 000009101 and Reason UPI slash string extracts merchant and balance`() = runTest {
        val smsDebit =
            "Dear Customer, acct XXX101 has been debited for Rs.290.00 on 14-Nov-26 towards linked Blinkit. UPI Ref no 900000000002 PANIPATH URBAN CO-OP BANK."
        val smsCredit =
            "Dear Customer, Your A/c 000009101 is Credited with Rs.2000.00 on 13/11/26  Info.To Tfr. Total Available Balance is Rs.2871.56 .Reason:UPI/900000000004/CREDIT/EXPRESS STORE,PANIPAT URBAN CO-OP BANK."

        val resCredit = SmsParserEngine.parseSms("VM-PUCBNK-S", smsCredit, 1700000000000L)
        assertNotNull(resCredit)
        assertEquals(2000.0, resCredit!!.amount, 0.01)
        assertEquals(TransactionType.CREDIT, resCredit.type)
        assertEquals(PaymentChannel.UPI, resCredit.channel)
        assertEquals("9101", resCredit.accountLast4)
        assertEquals("Panipat Urban Co-op", resCredit.bankName)
        assertEquals("Express Store", resCredit.merchantName)
        assertEquals("900000000004", resCredit.utrNumber)
        assertEquals(2871.56, resCredit.availableBalance ?: 0.0, 0.01)

        // Ingest both and verify XXX101 and 000009101 unify into 1 Panipat Urban Co-op account with balance 2871.56
        repository.ingestRawSms("VM-PUCBNK-S", smsDebit, 1700000000000L)
        repository.ingestRawSms("VM-PUCBNK-S", smsCredit, 1700000010000L)

        val accounts = database.ledgerDao().getAllAccountsSnapshot()
        assertEquals(1, accounts.size)
        assertEquals("Panipat Urban Co-op", accounts.first().bankName)
        assertEquals(2871.56, accounts.first().lastKnownBalance ?: 0.0, 0.01)
    }

    @Test
    fun `15 - RealisticSmsSamples batch parses cleanly with traps rejected, duplicate merged, self-transfers linked, and zero personal info`() = runTest {
        val samples = RealisticSmsSamples.batchSamples
        assertEquals(18, samples.size)
        assertTrue(samples.none { it.body.contains("aayaan", ignoreCase = true) || it.description.contains("aayaan", ignoreCase = true) })

        val summary = repository.ingestSampleBatch(samples)
        assertEquals(18, summary.totalScanned)
        assertEquals(17, summary.dltMatched)
        assertEquals(4, summary.rejectedCount)
        assertEquals(1, summary.mergedDuplicatesCount)
        assertEquals(1, summary.selfTransfersLinkedCount)
        assertEquals(13, summary.insertedCount)
    }
}
