package com.redirecto.app

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView

class CallHistoryAdapter(
    private val use24HourFormat: Boolean,
    private val onCallClick: (CallRowItem, View) -> Unit,
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    private var items: List<CallListItem> = emptyList()

    fun submitList(newItems: List<CallListItem>) {
        items = newItems
        notifyDataSetChanged()
    }

    override fun getItemCount(): Int = items.size

    override fun getItemViewType(position: Int): Int {
        return when (items[position]) {
            is DateHeaderItem -> VIEW_TYPE_HEADER
            is CallRowItem -> VIEW_TYPE_CALL
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return when (viewType) {
            VIEW_TYPE_HEADER -> {
                val view = inflater.inflate(R.layout.item_date_header, parent, false)
                DateHeaderViewHolder(view)
            }

            else -> {
                val view = inflater.inflate(R.layout.item_call_row, parent, false)
                CallRowViewHolder(view)
            }
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val item = items[position]) {
            is DateHeaderItem -> (holder as DateHeaderViewHolder).bind(item)
            is CallRowItem -> (holder as CallRowViewHolder).bind(item, use24HourFormat, onCallClick)
        }
    }

    private class DateHeaderViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val labelText: TextView = itemView.findViewById(R.id.dateHeaderText)

        fun bind(item: DateHeaderItem) {
            labelText.text = item.label
        }
    }

    private class CallRowViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val root: View = itemView.findViewById(R.id.callRowRoot)
        private val badge: FrameLayout = itemView.findViewById(R.id.callTypeBadge)
        private val typeIcon: ImageView = itemView.findViewById(R.id.callTypeIcon)
        private val titleText: TextView = itemView.findViewById(R.id.callTitle)
        private val numberText: TextView = itemView.findViewById(R.id.callNumber)
        private val typeLabelText: TextView = itemView.findViewById(R.id.callTypeLabel)
        private val durationText: TextView = itemView.findViewById(R.id.callDuration)
        private val timeText: TextView = itemView.findViewById(R.id.callTime)
        private val messageBadge: FrameLayout = itemView.findViewById(R.id.messageActionBadge)
        private val messageIcon: ImageView = itemView.findViewById(R.id.messageActionIcon)
        private val divider: View = itemView.findViewById(R.id.rowDivider)

        fun bind(
            item: CallRowItem,
            use24HourFormat: Boolean,
            onCallClick: (CallRowItem, View) -> Unit,
        ) {
            val ctx = itemView.context
            val meta = callTypeMeta(ctx, item.callType)

            root.setBackgroundResource(
                if (item.canMessage) R.drawable.bg_row_messageable else R.drawable.bg_row_disabled,
            )
            root.setOnClickListener { onCallClick(item, messageBadge) }

            val density = ctx.resources.displayMetrics.density
            val borderColor = Color.argb(
                41,
                Color.red(meta.iconColor),
                Color.green(meta.iconColor),
                Color.blue(meta.iconColor),
            )
            badge.background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 10f * density
                setColor(meta.backgroundColor)
                setStroke((1f * density).toInt().coerceAtLeast(1), borderColor)
            }

            typeIcon.setImageResource(meta.iconRes)
            typeIcon.imageTintList = ColorStateList.valueOf(meta.iconColor)

            titleText.text = item.displayTitle
            titleText.setTextColor(
                ContextCompat.getColor(
                    ctx,
                    if (item.canMessage) R.color.foreground else R.color.muted_foreground,
                ),
            )

            if (item.hasContactName) {
                numberText.visibility = View.VISIBLE
                numberText.text = item.displayNumber
            } else {
                numberText.visibility = View.GONE
            }

            typeLabelText.text = meta.label
            typeLabelText.setTextColor(meta.iconColor)

            durationText.text = item.durationLabel
            timeText.text = Formatters.timeOfDay(item.callTimeMillis, use24HourFormat)

            if (item.canMessage) {
                messageBadge.setBackgroundResource(R.drawable.bg_message_badge)
                messageIcon.setImageResource(R.drawable.ic_message_circle)
                messageIcon.imageTintList = ColorStateList.valueOf(
                    ContextCompat.getColor(ctx, R.color.primary),
                )
            } else {
                messageBadge.background = null
                messageIcon.setImageResource(R.drawable.ic_phone_off)
                messageIcon.imageTintList = ColorStateList.valueOf(
                    ContextCompat.getColor(ctx, R.color.subtle_foreground),
                )
            }

            divider.visibility = if (item.isLastInSection) View.GONE else View.VISIBLE
        }
    }

    private data class CallTypeMeta(
        val label: String,
        val iconRes: Int,
        val iconColor: Int,
        val backgroundColor: Int,
    )

    companion object {
        private const val VIEW_TYPE_HEADER = 0
        private const val VIEW_TYPE_CALL = 1

        private fun callTypeMeta(context: Context, type: RedirectoCallType): CallTypeMeta {
            return when (type) {
                RedirectoCallType.INCOMING -> CallTypeMeta(
                    label = "Incoming",
                    iconRes = R.drawable.ic_phone_incoming,
                    iconColor = ContextCompat.getColor(context, R.color.incoming),
                    backgroundColor = ContextCompat.getColor(context, R.color.incoming_soft),
                )

                RedirectoCallType.OUTGOING -> CallTypeMeta(
                    label = "Outgoing",
                    iconRes = R.drawable.ic_phone_outgoing,
                    iconColor = ContextCompat.getColor(context, R.color.outgoing),
                    backgroundColor = ContextCompat.getColor(context, R.color.outgoing_soft),
                )

                RedirectoCallType.MISSED -> CallTypeMeta(
                    label = "Missed",
                    iconRes = R.drawable.ic_phone_missed,
                    iconColor = ContextCompat.getColor(context, R.color.missed),
                    backgroundColor = ContextCompat.getColor(context, R.color.missed_soft),
                )

                RedirectoCallType.REJECTED -> CallTypeMeta(
                    label = "Rejected",
                    iconRes = R.drawable.ic_phone_off,
                    iconColor = ContextCompat.getColor(context, R.color.rejected),
                    backgroundColor = ContextCompat.getColor(context, R.color.rejected_soft),
                )

                RedirectoCallType.BLOCKED -> CallTypeMeta(
                    label = "Blocked",
                    iconRes = R.drawable.ic_phone_off,
                    iconColor = ContextCompat.getColor(context, R.color.rejected),
                    backgroundColor = ContextCompat.getColor(context, R.color.rejected_soft),
                )

                RedirectoCallType.VOICEMAIL -> CallTypeMeta(
                    label = "Voicemail",
                    iconRes = R.drawable.ic_voicemail,
                    iconColor = ContextCompat.getColor(context, R.color.muted_foreground),
                    backgroundColor = ContextCompat.getColor(context, R.color.unknown_soft),
                )

                RedirectoCallType.ANSWERED_EXTERNALLY -> CallTypeMeta(
                    label = "Answered elsewhere",
                    iconRes = R.drawable.ic_phone,
                    iconColor = ContextCompat.getColor(context, R.color.muted_foreground),
                    backgroundColor = ContextCompat.getColor(context, R.color.unknown_soft),
                )

                RedirectoCallType.UNKNOWN -> CallTypeMeta(
                    label = "Unknown",
                    iconRes = R.drawable.ic_phone,
                    iconColor = ContextCompat.getColor(context, R.color.muted_foreground),
                    backgroundColor = ContextCompat.getColor(context, R.color.unknown_soft),
                )
            }
        }
    }
}
