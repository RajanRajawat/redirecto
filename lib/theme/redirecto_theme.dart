import 'package:flutter/widgets.dart';
import 'package:shad/shad.dart';

/// Brand and surface colors derived from `logos/logo.png`.
///
/// The app intentionally stays strictly in light mode regardless of device theme.
abstract final class RedirectoColors {
  /// Vibrant purple sampled from the arrow inside the logo's speech bubble.
  static const Color primary = Color(0xFF71319F);
  static const Color primaryPressed = Color(0xFF5D2684);
  static const Color primaryForeground = Color(0xFFFFFFFF);
  static const Color primarySoft = Color(0xFFF5EFFA);
  static const Color primaryBorder = Color(0xFFE1CEF0);

  /// Clean light shadcn/ui neutral palette (zinc).
  static const Color background = Color(0xFFFFFFFF);
  static const Color surface = Color(0xFFFAFAFA);
  static const Color muted = Color(0xFFF4F4F5);
  static const Color border = Color(0xFFE4E4E7);
  static const Color foreground = Color(0xFF09090B);
  static const Color mutedForeground = Color(0xFF71717A);
  static const Color subtleForeground = Color(0xFFA1A1AA);

  /// Semantic call-type indicator colors.
  static const Color incoming = Color(0xFF15803D);
  static const Color incomingSoft = Color(0xFFECFDF3);
  static const Color outgoing = primary;
  static const Color outgoingSoft = primarySoft;
  static const Color missed = Color(0xFFDC2626);
  static const Color missedSoft = Color(0xFFFEF2F2);
  static const Color rejected = Color(0xFFD97706);
  static const Color rejectedSoft = Color(0xFFFFFBEB);
  static const Color unknownSoft = muted;

  /// WhatsApp brand accent used subtly inside the chooser sheet only.
  static const Color whatsApp = Color(0xFF16A34A);
  static const Color whatsAppSoft = Color(0xFFECFDF3);
}

ShadThemeData buildRedirectoTheme() {
  final colorScheme = const ShadZincColorScheme.light().copyWith(
    background: RedirectoColors.background,
    foreground: RedirectoColors.foreground,
    card: RedirectoColors.background,
    cardForeground: RedirectoColors.foreground,
    primary: RedirectoColors.primary,
    primaryForeground: RedirectoColors.primaryForeground,
    secondary: RedirectoColors.primarySoft,
    secondaryForeground: RedirectoColors.primary,
    muted: RedirectoColors.muted,
    mutedForeground: RedirectoColors.mutedForeground,
    accent: RedirectoColors.primarySoft,
    accentForeground: RedirectoColors.primary,
    border: RedirectoColors.border,
    input: RedirectoColors.border,
    ring: RedirectoColors.primary,
  );

  return ShadThemeData(
    brightness: Brightness.light,
    colorScheme: colorScheme,
    style: ShadStyleTokens.nova,
  );
}
