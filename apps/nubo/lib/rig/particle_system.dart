import 'dart:math';

import 'package:flutter/material.dart';

enum ParticleKind { sparkle, heart, bubble, raindrop, zzz, sakura, firefly }

class Particle {
  Particle({
    required this.x,
    required this.y,
    required this.vx,
    required this.vy,
    required this.size,
    required this.life,
    required this.maxLife,
    required this.kind,
    required this.color,
  });

  double x;
  double y;
  double vx;
  double vy;
  double size;
  double life;
  double maxLife;
  ParticleKind kind;
  Color color;

  double get progress => (life / maxLife).clamp(0.0, 1.0);
  double get opacity => (1.0 - progress).clamp(0.0, 1.0);
}

class ParticlePainter extends CustomPainter {
  ParticlePainter(this.particles);

  final List<Particle> particles;

  @override
  void paint(Canvas canvas, Size size) {
    final paint = Paint()..style = PaintingStyle.fill;

    for (final p in particles) {
      final pos = Offset(p.x, p.y);
      final alpha = p.opacity;
      if (alpha <= 0.01) continue;

      switch (p.kind) {
        case ParticleKind.bubble:
          paint.color = Colors.white.withValues(alpha: alpha * 0.45);
          canvas.drawCircle(pos, p.size, paint);
          final stroke = Paint()
            ..style = PaintingStyle.stroke
            ..strokeWidth = 1.6
            ..color = Colors.white.withValues(alpha: alpha * 0.9);
          canvas.drawCircle(pos, p.size, stroke);
          paint.color = Colors.white.withValues(alpha: alpha * 0.95);
          canvas.drawCircle(
            Offset(p.x - p.size * 0.32, p.y - p.size * 0.32),
            p.size * 0.22,
            paint,
          );
          break;
        case ParticleKind.sparkle:
        case ParticleKind.firefly:
          paint.color = p.color.withValues(alpha: alpha);
          _drawStar(canvas, pos, p.size, paint);
          break;
        case ParticleKind.heart:
          paint.color = p.color.withValues(alpha: alpha);
          _drawHeart(canvas, pos, p.size, paint);
          break;
        case ParticleKind.raindrop:
          paint.color = p.color.withValues(alpha: alpha * 0.8);
          canvas.drawOval(
            Rect.fromCenter(center: pos, width: p.size * 0.7, height: p.size * 1.3),
            paint,
          );
          break;
        case ParticleKind.sakura:
          paint.color = p.color.withValues(alpha: alpha * 0.9);
          canvas.save();
          canvas.translate(pos.dx, pos.dy);
          canvas.rotate(p.progress * pi * 2);
          canvas.drawOval(
            Rect.fromCenter(
              center: Offset.zero,
              width: p.size * 1.2,
              height: p.size * 0.65,
            ),
            paint,
          );
          canvas.restore();
          break;
        case ParticleKind.zzz:
          final tp = TextPainter(
            text: TextSpan(
              text: 'Z',
              style: TextStyle(
                fontSize: p.size * 1.8,
                fontWeight: FontWeight.w700,
                color: p.color.withValues(alpha: alpha),
              ),
            ),
            textDirection: TextDirection.ltr,
          )..layout();
          tp.paint(canvas, pos - Offset(tp.width / 2, tp.height / 2));
          break;
      }
    }
  }

  void _drawStar(Canvas canvas, Offset center, double r, Paint paint) {
    final path = Path()
      ..moveTo(center.dx, center.dy - r)
      ..quadraticBezierTo(center.dx, center.dy, center.dx + r, center.dy)
      ..quadraticBezierTo(center.dx, center.dy, center.dx, center.dy + r)
      ..quadraticBezierTo(center.dx, center.dy, center.dx - r, center.dy)
      ..quadraticBezierTo(center.dx, center.dy, center.dx, center.dy - r)
      ..close();
    canvas.drawPath(path, paint);
  }

  void _drawHeart(Canvas canvas, Offset c, double s, Paint paint) {
    final path = Path()
      ..moveTo(c.dx, c.dy + s * 0.6)
      ..cubicTo(
        c.dx - s * 1.1,
        c.dy - s * 0.2,
        c.dx - s * 0.6,
        c.dy - s * 1.0,
        c.dx,
        c.dy - s * 0.3,
      )
      ..cubicTo(
        c.dx + s * 0.6,
        c.dy - s * 1.0,
        c.dx + s * 1.1,
        c.dy - s * 0.2,
        c.dx,
        c.dy + s * 0.6,
      )
      ..close();
    canvas.drawPath(path, paint);
  }

  @override
  bool shouldRepaint(covariant ParticlePainter oldDelegate) => true;
}
