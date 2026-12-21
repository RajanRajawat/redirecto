import 'package:flutter/services.dart';
import 'package:flutter/widgets.dart';
import 'package:shad/shad.dart';

import 'screens/call_history_screen.dart';
import 'theme/redirecto_theme.dart';

void main() {
  WidgetsFlutterBinding.ensureInitialized();

  // Keep status bar and navigation bar crisp white with dark icons (light mode only).
  SystemChrome.setSystemUIOverlayStyle(
    const SystemUiOverlayStyle(
      statusBarColor: RedirectoColors.background,
      statusBarIconBrightness: Brightness.dark,
      statusBarBrightness: Brightness.light,
      systemNavigationBarColor: RedirectoColors.background,
      systemNavigationBarIconBrightness: Brightness.dark,
    ),
  );

  runApp(const RedirectoApp());
}

class RedirectoApp extends StatelessWidget {
  const RedirectoApp({super.key});

  @override
  Widget build(BuildContext context) {
    final lightTheme = buildRedirectoTheme();

    return ShadApp(
      title: 'Redirecto',
      debugShowCheckedModeBanner: false,
      theme: lightTheme,
      darkTheme: lightTheme,
      themeMode: ShadThemeMode.light,
      home: const CallHistoryScreen(),
    );
  }
}
