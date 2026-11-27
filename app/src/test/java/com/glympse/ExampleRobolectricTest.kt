package com.glympse

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Outline
import android.graphics.drawable.ColorDrawable
import android.view.View
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.glympse.data.local.AppPreferencesManager
import com.glympse.data.local.GlympseDatabase
import com.glympse.data.repository.ExpenseRepository
import com.glympse.data.repository.IngestOutcome
import com.glympse.domain.model.BuiltInCategory
import com.glympse.domain.model.TransactionType
import com.glympse.domain.parser.SmsParserEngine
import com.glympse.ui.util.CurrencyAndDateFormatter
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read app_name and verify strict offline zero internet permission constraint`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Glympse", appName)

        val pkgInfo = context.packageManager.getPackageInfo(
            context.packageName,
            PackageManager.GET_PERMISSIONS
        )
        val requestedPermissions = pkgInfo.requestedPermissions?.toList().orEmpty()
        assertFalse(
            "App must NOT request INTERNET permission",
            requestedPermissions.contains(Manifest.permission.INTERNET)
        )
        assertFalse(
            "App must NOT request ACCESS_NETWORK_STATE permission",
            requestedPermissions.contains(Manifest.permission.ACCESS_NETWORK_STATE)
        )
    }

    @Test
    fun `verify MainActivity windowBackground fills full viewport without center-square outline clipping`() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        val decorView = activity.window.decorView

        val bg = decorView.background
        assertTrue(
            "windowBackground must be a full-bleed ColorDrawable, not a fixed-size layer-list",
            bg is ColorDrawable
        )
        assertEquals(
            "Full-bleed ColorDrawable must not have fixed intrinsic width",
            -1,
            bg.intrinsicWidth
        )
        assertEquals(
            "Full-bleed ColorDrawable must not have fixed intrinsic height",
            -1,
            bg.intrinsicHeight
        )

        val contentRoot = activity.findViewById<View>(android.R.id.content)
        assertNotNull(contentRoot)
        assertTrue("DecorView must have non-zero width", decorView.width > 0)
        assertTrue("DecorView must have non-zero height", decorView.height > 0)
        assertEquals(decorView.width, contentRoot.width)
        assertEquals(decorView.height, contentRoot.height)
        assertEquals(decorView.width, bg.bounds.width())
        assertEquals(decorView.height, bg.bounds.height())

        val outline = Outline()
        bg.getOutline(outline)
        assertFalse("Full-bleed ColorDrawable outline must not be empty", outline.isEmpty)

        controller.pause().stop().destroy()
    }

    @Test
    fun `verify Co-op Bank SMS and 15 similar messages parse and ingest without false deduplication`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, GlympseDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val repo = ExpenseRepository(db.ledgerDao(), context)

        val exactBody = "Dear Customer, acct XXX101 has been debited for Rs.26.00 on 12-Nov-26 towards linked METRO TRANSIT. UPI Ref no 910000000006 PANIPATH URBAN CO-OP BANK"
        val inspection = SmsParserEngine.inspectPipeline(
            senderAddress = "AX-PUCBNK-S",
            body = exactBody,
            timestamp = 1762930000000L
        )
        val parsed = inspection.stage3Transaction
        assertNotNull("Expected Stage 3 parsed transaction for AX-PUCBNK-S SMS", parsed)
        assertEquals(26.0, parsed!!.amount, 0.001)
        assertEquals(TransactionType.DEBIT, parsed.type)
        assertEquals("101", parsed.accountLast4)
        assertEquals("910000000006", parsed.utrNumber)
        assertEquals("Metro Transit", parsed.merchantName)
        assertEquals(BuiltInCategory.TRANSPORT_FUEL.displayName, parsed.category)

        // Ingest 15 messages (including repeated amounts on the same day with different UTRs and format variations)
        var insertedCount = 0
        for (idx in 1..15) {
            val amt = if (idx % 3 == 0) "26.00" else "${20 + idx}.00"
            val utr = String.format("9100000000%02d", idx)
            val sender = if (idx % 2 == 0) "AX-PUCBNK-S" else "AD-PUCBNK-S"
            val outcome = repo.ingestRawSms(
                senderAddress = sender,
                body = "Dear Customer, acct XXX101 has been debited for Rs.$amt on 12-Nov-26 towards linked METRO TRANSIT. UPI Ref no $utr PANIPATH URBAN CO-OP BANK",
                timestamp = 1762930000000L + (idx * 1000L)
            )
            if (outcome == IngestOutcome.INSERTED) {
                insertedCount++
            }
        }

        assertEquals("All 15 distinct UTR messages must be inserted without false deduplication", 15, insertedCount)
        db.close()
    }

    @Test
    fun `verify ambient glow animation preference defaults enabled and persists toggle updates`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = AppPreferencesManager(context)
        assertTrue("Ambient glow animation should default to enabled", prefs.current.ambientGlowAnimationEnabled)

        prefs.setAmbientGlowAnimationEnabled(false)
        assertFalse("Ambient glow animation should persist disabled state", prefs.current.ambientGlowAnimationEnabled)

        val reloaded = AppPreferencesManager(context)
        assertFalse("Reloaded preferences should preserve disabled glow animation", reloaded.current.ambientGlowAnimationEnabled)

        reloaded.setAmbientGlowAnimationEnabled(true)
        assertTrue("Ambient glow animation should restore to enabled", reloaded.current.ambientGlowAnimationEnabled)
    }

    @Test
    fun `verify cross-year 11 Nov headers never merge and include day and conditional year`() {
        val zone = ZoneId.systemDefault()
        val refToday = LocalDate.of(2026, 11, 16) // Monday

        val todayTs = refToday.atTime(LocalTime.of(9, 45)).atZone(zone).toInstant().toEpochMilli()
        val yesterdayTs = refToday.minusDays(1).atTime(LocalTime.of(18, 15)).atZone(zone).toInstant().toEpochMilli()
        val nov11CurrentYearTs = LocalDate.of(2026, 11, 11).atTime(LocalTime.of(10, 30)).atZone(zone).toInstant().toEpochMilli()
        val nov11LastYearTs = LocalDate.of(2025, 11, 11).atTime(LocalTime.of(14, 20)).atZone(zone).toInstant().toEpochMilli()

        assertEquals("Today, Mon", CurrencyAndDateFormatter.formatDateGroupHeader(todayTs, refToday))
        assertEquals("Yesterday, Sun", CurrencyAndDateFormatter.formatDateGroupHeader(yesterdayTs, refToday))

        val currentYearHeader = CurrencyAndDateFormatter.formatDateGroupHeader(nov11CurrentYearTs, refToday)
        val lastYearHeader = CurrencyAndDateFormatter.formatDateGroupHeader(nov11LastYearTs, refToday)

        assertEquals("Wed, 11 Nov", currentYearHeader)
        assertEquals("Tue, 11 Nov 2025", lastYearHeader)
        assertNotEquals("Same calendar day across years must produce distinct group headers", currentYearHeader, lastYearHeader)

        val currentYearRow = CurrencyAndDateFormatter.formatCleanRowTimestamp(nov11CurrentYearTs, refToday)
        val lastYearRow = CurrencyAndDateFormatter.formatCleanRowTimestamp(nov11LastYearTs, refToday)
        assertEquals("Wed, Nov 11, 10:30", currentYearRow)
        assertEquals("Tue, Nov 11 2025, 14:20", lastYearRow)
    }

    @Test
    fun `verify SMS parser preserves prior year dates across 11-Nov-25 and variant date formats`() {
        val zone = ZoneId.systemDefault()
        val fallback2026 = LocalDate.of(2026, 11, 16).atTime(12, 0).atZone(zone).toInstant().toEpochMilli()

        val formats = listOf(
            "Dear Customer, acct XXX101 has been debited for Rs.26.00 on 11-Nov-25 towards linked METRO TRANSIT. UPI Ref no 910000000011 PANIPATH URBAN CO-OP BANK",
            "Dear Customer, acct XXX101 has been debited for Rs.26.00 on 11-Nov'25 towards linked METRO TRANSIT. UPI Ref no 910000000012 PANIPATH URBAN CO-OP BANK",
            "Dear Customer, acct XXX101 has been debited for Rs.26.00 dated 11/11/25 towards linked METRO TRANSIT. UPI Ref no 910000000013 PANIPATH URBAN CO-OP BANK",
            "Dear Customer, acct XXX101 has been debited for Rs.26.00 on Nov 11, 2025 towards linked METRO TRANSIT. UPI Ref no 910000000014 PANIPATH URBAN CO-OP BANK",
            "Dear Customer, acct XXX101 has been debited for Rs.26.00 on 2025-11-11 towards linked METRO TRANSIT. UPI Ref no 910000000015 PANIPATH URBAN CO-OP BANK"
        )

        formats.forEach { body ->
            val parsed = SmsParserEngine.parseSms("AX-PUCBNK-S", body, fallback2026)
            assertNotNull("Expected SMS to parse: $body", parsed)
            val parsedDate = CurrencyAndDateFormatter.toLocalDate(parsed!!.timestamp)
            assertEquals("Expected exact 2025-11-11 date for: $body", LocalDate.of(2025, 11, 11), parsedDate)
        }
    }
}
