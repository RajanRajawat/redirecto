/// Phone number normalization for WhatsApp chat links.
///
/// Converts numbers to digits-only international format (no `+` prefix), as
/// expected by `https://api.whatsapp.com/send?phone=<digits>`:
/// - Strips spaces, dashes, parentheses, dots, and Unicode formatting marks.
/// - Returns `null` for private, unknown, blocked, short, or non-dialable inputs.
/// - Preserves international numbers starting with `+` or `00` (other countries intact).
/// - Leaves numbers that already start with `91` + 10 digits intact.
/// - Strips a leading trunk `0` and prefixes `91` for local 10-digit numbers.
abstract final class PhoneFormatter {
  static final RegExp _bidiAndInvisible = RegExp(
    r'[\u200B-\u200F\u202A-\u202E\u2066-\u2069\uFEFF]',
  );
  static final RegExp _separators = RegExp(r'[\s\-\u2010-\u2015()./]');
  static final RegExp _digitsOnly = RegExp(r'^[0-9]+$');

  static const Set<String> _nonDialableTokens = {
    'private',
    'privatenumber',
    'unknown',
    'unknownnumber',
    'blocked',
    'restricted',
    'withheld',
    'anonymous',
    'payphone',
    'unavailable',
    'null',
    '-1',
    '-2',
    '-3',
    '-4',
  };

  /// Normalizes [rawNumber] into digits-only international format (`7..15` digits),
  /// or returns `null` if the number cannot be messaged on WhatsApp.
  static String? normalizeForWhatsApp(String? rawNumber) {
    if (rawNumber == null) return null;

    final cleaned = rawNumber.replaceAll(_bidiAndInvisible, '').trim();
    if (cleaned.isEmpty) return null;

    final compactLower = cleaned.toLowerCase().replaceAll(_separators, '');
    if (compactLower.isEmpty || _nonDialableTokens.contains(compactLower)) {
      return null;
    }

    // Reject USSD/service codes or strings with letters.
    if (cleaned.contains('*') || cleaned.contains('#')) return null;

    final hasPlusPrefix = cleaned.startsWith('+');
    final stripped = (hasPlusPrefix ? cleaned.substring(1) : cleaned)
        .replaceAll(_separators, '');

    if (!_digitsOnly.hasMatch(stripped)) return null;

    String normalized;
    if (hasPlusPrefix) {
      // Explicit international number: keep country code intact.
      // Handle rare "+91 09876543210" trunk-zero formatting cleanly.
      if (stripped.startsWith('910') && stripped.length == 13) {
        normalized = '91${stripped.substring(3)}';
      } else {
        normalized = stripped;
      }
    } else if (stripped.startsWith('00')) {
      // International dialing prefix "00": strip "00" and keep country code intact.
      final international = stripped.substring(2);
      if (international.isEmpty) return null;
      if (international.startsWith('910') && international.length == 13) {
        normalized = '91${international.substring(3)}';
      } else {
        normalized = international;
      }
    } else if (stripped.startsWith('91') && stripped.length == 12) {
      // Already contains India's country code.
      normalized = stripped;
    } else if (stripped.startsWith('910') && stripped.length == 13) {
      // India country code followed by a redundant trunk zero.
      normalized = '91${stripped.substring(3)}';
    } else if (stripped.startsWith('0')) {
      // Local number with leading trunk zero (e.g. 098765 43210, 022-2654-3210).
      final withoutZero = stripped.replaceFirst(RegExp(r'^0+'), '');
      if (withoutZero.isEmpty) return null;
      normalized = withoutZero.length == 10 ? '91$withoutZero' : withoutZero;
    } else if (stripped.length == 10) {
      // Local 10-digit number: assume India (+91).
      normalized = '91$stripped';
    } else {
      // Leave other lengths (e.g. 11–15 digit international numbers stored without "+") intact.
      normalized = stripped;
    }

    if (normalized.length < 7 || normalized.length > 15) return null;
    if (normalized.startsWith('0')) return null;

    return normalized;
  }

  /// Returns `true` when [rawNumber] appears to be a private, unknown, or withheld caller.
  static bool isPrivateOrUnknown(String? rawNumber) {
    return normalizeForWhatsApp(rawNumber) == null;
  }
}
