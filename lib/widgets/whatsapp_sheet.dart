import 'package:flutter/widgets.dart';
import 'package:lucide_icons_flutter/lucide_icons.dart';

import '../services/whatsapp_service.dart';
import '../theme/redirecto_theme.dart';

/// Shows a minimal light-mode bottom sheet containing only the two WhatsApp choices:
/// WhatsApp and WhatsApp Business.
Future<WhatsAppApp?> showWhatsAppChooserSheet(BuildContext context) {
  return showGeneralDialog<WhatsAppApp>(
    context: context,
    barrierDismissible: true,
    barrierLabel: 'Dismiss',
    barrierColor: const Color(0x6609090B),
    transitionDuration: const Duration(milliseconds: 220),
    pageBuilder: (dialogContext, _, _) {
      return Align(
        alignment: Alignment.bottomCenter,
        child: _WhatsAppChooserSheet(
          onSelect: (app) => Navigator.of(dialogContext).pop(app),
        ),
      );
    },
    transitionBuilder: (_, animation, _, child) {
      final curved = CurvedAnimation(
        parent: animation,
        curve: Curves.easeOutCubic,
        reverseCurve: Curves.easeInCubic,
      );
      return SlideTransition(
        position: Tween<Offset>(
          begin: const Offset(0, 1),
          end: Offset.zero,
        ).animate(curved),
        child: FadeTransition(opacity: curved, child: child),
      );
    },
  );
}

class _WhatsAppChooserSheet extends StatelessWidget {
  const _WhatsAppChooserSheet({required this.onSelect});

  final ValueChanged<WhatsAppApp> onSelect;

  @override
  Widget build(BuildContext context) {
    final bottomInset = MediaQuery.viewPaddingOf(context).bottom;

    return SafeArea(
      top: false,
      bottom: false,
      child: Container(
        width: double.infinity,
        decoration: const BoxDecoration(
          color: RedirectoColors.background,
          borderRadius: BorderRadius.vertical(top: Radius.circular(20)),
          border: Border(
            top: BorderSide(color: RedirectoColors.border, width: 1),
            left: BorderSide(color: RedirectoColors.border, width: 1),
            right: BorderSide(color: RedirectoColors.border, width: 1),
          ),
        ),
        padding: EdgeInsets.fromLTRB(16, 10, 16, 16 + bottomInset),
        child: Column(
          mainAxisSize: MainAxisSize.min,
          crossAxisAlignment: CrossAxisAlignment.stretch,
          children: [
            Center(
              child: Container(
                width: 36,
                height: 4,
                decoration: BoxDecoration(
                  color: RedirectoColors.border,
                  borderRadius: BorderRadius.circular(2),
                ),
              ),
            ),
            const SizedBox(height: 16),
            _SheetOptionRow(
              app: WhatsAppApp.personal,
              icon: LucideIcons.messageCircle,
              onTap: () => onSelect(WhatsAppApp.personal),
            ),
            const SizedBox(height: 10),
            _SheetOptionRow(
              app: WhatsAppApp.business,
              icon: LucideIcons.briefcase,
              onTap: () => onSelect(WhatsAppApp.business),
            ),
          ],
        ),
      ),
    );
  }
}

class _SheetOptionRow extends StatefulWidget {
  const _SheetOptionRow({
    required this.app,
    required this.icon,
    required this.onTap,
  });

  final WhatsAppApp app;
  final IconData icon;
  final VoidCallback onTap;

  @override
  State<_SheetOptionRow> createState() => _SheetOptionRowState();
}

class _SheetOptionRowState extends State<_SheetOptionRow> {
  bool _pressed = false;

  void _setPressed(bool value) {
    if (_pressed == value) return;
    setState(() => _pressed = value);
  }

  @override
  Widget build(BuildContext context) {
    return GestureDetector(
      behavior: HitTestBehavior.opaque,
      onTap: widget.onTap,
      onTapDown: (_) => _setPressed(true),
      onTapUp: (_) => _setPressed(false),
      onTapCancel: () => _setPressed(false),
      child: DecoratedBox(
        decoration: BoxDecoration(
          color: _pressed
              ? RedirectoColors.primarySoft
              : RedirectoColors.background,
          borderRadius: BorderRadius.circular(12),
          border: Border.all(
            color: _pressed
                ? RedirectoColors.primaryBorder
                : RedirectoColors.border,
            width: 1,
          ),
        ),
        child: Padding(
          padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 14),
          child: Row(
            children: [
              Container(
                width: 40,
                height: 40,
                decoration: BoxDecoration(
                  color: RedirectoColors.primarySoft,
                  borderRadius: BorderRadius.circular(10),
                  border: Border.all(
                    color: RedirectoColors.primaryBorder,
                    width: 1,
                  ),
                ),
                alignment: Alignment.center,
                child: Icon(
                  widget.icon,
                  size: 19,
                  color: RedirectoColors.primary,
                ),
              ),
              const SizedBox(width: 12),
              Expanded(
                child: Text(
                  widget.app.label,
                  style: const TextStyle(
                    fontSize: 15,
                    fontWeight: FontWeight.w600,
                    color: RedirectoColors.foreground,
                    letterSpacing: -0.15,
                  ),
                ),
              ),
              const Icon(
                LucideIcons.arrowRight,
                size: 17,
                color: RedirectoColors.mutedForeground,
              ),
            ],
          ),
        ),
      ),
    );
  }
}
