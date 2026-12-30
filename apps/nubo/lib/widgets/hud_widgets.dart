import 'package:flutter/material.dart';

import '../core/theme/nubo_theme.dart';
import 'cozy_ui.dart';

/// Plush 3D game-native currency pill featuring custom-painted Coin/Gem icons,
/// extruded bottom lip, and glossy cream surface.
class CurrencyPill extends StatelessWidget {
  const CurrencyPill({
    super.key,
    required this.amount,
    required this.color,
    this.isGem = false,
    this.emoji,
    this.onTap,
    this.dark = false,
  });

  final int amount;
  final Color color;
  final bool isGem;
  final String? emoji;
  final VoidCallback? onTap;
  final bool dark;

  @override
  Widget build(BuildContext context) {
    final bg = dark ? NuboColors.nightSurface : Colors.white;
    final lip = dark
        ? const Color(0xFF14182B)
        : const Color(0xFFE5D4C3);

    return Material(
      color: Colors.transparent,
      child: InkWell(
        onTap: onTap,
        borderRadius: NuboRadius.pill,
        child: Container(
          padding: const EdgeInsets.symmetric(
            horizontal: NuboSpacing.s12,
            vertical: NuboSpacing.s8,
          ),
          decoration: BoxDecoration(
            color: bg.withValues(alpha: 0.96),
            borderRadius: NuboRadius.pill,
            border: Border.all(
              color: dark
                  ? NuboColors.nightBorder
                  : Colors.white,
              width: 1.5,
            ),
            boxShadow: [
              BoxShadow(color: lip, offset: const Offset(0, 3), blurRadius: 0),
              BoxShadow(
                color: Colors.black.withValues(alpha: dark ? 0.35 : 0.08),
                offset: const Offset(0, 6),
                blurRadius: 12,
              ),
            ],
          ),
          child: Row(
            mainAxisSize: MainAxisSize.min,
            children: [
              if (isGem)
                const CozyGemIcon(size: 18)
              else
                const CozyCoinIcon(size: 18),
              const SizedBox(width: NuboSpacing.s4),
              Text(
                '$amount',
                style: TextStyle(
                  fontFamily: 'Fredoka',
                  fontSize: 14,
                  fontWeight: FontWeight.w600,
                  color: dark ? NuboColors.inkLight : NuboColors.inkDark,
                ),
              ),
              if (onTap != null) ...[
                const SizedBox(width: NuboSpacing.s4),
                Container(
                  width: 18,
                  height: 18,
                  decoration: BoxDecoration(
                    color: color,
                    shape: BoxShape.circle,
                    border: Border.all(color: Colors.white, width: 1.5),
                  ),
                  child: const Icon(Icons.add_rounded, size: 12, color: Colors.white),
                ),
              ],
            ],
          ),
        ),
      ),
    );
  }
}

/// Plush capsule need meter with icon medallion, glowing liquid gradient fill,
/// and subtle highlight streak.
class StatPill extends StatelessWidget {
  const StatPill({
    super.key,
    required this.icon,
    required this.label,
    required this.value,
    this.dark = false,
  });

  final IconData icon;
  final String label;
  final double value; // 0..100
  final bool dark;

  Color get _barColor {
    if (value >= 65) return NuboColors.sageHealthy;
    if (value >= 35) return NuboColors.honeyPrimary;
    return NuboColors.coralAlert;
  }

  Color get _barDark {
    if (value >= 65) return NuboColors.sageDark;
    if (value >= 35) return NuboColors.honeyDark;
    return NuboColors.coralDark;
  }

  @override
  Widget build(BuildContext context) {
    final bg = dark ? NuboColors.nightSurface : Colors.white;
    final lip = dark ? const Color(0xFF14182B) : const Color(0xFFE5D4C3);
    final pct = (value / 100.0).clamp(0.0, 1.0);

    return Container(
      width: 78,
      padding: const EdgeInsets.symmetric(
        horizontal: NuboSpacing.s8,
        vertical: NuboSpacing.s8,
      ),
      decoration: BoxDecoration(
        color: bg.withValues(alpha: 0.94),
        borderRadius: NuboRadius.md,
        border: Border.all(
          color: dark ? NuboColors.nightBorder : Colors.white,
          width: 1.5,
        ),
        boxShadow: [
          BoxShadow(color: lip, offset: const Offset(0, 3), blurRadius: 0),
          BoxShadow(
            color: Colors.black.withValues(alpha: dark ? 0.32 : 0.08),
            offset: const Offset(0, 6),
            blurRadius: 10,
          ),
        ],
      ),
      child: Column(
        mainAxisSize: MainAxisSize.min,
        children: [
          Row(
            mainAxisSize: MainAxisSize.min,
            children: [
              Container(
                width: 20,
                height: 20,
                decoration: BoxDecoration(
                  color: _barColor.withValues(alpha: 0.2),
                  shape: BoxShape.circle,
                ),
                child: Icon(icon, size: 12, color: _barDark),
              ),
              const SizedBox(width: NuboSpacing.s4),
              Flexible(
                child: Text(
                  label,
                  maxLines: 1,
                  overflow: TextOverflow.ellipsis,
                  style: TextStyle(
                    fontFamily: 'Fredoka',
                    fontSize: 11,
                    fontWeight: FontWeight.w600,
                    color: dark ? NuboColors.inkLight : NuboColors.inkDark,
                  ),
                ),
              ),
            ],
          ),
          const SizedBox(height: NuboSpacing.s4),
          Container(
            height: 8,
            width: double.infinity,
            decoration: BoxDecoration(
              color: (dark ? Colors.white : NuboColors.inkDark)
                  .withValues(alpha: 0.12),
              borderRadius: NuboRadius.pill,
            ),
            child: FractionallySizedBox(
              alignment: Alignment.centerLeft,
              widthFactor: pct,
              child: Container(
                decoration: BoxDecoration(
                  gradient: LinearGradient(
                    colors: [
                      Color.lerp(_barColor, Colors.white, 0.24)!,
                      _barColor,
                    ],
                  ),
                  borderRadius: NuboRadius.pill,
                ),
              ),
            ),
          ),
        ],
      ),
    );
  }
}

/// Tactile bubble-framed side action button matching Nubo's plush aesthetic.
class QuickActionChip extends StatelessWidget {
  const QuickActionChip({
    super.key,
    required this.icon,
    required this.label,
    required this.onTap,
    this.badge = false,
    this.dark = false,
    this.accent = NuboColors.honeyPrimary,
  });

  final IconData icon;
  final String label;
  final VoidCallback onTap;
  final bool badge;
  final bool dark;
  final Color accent;

  @override
  Widget build(BuildContext context) {
    final bg = dark ? NuboColors.nightSurface : Colors.white;
    final lip = dark ? const Color(0xFF14182B) : const Color(0xFFE5D4C3);

    return Tooltip(
      message: label,
      child: Material(
        color: Colors.transparent,
        child: InkWell(
          onTap: onTap,
          borderRadius: NuboRadius.md,
          child: Stack(
            clipBehavior: Clip.none,
            children: [
              Container(
                width: 48,
                height: 48,
                decoration: BoxDecoration(
                  color: bg.withValues(alpha: 0.94),
                  borderRadius: NuboRadius.md,
                  border: Border.all(
                    color: dark
                        ? NuboColors.nightBorder
                        : Colors.white,
                    width: 1.5,
                  ),
                  boxShadow: [
                    BoxShadow(
                      color: lip,
                      offset: const Offset(0, 3),
                      blurRadius: 0,
                    ),
                    BoxShadow(
                      color: Colors.black.withValues(alpha: dark ? 0.35 : 0.1),
                      offset: const Offset(0, 6),
                      blurRadius: 10,
                    ),
                  ],
                ),
                child: Center(
                  child: Container(
                    width: 32,
                    height: 32,
                    decoration: BoxDecoration(
                      color: accent.withValues(alpha: dark ? 0.28 : 0.16),
                      borderRadius: NuboRadius.sm,
                    ),
                    child: Icon(
                      icon,
                      size: 19,
                      color: dark ? NuboColors.inkLight : accent,
                    ),
                  ),
                ),
              ),
              if (badge)
                Positioned(
                  right: -2,
                  top: -2,
                  child: Container(
                    width: 14,
                    height: 14,
                    decoration: BoxDecoration(
                      color: NuboColors.coralAlert,
                      shape: BoxShape.circle,
                      border: Border.all(color: Colors.white, width: 2),
                    ),
                  ),
                ),
            ],
          ),
        ),
      ),
    );
  }
}
