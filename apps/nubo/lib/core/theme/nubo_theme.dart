import 'package:flutter/material.dart';

/// UI/UX Pro Max Design System Tokens for Nubo.
/// - Strict 4px/8px grid (4, 8, 12, 16, 24, 32)
/// - Max 3 font weights (400, 600, 700)
/// - Max 4 type sizes per view (28, 18, 14, 12)
/// - WCAG AA contrast enforced
class NuboColors {
  NuboColors._();

  // Brand & Accents
  static const Color honeyPrimary = Color(0xFFF4A261);
  static const Color honeyDark = Color(0xFFE07A33);
  static const Color berryGem = Color(0xFF9B72CF);
  static const Color berryGemDark = Color(0xFF7B4FB3);
  static const Color sageHealthy = Color(0xFF56B865);
  static const Color coralAlert = Color(0xFFE95F5F);
  static const Color skyBlue = Color(0xFF5AA9E6);
  static const Color goldCoin = Color(0xFFF5B700);
  static const Color blushPink = Color(0xFFFF8FA3);

  // Cozy Surfaces (Day)
  static const Color creamBg = Color(0xFFFFF8F0);
  static const Color apricotBg = Color(0xFFFFE8D6);
  static const Color lavenderBg = Color(0xFFEBE8FA);
  static const Color spaBg = Color(0xFFE4F4F3);
  static const Color surfaceLight = Color(0xFFFFFFFF);
  static const Color surfaceTint = Color(0xFFF7EFE6);

  // Cozy Surfaces (Night)
  static const Color nightIndigo = Color(0xFF1F243B);
  static const Color nightSurface = Color(0xFF2B314E);
  static const Color nightBorder = Color(0xFF3E466C);

  // Text Ink (WCAG AA >= 4.5:1)
  static const Color inkDark = Color(0xFF2A2D34);
  static const Color inkMuted = Color(0xFF5D6270);
  static const Color inkLight = Color(0xFFF8F9FC);
  static const Color inkLightMuted = Color(0xFFC5CBE0);
}

class NuboSpacing {
  NuboSpacing._();

  static const double s4 = 4.0;
  static const double s8 = 8.0;
  static const double s12 = 12.0;
  static const double s16 = 16.0;
  static const double s24 = 24.0;
  static const double s32 = 32.0;
}

class NuboRadius {
  NuboRadius._();

  static const BorderRadius sm = BorderRadius.all(Radius.circular(12));
  static const BorderRadius md = BorderRadius.all(Radius.circular(16));
  static const BorderRadius lg = BorderRadius.all(Radius.circular(24));
  static const BorderRadius pill = BorderRadius.all(Radius.circular(999));
}

class NuboTheme {
  NuboTheme._();

  static ThemeData lightTheme() {
    const colorScheme = ColorScheme.light(
      primary: NuboColors.honeyPrimary,
      onPrimary: NuboColors.inkDark,
      secondary: NuboColors.berryGem,
      onSecondary: Colors.white,
      surface: NuboColors.surfaceLight,
      onSurface: NuboColors.inkDark,
      error: NuboColors.coralAlert,
      onError: Colors.white,
    );

    return ThemeData(
      useMaterial3: true,
      colorScheme: colorScheme,
      scaffoldBackgroundColor: NuboColors.creamBg,
      textTheme: const TextTheme(
        displaySmall: TextStyle(
          fontSize: 28,
          fontWeight: FontWeight.w700,
          color: NuboColors.inkDark,
          height: 1.2,
        ),
        titleMedium: TextStyle(
          fontSize: 18,
          fontWeight: FontWeight.w700,
          color: NuboColors.inkDark,
          height: 1.25,
        ),
        bodyMedium: TextStyle(
          fontSize: 14,
          fontWeight: FontWeight.w600,
          color: NuboColors.inkDark,
          height: 1.35,
        ),
        bodySmall: TextStyle(
          fontSize: 12,
          fontWeight: FontWeight.w400,
          color: NuboColors.inkMuted,
          height: 1.3,
        ),
      ),
      elevatedButtonTheme: ElevatedButtonThemeData(
        style: ElevatedButton.styleFrom(
          backgroundColor: NuboColors.honeyPrimary,
          foregroundColor: NuboColors.inkDark,
          elevation: 0,
          padding: const EdgeInsets.symmetric(
            horizontal: NuboSpacing.s24,
            vertical: NuboSpacing.s16,
          ),
          shape: const RoundedRectangleBorder(borderRadius: NuboRadius.pill),
          textStyle: const TextStyle(fontSize: 14, fontWeight: FontWeight.w700),
        ),
      ),
      cardTheme: const CardThemeData(
        color: NuboColors.surfaceLight,
        elevation: 0,
        shape: RoundedRectangleBorder(borderRadius: NuboRadius.lg),
        margin: EdgeInsets.zero,
      ),
    );
  }
}
