import 'dart:async';

import 'package:call_log/call_log.dart';
import 'package:flutter/widgets.dart';
import 'package:lucide_icons_flutter/lucide_icons.dart';
import 'package:shad/shad.dart';

import '../models/call_list_item.dart';
import '../services/call_log_permission_service.dart';
import '../services/whatsapp_service.dart';
import '../theme/redirecto_theme.dart';
import '../utils/formatters.dart';
import '../utils/phone_formatter.dart';
import '../widgets/call_row.dart';
import '../widgets/status_banner.dart';
import '../widgets/whatsapp_sheet.dart';

enum _ScreenPhase {
  checkingPermission,
  needsPermission,
  permissionDenied,
  permissionPermanentlyDenied,
  loadingCalls,
  loaded,
  error,
}

class CallHistoryScreen extends StatefulWidget {
  const CallHistoryScreen({super.key});

  @override
  State<CallHistoryScreen> createState() => _CallHistoryScreenState();
}

class _CallHistoryScreenState extends State<CallHistoryScreen>
    with WidgetsBindingObserver {
  final WhatsAppService _whatsAppService = const WhatsAppService();
  final CallLogPermissionService _permissionService =
      const CallLogPermissionService();

  _ScreenPhase _phase = _ScreenPhase.checkingPermission;
  List<CallListItem> _items = const [];
  bool _isFetching = false;
  bool _isOpeningWhatsApp = false;
  String? _statusMessage;
  Timer? _statusTimer;

  @override
  void initState() {
    super.initState();
    WidgetsBinding.instance.addObserver(this);
    unawaited(_syncPermissionAndLoad(initialCheck: true));
  }

  @override
  void dispose() {
    WidgetsBinding.instance.removeObserver(this);
    _statusTimer?.cancel();
    super.dispose();
  }

  @override
  void didChangeAppLifecycleState(AppLifecycleState state) {
    if (state == AppLifecycleState.resumed) {
      unawaited(_syncPermissionAndLoad(initialCheck: false));
    }
  }

  Future<void> _syncPermissionAndLoad({required bool initialCheck}) async {
    if (_isFetching) return;

    try {
      final status = await _permissionService.checkStatus();
      if (!mounted) return;

      switch (status) {
        case CallLogPermissionStatus.granted:
          await _loadCallLog(showFullLoader: _items.isEmpty);
        case CallLogPermissionStatus.permanentlyDenied:
          setState(() {
            _items = const [];
            _phase = _ScreenPhase.permissionPermanentlyDenied;
          });
        case CallLogPermissionStatus.denied:
          setState(() {
            _items = const [];
            _phase = _ScreenPhase.permissionDenied;
          });
        case CallLogPermissionStatus.notRequested:
          if (initialCheck || _phase == _ScreenPhase.checkingPermission) {
            setState(() {
              _items = const [];
              _phase = _ScreenPhase.needsPermission;
            });
          }
      }
    } catch (_) {
      if (!mounted) return;
      setState(() {
        _phase = _ScreenPhase.error;
      });
    }
  }

  Future<void> _requestPermission() async {
    if (_isFetching) return;

    try {
      final status = await _permissionService.request();
      if (!mounted) return;

      switch (status) {
        case CallLogPermissionStatus.granted:
          await _loadCallLog(showFullLoader: true);
        case CallLogPermissionStatus.permanentlyDenied:
          setState(() {
            _items = const [];
            _phase = _ScreenPhase.permissionPermanentlyDenied;
          });
        case CallLogPermissionStatus.denied:
        case CallLogPermissionStatus.notRequested:
          setState(() {
            _items = const [];
            _phase = _ScreenPhase.permissionDenied;
          });
      }
    } catch (_) {
      if (!mounted) return;
      setState(() {
        _phase = _ScreenPhase.error;
      });
    }
  }

  Future<void> _openSettings() async {
    await _permissionService.openAppSettings();
  }

  Future<void> _loadCallLog({required bool showFullLoader}) async {
    if (_isFetching) return;
    _isFetching = true;

    if (showFullLoader && mounted) {
      setState(() => _phase = _ScreenPhase.loadingCalls);
    }

    try {
      final entries = await CallLog.get();
      final flatItems = _buildFlatItems(entries);
      if (!mounted) return;

      setState(() {
        _items = flatItems;
        _phase = _ScreenPhase.loaded;
      });
    } catch (_) {
      if (!mounted) return;
      setState(() {
        _phase = _items.isEmpty ? _ScreenPhase.error : _ScreenPhase.loaded;
      });
      if (_items.isNotEmpty) {
        _showStatus('Could not refresh call history.');
      }
    } finally {
      _isFetching = false;
    }
  }

  /// Sorts calls newest-first and flattens them into date headers + rows once
  /// per load so `ListView.builder` stays fast even with thousands of entries.
  List<CallListItem> _buildFlatItems(Iterable<CallLogEntry> rawEntries) {
    final sorted = rawEntries.toList(growable: false)
      ..sort((a, b) => (b.timestamp ?? 0).compareTo(a.timestamp ?? 0));

    if (sorted.isEmpty) return const [];

    final now = DateTime.now();
    final items = <CallListItem>[];
    int? currentDayKey;

    for (var i = 0; i < sorted.length; i++) {
      final entry = sorted[i];
      final timestamp = entry.timestamp ?? 0;
      final callTime = DateTime.fromMillisecondsSinceEpoch(timestamp);
      final dayKey = Formatters.dayKey(callTime);

      if (dayKey != currentDayKey) {
        currentDayKey = dayKey;
        items.add(
          DateHeaderItem(
            label: Formatters.dateHeader(callTime, now),
            dayKey: dayKey,
          ),
        );
      }

      final nextDayKey = i + 1 < sorted.length
          ? Formatters.dayKey(
              DateTime.fromMillisecondsSinceEpoch(sorted[i + 1].timestamp ?? 0),
            )
          : null;

      final rawName = (entry.name ?? '').trim();
      final rawNumber = (entry.number ?? '').trim();
      final formattedNumber = (entry.formattedNumber ?? '').trim();
      final normalized = PhoneFormatter.normalizeForWhatsApp(rawNumber);

      final isPrivate = normalized == null;
      final fallbackNumberLabel = _fallbackLabelForNumber(rawNumber);
      final displayNumber = formattedNumber.isNotEmpty
          ? formattedNumber
          : (rawNumber.isNotEmpty ? rawNumber : fallbackNumberLabel);

      final hasContactName = rawName.isNotEmpty;
      final displayTitle = hasContactName
          ? rawName
          : (isPrivate ? fallbackNumberLabel : displayNumber);

      items.add(
        CallRowItem(
          displayTitle: displayTitle,
          displayNumber: isPrivate && rawNumber.isEmpty
              ? fallbackNumberLabel
              : displayNumber,
          hasContactName: hasContactName,
          callTime: callTime,
          callType: entry.callType ?? CallType.unknown,
          durationLabel: Formatters.duration(entry.duration),
          whatsAppPhone: normalized,
          isLastInSection: nextDayKey != dayKey,
        ),
      );
    }

    return items;
  }

  String _fallbackLabelForNumber(String rawNumber) {
    final lower = rawNumber.trim().toLowerCase();
    if (lower == '-2' || lower.contains('private') || lower.contains('restricted')) {
      return 'Private number';
    }
    if (lower == '-3' || lower.contains('payphone')) {
      return 'Payphone';
    }
    if (lower.isEmpty || lower == '-1' || lower.contains('unknown')) {
      return 'Unknown number';
    }
    return rawNumber;
  }

  Future<void> _handleCallTap(CallRowItem item) async {
    final phone = item.whatsAppPhone;
    if (phone == null) {
      _showStatus('Private or unknown numbers cannot be messaged on WhatsApp.');
      return;
    }

    if (_isOpeningWhatsApp) return;
    _isOpeningWhatsApp = true;

    try {
      final installedApps = await _whatsAppService.getInstalledApps();
      if (!mounted) return;

      if (installedApps.isEmpty) {
        _showStatus('WhatsApp is not installed on this phone.');
        return;
      }

      final WhatsAppApp? selectedApp;
      if (installedApps.length == 1) {
        selectedApp = installedApps.first;
      } else {
        selectedApp = await showWhatsAppChooserSheet(context);
      }

      if (selectedApp == null || !mounted) return;

      final opened = await _whatsAppService.openChat(
        app: selectedApp,
        internationalDigits: phone,
      );

      if (!mounted) return;
      if (!opened) {
        _showStatus('Could not open ${selectedApp.label}.');
      }
    } finally {
      _isOpeningWhatsApp = false;
    }
  }

  void _showStatus(String message) {
    _statusTimer?.cancel();
    setState(() => _statusMessage = message);
    _statusTimer = Timer(const Duration(seconds: 3), () {
      if (!mounted) return;
      setState(() => _statusMessage = null);
    });
  }

  @override
  Widget build(BuildContext context) {
    final topInset = MediaQuery.viewPaddingOf(context).top;
    final bottomInset = MediaQuery.viewPaddingOf(context).bottom;
    final use24HourFormat = MediaQuery.alwaysUse24HourFormatOf(context);

    return ColoredBox(
      color: RedirectoColors.background,
      child: Stack(
        children: [
          Column(
            children: [
              // Clean minimal light top bar
              Container(
                width: double.infinity,
                padding: EdgeInsets.fromLTRB(16, topInset + 14, 16, 14),
                decoration: const BoxDecoration(
                  color: RedirectoColors.background,
                  border: Border(
                    bottom: BorderSide(color: RedirectoColors.border, width: 1),
                  ),
                ),
                child: Row(
                  children: [
                    Container(
                      width: 30,
                      height: 30,
                      decoration: BoxDecoration(
                        color: RedirectoColors.primary,
                        borderRadius: BorderRadius.circular(8),
                      ),
                      alignment: Alignment.center,
                      child: const Icon(
                        LucideIcons.arrowRight,
                        size: 16,
                        color: RedirectoColors.primaryForeground,
                      ),
                    ),
                    const SizedBox(width: 10),
                    const Text(
                      'Redirecto',
                      style: TextStyle(
                        fontSize: 18,
                        fontWeight: FontWeight.w700,
                        letterSpacing: -0.35,
                        color: RedirectoColors.foreground,
                      ),
                    ),
                  ],
                ),
              ),

              // Main content area
              Expanded(child: _buildBody(use24HourFormat, bottomInset)),
            ],
          ),

          // Auto-dismissing status banner
          if (_statusMessage != null)
            Positioned(
              left: 16,
              right: 16,
              bottom: bottomInset + 16,
              child: StatusBanner(message: _statusMessage!),
            ),
        ],
      ),
    );
  }

  Widget _buildBody(bool use24HourFormat, double bottomInset) {
    switch (_phase) {
      case _ScreenPhase.checkingPermission:
      case _ScreenPhase.loadingCalls:
        return const _CenteredMessageState(
          icon: LucideIcons.phone,
          title: 'Loading call history…',
          isLoading: true,
        );

      case _ScreenPhase.needsPermission:
        return _CenteredMessageState(
          icon: LucideIcons.phone,
          title: 'Allow call log access',
          description:
              'Redirecto reads your recent calls on this phone so you can open a WhatsApp chat without saving numbers.',
          primaryActionLabel: 'Allow access',
          onPrimaryAction: _requestPermission,
        );

      case _ScreenPhase.permissionDenied:
        return _CenteredMessageState(
          icon: LucideIcons.phoneOff,
          title: 'Call log permission denied',
          description:
              'Allow call log access so Redirecto can show your recent calls.',
          primaryActionLabel: 'Try again',
          onPrimaryAction: _requestPermission,
          secondaryActionLabel: 'Open settings',
          onSecondaryAction: _openSettings,
        );

      case _ScreenPhase.permissionPermanentlyDenied:
        return _CenteredMessageState(
          icon: LucideIcons.settings,
          title: 'Permission turned off',
          description:
              'Enable Phone / Call logs permission for Redirecto in app settings.',
          primaryActionLabel: 'Open settings',
          onPrimaryAction: _openSettings,
          secondaryActionLabel: 'Try again',
          onSecondaryAction: _requestPermission,
        );

      case _ScreenPhase.error:
        return _CenteredMessageState(
          icon: LucideIcons.refreshCw,
          title: 'Could not load calls',
          description: 'Please check call log permission and try again.',
          primaryActionLabel: 'Try again',
          onPrimaryAction: () => _syncPermissionAndLoad(initialCheck: true),
        );

      case _ScreenPhase.loaded:
        if (_items.isEmpty) {
          return const _CenteredMessageState(
            icon: LucideIcons.phone,
            title: 'No calls yet',
            description: 'Your recent calls will show up here.',
          );
        }

        return ListView.builder(
          padding: EdgeInsets.only(bottom: bottomInset + 24),
          itemCount: _items.length,
          physics: const AlwaysScrollableScrollPhysics(),
          itemBuilder: (context, index) {
            final item = _items[index];
            return switch (item) {
              DateHeaderItem() => _DateHeader(label: item.label),
              CallRowItem() => CallRow(
                  item: item,
                  use24HourFormat: use24HourFormat,
                  onTap: () => unawaited(_handleCallTap(item)),
                ),
            };
          },
        );
    }
  }
}

class _DateHeader extends StatelessWidget {
  const _DateHeader({required this.label});

  final String label;

  @override
  Widget build(BuildContext context) {
    return Container(
      width: double.infinity,
      padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 8),
      decoration: const BoxDecoration(
        color: RedirectoColors.surface,
        border: Border(
          top: BorderSide(color: RedirectoColors.border, width: 1),
          bottom: BorderSide(color: RedirectoColors.border, width: 1),
        ),
      ),
      child: Text(
        label,
        style: const TextStyle(
          fontSize: 12,
          fontWeight: FontWeight.w600,
          letterSpacing: 0.1,
          color: RedirectoColors.mutedForeground,
        ),
      ),
    );
  }
}

class _CenteredMessageState extends StatelessWidget {
  const _CenteredMessageState({
    required this.icon,
    required this.title,
    this.description,
    this.primaryActionLabel,
    this.onPrimaryAction,
    this.secondaryActionLabel,
    this.onSecondaryAction,
    this.isLoading = false,
  });

  final IconData icon;
  final String title;
  final String? description;
  final String? primaryActionLabel;
  final VoidCallback? onPrimaryAction;
  final String? secondaryActionLabel;
  final VoidCallback? onSecondaryAction;
  final bool isLoading;

  @override
  Widget build(BuildContext context) {
    return Center(
      child: SingleChildScrollView(
        padding: const EdgeInsets.symmetric(horizontal: 24, vertical: 32),
        child: Container(
          constraints: const BoxConstraints(maxWidth: 360),
          padding: const EdgeInsets.all(24),
          decoration: BoxDecoration(
            color: RedirectoColors.background,
            borderRadius: BorderRadius.circular(14),
            border: Border.all(color: RedirectoColors.border, width: 1),
          ),
          child: Column(
            mainAxisSize: MainAxisSize.min,
            children: [
              Container(
                width: 48,
                height: 48,
                decoration: BoxDecoration(
                  color: RedirectoColors.primarySoft,
                  borderRadius: BorderRadius.circular(12),
                  border: Border.all(
                    color: RedirectoColors.primaryBorder,
                    width: 1,
                  ),
                ),
                alignment: Alignment.center,
                child: isLoading
                    ? const _PulseDot()
                    : Icon(icon, size: 22, color: RedirectoColors.primary),
              ),
              const SizedBox(height: 16),
              Text(
                title,
                textAlign: TextAlign.center,
                style: const TextStyle(
                  fontSize: 16,
                  fontWeight: FontWeight.w600,
                  letterSpacing: -0.2,
                  color: RedirectoColors.foreground,
                ),
              ),
              if (description != null) ...[
                const SizedBox(height: 8),
                Text(
                  description!,
                  textAlign: TextAlign.center,
                  style: const TextStyle(
                    fontSize: 13.5,
                    height: 1.45,
                    color: RedirectoColors.mutedForeground,
                  ),
                ),
              ],
              if (primaryActionLabel != null && onPrimaryAction != null) ...[
                const SizedBox(height: 20),
                SizedBox(
                  width: double.infinity,
                  child: ShadButton(
                    onPressed: onPrimaryAction,
                    child: Text(primaryActionLabel!),
                  ),
                ),
              ],
              if (secondaryActionLabel != null &&
                  onSecondaryAction != null) ...[
                const SizedBox(height: 10),
                SizedBox(
                  width: double.infinity,
                  child: ShadButton.outline(
                    onPressed: onSecondaryAction,
                    child: Text(secondaryActionLabel!),
                  ),
                ),
              ],
            ],
          ),
        ),
      ),
    );
  }
}

class _PulseDot extends StatefulWidget {
  const _PulseDot();

  @override
  State<_PulseDot> createState() => _PulseDotState();
}

class _PulseDotState extends State<_PulseDot>
    with SingleTickerProviderStateMixin {
  late final AnimationController _controller = AnimationController(
    vsync: this,
    duration: const Duration(milliseconds: 900),
  )..repeat(reverse: true);

  @override
  void dispose() {
    _controller.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    return FadeTransition(
      opacity: Tween<double>(begin: 0.35, end: 1.0).animate(
        CurvedAnimation(parent: _controller, curve: Curves.easeInOut),
      ),
      child: Container(
        width: 12,
        height: 12,
        decoration: const BoxDecoration(
          color: RedirectoColors.primary,
          shape: BoxShape.circle,
        ),
      ),
    );
  }
}
