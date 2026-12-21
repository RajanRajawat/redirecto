import 'package:flutter_test/flutter_test.dart';
import 'package:redirecto/utils/formatters.dart';
import 'package:redirecto/utils/phone_formatter.dart';

void main() {
  group('PhoneFormatter.normalizeForWhatsApp', () {
    test('assumes +91 for local 10-digit numbers', () {
      expect(PhoneFormatter.normalizeForWhatsApp('9876543210'), '919876543210');
      expect(
        PhoneFormatter.normalizeForWhatsApp('98765 43210'),
        '919876543210',
      );
      expect(
        PhoneFormatter.normalizeForWhatsApp('98765-43210'),
        '919876543210',
      );
    });

    test('handles leading trunk zero', () {
      expect(
        PhoneFormatter.normalizeForWhatsApp('098765 43210'),
        '919876543210',
      );
      expect(
        PhoneFormatter.normalizeForWhatsApp('022-2654-3210'),
        '912226543210',
      );
    });

    test('does not double-prefix numbers already containing 91', () {
      expect(
        PhoneFormatter.normalizeForWhatsApp('+91 98765 43210'),
        '919876543210',
      );
      expect(
        PhoneFormatter.normalizeForWhatsApp('919876543210'),
        '919876543210',
      );
      expect(
        PhoneFormatter.normalizeForWhatsApp('+91 09876543210'),
        '919876543210',
      );
      expect(
        PhoneFormatter.normalizeForWhatsApp('9109876543210'),
        '919876543210',
      );
    });

    test('leaves other countries intact', () {
      expect(
        PhoneFormatter.normalizeForWhatsApp('+1 (415) 555-0199'),
        '14155550199',
      );
      expect(
        PhoneFormatter.normalizeForWhatsApp('+44 20 7946 0958'),
        '442079460958',
      );
      expect(
        PhoneFormatter.normalizeForWhatsApp('0044 20 7946 0958'),
        '442079460958',
      );
      expect(
        PhoneFormatter.normalizeForWhatsApp('14155550199'),
        '14155550199',
      );
    });

    test('returns null for private, unknown, short, or non-dialable inputs', () {
      expect(PhoneFormatter.normalizeForWhatsApp(null), isNull);
      expect(PhoneFormatter.normalizeForWhatsApp(''), isNull);
      expect(PhoneFormatter.normalizeForWhatsApp('   '), isNull);
      expect(PhoneFormatter.normalizeForWhatsApp('-1'), isNull);
      expect(PhoneFormatter.normalizeForWhatsApp('-2'), isNull);
      expect(PhoneFormatter.normalizeForWhatsApp('Private number'), isNull);
      expect(PhoneFormatter.normalizeForWhatsApp('Unknown'), isNull);
      expect(PhoneFormatter.normalizeForWhatsApp('Restricted'), isNull);
      expect(PhoneFormatter.normalizeForWhatsApp('*#06#'), isNull);
      expect(PhoneFormatter.normalizeForWhatsApp('112'), isNull);
    });
  });

  group('Formatters', () {
    test('formats date headers accurately', () {
      final now = DateTime(2026, 12, 21, 18, 0);
      expect(Formatters.dateHeader(DateTime(2026, 12, 21, 9, 0), now), 'Today');
      expect(
        Formatters.dateHeader(DateTime(2026, 12, 20, 23, 59), now),
        'Yesterday',
      );
      expect(
        Formatters.dateHeader(DateTime(2026, 12, 18, 10, 30), now),
        '18 Dec 2026',
      );
    });

    test('formats durations cleanly', () {
      expect(Formatters.duration(0), '0s');
      expect(Formatters.duration(null), '0s');
      expect(Formatters.duration(42), '42s');
      expect(Formatters.duration(60), '1m');
      expect(Formatters.duration(192), '3m 12s');
      expect(Formatters.duration(3600), '1h');
      expect(Formatters.duration(3840), '1h 04m');
    });
  });
}
