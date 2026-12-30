import 'package:flutter/material.dart';

/// UI/UX Pro Max Design System Tokens for Nubo.
/// - Strict 4px/8px grid (4, 8, 12, 16, 24, 32)
/// - Max 3 font weights (400, 600, 700)
/// - Max 4 type sizes per view (28, 18, 14, 12)
/// - WCAG AA contrast enforced
/// - Distinct per-room palette accents matching each full-bleed 3D interior
class NuboColors {
  NuboColors._();

  // Brand & Accents
  static const Color honeyPrimary = Color(0xFFF4A261);
  static const Color honeyDark = Color(0xFFD9722A);
  static const Color honeyLight = Color(0xFFFFD8B5);
  static const Color berryGem = Color(0xFF9B72CF);
  static const Color berryGemDark = Color(0xFF6F42AB);
  static const Color sageHealthy = Color(0xFF49B265);
  static const Color sageDark = Color(0xFF2E8547);
  static const Color coralAlert = Color(0xFFE95F5F);
  static const Color coralDark = Color(0xFFC23E3E);
  static const Color skyBlue = Color(0xFF4DA3D9);
  static const Color skyDark = Color(0xFF2C7AB0);
  static const Color goldCoin = Color(0xFFF5B700);
  static const Color goldDark = Color(0xFFC98B00);
  static const Color blushPink = Color(0xFFFF8FA3);

  // Distinct Room Palette Accents
  static const Color roomLivingAccent = Color(0xFFF4A261); // Warm Peach/Honey
  static const Color roomLivingDark = Color(0xFFD9722A);
  static const Color roomKitchenAccent = Color(0xFF52B788); // Pistachio Mint
  static const Color roomKitchenDark = Color(0xFF2D8A62);
  static const Color roomBathAccent = Color(0xFF38A3D1); // Ocean Aqua
  static const Color roomBathDark = Color(0xFF1E7AA3);
  static const Color roomBedDayAccent = Color(0xFFA878E6); // Wisteria Lavender
  static const Color roomBedDayDark = Color(0xFF7B4FB3);
  static const Color roomBedNightAccent = Color(0xFFFFD166); // Moonlight Gold
  static const Color roomBedNightDark = Color(0xFFC99628);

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
  static const Color nightBorder = Color(0xFF4A537E);

  // Text Ink (WCAG AA >= 4.5:1)
  static const Color inkDark = Color(0xFF2A2D34);
  static const Color inkMuted = Color(0xFF5A6070);
  static const Color inkLight = Color(0xFFF8F9FC);
  static const Color inkLightMuted = Color(0xFFC5CBE0);

  static Color roomAccent(int index, {bool isNight = false}) {
    switch (index) {
      case 0:
        return roomLivingAccent;
      case 1:
        return roomKitchenAccent;
      case 2:
        return roomBathAccent;
      case 3:
      default:
        return isNight ? roomBedNightAccent : roomBedDayAccent;
    }
  }

  static Color roomAccentDark(int index, {bool isNight = false}) {
    switch (index) {
      case 0:
        return roomLivingDark;
      case 1:
        return roomKitchenDark;
      case 2:
        return roomBathDark;
      case 3:
      default:
        return isNight ? roomBedNightDark : roomBedDayDark;
    }
  }
}

/// Room-aware lighting profile so Nubo blends naturally into each room's
/// perspective, ambient bounce color, and shadow direction.
class RoomLighting {
  const RoomLighting({
    required this.ambientTint,
    required this.tintAlpha,
    required this.rimColor,
    required this.rimAlignment,
    required this.shadowColor,
    required this.shadowOffsetX,
  });

  final Color ambientTint;
  final double tintAlpha;
  final Color rimColor;
  final Alignment rimAlignment;
  final Color shadowColor;
  final double shadowOffsetX;

  static RoomLighting forRoom(int index, {bool isNight = false}) {
    switch (index) {
      case 0: // Living: golden sunlit window on left
        return const RoomLighting(
          ambientTint: Color(0xFFFFE1B8),
          tintAlpha: 0.08,
          rimColor: Color(0xFFFFF0C8),
          rimAlignment: Alignment(-0.8, -0.7),
          shadowColor: Color(0xFF5C3E24),
          shadowOffsetX: 8,
        );
      case 1: // Kitchen: fresh mint/buttercream overhead daylight
        return const RoomLighting(
          ambientTint: Color(0xFFDFF7EA),
          tintAlpha: 0.07,
          rimColor: Color(0xFFFFF9DE),
          rimAlignment: Alignment(0.2, -0.9),
          shadowColor: Color(0xFF2F4A3E),
          shadowOffsetX: -3,
        );
      case 2: // Spa: cool ocean aqua skylight from upper right
        return const RoomLighting(
          ambientTint: Color(0xFFBCEBF5),
          tintAlpha: 0.11,
          rimColor: Color(0xFFE0FAFF),
          rimAlignment: Alignment(0.5, -0.9),
          shadowColor: Color(0xFF1F4E5F),
          shadowOffsetX: -6,
        );
      case 3:
      default:
        if (isNight) {
          // Bedroom night: cool indigo shadow + warm golden moon lamp overhead
          return const RoomLighting(
            ambientTint: Color(0xFF2E3868),
            tintAlpha: 0.22,
            rimColor: Color(0xFFFFDD88),
            rimAlignment: Alignment(0.0, -1.0),
            shadowColor: Color(0xFF0A0D1C),
            shadowOffsetX: 0,
          );
        }
        // Bedroom day: soft blush-lavender pastel daylight
        return const RoomLighting(
          ambientTint: Color(0xFFEED9FA),
          tintAlpha: 0.09,
          rimColor: Color(0xFFFFE6F2),
          rimAlignment: Alignment(-0.5, -0.8),
          shadowColor: Color(0xFF4F3859),
          shadowOffsetX: 5,
        );
    }
  }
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
          fontFamily: 'Fredoka',
          fontSize: 28,
          fontWeight: FontWeight.w600,
          color: NuboColors.inkDark,
          height: 1.2,
        ),
        titleMedium: TextStyle(
          fontFamily: 'Fredoka',
          fontSize: 18,
          fontWeight: FontWeight.w600,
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
          textStyle: const TextStyle(
            fontFamily: 'Fredoka',
            fontSize: 15,
            fontWeight: FontWeight.w600,
          ),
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
