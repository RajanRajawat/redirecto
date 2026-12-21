import 'package:flutter/services.dart';

enum CallLogPermissionStatus {
  granted,
  notRequested,
  denied,
  permanentlyDenied;

  static CallLogPermissionStatus fromWireValue(String? value) {
    return switch (value) {
      'granted' => CallLogPermissionStatus.granted,
      'denied' => CallLogPermissionStatus.denied,
      'permanentlyDenied' => CallLogPermissionStatus.permanentlyDenied,
      _ => CallLogPermissionStatus.notRequested,
    };
  }
}

/// Requests strictly `android.permission.READ_CALL_LOG` through `MainActivity.kt`
/// so no unrelated phone permissions are ever prompted.
class CallLogPermissionService {
  const CallLogPermissionService();

  static const MethodChannel _channel = MethodChannel(
    'com.redirecto.app/permissions',
  );

  Future<CallLogPermissionStatus> checkStatus() async {
    try {
      final result = await _channel.invokeMethod<String>(
        'getCallLogPermissionStatus',
      );
      return CallLogPermissionStatus.fromWireValue(result);
    } on PlatformException {
      return CallLogPermissionStatus.denied;
    } on MissingPluginException {
      return CallLogPermissionStatus.denied;
    }
  }

  Future<CallLogPermissionStatus> request() async {
    try {
      final result = await _channel.invokeMethod<String>(
        'requestCallLogPermission',
      );
      return CallLogPermissionStatus.fromWireValue(result);
    } on PlatformException {
      return CallLogPermissionStatus.denied;
    } on MissingPluginException {
      return CallLogPermissionStatus.denied;
    }
  }

  Future<bool> openAppSettings() async {
    try {
      final opened = await _channel.invokeMethod<bool>('openAppSettings');
      return opened ?? false;
    } on PlatformException {
      return false;
    } on MissingPluginException {
      return false;
    }
  }
}
