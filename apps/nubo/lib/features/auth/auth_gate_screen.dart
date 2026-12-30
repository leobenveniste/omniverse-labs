import 'package:flutter/material.dart';

import '../../controllers/nubo_store.dart';
import '../../core/l10n/app_localizations.dart';
import '../../core/theme/nubo_theme.dart';
import '../../models/cosmetic_item.dart';
import '../../models/pet_state.dart';
import '../../rig/nubo_rig.dart';
import '../../widgets/language_flag.dart';

class AuthGateScreen extends StatelessWidget {
  const AuthGateScreen({super.key, required this.store});

  final NuboStore store;

  @override
  Widget build(BuildContext context) {
    final l10n = AppLocalizations.of(context);
    final textTheme = Theme.of(context).textTheme;

    return Scaffold(
      body: Container(
        width: double.infinity,
        decoration: const BoxDecoration(
          gradient: LinearGradient(
            begin: Alignment.topCenter,
            end: Alignment.bottomCenter,
            colors: [
              Color(0xFFFFF4E6),
              Color(0xFFFFE5D4),
              Color(0xFFEBE8FA),
            ],
          ),
        ),
        child: SafeArea(
          child: Padding(
            padding: const EdgeInsets.all(NuboSpacing.s24),
            child: Column(
              children: [
                Align(
                  alignment: Alignment.centerRight,
                  child: Tooltip(
                    message: store.localeCode == 'en'
                        ? 'Switch to Spanish'
                        : 'Cambiar a inglés',
                    child: Semantics(
                      button: true,
                      label: store.localeCode == 'en'
                          ? 'Language: English. Tap to switch to Spanish.'
                          : 'Idioma: Español. Toca para cambiar a inglés.',
                      child: Material(
                        color: Colors.white.withValues(alpha: 0.72),
                        borderRadius: NuboRadius.pill,
                        child: InkWell(
                          borderRadius: NuboRadius.pill,
                          onTap: () {
                            store.feedback.tap();
                            final next = store.localeCode == 'en' ? 'es' : 'en';
                            store.setLocale(next);
                          },
                          child: ConstrainedBox(
                            constraints: const BoxConstraints(
                              minWidth: 48,
                              minHeight: 48,
                            ),
                            child: Padding(
                              padding: const EdgeInsets.symmetric(
                                horizontal: NuboSpacing.s12,
                                vertical: NuboSpacing.s8,
                              ),
                              child: Center(
                                widthFactor: 1,
                                child: LanguageFlag(
                                  localeCode: store.localeCode,
                                ),
                              ),
                            ),
                          ),
                        ),
                      ),
                    ),
                  ),
                ),
                const Spacer(),
                const NuboRig(
                  mood: PetMood.happy,
                  equipped: EquippedLoadout(),
                  size: 256,
                ),
                const SizedBox(height: NuboSpacing.s16),
                Text(
                  l10n.appTitle,
                  style: textTheme.displaySmall?.copyWith(
                    fontSize: 36,
                    color: NuboColors.inkDark,
                  ),
                ),
                const SizedBox(height: NuboSpacing.s8),
                Text(
                  l10n.onboardingTagline,
                  style: textTheme.titleMedium?.copyWith(
                    color: NuboColors.inkMuted,
                    fontWeight: FontWeight.w600,
                  ),
                  textAlign: TextAlign.center,
                ),
                const Spacer(),
                if (!store.cloud.isFirebaseReady)
                  Container(
                    padding: const EdgeInsets.symmetric(
                      horizontal: NuboSpacing.s16,
                      vertical: NuboSpacing.s8,
                    ),
                    margin: const EdgeInsets.only(bottom: NuboSpacing.s16),
                    decoration: BoxDecoration(
                      color: Colors.white.withValues(alpha: 0.72),
                      borderRadius: NuboRadius.md,
                    ),
                    child: Text(
                      l10n.cloudDemoNotice,
                      style: textTheme.bodySmall,
                      textAlign: TextAlign.center,
                    ),
                  ),
                SizedBox(
                  width: double.infinity,
                  child: ElevatedButton.icon(
                    onPressed: store.isBusy
                        ? null
                        : () async {
                            try {
                              await store.signInWithGoogle();
                            } catch (e) {
                              if (!context.mounted) return;
                              ScaffoldMessenger.of(context).showSnackBar(
                                SnackBar(content: Text(e.toString())),
                              );
                            }
                          },
                    icon: store.isBusy
                        ? const SizedBox(
                            width: 18,
                            height: 18,
                            child: CircularProgressIndicator(strokeWidth: 2),
                          )
                        : const Icon(Icons.login_rounded),
                    label: Text(l10n.signInWithGoogle),
                  ),
                ),
                const SizedBox(height: NuboSpacing.s12),
                Text(
                  l10n.signInSubtitle,
                  style: textTheme.bodySmall,
                  textAlign: TextAlign.center,
                ),
                const SizedBox(height: NuboSpacing.s16),
              ],
            ),
          ),
        ),
      ),
    );
  }
}
