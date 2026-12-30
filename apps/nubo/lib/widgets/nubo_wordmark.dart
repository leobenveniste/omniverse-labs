import 'package:flutter/material.dart';

import '../core/theme/nubo_theme.dart';

/// Playful 3D cloud-inspired "Nubo" wordmark matching Nubo's cozy pastel palette.
/// Features rounded Fredoka lettering, soft honey-to-berry depth shadow, crisp
/// outline, creamy inner gradient, and subtle floating golden sparkles.
class NuboWordmark extends StatelessWidget {
  const NuboWordmark({
    super.key,
    this.text = 'Nubo',
    this.fontSize = 56,
  });

  final String text;
  final double fontSize;

  @override
  Widget build(BuildContext context) {
    final baseStyle = TextStyle(
      fontFamily: 'Fredoka',
      fontSize: fontSize,
      fontWeight: FontWeight.w600,
      letterSpacing: 1.5,
      height: 1.05,
    );

    return Semantics(
      header: true,
      label: text,
      child: ExcludeSemantics(
        child: Stack(
          alignment: Alignment.center,
          clipBehavior: Clip.none,
          children: [
            // Soft flanking sparkles
            const Positioned(
              left: -26,
              top: 2,
              child: _SparkleDot(size: 16, color: NuboColors.goldCoin),
            ),
            const Positioned(
              right: -24,
              bottom: 6,
              child: _SparkleDot(size: 14, color: NuboColors.honeyPrimary),
            ),
            const Positioned(
              right: -12,
              top: -6,
              child: _SparkleDot(size: 10, color: NuboColors.berryGem),
            ),
            // Deep soft warm shadow offset for 3D puffy lift
            Transform.translate(
              offset: const Offset(0, 5),
              child: Text(
                text,
                style: baseStyle.copyWith(
                  foreground: Paint()
                    ..style = PaintingStyle.stroke
                    ..strokeWidth = 10
                    ..strokeJoin = StrokeJoin.round
                    ..color = NuboColors.honeyDark.withValues(alpha: 0.28),
                ),
              ),
            ),
            // Warm honey-ink outer stroke
            Text(
              text,
              style: baseStyle.copyWith(
                foreground: Paint()
                  ..style = PaintingStyle.stroke
                  ..strokeWidth = 9
                  ..strokeJoin = StrokeJoin.round
                  ..color = NuboColors.inkDark,
              ),
            ),
            // Soft white-to-warm-cream gradient fill
            ShaderMask(
              shaderCallback: (bounds) => const LinearGradient(
                begin: Alignment.topCenter,
                end: Alignment.bottomCenter,
                colors: [
                  Colors.white,
                  Color(0xFFFFF4E6),
                  Color(0xFFFFE5D4),
                ],
              ).createShader(bounds),
              child: Text(
                text,
                style: baseStyle.copyWith(color: Colors.white),
              ),
            ),
          ],
        ),
      ),
    );
  }
}

class _SparkleDot extends StatelessWidget {
  const _SparkleDot({required this.size, required this.color});

  final double size;
  final Color color;

  @override
  Widget build(BuildContext context) {
    return CustomPaint(
      size: Size.square(size),
      painter: _FourPointStarPainter(color: color),
    );
  }
}

class _FourPointStarPainter extends CustomPainter {
  const _FourPointStarPainter({required this.color});

  final Color color;

  @override
  void paint(Canvas canvas, Size size) {
    final cx = size.width / 2;
    final cy = size.height / 2;
    final r = size.width / 2;
    final inner = r * 0.28;
    final path = Path()
      ..moveTo(cx, cy - r)
      ..lineTo(cx + inner, cy - inner)
      ..lineTo(cx + r, cy)
      ..lineTo(cx + inner, cy + inner)
      ..lineTo(cx, cy + r)
      ..lineTo(cx - inner, cy + inner)
      ..lineTo(cx - r, cy)
      ..lineTo(cx - inner, cy - inner)
      ..close();
    canvas.drawPath(path, Paint()..color = color);
  }

  @override
  bool shouldRepaint(covariant _FourPointStarPainter oldDelegate) =>
      oldDelegate.color != color;
}
