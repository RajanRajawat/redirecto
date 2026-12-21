/// Zero-dependency date, time, and call duration formatting helpers.
///
/// Avoids pulling in heavy localization packages so the app stays small and offline.
abstract final class Formatters {
  static const List<String> _monthsShort = [
    'Jan',
    'Feb',
    'Mar',
    'Apr',
    'May',
    'Jun',
    'Jul',
    'Aug',
    'Sep',
    'Oct',
    'Nov',
    'Dec',
  ];

  /// Returns `"Today"`, `"Yesterday"`, or a full date like `"18 Dec 2026"`.
  static String dateHeader(DateTime callDate, DateTime now) {
    final callDay = DateTime(callDate.year, callDate.month, callDate.day);
    final today = DateTime(now.year, now.month, now.day);
    final diffDays = today.difference(callDay).inDays;

    if (diffDays == 0) return 'Today';
    if (diffDays == 1) return 'Yesterday';

    final month = _monthsShort[callDate.month - 1];
    return '${callDate.day} $month ${callDate.year}';
  }

  /// Formats a local [DateTime] into a readable clock time (`6:05 PM` or `18:05`).
  static String timeOfDay(DateTime dateTime, {required bool use24HourFormat}) {
    final minute = dateTime.minute.toString().padLeft(2, '0');
    if (use24HourFormat) {
      final hour = dateTime.hour.toString().padLeft(2, '0');
      return '$hour:$minute';
    }

    final hour24 = dateTime.hour;
    final period = hour24 >= 12 ? 'PM' : 'AM';
    final hour12 = hour24 % 12 == 0 ? 12 : hour24 % 12;
    return '$hour12:$minute $period';
  }

  /// Formats a duration in seconds (e.g. `0s`, `42s`, `3m 12s`, `1h 04m`).
  static String duration(int? seconds) {
    final total = (seconds ?? 0).clamp(0, 864000);
    if (total == 0) return '0s';

    final hours = total ~/ 3600;
    final minutes = (total % 3600) ~/ 60;
    final secs = total % 60;

    if (hours > 0) {
      if (minutes == 0) return '${hours}h';
      return '${hours}h ${minutes.toString().padLeft(2, '0')}m';
    }
    if (minutes > 0) {
      if (secs == 0) return '${minutes}m';
      return '${minutes}m ${secs.toString().padLeft(2, '0')}s';
    }
    return '${secs}s';
  }

  /// Returns a stable local-calendar day key used to group calls without allocations.
  static int dayKey(DateTime dateTime) {
    return dateTime.year * 10000 + dateTime.month * 100 + dateTime.day;
  }
}
