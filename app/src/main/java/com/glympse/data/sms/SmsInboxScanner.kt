package com.glympse.data.sms

import android.content.Context
import android.net.Uri
import android.provider.Telephony
import com.glympse.data.repository.BatchIngestSummary
import com.glympse.data.repository.ExpenseRepository
import com.glympse.data.repository.IngestOutcome
import com.glympse.domain.parser.SmsParserEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class SmsInboxScanner(
    private val context: Context,
    private val repository: ExpenseRepository
) {
    /**
     * Scans `content://sms/inbox` for historical messages within [windowDays] (or null for All Time),
     * running each message through the 3-Stage TRAI DLT pipeline and deduplicating into Room.
     */
    suspend fun scanInbox(
        windowDays: Int? = null,
        triggerNotifications: Boolean = false,
        onProgress: (BatchIngestSummary) -> Unit = {}
    ): BatchIngestSummary = withContext(Dispatchers.IO) {
        val inboxUri: Uri = Telephony.Sms.Inbox.CONTENT_URI
        val projection = arrayOf(
            Telephony.Sms._ID,
            Telephony.Sms.ADDRESS,
            Telephony.Sms.BODY,
            Telephony.Sms.DATE
        )

        val minTimestamp = windowDays?.let { days ->
            System.currentTimeMillis() - (days.toLong() * 24L * 3600L * 1000L)
        }
        val selection = if (minTimestamp != null) "${Telephony.Sms.DATE} >= ?" else null
        val selectionArgs = if (minTimestamp != null) arrayOf(minTimestamp.toString()) else null

        val rules = repository.getRulesMap()
        var scanned = 0
        var dltMatched = 0
        var inserted = 0
        var merged = 0
        var selfTransfers = 0
        var rejected = 0

        runCatching {
            // Sort ASC by DATE so chronological balance updates and self-transfer pairs resolve naturally
            context.contentResolver.query(
                inboxUri,
                projection,
                selection,
                selectionArgs,
                "${Telephony.Sms.DATE} ASC"
            )?.use { cursor ->
                val addressIdx = cursor.getColumnIndexOrThrow(Telephony.Sms.ADDRESS)
                val bodyIdx = cursor.getColumnIndexOrThrow(Telephony.Sms.BODY)
                val dateIdx = cursor.getColumnIndexOrThrow(Telephony.Sms.DATE)

                while (cursor.moveToNext()) {
                    scanned++
                    val sender = cursor.getString(addressIdx).orEmpty()
                    val body = cursor.getString(bodyIdx).orEmpty()
                    val timestamp = cursor.getLong(dateIdx)

                    val inspection = SmsParserEngine.inspectPipeline(
                        senderAddress = sender,
                        body = body,
                        timestamp = timestamp,
                        customRules = rules
                    )
                    if (inspection.stage1Passed) {
                        dltMatched++
                    }

                    val parsed = inspection.stage3Transaction
                    if (parsed == null) {
                        rejected++
                    } else if (minTimestamp != null && parsed.timestamp < minTimestamp && timestamp < minTimestamp) {
                        // Only skip if both the SMS arrival timestamp and parsed body date are older than the requested window
                        continue
                    } else {
                        when (repository.ingestParsedTransaction(parsed, triggerNotifications = triggerNotifications)) {
                            IngestOutcome.INSERTED -> inserted++
                            IngestOutcome.MERGED_DUPLICATE -> merged++
                            IngestOutcome.LINKED_SELF_TRANSFER -> {
                                inserted++
                                selfTransfers++
                            }
                            IngestOutcome.REJECTED -> rejected++
                        }
                    }

                    if (scanned % 10 == 0 || !cursor.isLast) {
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
                }
            }
        }

        val finalSummary = BatchIngestSummary(
            totalScanned = scanned,
            dltMatched = dltMatched,
            insertedCount = inserted,
            mergedDuplicatesCount = merged,
            selfTransfersLinkedCount = selfTransfers,
            rejectedCount = rejected
        )
        onProgress(finalSummary)
        finalSummary
    }
}
