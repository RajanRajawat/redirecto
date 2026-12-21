package com.redirecto.app

import android.content.Context
import android.os.Build
import android.provider.CallLog

object CallLogRepository {
    private data class RawCall(
        val name: String,
        val number: String,
        val formattedNumber: String,
        val timestamp: Long,
        val type: Int,
        val durationSeconds: Long,
    )

    /**
     * Reads call history from the device, sorts newest-first, and flattens it into
     * date headers + rows once per load so RecyclerView scrolls smoothly.
     *
     * Call this from a background thread.
     */
    fun loadFlatItems(context: Context): List<CallListItem> {
        val rawCalls = mutableListOf<RawCall>()

        val projection = arrayOf(
            CallLog.Calls.CACHED_NAME,
            CallLog.Calls.NUMBER,
            CallLog.Calls.CACHED_FORMATTED_NUMBER,
            CallLog.Calls.DATE,
            CallLog.Calls.TYPE,
            CallLog.Calls.DURATION,
        )

        context.contentResolver.query(
            CallLog.Calls.CONTENT_URI,
            projection,
            null,
            null,
            "${CallLog.Calls.DATE} DESC",
        )?.use { cursor ->
            val nameIdx = cursor.getColumnIndex(CallLog.Calls.CACHED_NAME)
            val numberIdx = cursor.getColumnIndex(CallLog.Calls.NUMBER)
            val formattedIdx = cursor.getColumnIndex(CallLog.Calls.CACHED_FORMATTED_NUMBER)
            val dateIdx = cursor.getColumnIndex(CallLog.Calls.DATE)
            val typeIdx = cursor.getColumnIndex(CallLog.Calls.TYPE)
            val durationIdx = cursor.getColumnIndex(CallLog.Calls.DURATION)

            while (cursor.moveToNext()) {
                val name = if (nameIdx >= 0) cursor.getString(nameIdx).orEmpty().trim() else ""
                val number = if (numberIdx >= 0) cursor.getString(numberIdx).orEmpty().trim() else ""
                val formatted = if (formattedIdx >= 0) cursor.getString(formattedIdx).orEmpty().trim() else ""
                val timestamp = if (dateIdx >= 0) cursor.getLong(dateIdx) else 0L
                val type = if (typeIdx >= 0) cursor.getInt(typeIdx) else 0
                val duration = if (durationIdx >= 0) cursor.getLong(durationIdx) else 0L

                rawCalls.add(
                    RawCall(
                        name = name,
                        number = number,
                        formattedNumber = formatted,
                        timestamp = timestamp,
                        type = type,
                        durationSeconds = duration,
                    ),
                )
            }
        }

        if (rawCalls.isEmpty()) return emptyList()

        rawCalls.sortByDescending { it.timestamp }

        val nowMillis = System.currentTimeMillis()
        val items = ArrayList<CallListItem>(rawCalls.size + 16)
        var currentDayKey: Int? = null

        for (i in rawCalls.indices) {
            val call = rawCalls[i]
            val dayKey = Formatters.dayKey(call.timestamp)

            if (dayKey != currentDayKey) {
                currentDayKey = dayKey
                items.add(
                    DateHeaderItem(
                        label = Formatters.dateHeader(call.timestamp, nowMillis),
                        dayKey = dayKey,
                    ),
                )
            }

            val nextDayKey = if (i + 1 < rawCalls.size) {
                Formatters.dayKey(rawCalls[i + 1].timestamp)
            } else {
                null
            }

            val normalized = PhoneFormatter.normalizeForWhatsApp(call.number)
            val isPrivate = normalized == null
            val fallbackLabel = PhoneFormatter.fallbackLabelForNumber(call.number)
            val displayNumber = when {
                call.formattedNumber.isNotEmpty() -> call.formattedNumber
                call.number.isNotEmpty() -> call.number
                else -> fallbackLabel
            }

            val hasContactName = call.name.isNotEmpty()
            val displayTitle = when {
                hasContactName -> call.name
                isPrivate -> fallbackLabel
                else -> displayNumber
            }

            items.add(
                CallRowItem(
                    displayTitle = displayTitle,
                    displayNumber = if (isPrivate && call.number.isEmpty()) fallbackLabel else displayNumber,
                    hasContactName = hasContactName,
                    callTimeMillis = call.timestamp,
                    callType = mapCallType(call.type),
                    durationLabel = Formatters.duration(call.durationSeconds),
                    whatsAppPhone = normalized,
                    isLastInSection = nextDayKey != dayKey,
                ),
            )
        }

        return items
    }

    private fun mapCallType(androidType: Int): RedirectoCallType {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N_MR1 &&
            androidType == CallLog.Calls.ANSWERED_EXTERNALLY_TYPE
        ) {
            return RedirectoCallType.ANSWERED_EXTERNALLY
        }

        return when (androidType) {
            CallLog.Calls.INCOMING_TYPE -> RedirectoCallType.INCOMING
            CallLog.Calls.OUTGOING_TYPE -> RedirectoCallType.OUTGOING
            CallLog.Calls.MISSED_TYPE -> RedirectoCallType.MISSED
            CallLog.Calls.REJECTED_TYPE -> RedirectoCallType.REJECTED
            CallLog.Calls.BLOCKED_TYPE -> RedirectoCallType.BLOCKED
            CallLog.Calls.VOICEMAIL_TYPE -> RedirectoCallType.VOICEMAIL
            else -> RedirectoCallType.UNKNOWN
        }
    }
}
