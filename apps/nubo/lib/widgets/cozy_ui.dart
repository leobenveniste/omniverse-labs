import 'package:flutter/material.dart';

import '../core/theme/nubo_theme.dart';

/// Tactile 3D plush pill button matching Nubo's soft toy aesthetic.
/// Features an extruded bottom lip that depresses on press, a glossy top
/// highlight rim, and rounded Fredoka typography.
class CozyButton extends StatefulWidget {
  const CozyButton({
    super.key,
    required this.label,
    required this.onPressed,
    this.icon,
    this.color = NuboColors.honeyPrimary,
    this.lipColor = NuboColors.honeyDark,
    this.foregroundColor = NuboColors.inkDark,
    this.padding = const EdgeInsets.symmetric(
      horizontal: NuboSpacing.s24,
      vertical: NuboSpacing.s12,
    ),
    this.expand = false,
  });

  final String label;
  final VoidCallback? onPressed;
  final IconData? icon;
  final Color color;
  final Color lipColor;
  final Color foregroundColor;
  final EdgeInsetsGeometry padding;
  final bool expand;

  @override
  State<CozyButton> createState() => _CozyButtonState();
}

class _CozyButtonState extends State<CozyButton> {
  bool _pressed = false;

  @override
  Widget build(BuildContext context) {
    final enabled = widget.onPressed != null;
    final lip = enabled ? 4.0 : 2.0;
    final offset = (_pressed && enabled) ? lip - 1.0 : 0.0;

    final child = GestureDetector(
      onTapDown: enabled ? (_) => setState(() => _pressed = true) : null,
      onTapUp: enabled ? (_) => setState(() => _pressed = false) : null,
      onTapCancel: enabled ? () => setState(() => _pressed = false) : null,
      onTap: widget.onPressed,
      child: AnimatedContainer(
        duration: const Duration(milliseconds: 90),
        margin: EdgeInsets.only(top: offset, bottom: lip - offset),
        padding: widget.padding,
        decoration: BoxDecoration(
          gradient: LinearGradient(
            begin: Alignment.topCenter,
            end: Alignment.bottomCenter,
            colors: enabled
                ? [
                    Color.lerp(widget.color, Colors.white, 0.22)!,
                    widget.color,
                  ]
                : [
                    Colors.grey.shade300,
                    Colors.grey.shade400,
                  ],
          ),
          borderRadius: NuboRadius.pill,
          border: Border.all(
            color: Colors.white.withValues(alpha: enabled ? 0.55 : 0.2),
            width: 1.5,
          ),
          boxShadow: [
            BoxShadow(
              color: enabled ? widget.lipColor : Colors.grey.shade500,
              offset: Offset(0, lip - offset),
              blurRadius: 0,
            ),
            if (enabled && !_pressed)
              BoxShadow(
                color: widget.lipColor.withValues(alpha: 0.28),
                offset: const Offset(0, 8),
                blurRadius: 14,
              ),
          ],
        ),
        child: Row(
          mainAxisSize: widget.expand ? MainAxisSize.max : MainAxisSize.min,
          mainAxisAlignment: MainAxisAlignment.center,
          children: [
            if (widget.icon != null) ...[
              Icon(
                widget.icon,
                size: 20,
                color: enabled ? widget.foregroundColor : Colors.black45,
              ),
              const SizedBox(width: NuboSpacing.s8),
            ],
            Text(
              widget.label,
              style: TextStyle(
                fontFamily: 'Fredoka',
                fontSize: 15,
                fontWeight: FontWeight.w600,
                color: enabled ? widget.foregroundColor : Colors.black45,
              ),
            ),
          ],
        ),
      ),
    );

    return widget.expand ? SizedBox(width: double.infinity, child: child) : child;
  }
}

/// Custom-painted glossy gold coin icon matching Nubo's cozy 3D style.
class CozyCoinIcon extends StatelessWidget {
  const CozyCoinIcon({super.key, this.size = 20});

  final double size;

  @override
  Widget build(BuildContext context) {
    return CustomPaint(size: Size.square(size), painter: _CoinPainter());
  }
}

class _CoinPainter extends CustomPainter {
  @override
  void paint(Canvas canvas, Size size) {
    final c = Offset(size.width / 2, size.height / 2);
    final r = size.width / 2;

    // Extruded rim
    canvas.drawCircle(
      c + Offset(0, r * 0.1),
      r * 0.9,
      Paint()..color = NuboColors.goldDark,
    );
    // Main coin body
    canvas.drawCircle(
      c,
      r * 0.9,
      Paint()
        ..shader = const LinearGradient(
          begin: Alignment.topLeft,
          end: Alignment.bottomRight,
          colors: [Color(0xFFFFEA70), NuboColors.goldCoin, Color(0xFFE09F00)],
        ).createShader(Rect.fromCircle(center: c, radius: r * 0.9)),
    );
    // Inner engraved ring
    canvas.drawCircle(
      c,
      r * 0.64,
      Paint()
        ..style = PaintingStyle.stroke
        ..strokeWidth = r * 0.12
        ..color = NuboColors.goldDark.withValues(alpha: 0.45),
    );
    // Tiny sparkle star center
    final sr = r * 0.34;
    final p = Path()
      ..moveTo(c.dx, c.dy - sr)
      ..lineTo(c.dx + sr * 0.32, c.dy - sr * 0.32)
      ..lineTo(c.dx + sr, c.dy)
      ..lineTo(c.dx + sr * 0.32, c.dy + sr * 0.32)
      ..lineTo(c.dx, c.dy + sr)
      ..lineTo(c.dx - sr * 0.32, c.dy + sr * 0.32)
      ..lineTo(c.dx - sr, c.dy)
      ..lineTo(c.dx - sr * 0.32, c.dy - sr * 0.32)
      ..close();
    canvas.drawPath(p, Paint()..color = Colors.white.withValues(alpha: 0.9));
  }

  @override
  bool shouldRepaint(covariant CustomPainter oldDelegate) => false;
}

/// Custom-painted faceted berry gem icon matching Nubo's cozy 3D style.
class CozyGemIcon extends StatelessWidget {
  const CozyGemIcon({super.key, this.size = 20});

  final double size;

  @override
  Widget build(BuildContext context) {
    return CustomPaint(size: Size.square(size), painter: _GemPainter());
  }
}

class _GemPainter extends CustomPainter {
  @override
  void paint(Canvas canvas, Size size) {
    final w = size.width;
    final h = size.height;
    final outer = Path()
      ..moveTo(w * 0.28, h * 0.14)
      ..lineTo(w * 0.72, h * 0.14)
      ..lineTo(w * 0.94, h * 0.42)
      ..lineTo(w * 0.5, h * 0.92)
      ..lineTo(w * 0.06, h * 0.42)
      ..close();

    // Base shadow/gradient
    canvas.drawPath(
      outer,
      Paint()
        ..shader = const LinearGradient(
          begin: Alignment.topCenter,
          end: Alignment.bottomCenter,
          colors: [Color(0xFFCBB2F5), NuboColors.berryGem, NuboColors.berryGemDark],
        ).createShader(Rect.fromLTWH(0, 0, w, h)),
    );
    // Top bright facet
    final topFacet = Path()
      ..moveTo(w * 0.28, h * 0.14)
      ..lineTo(w * 0.72, h * 0.14)
      ..lineTo(w * 0.62, h * 0.42)
      ..lineTo(w * 0.38, h * 0.42)
      ..close();
    canvas.drawPath(
      topFacet,
      Paint()..color = Colors.white.withValues(alpha: 0.48),
    );
    // Side facet sheen
    final leftFacet = Path()
      ..moveTo(w * 0.06, h * 0.42)
      ..lineTo(w * 0.38, h * 0.42)
      ..lineTo(w * 0.5, h * 0.92)
      ..close();
    canvas.drawPath(
      leftFacet,
      Paint()..color = Colors.white.withValues(alpha: 0.18),
    );
    // Outline
    canvas.drawPath(
      outer,
      Paint()
        ..style = PaintingStyle.stroke
        ..strokeWidth = w * 0.06
        ..strokeJoin = StrokeJoin.round
        ..color = NuboColors.berryGemDark.withValues(alpha: 0.55),
    );
  }

  @override
  bool shouldRepaint(covariant CustomPainter oldDelegate) => false;
}

/// Plush rounded modal sheet wrapper used by Wardrobe, Quests, Achievements,
/// Arcade Drawer, and Settings for unified game-native styling.
class CozySheetFrame extends StatelessWidget {
  const CozySheetFrame({
    super.key,
    required this.title,
    required this.child,
    this.trailing,
    this.accent = NuboColors.honeyPrimary,
  });

  final String title;
  final Widget child;
  final Widget? trailing;
  final Color accent;

  @override
  Widget build(BuildContext context) {
    return Container(
      decoration: const BoxDecoration(
        gradient: LinearGradient(
          begin: Alignment.topCenter,
          end: Alignment.bottomCenter,
          colors: [Color(0xFFFFFCF8), NuboColors.creamBg],
        ),
        borderRadius: BorderRadius.vertical(top: Radius.circular(32)),
        border: Border(
          top: BorderSide(color: Colors.white, width: 2),
        ),
        boxShadow: [
          BoxShadow(
            color: Colors.black26,
            blurRadius: 24,
            offset: Offset(0, -4),
          ),
        ],
      ),
      child: SafeArea(
        top: false,
        child: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            const SizedBox(height: NuboSpacing.s12),
            Container(
              width: 44,
              height: 5,
              decoration: BoxDecoration(
                color: accent.withValues(alpha: 0.45),
                borderRadius: NuboRadius.pill,
              ),
            ),
            Padding(
              padding: const EdgeInsets.fromLTRB(
                NuboSpacing.s24,
                NuboSpacing.s16,
                NuboSpacing.s24,
                NuboSpacing.s12,
              ),
              child: Row(
                children: [
                  Text(
                    title,
                    style: const TextStyle(
                      fontFamily: 'Fredoka',
                      fontSize: 22,
                      fontWeight: FontWeight.w600,
                      color: NuboColors.inkDark,
                    ),
                  ),
                  const Spacer(),
                  ?trailing,
                ],
              ),
            ),
            Flexible(child: child),
          ],
        ),
      ),
    );
  }
}
