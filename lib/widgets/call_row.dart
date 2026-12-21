import 'package:call_log/call_log.dart';
import 'package:flutter/widgets.dart';
import 'package:lucide_icons_flutter/lucide_icons.dart';

import '../models/call_list_item.dart';
import '../theme/redirecto_theme.dart';
import '../utils/formatters.dart';

class CallRow extends StatefulWidget {
  const CallRow({
    super.key,
    required this.item,
    required this.use24HourFormat,
    required this.onTap,
  });

  final CallRowItem item;
  final bool use24HourFormat;
  final VoidCallback onTap;

  @override
  State<CallRow> createState() => _CallRowState();
}

class _CallRowState extends State<CallRow> {
  bool _pressed = false;

  void _setPressed(bool value) {
    if (_pressed == value) return;
    setState(() => _pressed = value);
  }

  @override
  Widget build(BuildContext context) {
    final item = widget.item;
    final meta = _callTypeMeta(item.callType);
    final timeText = Formatters.timeOfDay(
      item.callTime,
      use24HourFormat: widget.use24HourFormat,
    );

    final bgColor = _pressed
        ? (item.canMessage
              ? RedirectoColors.primarySoft
              : RedirectoColors.muted)
        : RedirectoColors.background;

    return GestureDetector(
      behavior: HitTestBehavior.opaque,
      onTap: widget.onTap,
      onTapDown: (_) => _setPressed(true),
      onTapUp: (_) => _setPressed(false),
      onTapCancel: () => _setPressed(false),
      child: DecoratedBox(
        decoration: BoxDecoration(
          color: bgColor,
          border: item.isLastInSection
              ? null
              : const Border(
                  bottom: BorderSide(color: RedirectoColors.border, width: 1),
                ),
        ),
        child: Padding(
          padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 13),
          child: Row(
            crossAxisAlignment: CrossAxisAlignment.center,
            children: [
              // Call type icon badge
              Container(
                width: 38,
                height: 38,
                decoration: BoxDecoration(
                  color: meta.backgroundColor,
                  borderRadius: BorderRadius.circular(10),
                  border: Border.all(
                    color: meta.iconColor.withValues(alpha: 0.16),
                    width: 1,
                  ),
                ),
                alignment: Alignment.center,
                child: Icon(meta.icon, size: 18, color: meta.iconColor),
              ),
              const SizedBox(width: 12),

              // Main details: name (or number), number, type + duration
              Expanded(
                child: Column(
                  mainAxisSize: MainAxisSize.min,
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text(
                      item.displayTitle,
                      maxLines: 1,
                      overflow: TextOverflow.ellipsis,
                      style: TextStyle(
                        fontSize: 15,
                        height: 1.3,
                        fontWeight: FontWeight.w600,
                        letterSpacing: -0.15,
                        color: item.canMessage
                            ? RedirectoColors.foreground
                            : RedirectoColors.mutedForeground,
                      ),
                    ),
                    if (item.hasContactName) ...[
                      const SizedBox(height: 2),
                      Text(
                        item.displayNumber,
                        maxLines: 1,
                        overflow: TextOverflow.ellipsis,
                        style: const TextStyle(
                          fontSize: 13,
                          height: 1.3,
                          color: RedirectoColors.mutedForeground,
                          fontFeatures: [FontFeature.tabularFigures()],
                        ),
                      ),
                    ],
                    const SizedBox(height: 4),
                    Row(
                      mainAxisSize: MainAxisSize.min,
                      children: [
                        Text(
                          meta.label,
                          style: TextStyle(
                            fontSize: 12,
                            height: 1.2,
                            fontWeight: FontWeight.w500,
                            color: meta.iconColor,
                          ),
                        ),
                        const Padding(
                          padding: EdgeInsets.symmetric(horizontal: 6),
                          child: Text(
                            '·',
                            style: TextStyle(
                              fontSize: 12,
                              color: RedirectoColors.subtleForeground,
                            ),
                          ),
                        ),
                        Text(
                          item.durationLabel,
                          style: const TextStyle(
                            fontSize: 12,
                            height: 1.2,
                            color: RedirectoColors.mutedForeground,
                            fontFeatures: [FontFeature.tabularFigures()],
                          ),
                        ),
                      ],
                    ),
                  ],
                ),
              ),
              const SizedBox(width: 12),

              // Time + subtle message icon affordance
              Column(
                mainAxisSize: MainAxisSize.min,
                crossAxisAlignment: CrossAxisAlignment.end,
                children: [
                  Text(
                    timeText,
                    style: const TextStyle(
                      fontSize: 12,
                      height: 1.2,
                      fontWeight: FontWeight.w500,
                      color: RedirectoColors.mutedForeground,
                      fontFeatures: [FontFeature.tabularFigures()],
                    ),
                  ),
                  const SizedBox(height: 8),
                  if (item.canMessage)
                    Container(
                      padding: const EdgeInsets.all(6),
                      decoration: BoxDecoration(
                        color: RedirectoColors.primarySoft,
                        borderRadius: BorderRadius.circular(8),
                        border: Border.all(
                          color: RedirectoColors.primaryBorder,
                          width: 1,
                        ),
                      ),
                      child: const Icon(
                        LucideIcons.messageCircle,
                        size: 15,
                        color: RedirectoColors.primary,
                      ),
                    )
                  else
                    const Padding(
                      padding: EdgeInsets.all(6),
                      child: Icon(
                        LucideIcons.phoneOff,
                        size: 15,
                        color: RedirectoColors.subtleForeground,
                      ),
                    ),
                ],
              ),
            ],
          ),
        ),
      ),
    );
  }
}

class _CallTypeMeta {
  const _CallTypeMeta({
    required this.label,
    required this.icon,
    required this.iconColor,
    required this.backgroundColor,
  });

  final String label;
  final IconData icon;
  final Color iconColor;
  final Color backgroundColor;
}

_CallTypeMeta _callTypeMeta(CallType type) {
  switch (type) {
    case CallType.incoming:
      return const _CallTypeMeta(
        label: 'Incoming',
        icon: LucideIcons.phoneIncoming,
        iconColor: RedirectoColors.incoming,
        backgroundColor: RedirectoColors.incomingSoft,
      );
    case CallType.outgoing:
      return const _CallTypeMeta(
        label: 'Outgoing',
        icon: LucideIcons.phoneOutgoing,
        iconColor: RedirectoColors.outgoing,
        backgroundColor: RedirectoColors.outgoingSoft,
      );
    case CallType.missed:
      return const _CallTypeMeta(
        label: 'Missed',
        icon: LucideIcons.phoneMissed,
        iconColor: RedirectoColors.missed,
        backgroundColor: RedirectoColors.missedSoft,
      );
    case CallType.rejected:
      return const _CallTypeMeta(
        label: 'Rejected',
        icon: LucideIcons.phoneOff,
        iconColor: RedirectoColors.rejected,
        backgroundColor: RedirectoColors.rejectedSoft,
      );
    case CallType.blocked:
      return const _CallTypeMeta(
        label: 'Blocked',
        icon: LucideIcons.phoneOff,
        iconColor: RedirectoColors.rejected,
        backgroundColor: RedirectoColors.rejectedSoft,
      );
    case CallType.voiceMail:
      return const _CallTypeMeta(
        label: 'Voicemail',
        icon: LucideIcons.voicemail,
        iconColor: RedirectoColors.mutedForeground,
        backgroundColor: RedirectoColors.unknownSoft,
      );
    case CallType.answeredExternally:
      return const _CallTypeMeta(
        label: 'Answered elsewhere',
        icon: LucideIcons.phone,
        iconColor: RedirectoColors.mutedForeground,
        backgroundColor: RedirectoColors.unknownSoft,
      );
    case CallType.unknown:
    default:
      return const _CallTypeMeta(
        label: 'Unknown',
        icon: LucideIcons.phone,
        iconColor: RedirectoColors.mutedForeground,
        backgroundColor: RedirectoColors.unknownSoft,
      );
  }
}
