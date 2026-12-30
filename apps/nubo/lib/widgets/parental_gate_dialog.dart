import 'dart:math';

import 'package:flutter/material.dart';

import '../core/l10n/app_localizations.dart';
import '../core/theme/nubo_theme.dart';

/// Grown-up verification dialog required before real-money purchases when
/// Nubo is running in child-safe mode (Google Play Families Policy).
class ParentalGateDialog extends StatefulWidget {
  const ParentalGateDialog({super.key});

  /// Returns `true` if a parent/guardian passes the gate.
  static Future<bool> show(BuildContext context) async {
    final result = await showDialog<bool>(
      context: context,
      builder: (_) => const ParentalGateDialog(),
    );
    return result ?? false;
  }

  @override
  State<ParentalGateDialog> createState() => _ParentalGateDialogState();
}

class _ParentalGateDialogState extends State<ParentalGateDialog> {
  final TextEditingController _controller = TextEditingController();
  late final int _a;
  late final int _b;
  bool _wrong = false;

  @override
  void initState() {
    super.initState();
    final rng = Random();
    _a = 4 + rng.nextInt(6); // 4..9
    _b = 4 + rng.nextInt(6); // 4..9
  }

  @override
  void dispose() {
    _controller.dispose();
    super.dispose();
  }

  void _check() {
    final value = int.tryParse(_controller.text.trim());
    if (value == _a * _b) {
      Navigator.pop(context, true);
    } else {
      setState(() => _wrong = true);
    }
  }

  @override
  Widget build(BuildContext context) {
    final l10n = AppLocalizations.of(context);
    return AlertDialog(
      backgroundColor: NuboColors.creamBg,
      shape: const RoundedRectangleBorder(borderRadius: NuboRadius.lg),
      title: Text(l10n.parentalGateTitle),
      content: Column(
        mainAxisSize: MainAxisSize.min,
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Text(
            l10n.parentalGateBody(_a, _b),
            style: Theme.of(context).textTheme.bodyMedium,
          ),
          const SizedBox(height: NuboSpacing.s16),
          TextField(
            controller: _controller,
            keyboardType: TextInputType.number,
            autofocus: true,
            onSubmitted: (_) => _check(),
            decoration: InputDecoration(
              filled: true,
              fillColor: Colors.white,
              border: const OutlineInputBorder(
                borderRadius: NuboRadius.md,
              ),
              errorText: _wrong ? l10n.parentalGateError : null,
            ),
          ),
        ],
      ),
      actions: [
        TextButton(
          onPressed: () => Navigator.pop(context, false),
          child: Text(l10n.btnCancel),
        ),
        ElevatedButton(
          onPressed: _check,
          child: Text(l10n.btnContinue),
        ),
      ],
    );
  }
}
