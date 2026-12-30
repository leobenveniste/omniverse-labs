import 'package:flutter/material.dart';

import '../core/theme/nubo_theme.dart';

/// Displays a crisp country flag from flagcdn.com for supported app locales.
/// Maps `en` -> USA (`us`) and `es` -> Argentina (`ar`), with an emoji
/// fallback for offline states and headless widget tests.
class LanguageFlag extends StatelessWidget {
  const LanguageFlag({
    super.key,
    required this.localeCode,
    this.width = 28,
    this.height = 20,
  });

  final String localeCode;
  final double width;
  final double height;

  String get _countryCode => localeCode == 'es' ? 'ar' : 'us';
  String get _fallbackEmoji => localeCode == 'es' ? '🇦🇷' : '🇺🇸';
  String get _semanticLabel =>
      localeCode == 'es' ? 'Español (Argentina)' : 'English (United States)';

  @override
  Widget build(BuildContext context) {
    final url = 'https://flagcdn.com/w80/$_countryCode.png';

    return Semantics(
      image: true,
      label: _semanticLabel,
      child: Container(
        width: width,
        height: height,
        decoration: BoxDecoration(
          borderRadius: BorderRadius.circular(NuboSpacing.s4),
          border: Border.all(
            color: NuboColors.inkDark.withValues(alpha: 0.12),
            width: 1,
          ),
        ),
        clipBehavior: Clip.antiAlias,
        child: Image.network(
          url,
          width: width,
          height: height,
          fit: BoxFit.cover,
          gaplessPlayback: true,
          errorBuilder: (context, error, stackTrace) => Center(
            child: Text(
              _fallbackEmoji,
              style: TextStyle(fontSize: height * 0.75, height: 1),
            ),
          ),
        ),
      ),
    );
  }
}
