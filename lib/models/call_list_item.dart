import 'package:call_log/call_log.dart';

/// Flat list model passed directly to `ListView.builder` so long call histories
/// scroll smoothly without nested `ListView`s or per-frame grouping work.
sealed class CallListItem {
  const CallListItem();
}

final class DateHeaderItem extends CallListItem {
  const DateHeaderItem({required this.label, required this.dayKey});

  final String label;
  final int dayKey;
}

final class CallRowItem extends CallListItem {
  const CallRowItem({
    required this.displayTitle,
    required this.displayNumber,
    required this.hasContactName,
    required this.callTime,
    required this.callType,
    required this.durationLabel,
    required this.whatsAppPhone,
    required this.isLastInSection,
  });

  final String displayTitle;
  final String displayNumber;
  final bool hasContactName;
  final DateTime callTime;
  final CallType callType;
  final String durationLabel;

  /// Normalized digits-only international number, or `null` for private/unknown callers.
  final String? whatsAppPhone;

  /// Used to omit the trailing divider cleanly before the next date header.
  final bool isLastInSection;

  bool get canMessage => whatsAppPhone != null;
}
