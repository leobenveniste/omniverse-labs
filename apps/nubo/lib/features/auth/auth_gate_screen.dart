import 'package:flutter/material.dart';
import 'package:flutter/services.dart';

import '../../controllers/nubo_store.dart';
import '../../core/l10n/app_localizations.dart';
import '../../core/theme/nubo_theme.dart';
import '../../models/cosmetic_item.dart';
import '../../models/pet_state.dart';
import '../../rig/nubo_rig.dart';
import '../../widgets/language_flag.dart';

class AuthGateScreen extends StatefulWidget {
  const AuthGateScreen({super.key, required this.store});

  final NuboStore store;

  @override
  State<AuthGateScreen> createState() => _AuthGateScreenState();
}

class _AuthGateScreenState extends State<AuthGateScreen> {
  final TextEditingController _birthYearController = TextEditingController();
  bool _invalidYear = false;

  NuboStore get store => widget.store;

  @override
  void dispose() {
    _birthYearController.dispose();
    super.dispose();
  }

  Future<void> _submitBirthYear() async {
    final currentYear = DateTime.now().year;
    final parsed = int.tryParse(_birthYearController.text.trim());
    if (parsed == null || parsed < 1900 || parsed > currentYear) {
      setState(() => _invalidYear = true);
      return;
    }
    setState(() => _invalidYear = false);
    await store.setAgeFromBirthYear(parsed);
  }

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
          child: LayoutBuilder(
            builder: (context, constraints) => SingleChildScrollView(
              padding: const EdgeInsets.all(NuboSpacing.s24),
              child: ConstrainedBox(
                constraints: BoxConstraints(
                  minHeight: (constraints.maxHeight - NuboSpacing.s24 * 2)
                      .clamp(0.0, double.infinity),
                ),
                child: IntrinsicHeight(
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
                                  final next =
                                      store.localeCode == 'en' ? 'es' : 'en';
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
                        size: 240,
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
                      if (!store.ageVerified)
                        _buildNeutralAgeGate(context, l10n, textTheme)
                      else if (store.isChildMode)
                        _buildChildSafeEntry(context, l10n, textTheme)
                      else
                        _buildStandardAuthButtons(context, l10n, textTheme),
                      const SizedBox(height: NuboSpacing.s16),
                    ],
                  ),
                ),
              ),
            ),
          ),
        ),
      ),
    );
  }

  Widget _buildNeutralAgeGate(
    BuildContext context,
    AppLocalizations l10n,
    TextTheme textTheme,
  ) {
    return Container(
      padding: const EdgeInsets.all(NuboSpacing.s16),
      decoration: BoxDecoration(
        color: Colors.white.withValues(alpha: 0.85),
        borderRadius: NuboRadius.lg,
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.stretch,
        children: [
          Text(
            l10n.ageGateTitle,
            style: textTheme.titleMedium,
            textAlign: TextAlign.center,
          ),
          const SizedBox(height: NuboSpacing.s12),
          TextField(
            controller: _birthYearController,
            keyboardType: TextInputType.number,
            textAlign: TextAlign.center,
            inputFormatters: [
              FilteringTextInputFormatter.digitsOnly,
              LengthLimitingTextInputFormatter(4),
            ],
            onSubmitted: (_) => _submitBirthYear(),
            decoration: InputDecoration(
              hintText: l10n.ageGateHint,
              filled: true,
              fillColor: NuboColors.creamBg,
              errorText: _invalidYear ? l10n.ageGateInvalid : null,
              border: const OutlineInputBorder(
                borderRadius: NuboRadius.pill,
                borderSide: BorderSide.none,
              ),
            ),
          ),
          const SizedBox(height: NuboSpacing.s12),
          ElevatedButton(
            onPressed: _submitBirthYear,
            child: Text(l10n.btnContinue),
          ),
        ],
      ),
    );
  }

  Widget _buildChildSafeEntry(
    BuildContext context,
    AppLocalizations l10n,
    TextTheme textTheme,
  ) {
    return Column(
      crossAxisAlignment: CrossAxisAlignment.stretch,
      children: [
        Container(
          padding: const EdgeInsets.symmetric(
            horizontal: NuboSpacing.s16,
            vertical: NuboSpacing.s8,
          ),
          margin: const EdgeInsets.only(bottom: NuboSpacing.s16),
          decoration: BoxDecoration(
            color: Colors.white.withValues(alpha: 0.78),
            borderRadius: NuboRadius.md,
          ),
          child: Text(
            l10n.childModeNotice,
            style: textTheme.bodySmall,
            textAlign: TextAlign.center,
          ),
        ),
        ElevatedButton.icon(
          onPressed: store.enterGuestMode,
          icon: const Icon(Icons.play_arrow_rounded),
          label: Text(l10n.btnPlayNow),
        ),
      ],
    );
  }

  Widget _buildStandardAuthButtons(
    BuildContext context,
    AppLocalizations l10n,
    TextTheme textTheme,
  ) {
    return Column(
      crossAxisAlignment: CrossAxisAlignment.stretch,
      children: [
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
        ElevatedButton.icon(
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
        const SizedBox(height: NuboSpacing.s12),
        OutlinedButton.icon(
          onPressed: store.isBusy ? null : store.enterGuestMode,
          style: OutlinedButton.styleFrom(
            foregroundColor: NuboColors.inkDark,
            side: BorderSide(
              color: NuboColors.inkDark.withValues(alpha: 0.2),
            ),
            padding: const EdgeInsets.symmetric(
              horizontal: NuboSpacing.s24,
              vertical: NuboSpacing.s16,
            ),
            shape: const RoundedRectangleBorder(
              borderRadius: NuboRadius.pill,
            ),
            textStyle: const TextStyle(
              fontSize: 14,
              fontWeight: FontWeight.w600,
            ),
          ),
          icon: const Icon(Icons.person_outline_rounded),
          label: Text(l10n.continueAsGuest),
        ),
        const SizedBox(height: NuboSpacing.s8),
        Text(
          l10n.guestNotice,
          style: textTheme.bodySmall,
          textAlign: TextAlign.center,
        ),
      ],
    );
  }
}
