import 'package:flutter/material.dart';

import '../../controllers/nubo_store.dart';
import '../../core/l10n/app_localizations.dart';
import '../../core/theme/nubo_theme.dart';
import '../../widgets/language_flag.dart';

class SettingsSheet extends StatelessWidget {
  const SettingsSheet({super.key, required this.store});

  final NuboStore store;

  @override
  Widget build(BuildContext context) {
    final l10n = AppLocalizations.of(context);

    return AnimatedBuilder(
      animation: store,
      builder: (context, _) => Container(
        padding: const EdgeInsets.all(NuboSpacing.s24),
        decoration: const BoxDecoration(
          color: NuboColors.creamBg,
          borderRadius: BorderRadius.vertical(top: Radius.circular(28)),
        ),
        child: SafeArea(
          top: false,
          child: Column(
            mainAxisSize: MainAxisSize.min,
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Row(
                children: [
                  Text(
                    l10n.settingsTitle,
                    style: Theme.of(context).textTheme.titleMedium,
                  ),
                  const Spacer(),
                  if (store.isGuest)
                    Chip(
                      label: Text(l10n.guestBadge),
                      backgroundColor:
                          NuboColors.honeyPrimary.withValues(alpha: 0.2),
                    )
                  else if (store.cloud.isFirebaseReady)
                    Chip(
                      label: Text(l10n.cloudSyncActive),
                      backgroundColor:
                          NuboColors.sageHealthy.withValues(alpha: 0.16),
                    ),
                ],
              ),
              const SizedBox(height: NuboSpacing.s16),
              SwitchListTile(
                contentPadding: EdgeInsets.zero,
                title: Text(l10n.toggleSound),
                value: store.feedback.soundEnabled,
                onChanged: store.toggleSound,
              ),
              SwitchListTile(
                contentPadding: EdgeInsets.zero,
                title: Text(l10n.toggleHaptics),
                value: store.feedback.hapticsEnabled,
                onChanged: store.toggleHaptics,
              ),
              ListTile(
                contentPadding: EdgeInsets.zero,
                title: Text(l10n.toggleLanguage),
                trailing: SegmentedButton<String>(
                  segments: const [
                    ButtonSegment(
                      value: 'en',
                      tooltip: 'English (United States)',
                      label: LanguageFlag(localeCode: 'en'),
                    ),
                    ButtonSegment(
                      value: 'es',
                      tooltip: 'Español (Argentina)',
                      label: LanguageFlag(localeCode: 'es'),
                    ),
                  ],
                  selected: {store.localeCode},
                  onSelectionChanged: (s) {
                    store.feedback.tap();
                    store.setLocale(s.first);
                  },
                ),
              ),
              const Divider(),
              ListTile(
                contentPadding: EdgeInsets.zero,
                leading: const Icon(Icons.restore_rounded),
                title: Text(l10n.btnRestorePurchases),
                onTap: () async {
                  await store.billing.restorePurchases();
                  if (context.mounted) Navigator.pop(context);
                },
              ),
              if (store.isGuest && !store.isChildMode)
                ListTile(
                  contentPadding: EdgeInsets.zero,
                  leading: const Icon(
                    Icons.cloud_upload_rounded,
                    color: NuboColors.honeyDark,
                  ),
                  title: Text(l10n.btnSignInSave),
                  onTap: () async {
                    Navigator.pop(context);
                    try {
                      await store.signInWithGoogle();
                    } catch (e) {
                      if (!context.mounted) return;
                      ScaffoldMessenger.of(context).showSnackBar(
                        SnackBar(content: Text(e.toString())),
                      );
                    }
                  },
                ),
              ListTile(
                contentPadding: EdgeInsets.zero,
                leading: const Icon(Icons.logout_rounded),
                title: Text(l10n.btnSignOut),
                onTap: () async {
                  Navigator.pop(context);
                  await store.signOut();
                },
              ),
              if (!store.isGuest)
                ListTile(
                contentPadding: EdgeInsets.zero,
                leading: const Icon(
                  Icons.delete_forever_rounded,
                  color: NuboColors.coralAlert,
                ),
                title: Text(
                  l10n.btnDeleteAccount,
                  style: const TextStyle(color: NuboColors.coralAlert),
                ),
                onTap: () async {
                  final confirmed = await showDialog<bool>(
                    context: context,
                    builder: (ctx) => AlertDialog(
                      title: Text(l10n.deleteAccountConfirmTitle),
                      content: Text(l10n.deleteAccountConfirmBody),
                      actions: [
                        TextButton(
                          onPressed: () => Navigator.pop(ctx, false),
                          child: Text(l10n.btnCancel),
                        ),
                        ElevatedButton(
                          style: ElevatedButton.styleFrom(
                            backgroundColor: NuboColors.coralAlert,
                            foregroundColor: Colors.white,
                          ),
                          onPressed: () => Navigator.pop(ctx, true),
                          child: Text(l10n.btnDelete),
                        ),
                      ],
                    ),
                  );
                  if (confirmed == true && context.mounted) {
                    Navigator.pop(context);
                    await store.deleteAccount();
                  }
                },
              ),
            ],
          ),
        ),
      ),
    );
  }
}
