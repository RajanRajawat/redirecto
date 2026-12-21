import 'package:flutter/services.dart';

/// Supported WhatsApp apps on Android.
enum WhatsAppApp {
  personal(
    packageName: 'com.whatsapp',
    label: 'WhatsApp',
    subtitle: 'Personal account',
  ),
  business(
    packageName: 'com.whatsapp.w4b',
    label: 'WhatsApp Business',
    subtitle: 'Business account',
  );

  const WhatsAppApp({
    required this.packageName,
    required this.label,
    required this.subtitle,
  });

  final String packageName;
  final String label;
  final String subtitle;

  static WhatsAppApp? fromPackageName(String packageName) {
    for (final app in WhatsAppApp.values) {
      if (app.packageName == packageName) return app;
    }
    return null;
  }
}

/// Thin platform-channel bridge to `MainActivity.kt` for detecting installed
/// WhatsApp apps and launching a chat directly without saving a contact.
class WhatsAppService {
  const WhatsAppService();

  static const MethodChannel _channel = MethodChannel(
    'com.redirecto.app/whatsapp',
  );

  Future<List<WhatsAppApp>> getInstalledApps() async {
    try {
      final result = await _channel.invokeListMethod<String>(
        'getInstalledWhatsAppApps',
      );
      if (result == null) return const [];

      final apps = <WhatsAppApp>[];
      for (final pkg in result) {
        final app = WhatsAppApp.fromPackageName(pkg);
        if (app != null && !apps.contains(app)) {
          apps.add(app);
        }
      }
      return apps;
    } on PlatformException {
      return const [];
    } on MissingPluginException {
      return const [];
    }
  }

  Future<bool> openChat({
    required WhatsAppApp app,
    required String internationalDigits,
  }) async {
    try {
      final launched = await _channel.invokeMethod<bool>(
        'openWhatsAppChat',
        <String, String>{
          'packageName': app.packageName,
          'phone': internationalDigits,
        },
      );
      return launched ?? false;
    } on PlatformException {
      return false;
    } on MissingPluginException {
      return false;
    }
  }
}
