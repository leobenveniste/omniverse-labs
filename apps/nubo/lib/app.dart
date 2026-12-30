import 'package:flutter/material.dart';

import 'controllers/nubo_store.dart';
import 'core/l10n/app_localizations.dart';
import 'core/theme/nubo_theme.dart';
import 'features/auth/auth_gate_screen.dart';
import 'features/home/home_shell.dart';

class NuboApp extends StatelessWidget {
  const NuboApp({super.key, required this.store});

  final NuboStore store;

  @override
  Widget build(BuildContext context) {
    return AnimatedBuilder(
      animation: store,
      builder: (context, _) {
        return MaterialApp(
          title: 'Nubo',
          debugShowCheckedModeBanner: false,
          theme: NuboTheme.lightTheme(),
          locale: Locale(store.localeCode),
          localizationsDelegates: AppLocalizations.localizationsDelegates,
          supportedLocales: AppLocalizations.supportedLocales,
          home: !store.isInitialized
              ? const Scaffold(
                  backgroundColor: NuboColors.creamBg,
                  body: Center(child: CircularProgressIndicator()),
                )
              : store.user == null
                  ? AuthGateScreen(store: store)
                  : HomeShell(store: store),
        );
      },
    );
  }
}
