import 'package:flutter/widgets.dart';
import 'package:lucide_icons_flutter/lucide_icons.dart';

import '../theme/redirecto_theme.dart';

/// Compact floating message banner styled in the shadcn/ui light aesthetic.
class StatusBanner extends StatelessWidget {
  const StatusBanner({
    super.key,
    required this.message,
  });

  final String message;

  @override
  Widget build(BuildContext context) {
    return IgnorePointer(
      child: DecoratedBox(
        decoration: BoxDecoration(
          color: RedirectoColors.foreground,
          borderRadius: BorderRadius.circular(12),
          border: Border.all(
            color: const Color(0xFF27272A),
            width: 1,
          ),
        ),
        child: Padding(
          padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 12),
          child: Row(
            children: [
              const Icon(
                LucideIcons.info,
                size: 16,
                color: Color(0xFFD8B4FE),
              ),
              const SizedBox(width: 10),
              Expanded(
                child: Text(
                  message,
                  style: const TextStyle(
                    fontSize: 13,
                    height: 1.35,
                    fontWeight: FontWeight.w500,
                    color: RedirectoColors.background,
                  ),
                ),
              ),
            ],
          ),
        ),
      ),
    );
  }
}
