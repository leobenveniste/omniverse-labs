import 'package:flutter/material.dart';

import '../core/theme/nubo_theme.dart';

class CurrencyPill extends StatelessWidget {
  const CurrencyPill({
    super.key,
    required this.emoji,
    required this.amount,
    required this.color,
    this.onTap,
    this.dark = false,
  });

  final String emoji;
  final int amount;
  final Color color;
  final VoidCallback? onTap;
  final bool dark;

  @override
  Widget build(BuildContext context) {
    return Material(
      color: (dark ? NuboColors.nightSurface : Colors.white)
          .withValues(alpha: dark ? 0.9 : 0.92),
      borderRadius: NuboRadius.pill,
      child: InkWell(
        onTap: onTap,
        borderRadius: NuboRadius.pill,
        child: Padding(
          padding: const EdgeInsets.symmetric(
            horizontal: NuboSpacing.s12,
            vertical: NuboSpacing.s8,
          ),
          child: Row(
            mainAxisSize: MainAxisSize.min,
            children: [
              Text(emoji, style: const TextStyle(fontSize: 14)),
              const SizedBox(width: NuboSpacing.s4),
              Text(
                '$amount',
                style: TextStyle(
                  fontSize: 14,
                  fontWeight: FontWeight.w700,
                  color: dark ? NuboColors.inkLight : NuboColors.inkDark,
                ),
              ),
              if (onTap != null) ...[
                const SizedBox(width: NuboSpacing.s4),
                Icon(Icons.add_circle_rounded, size: 16, color: color),
              ],
            ],
          ),
        ),
      ),
    );
  }
}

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

  @override
  Widget build(BuildContext context) {
    return Container(
      padding: const EdgeInsets.symmetric(
        horizontal: NuboSpacing.s8,
        vertical: NuboSpacing.s8,
      ),
      decoration: BoxDecoration(
        color: (dark ? NuboColors.nightSurface : Colors.white)
            .withValues(alpha: dark ? 0.85 : 0.88),
        borderRadius: NuboRadius.md,
      ),
      child: Column(
        mainAxisSize: MainAxisSize.min,
        children: [
          Row(
            mainAxisSize: MainAxisSize.min,
            children: [
              Icon(icon, size: 14, color: _barColor),
              const SizedBox(width: NuboSpacing.s4),
              Text(
                label,
                style: TextStyle(
                  fontSize: 12,
                  fontWeight: FontWeight.w600,
                  color: dark ? NuboColors.inkLight : NuboColors.inkDark,
                ),
              ),
            ],
          ),
          const SizedBox(height: NuboSpacing.s4),
          SizedBox(
            width: 56,
            child: ClipRRect(
              borderRadius: NuboRadius.pill,
              child: LinearProgressIndicator(
                value: (value / 100.0).clamp(0.0, 1.0),
                minHeight: 6,
                backgroundColor:
                    (dark ? Colors.white : NuboColors.inkDark).withValues(alpha: 0.12),
                valueColor: AlwaysStoppedAnimation<Color>(_barColor),
              ),
            ),
          ),
        ],
      ),
    );
  }
}

class QuickActionChip extends StatelessWidget {
  const QuickActionChip({
    super.key,
    required this.icon,
    required this.label,
    required this.onTap,
    this.badge = false,
    this.dark = false,
  });

  final IconData icon;
  final String label;
  final VoidCallback onTap;
  final bool badge;
  final bool dark;

  @override
  Widget build(BuildContext context) {
    return Tooltip(
      message: label,
      child: Material(
        color: (dark ? NuboColors.nightSurface : Colors.white)
            .withValues(alpha: 0.9),
        borderRadius: NuboRadius.md,
        child: InkWell(
          onTap: onTap,
          borderRadius: NuboRadius.md,
          child: Stack(
            clipBehavior: Clip.none,
            children: [
              Padding(
                padding: const EdgeInsets.all(NuboSpacing.s12),
                child: Icon(
                  icon,
                  size: 22,
                  color: dark ? NuboColors.inkLight : NuboColors.inkDark,
                ),
              ),
              if (badge)
                Positioned(
                  right: 6,
                  top: 6,
                  child: Container(
                    width: 8,
                    height: 8,
                    decoration: const BoxDecoration(
                      color: NuboColors.coralAlert,
                      shape: BoxShape.circle,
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
