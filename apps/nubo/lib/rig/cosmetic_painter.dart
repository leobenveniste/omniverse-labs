import 'dart:math';

import 'package:flutter/material.dart';

import '../models/cosmetic_item.dart';
import '../models/pet_state.dart';

/// Per-mood anchor coordinates normalized to the rendered NuboRig image size
/// so hats, glasses, and accessories sit snugly on Nubo's actual head swirl,
/// eyes, and neck across every sprite pose.
class NuboAnchors {
  const NuboAnchors({
    required this.hatTop,
    required this.eyesCenterY,
    required this.eyesSpan,
    required this.neckY,
  });

  final double hatTop;
  final double eyesCenterY;
  final double eyesSpan;
  final double neckY;

  static NuboAnchors forMood(PetMood mood, {bool isEating = false}) {
    if (isEating || mood == PetMood.eating) {
      return const NuboAnchors(
        hatTop: 0.08,
        eyesCenterY: 0.40,
        eyesSpan: 0.34,
        neckY: 0.56,
      );
    }
    switch (mood) {
      case PetMood.happy:
        return const NuboAnchors(
          hatTop: 0.07,
          eyesCenterY: 0.39,
          eyesSpan: 0.34,
          neckY: 0.55,
        );
      case PetMood.sleepy:
        return const NuboAnchors(
          hatTop: 0.11,
          eyesCenterY: 0.43,
          eyesSpan: 0.33,
          neckY: 0.58,
        );
      case PetMood.idle:
      case PetMood.sad:
      case PetMood.eating:
        return const NuboAnchors(
          hatTop: 0.09,
          eyesCenterY: 0.41,
          eyesSpan: 0.33,
          neckY: 0.56,
        );
    }
  }
}

/// Custom-illustrated, 3D-shaded vector cosmetic overlay that actually FITS
/// Nubo instead of pasting flat system emojis on top.
class FittedCosmeticLayer extends StatelessWidget {
  const FittedCosmeticLayer({
    super.key,
    required this.itemId,
    required this.slot,
    required this.width,
    required this.height,
  });

  final String itemId;
  final CosmeticSlot slot;
  final double width;
  final double height;

  @override
  Widget build(BuildContext context) {
    return CustomPaint(
      size: Size(width, height),
      painter: _CosmeticVectorPainter(itemId: itemId, slot: slot),
    );
  }
}

/// Reusable thumbnail widget for Wardrobe cards showing the exact illustrated
/// wearable instead of generic emojis.
class CosmeticPreviewIcon extends StatelessWidget {
  const CosmeticPreviewIcon({
    super.key,
    required this.item,
    this.size = 52,
  });

  final CosmeticItem item;
  final double size;

  @override
  Widget build(BuildContext context) {
    if (item.id == 'hat_none' || item.id == 'acc_none') {
      return Icon(
        Icons.block_rounded,
        size: size * 0.56,
        color: Colors.black26,
      );
    }
    if (item.slot == CosmeticSlot.skin) {
      return Container(
        width: size * 0.82,
        height: size * 0.82,
        decoration: BoxDecoration(
          shape: BoxShape.circle,
          gradient: RadialGradient(
            center: const Alignment(-0.3, -0.35),
            colors: [
              Colors.white,
              item.tint,
              Color.lerp(item.tint, const Color(0xFF4A3B52), 0.18)!,
            ],
          ),
          border: Border.all(
            color: Colors.white.withValues(alpha: 0.85),
            width: 2,
          ),
          boxShadow: [
            BoxShadow(
              color: item.tint.withValues(alpha: 0.55),
              blurRadius: 10,
              offset: const Offset(0, 4),
            ),
          ],
        ),
        child: item.id == 'skin_golden'
            ? const Icon(Icons.auto_awesome_rounded, color: Colors.white, size: 22)
            : null,
      );
    }
    if (item.slot == CosmeticSlot.moodEffect ||
        item.slot == CosmeticSlot.roomTheme) {
      return Container(
        width: size * 0.82,
        height: size * 0.82,
        decoration: BoxDecoration(
          shape: BoxShape.circle,
          gradient: RadialGradient(
            colors: [
              Colors.white,
              item.tint.withValues(alpha: 0.85),
            ],
          ),
          boxShadow: [
            BoxShadow(
              color: item.tint.withValues(alpha: 0.45),
              blurRadius: 8,
              offset: const Offset(0, 3),
            ),
          ],
        ),
        alignment: Alignment.center,
        child: Text(item.emoji, style: TextStyle(fontSize: size * 0.42)),
      );
    }
    return FittedCosmeticLayer(
      itemId: item.id,
      slot: item.slot,
      width: size,
      height: size * 0.72,
    );
  }
}

class _CosmeticVectorPainter extends CustomPainter {
  const _CosmeticVectorPainter({required this.itemId, required this.slot});

  final String itemId;
  final CosmeticSlot slot;

  @override
  void paint(Canvas canvas, Size size) {
    final w = size.width;
    final h = size.height;

    switch (itemId) {
      // ---- HATS ----
      case 'hat_sprout':
        _drawSprout(canvas, w, h);
        break;
      case 'hat_beanie':
        _drawBeanie(canvas, w, h);
        break;
      case 'hat_frog':
        _drawFrogCap(canvas, w, h);
        break;
      case 'hat_beret':
        _drawBeret(canvas, w, h);
        break;
      case 'hat_halo':
        _drawHalo(canvas, w, h);
        break;
      case 'hat_wizard':
        _drawWizardHat(canvas, w, h);
        break;
      case 'hat_crown':
        _drawCrown(canvas, w, h);
        break;

      // ---- EYES / GLASSES ----
      case 'eyes_round_glasses':
        _drawRoundGlasses(canvas, w, h);
        break;
      case 'eyes_shades':
        _drawShades(canvas, w, h);
        break;
      case 'eyes_starry':
        _drawStarryEyes(canvas, w, h);
        break;
      case 'eyes_mask':
        _drawSleepMask(canvas, w, h);
        break;

      // ---- ACCESSORIES ----
      case 'acc_scarf':
        _drawScarf(canvas, w, h);
        break;
      case 'acc_bow':
        _drawBow(canvas, w, h);
        break;
      case 'acc_boba':
        _drawBoba(canvas, w, h);
        break;
      case 'acc_umbrella':
        _drawUmbrella(canvas, w, h);
        break;
      case 'acc_rainbow':
        _drawMiniRainbow(canvas, w, h);
        break;
    }
  }

  void _drawSprout(Canvas canvas, double w, double h) {
    final stem = Path()
      ..moveTo(w * 0.5, h * 0.92)
      ..quadraticBezierTo(w * 0.48, h * 0.58, w * 0.52, h * 0.36);
    canvas.drawPath(
      stem,
      Paint()
        ..style = PaintingStyle.stroke
        ..strokeWidth = max(4, w * 0.06)
        ..strokeCap = StrokeCap.round
        ..color = const Color(0xFF3E8E4C),
    );
    // Left leaf
    final l = Path()
      ..moveTo(w * 0.5, h * 0.48)
      ..quadraticBezierTo(w * 0.22, h * 0.14, w * 0.14, h * 0.44)
      ..quadraticBezierTo(w * 0.28, h * 0.64, w * 0.5, h * 0.48);
    canvas.drawPath(
      l,
      Paint()
        ..shader = const LinearGradient(
          colors: [Color(0xFF9BF08E), Color(0xFF4FB05A)],
        ).createShader(Rect.fromLTWH(w * 0.1, 0, w * 0.4, h * 0.7)),
    );
    // Right leaf
    final r = Path()
      ..moveTo(w * 0.52, h * 0.42)
      ..quadraticBezierTo(w * 0.78, h * 0.04, w * 0.88, h * 0.36)
      ..quadraticBezierTo(w * 0.74, h * 0.58, w * 0.52, h * 0.42);
    canvas.drawPath(
      r,
      Paint()
        ..shader = const LinearGradient(
          colors: [Color(0xFFA8F59C), Color(0xFF56B865)],
        ).createShader(Rect.fromLTWH(w * 0.5, 0, w * 0.4, h * 0.7)),
    );
  }

  void _drawBeanie(Canvas canvas, double w, double h) {
    // Pom-pom
    canvas.drawCircle(
      Offset(w * 0.5, h * 0.22),
      h * 0.18,
      Paint()
        ..shader = const RadialGradient(
          center: Alignment(-0.3, -0.3),
          colors: [Color(0xFFFFF4E0), Color(0xFFF4A261)],
        ).createShader(Rect.fromLTWH(w * 0.3, 0, w * 0.4, h * 0.4)),
    );
    // Dome
    final dome = Path()
      ..moveTo(w * 0.12, h * 0.76)
      ..quadraticBezierTo(w * 0.5, h * -0.02, w * 0.88, h * 0.76)
      ..close();
    canvas.drawPath(
      dome,
      Paint()
        ..shader = const LinearGradient(
          begin: Alignment.topCenter,
          end: Alignment.bottomCenter,
          colors: [Color(0xFFFFC188), Color(0xFFF4A261), Color(0xFFD9722A)],
        ).createShader(Rect.fromLTWH(0, h * 0.15, w, h * 0.65)),
    );
    // Ribbed cuff hugging the head
    final cuffRect = RRect.fromRectAndRadius(
      Rect.fromLTWH(w * 0.08, h * 0.68, w * 0.84, h * 0.26),
      Radius.circular(h * 0.13),
    );
    canvas.drawRRect(
      cuffRect,
      Paint()
        ..shader = const LinearGradient(
          begin: Alignment.topCenter,
          end: Alignment.bottomCenter,
          colors: [Color(0xFFFFD8B5), Color(0xFFE07A33)],
        ).createShader(cuffRect.outerRect),
    );
    // Knit stitch lines
    final ribPaint = Paint()
      ..color = Colors.white.withValues(alpha: 0.35)
      ..strokeWidth = 2;
    for (var i = 1; i <= 7; i++) {
      final rx = w * (0.1 + i * 0.1);
      canvas.drawLine(Offset(rx, h * 0.71), Offset(rx, h * 0.91), ribPaint);
    }
  }

  void _drawFrogCap(Canvas canvas, double w, double h) {
    // Frog eyes on top
    for (final cx in [w * 0.26, w * 0.74]) {
      canvas.drawCircle(
        Offset(cx, h * 0.32),
        h * 0.24,
        Paint()..color = const Color(0xFF56B865),
      );
      canvas.drawCircle(
        Offset(cx, h * 0.31),
        h * 0.14,
        Paint()..color = Colors.white,
      );
      canvas.drawCircle(
        Offset(cx, h * 0.31),
        h * 0.075,
        Paint()..color = const Color(0xFF2A2D34),
      );
      canvas.drawCircle(
        Offset(cx - 2, h * 0.28),
        h * 0.03,
        Paint()..color = Colors.white,
      );
    }
    // Curved cap body
    final cap = RRect.fromRectAndCorners(
      Rect.fromLTWH(w * 0.08, h * 0.34, w * 0.84, h * 0.58),
      topLeft: Radius.circular(h * 0.42),
      topRight: Radius.circular(h * 0.42),
      bottomLeft: Radius.circular(h * 0.18),
      bottomRight: Radius.circular(h * 0.18),
    );
    canvas.drawRRect(
      cap,
      Paint()
        ..shader = const LinearGradient(
          begin: Alignment.topCenter,
          end: Alignment.bottomCenter,
          colors: [Color(0xFF8BE38E), Color(0xFF49B265), Color(0xFF2E8547)],
        ).createShader(cap.outerRect),
    );
    // Cute blush dots
    canvas.drawOval(
      Rect.fromCenter(center: Offset(w * 0.28, h * 0.74), width: w * 0.14, height: h * 0.1),
      Paint()..color = const Color(0xFFFF8FA3).withValues(alpha: 0.7),
    );
    canvas.drawOval(
      Rect.fromCenter(center: Offset(w * 0.72, h * 0.74), width: w * 0.14, height: h * 0.1),
      Paint()..color = const Color(0xFFFF8FA3).withValues(alpha: 0.7),
    );
  }

  void _drawBeret(Canvas canvas, double w, double h) {
    canvas.save();
    canvas.translate(w * 0.5, h * 0.58);
    canvas.rotate(-0.14);
    canvas.translate(-w * 0.5, -h * 0.58);

    // Stem nub
    canvas.drawCircle(
      Offset(w * 0.5, h * 0.26),
      h * 0.08,
      Paint()..color = const Color(0xFFE57A96),
    );
    // Puffy sakura beret dome
    canvas.drawOval(
      Rect.fromLTWH(w * 0.06, h * 0.26, w * 0.88, h * 0.58),
      Paint()
        ..shader = const LinearGradient(
          begin: Alignment.topCenter,
          end: Alignment.bottomCenter,
          colors: [Color(0xFFFFDCE5), Color(0xFFFFA6BC), Color(0xFFE57A96)],
        ).createShader(Rect.fromLTWH(0, h * 0.26, w, h * 0.58)),
    );
    // Glossy highlight
    canvas.drawOval(
      Rect.fromLTWH(w * 0.22, h * 0.34, w * 0.34, h * 0.16),
      Paint()..color = Colors.white.withValues(alpha: 0.45),
    );
    // Sakura pin
    canvas.drawCircle(
      Offset(w * 0.72, h * 0.56),
      h * 0.12,
      Paint()..color = const Color(0xFFFFF0F5),
    );
    canvas.drawCircle(
      Offset(w * 0.72, h * 0.56),
      h * 0.05,
      Paint()..color = const Color(0xFFF5B700),
    );
    canvas.restore();
  }

  void _drawHalo(Canvas canvas, double w, double h) {
    final rect = Rect.fromLTWH(w * 0.14, h * 0.32, w * 0.72, h * 0.32);
    // Soft glow
    canvas.drawOval(
      rect,
      Paint()
        ..style = PaintingStyle.stroke
        ..strokeWidth = h * 0.22
        ..color = const Color(0xFFFFE57F).withValues(alpha: 0.38)
        ..maskFilter = const MaskFilter.blur(BlurStyle.normal, 8),
    );
    // Golden ring
    canvas.drawOval(
      rect,
      Paint()
        ..style = PaintingStyle.stroke
        ..strokeWidth = h * 0.14
        ..shader = const LinearGradient(
          colors: [Color(0xFFFFF4A3), Color(0xFFF5B700), Color(0xFFFFE57F)],
        ).createShader(rect),
    );
  }

  void _drawWizardHat(Canvas canvas, double w, double h) {
    // Wide curved brim
    canvas.drawOval(
      Rect.fromLTWH(w * 0.02, h * 0.66, w * 0.96, h * 0.3),
      Paint()
        ..shader = const LinearGradient(
          colors: [Color(0xFF5D358F), Color(0xFF9B72CF), Color(0xFF4F2A7D)],
        ).createShader(Rect.fromLTWH(0, h * 0.66, w, h * 0.3)),
    );
    // Bent pointed cone
    final cone = Path()
      ..moveTo(w * 0.2, h * 0.76)
      ..quadraticBezierTo(w * 0.34, h * 0.28, w * 0.66, h * 0.04)
      ..quadraticBezierTo(w * 0.66, h * 0.34, w * 0.8, h * 0.76)
      ..close();
    canvas.drawPath(
      cone,
      Paint()
        ..shader = const LinearGradient(
          begin: Alignment.topLeft,
          end: Alignment.bottomRight,
          colors: [Color(0xFFB58EEB), Color(0xFF7B4FB3), Color(0xFF4A2875)],
        ).createShader(Rect.fromLTWH(0, 0, w, h)),
    );
    // Gold band + star
    canvas.drawArc(
      Rect.fromLTWH(w * 0.2, h * 0.64, w * 0.6, h * 0.2),
      0.15,
      pi - 0.3,
      false,
      Paint()
        ..style = PaintingStyle.stroke
        ..strokeWidth = h * 0.08
        ..color = const Color(0xFFF5B700),
    );
    _drawStar(canvas, w * 0.48, h * 0.45, h * 0.12, const Color(0xFFFFE57F));
  }

  void _drawCrown(Canvas canvas, double w, double h) {
    final p = Path()
      ..moveTo(w * 0.12, h * 0.84)
      ..lineTo(w * 0.08, h * 0.34)
      ..lineTo(w * 0.32, h * 0.56)
      ..lineTo(w * 0.5, h * 0.16)
      ..lineTo(w * 0.68, h * 0.56)
      ..lineTo(w * 0.92, h * 0.34)
      ..lineTo(w * 0.88, h * 0.84)
      ..quadraticBezierTo(w * 0.5, h * 0.96, w * 0.12, h * 0.84)
      ..close();

    canvas.drawPath(
      p,
      Paint()
        ..shader = const LinearGradient(
          begin: Alignment.topCenter,
          end: Alignment.bottomCenter,
          colors: [Color(0xFFFFF099), Color(0xFFF5B700), Color(0xFFD18E00)],
        ).createShader(Rect.fromLTWH(0, 0, w, h)),
    );
    canvas.drawPath(
      p,
      Paint()
        ..style = PaintingStyle.stroke
        ..strokeWidth = 2.5
        ..strokeJoin = StrokeJoin.round
        ..color = const Color(0xFF9E6B00),
    );
    // Jewels
    canvas.drawCircle(Offset(w * 0.5, h * 0.66), h * 0.11, Paint()..color = const Color(0xFFFF5E97));
    canvas.drawCircle(Offset(w * 0.26, h * 0.72), h * 0.075, Paint()..color = const Color(0xFF5AA9E6));
    canvas.drawCircle(Offset(w * 0.74, h * 0.72), h * 0.075, Paint()..color = const Color(0xFF56B865));
    // Pearl tips
    for (final pt in [Offset(w * 0.08, h * 0.32), Offset(w * 0.5, h * 0.14), Offset(w * 0.92, h * 0.32)]) {
      canvas.drawCircle(pt, h * 0.08, Paint()..color = const Color(0xFFFFF9C4));
    }
  }

  void _drawRoundGlasses(Canvas canvas, double w, double h) {
    final r = h * 0.4;
    final lCenter = Offset(w * 0.25, h * 0.5);
    final rCenter = Offset(w * 0.75, h * 0.5);
    final lensFill = Paint()..color = const Color(0xFFD8F3FF).withValues(alpha: 0.35);
    final frame = Paint()
      ..style = PaintingStyle.stroke
      ..strokeWidth = max(3.5, h * 0.12)
      ..color = const Color(0xFF9C6644);
    canvas.drawCircle(lCenter, r, lensFill);
    canvas.drawCircle(rCenter, r, lensFill);
    canvas.drawCircle(lCenter, r, frame);
    canvas.drawCircle(rCenter, r, frame);
    // Bridge
    canvas.drawArc(
      Rect.fromLTRB(lCenter.dx + r * 0.85, h * 0.36, rCenter.dx - r * 0.85, h * 0.62),
      pi,
      pi,
      false,
      frame,
    );
    // Glossy reflection
    final shine = Paint()
      ..color = Colors.white.withValues(alpha: 0.65)
      ..strokeWidth = 2.5
      ..strokeCap = StrokeCap.round;
    canvas.drawLine(lCenter + Offset(-r * 0.45, -r * 0.25), lCenter + Offset(-r * 0.1, -r * 0.52), shine);
    canvas.drawLine(rCenter + Offset(-r * 0.45, -r * 0.25), rCenter + Offset(-r * 0.1, -r * 0.52), shine);
  }

  void _drawShades(Canvas canvas, double w, double h) {
    final lensPaint = Paint()
      ..shader = const LinearGradient(
        begin: Alignment.topCenter,
        end: Alignment.bottomCenter,
        colors: [Color(0xFF2B2D42), Color(0xFF4A4E69), Color(0xFFF4A261)],
      ).createShader(Rect.fromLTWH(0, 0, w, h));
    final l = RRect.fromRectAndCorners(
      Rect.fromLTWH(w * 0.05, h * 0.14, w * 0.41, h * 0.72),
      topLeft: Radius.circular(h * 0.18),
      topRight: Radius.circular(h * 0.18),
      bottomLeft: Radius.circular(h * 0.42),
      bottomRight: Radius.circular(h * 0.42),
    );
    final r = RRect.fromRectAndCorners(
      Rect.fromLTWH(w * 0.54, h * 0.14, w * 0.41, h * 0.72),
      topLeft: Radius.circular(h * 0.18),
      topRight: Radius.circular(h * 0.18),
      bottomLeft: Radius.circular(h * 0.42),
      bottomRight: Radius.circular(h * 0.42),
    );
    canvas.drawRRect(l, lensPaint);
    canvas.drawRRect(r, lensPaint);
    // Top bar
    canvas.drawLine(
      Offset(w * 0.06, h * 0.2),
      Offset(w * 0.94, h * 0.2),
      Paint()
        ..strokeWidth = h * 0.11
        ..strokeCap = StrokeCap.round
        ..color = const Color(0xFF22223B),
    );
    // Reflection streaks
    final sheen = Paint()
      ..color = Colors.white.withValues(alpha: 0.35)
      ..strokeWidth = max(3, h * 0.09)
      ..strokeCap = StrokeCap.round;
    canvas.drawLine(Offset(w * 0.14, h * 0.36), Offset(w * 0.26, h * 0.64), sheen);
    canvas.drawLine(Offset(w * 0.63, h * 0.36), Offset(w * 0.75, h * 0.64), sheen);
  }

  void _drawStarryEyes(Canvas canvas, double w, double h) {
    _drawStar(canvas, w * 0.24, h * 0.5, h * 0.42, const Color(0xFFFFD166));
    _drawStar(canvas, w * 0.76, h * 0.5, h * 0.42, const Color(0xFFFFD166));
    _drawStar(canvas, w * 0.24, h * 0.5, h * 0.2, Colors.white);
    _drawStar(canvas, w * 0.76, h * 0.5, h * 0.2, Colors.white);
  }

  void _drawSleepMask(Canvas canvas, double w, double h) {
    // Strap
    canvas.drawLine(
      Offset(0, h * 0.48),
      Offset(w, h * 0.48),
      Paint()
        ..strokeWidth = h * 0.16
        ..color = const Color(0xFF7B9EE8),
    );
    final mask = RRect.fromRectAndRadius(
      Rect.fromLTWH(w * 0.08, h * 0.12, w * 0.84, h * 0.76),
      Radius.circular(h * 0.42),
    );
    canvas.drawRRect(
      mask,
      Paint()
        ..shader = const LinearGradient(
          begin: Alignment.topCenter,
          end: Alignment.bottomCenter,
          colors: [Color(0xFFC2DAFF), Color(0xFF8FB8F7)],
        ).createShader(mask.outerRect),
    );
    // Cute closed-eye lashes
    final lash = Paint()
      ..style = PaintingStyle.stroke
      ..strokeWidth = 3
      ..strokeCap = StrokeCap.round
      ..color = const Color(0xFF3E5580);
    canvas.drawArc(Rect.fromLTWH(w * 0.22, h * 0.36, w * 0.18, h * 0.24), 0.1, pi - 0.2, false, lash);
    canvas.drawArc(Rect.fromLTWH(w * 0.60, h * 0.36, w * 0.18, h * 0.24), 0.1, pi - 0.2, false, lash);
  }

  void _drawScarf(Canvas canvas, double w, double h) {
    // Draped tail
    final tail = RRect.fromRectAndRadius(
      Rect.fromLTWH(w * 0.58, h * 0.42, w * 0.2, h * 0.58),
      Radius.circular(w * 0.08),
    );
    canvas.drawRRect(tail, Paint()..color = const Color(0xFFD4523A));
    // Curved neck wrap
    final wrap = RRect.fromRectAndRadius(
      Rect.fromLTWH(w * 0.08, h * 0.18, w * 0.84, h * 0.38),
      Radius.circular(h * 0.22),
    );
    canvas.drawRRect(
      wrap,
      Paint()
        ..shader = const LinearGradient(
          begin: Alignment.topCenter,
          end: Alignment.bottomCenter,
          colors: [Color(0xFFF28B72), Color(0xFFE76F51), Color(0xFFC44D32)],
        ).createShader(wrap.outerRect),
    );
    // Cozy cream stripes
    final stripe = Paint()..color = const Color(0xFFFFF4E6).withValues(alpha: 0.75);
    canvas.drawRect(Rect.fromLTWH(w * 0.58, h * 0.76, w * 0.2, h * 0.07), stripe);
    canvas.drawRect(Rect.fromLTWH(w * 0.58, h * 0.88, w * 0.2, h * 0.05), stripe);
  }

  void _drawBow(Canvas canvas, double w, double h) {
    final l = Path()
      ..moveTo(w * 0.5, h * 0.5)
      ..quadraticBezierTo(w * 0.12, h * 0.04, w * 0.14, h * 0.5)
      ..quadraticBezierTo(w * 0.12, h * 0.96, w * 0.5, h * 0.5);
    final r = Path()
      ..moveTo(w * 0.5, h * 0.5)
      ..quadraticBezierTo(w * 0.88, h * 0.04, w * 0.86, h * 0.5)
      ..quadraticBezierTo(w * 0.88, h * 0.96, w * 0.5, h * 0.5);
    final paint = Paint()
      ..shader = const LinearGradient(
        colors: [Color(0xFFFFB5C5), Color(0xFFFF6B9A)],
      ).createShader(Rect.fromLTWH(0, 0, w, h));
    canvas.drawPath(l, paint);
    canvas.drawPath(r, paint);
    canvas.drawCircle(Offset(w * 0.5, h * 0.5), h * 0.19, Paint()..color = const Color(0xFFE0487B));
    canvas.drawCircle(Offset(w * 0.46, h * 0.45), h * 0.06, Paint()..color = Colors.white.withValues(alpha: 0.6));
  }

  void _drawBoba(Canvas canvas, double w, double h) {
    // Straw
    canvas.drawLine(
      Offset(w * 0.55, h * 0.3),
      Offset(w * 0.68, h * 0.02),
      Paint()
        ..strokeWidth = w * 0.1
        ..strokeCap = StrokeCap.round
        ..color = const Color(0xFFFF8FA3),
    );
    // Cup
    final cup = Path()
      ..moveTo(w * 0.24, h * 0.32)
      ..lineTo(w * 0.76, h * 0.32)
      ..lineTo(w * 0.68, h * 0.92)
      ..lineTo(w * 0.32, h * 0.92)
      ..close();
    canvas.drawPath(
      cup,
      Paint()
        ..shader = const LinearGradient(
          begin: Alignment.topCenter,
          end: Alignment.bottomCenter,
          colors: [Color(0xFFFFF4E6), Color(0xFFDDA15E)],
        ).createShader(Rect.fromLTWH(0, h * 0.3, w, h * 0.65)),
    );
    // Lid
    canvas.drawRRect(
      RRect.fromRectAndRadius(Rect.fromLTWH(w * 0.2, h * 0.26, w * 0.6, h * 0.11), Radius.circular(h * 0.06)),
      Paint()..color = Colors.white,
    );
    // Tapioca pearls
    for (final pt in [Offset(w * 0.4, h * 0.8), Offset(w * 0.52, h * 0.82), Offset(w * 0.62, h * 0.78), Offset(w * 0.46, h * 0.72)]) {
      canvas.drawCircle(pt, w * 0.065, Paint()..color = const Color(0xFF3E2723));
    }
  }

  void _drawUmbrella(Canvas canvas, double w, double h) {
    // Handle
    canvas.drawLine(
      Offset(w * 0.5, h * 0.28),
      Offset(w * 0.5, h * 0.86),
      Paint()
        ..strokeWidth = w * 0.06
        ..strokeCap = StrokeCap.round
        ..color = const Color(0xFF8D6E63),
    );
    canvas.drawArc(
      Rect.fromLTWH(w * 0.4, h * 0.76, w * 0.1, h * 0.16),
      0,
      pi,
      false,
      Paint()
        ..style = PaintingStyle.stroke
        ..strokeWidth = w * 0.06
        ..color = const Color(0xFF8D6E63),
    );
    // Dome
    canvas.drawArc(
      Rect.fromLTWH(w * 0.1, h * 0.12, w * 0.8, h * 0.68),
      pi,
      pi,
      true,
      Paint()
        ..shader = const LinearGradient(
          colors: [Color(0xFF89CFF0), Color(0xFF38A3D1)],
        ).createShader(Rect.fromLTWH(0, h * 0.1, w, h * 0.4)),
    );
  }

  void _drawMiniRainbow(Canvas canvas, double w, double h) {
    const colors = [
      Color(0xFFFF6B6B),
      Color(0xFFFFB703),
      Color(0xFF6BCB77),
      Color(0xFF5AA9E6),
      Color(0xFF9B72CF),
    ];
    for (var i = 0; i < colors.length; i++) {
      final inset = i * (h * 0.11);
      canvas.drawArc(
        Rect.fromLTWH(w * 0.1 + inset, h * 0.16 + inset, w * 0.8 - inset * 2, h * 1.15 - inset * 2),
        pi,
        pi,
        false,
        Paint()
          ..style = PaintingStyle.stroke
          ..strokeWidth = h * 0.11
          ..strokeCap = StrokeCap.round
          ..color = colors[i],
      );
    }
  }

  void _drawStar(Canvas canvas, double cx, double cy, double r, Color color) {
    final inner = r * 0.36;
    final p = Path()
      ..moveTo(cx, cy - r)
      ..lineTo(cx + inner, cy - inner)
      ..lineTo(cx + r, cy)
      ..lineTo(cx + inner, cy + inner)
      ..lineTo(cx, cy + r)
      ..lineTo(cx - inner, cy + inner)
      ..lineTo(cx - r, cy)
      ..lineTo(cx - inner, cy - inner)
      ..close();
    canvas.drawPath(p, Paint()..color = color);
  }

  @override
  bool shouldRepaint(covariant _CosmeticVectorPainter oldDelegate) =>
      oldDelegate.itemId != itemId || oldDelegate.slot != slot;
}
