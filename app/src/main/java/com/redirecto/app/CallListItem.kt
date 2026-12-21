package com.redirecto.app

enum class RedirectoCallType {
    INCOMING,
    OUTGOING,
    MISSED,
    REJECTED,
    BLOCKED,
    VOICEMAIL,
    ANSWERED_EXTERNALLY,
    UNKNOWN,
}

/**
 * Flat list model passed directly to [CallHistoryAdapter] so long call histories
 * scroll smoothly without nested lists or per-frame grouping work.
 */
sealed interface CallListItem

data class DateHeaderItem(
    val label: String,
    val dayKey: Int,
) : CallListItem

data class CallRowItem(
    val displayTitle: String,
    val displayNumber: String,
    val hasContactName: Boolean,
    val callTimeMillis: Long,
    val callType: RedirectoCallType,
    val durationLabel: String,
    /** Normalized digits-only international number, or null for private/unknown callers. */
    val whatsAppPhone: String?,
    /** Used to omit the trailing divider cleanly before the next date header. */
    val isLastInSection: Boolean,
) : CallListItem {
    val canMessage: Boolean get() = whatsAppPhone != null
}
