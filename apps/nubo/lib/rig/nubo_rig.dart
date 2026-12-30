import 'dart:math';

import 'package:flutter/material.dart';

import '../core/theme/nubo_theme.dart';
import '../models/cosmetic_item.dart';
import '../models/pet_state.dart';
import 'cosmetic_painter.dart';
import 'particle_system.dart';

/// Expressive 2.5D Pixar-style Nubo presentation rig:
/// - Independent organic breathing cycle + mood-specific idle motions
/// - Elastic anticipation/squash-and-stretch bounce on tap/feed/pet
/// - Room-aware ambient lighting, rim glow, and grounded perspective shadow
/// - Warm blush cheeks glow while being petted or eating
/// - Fitted, custom-illustrated 3D cosmetics (no pasted emojis!)
/// - Live particle emitter (sparkles, bubbles, raindrops, sakura, fireflies, Zzz)
class NuboRig extends StatefulWidget {
  const NuboRig({
    super.key,
    required this.mood,
    required this.equipped,
    this.size = 240,
    this.onPet,
    this.isEatingOverride = false,
    this.isNight = false,
    this.lighting,
  });

  final PetMood mood;
  final EquippedLoadout equipped;
  final double size;
  final VoidCallback? onPet;
  final bool isEatingOverride;
  final bool isNight;
  final RoomLighting? lighting;

  @override
  State<NuboRig> createState() => NuboRigState();
}

class NuboRigState extends State<NuboRig> with TickerProviderStateMixin {
  late final AnimationController _floatCtrl;
  late final AnimationController _breathCtrl;
  late final AnimationController _bounceCtrl;
  late final AnimationController _blushCtrl;
  final List<Particle> _particles = [];
  final Random _rng = Random();
  double _lastTick = 0;
  double _spawnAccum = 0;
  Offset _tilt = Offset.zero;
  bool _isPetting = false;

  @override
  void initState() {
    super.initState();
    _floatCtrl = AnimationController(
      vsync: this,
      duration: const Duration(milliseconds: 2800),
    )..repeat();
    _floatCtrl.addListener(_tickParticles);

    _breathCtrl = AnimationController(
      vsync: this,
      duration: const Duration(milliseconds: 2200),
    )..repeat();

    _bounceCtrl = AnimationController(
      vsync: this,
      duration: const Duration(milliseconds: 560),
    );

    _blushCtrl = AnimationController(
      vsync: this,
      duration: const Duration(milliseconds: 280),
    );
  }

  /// Trigger a joyful elastic squash-and-stretch bounce with particle burst.
  void triggerBounce({ParticleKind kind = ParticleKind.heart, int count = 7}) {
    _bounceCtrl.forward(from: 0);
    _blushCtrl.forward(from: 0).then((_) {
      if (mounted && !_isPetting) _blushCtrl.reverse();
    });
    final center = Offset(widget.size / 2, widget.size * 0.44);
    for (var i = 0; i < count; i++) {
      final angle = -pi * 0.12 - _rng.nextDouble() * pi * 0.76;
      final speed = 48 + _rng.nextDouble() * 72;
      _particles.add(
        Particle(
          x: center.dx + (_rng.nextDouble() - 0.5) * 86,
          y: center.dy + (_rng.nextDouble() - 0.5) * 56,
          vx: cos(angle) * speed,
          vy: sin(angle) * speed,
          size: kind == ParticleKind.heart
              ? 10 + _rng.nextDouble() * 6
              : 9 + _rng.nextDouble() * 6,
          life: 0,
          maxLife: 0.9 + _rng.nextDouble() * 0.65,
          kind: kind,
          color: _colorForKind(kind),
        ),
      );
    }
  }

  /// Spawn interactive soap bubbles at a local offset during Bath/Spa scrubbing.
  void spawnBubbleAt(Offset localPos) {
    _bounceCtrl.forward(from: 0);
    for (var i = 0; i < 2; i++) {
      _particles.add(
        Particle(
          x: localPos.dx + (_rng.nextDouble() - 0.5) * 28,
          y: localPos.dy + (_rng.nextDouble() - 0.5) * 28,
          vx: (_rng.nextDouble() - 0.5) * 30,
          vy: -38 - _rng.nextDouble() * 38,
          size: 8 + _rng.nextDouble() * 14,
          life: 0,
          maxLife: 1.1 + _rng.nextDouble() * 0.8,
          kind: ParticleKind.bubble,
          color: Colors.white,
        ),
      );
    }
  }

  Color _colorForKind(ParticleKind kind) {
    switch (kind) {
      case ParticleKind.heart:
        return const Color(0xFFFF6B9A);
      case ParticleKind.sparkle:
        return const Color(0xFFFFD166);
      case ParticleKind.sakura:
        return const Color(0xFFFFB7C5);
      case ParticleKind.firefly:
        return const Color(0xFFE9FF70);
      case ParticleKind.raindrop:
        return const Color(0xFF7EC8E3);
      case ParticleKind.zzz:
        return widget.isNight
            ? const Color(0xFFE0E7FF)
            : const Color(0xFF7B83A6);
      case ParticleKind.bubble:
        return Colors.white;
    }
  }

  ParticleKind _ambientKind() {
    if (widget.mood == PetMood.sleepy) return ParticleKind.zzz;
    if (widget.mood == PetMood.sad) return ParticleKind.raindrop;
    switch (widget.equipped.moodEffect) {
      case 'fx_hearts':
        return ParticleKind.heart;
      case 'fx_sakura':
        return ParticleKind.sakura;
      case 'fx_fireflies':
        return ParticleKind.firefly;
      default:
        return ParticleKind.sparkle;
    }
  }

  void _tickParticles() {
    final now = _floatCtrl.value;
    var dt = now - _lastTick;
    if (dt < 0) dt += 1.0;
    _lastTick = now;
    final secs = dt * 2.8;

    _spawnAccum += secs;
    final interval = widget.mood == PetMood.sleepy ? 0.82 : 0.44;
    if (_spawnAccum > interval) {
      _spawnAccum = 0;
      final kind = _ambientKind();
      final isRain = kind == ParticleKind.raindrop;
      _particles.add(
        Particle(
          x: widget.size * (0.18 + _rng.nextDouble() * 0.64),
          y: isRain
              ? widget.size * 0.55
              : widget.size * 0.24 + _rng.nextDouble() * widget.size * 0.36,
          vx: isRain
              ? (_rng.nextDouble() - 0.5) * 10
              : (_rng.nextDouble() - 0.5) * 20,
          vy: isRain
              ? 45 + _rng.nextDouble() * 25
              : -26 - _rng.nextDouble() * 22,
          size: kind == ParticleKind.zzz ? 11 : 6 + _rng.nextDouble() * 6,
          life: 0,
          maxLife: 1.5 + _rng.nextDouble() * 0.9,
          kind: kind,
          color: _colorForKind(kind),
        ),
      );
    }

    for (var i = _particles.length - 1; i >= 0; i--) {
      final p = _particles[i];
      p.life += secs;
      p.x += p.vx * secs;
      p.y += p.vy * secs;
      if (p.life >= p.maxLife) {
        _particles.removeAt(i);
      }
    }
  }

  String _assetForMood() {
    if (widget.isEatingOverride) return 'assets/characters/nubo_eating.png';
    switch (widget.mood) {
      case PetMood.happy:
        return 'assets/characters/nubo_happy.png';
      case PetMood.sleepy:
        return 'assets/characters/nubo_sleepy.png';
      case PetMood.eating:
        return 'assets/characters/nubo_eating.png';
      case PetMood.sad:
      case PetMood.idle:
        return 'assets/characters/nubo_idle.png';
    }
  }

  @override
  void dispose() {
    _floatCtrl.removeListener(_tickParticles);
    _floatCtrl.dispose();
    _breathCtrl.dispose();
    _bounceCtrl.dispose();
    _blushCtrl.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final skin = NuboCatalog.byId(widget.equipped.skin);
    final hat = NuboCatalog.byId(widget.equipped.hat);
    final eyes = NuboCatalog.byId(widget.equipped.eyes);
    final acc = NuboCatalog.byId(widget.equipped.accessory);
    final hasTint = skin != null && skin.id != 'skin_classic';
    final effectiveMood =
        widget.isEatingOverride ? PetMood.eating : widget.mood;
    final anchors = NuboAnchors.forMood(
      effectiveMood,
      isEating: widget.isEatingOverride,
    );
    final lighting =
        widget.lighting ?? RoomLighting.forRoom(0, isNight: widget.isNight);
    final imgSize = widget.size * 0.92;

    return GestureDetector(
      behavior: HitTestBehavior.opaque,
      onTap: () {
        triggerBounce(
          kind: widget.mood == PetMood.happy
              ? ParticleKind.heart
              : ParticleKind.sparkle,
        );
        widget.onPet?.call();
      },
      onPanStart: (_) {
        _isPetting = true;
        _blushCtrl.forward();
      },
      onPanUpdate: (details) {
        setState(() {
          _tilt = Offset(
            (_tilt.dx + details.delta.dx * 0.16).clamp(-12, 12),
            (_tilt.dy + details.delta.dy * 0.16).clamp(-9, 9),
          );
        });
      },
      onPanEnd: (_) {
        _isPetting = false;
        _blushCtrl.reverse();
        setState(() => _tilt = Offset.zero);
        triggerBounce(kind: ParticleKind.heart, count: 5);
        widget.onPet?.call();
      },
      child: SizedBox(
        width: widget.size,
        height: widget.size,
        child: AnimatedBuilder(
          animation: Listenable.merge(
            [_floatCtrl, _breathCtrl, _bounceCtrl, _blushCtrl],
          ),
          builder: (context, _) {
            final t = _floatCtrl.value * 2 * pi;
            final b = _breathCtrl.value * 2 * pi;

            // Mood-specific expressive idle motion
            double bobY = sin(t) * 9.0;
            double idleSway = sin(t * 0.5) * 0.025;
            double breathX = 1.0 + sin(b) * 0.022;
            double breathY = 1.0 - sin(b) * 0.022;

            switch (effectiveMood) {
              case PetMood.happy:
                bobY = -sin(t * 2).abs() * 14.0;
                idleSway = sin(t) * 0.055;
                breathX = 1.0 + sin(b * 1.4) * 0.028;
                breathY = 1.0 - sin(b * 1.4) * 0.028;
                break;
              case PetMood.eating:
                bobY = sin(t * 4) * 6.0;
                idleSway = sin(t * 2) * 0.035;
                breathX = 1.0 + sin(t * 4) * 0.045;
                breathY = 1.0 - sin(t * 4) * 0.045;
                break;
              case PetMood.sleepy:
                bobY = sin(t * 0.5) * 4.0;
                idleSway = sin(t * 0.5) * 0.032;
                breathX = 1.0 + sin(b * 0.7) * 0.035;
                breathY = 1.0 - sin(b * 0.7) * 0.028;
                break;
              case PetMood.sad:
                bobY = 6.0 + sin(t * 0.6) * 2.5;
                idleSway = sin(t * 0.5) * 0.015;
                break;
              case PetMood.idle:
                // Periodic playful curiosity head-tilt
                idleSway = sin(t) * 0.032;
                break;
            }

            // Elastic spring squash-and-stretch on tap/feed/scrub
            final bounceT = _bounceCtrl.value;
            final elastic = _bounceCtrl.isAnimating
                ? sin(bounceT * pi * 3.5) * pow(1.0 - bounceT, 1.4) * 0.18
                : 0.0;
            final hopLift = _bounceCtrl.isAnimating
                ? -sin(bounceT * pi) * 18.0 * (1.0 - bounceT * 0.4)
                : 0.0;

            final scaleX = breathX + elastic;
            final scaleY = breathY - elastic;
            final totalY = bobY + hopLift + _tilt.dy;
            final shadowFactor = (1.0 - (-totalY) / 140.0).clamp(0.68, 1.15);
            final shadowAlpha = (widget.isNight ? 0.52 : 0.28) *
                (shadowFactor.clamp(0.75, 1.1));
            final secondarySway = sin(t - 0.6) * 0.05;
            final blushIntensity = (widget.isEatingOverride ? 0.45 : 0.0) +
                _blushCtrl.value * 0.45;

            return Stack(
              clipBehavior: Clip.none,
              alignment: Alignment.center,
              children: [
                // 1. Grounded two-layer perspective floor shadow (ambient + contact)
                Positioned(
                  bottom: widget.size * 0.035,
                  child: Transform.translate(
                    offset: Offset(lighting.shadowOffsetX, 0),
                    child: Transform.scale(
                      scaleX: shadowFactor,
                      scaleY: shadowFactor * 0.92,
                      child: Stack(
                        alignment: Alignment.center,
                        children: [
                          // Wide ambient occlusion bounce shadow
                          Container(
                            width: widget.size * 0.62,
                            height: widget.size * 0.13,
                            decoration: BoxDecoration(
                              borderRadius: BorderRadius.circular(999),
                              color: lighting.shadowColor
                                  .withValues(alpha: shadowAlpha * 0.45),
                              boxShadow: [
                                BoxShadow(
                                  color: lighting.shadowColor
                                      .withValues(alpha: shadowAlpha * 0.5),
                                  blurRadius: 28,
                                  spreadRadius: 6,
                                ),
                              ],
                            ),
                          ),
                          // Tight contact shadow directly beneath Nubo
                          Container(
                            width: widget.size * 0.42,
                            height: widget.size * 0.075,
                            decoration: BoxDecoration(
                              borderRadius: BorderRadius.circular(999),
                              color: lighting.shadowColor
                                  .withValues(alpha: shadowAlpha * 0.72),
                              boxShadow: [
                                BoxShadow(
                                  color: lighting.shadowColor
                                      .withValues(alpha: shadowAlpha * 0.6),
                                  blurRadius: 12,
                                ),
                              ],
                            ),
                          ),
                        ],
                      ),
                    ),
                  ),
                ),

                // 2. Room-aware directional rim glow / golden aura
                Container(
                  width: widget.size * 0.78,
                  height: widget.size * 0.78,
                  decoration: BoxDecoration(
                    shape: BoxShape.circle,
                    gradient: RadialGradient(
                      center: lighting.rimAlignment,
                      radius: 0.75,
                      colors: [
                        (hasTint && widget.equipped.skin == 'skin_golden'
                                ? skin.tint
                                : lighting.rimColor)
                            .withValues(
                          alpha: widget.mood == PetMood.happy ? 0.36 : 0.22,
                        ),
                        Colors.transparent,
                      ],
                    ),
                  ),
                ),

                // 3. Expressive 3D Nubo Character + Room Tint + Fitted Cosmetics
                Transform.translate(
                  offset: Offset(_tilt.dx, totalY),
                  child: Transform(
                    alignment: Alignment.bottomCenter,
                    transform: Matrix4.identity()
                      ..setEntry(3, 2, 0.0012)
                      ..rotateZ(idleSway + _tilt.dx * 0.008)
                      ..rotateY(_tilt.dx * -0.024)
                      ..rotateX(_tilt.dy * 0.02)
                      ..scaleByDouble(scaleX, scaleY, 1.0, 1.0),
                    child: SizedBox(
                      width: imgSize,
                      height: imgSize,
                      child: Stack(
                        clipBehavior: Clip.none,
                        alignment: Alignment.center,
                        children: [
                          // Base Nubo sprite with skin tint + room ambient lighting
                          ColorFiltered(
                            colorFilter: ColorFilter.mode(
                              hasTint
                                  ? Color.lerp(
                                      skin.tint,
                                      lighting.ambientTint,
                                      lighting.tintAlpha,
                                    )!
                                      .withValues(alpha: 0.45)
                                  : lighting.ambientTint
                                      .withValues(alpha: lighting.tintAlpha),
                              hasTint ? BlendMode.modulate : BlendMode.srcATop,
                            ),
                            child: Image.asset(
                              _assetForMood(),
                              width: imgSize,
                              height: imgSize,
                              fit: BoxFit.contain,
                              filterQuality: FilterQuality.high,
                              errorBuilder: (context, error, stack) =>
                                  Container(
                                width: imgSize * 0.7,
                                height: imgSize * 0.7,
                                decoration: BoxDecoration(
                                  shape: BoxShape.circle,
                                  color: skin?.tint ?? Colors.white,
                                ),
                              ),
                            ),
                          ),

                          // Dynamic petting/eating rosy blush cheeks
                          if (blushIntensity > 0.02)
                            Positioned(
                              top: imgSize * (anchors.eyesCenterY + 0.045),
                              width: imgSize * 0.46,
                              child: Row(
                                mainAxisAlignment:
                                    MainAxisAlignment.spaceBetween,
                                children: [
                                  _BlushSpot(
                                    size: imgSize * 0.11,
                                    opacity: blushIntensity.clamp(0.0, 0.7),
                                  ),
                                  _BlushSpot(
                                    size: imgSize * 0.11,
                                    opacity: blushIntensity.clamp(0.0, 0.7),
                                  ),
                                ],
                              ),
                            ),

                          // Fitted Eye / Glasses Cosmetic (no emojis!)
                          if (eyes != null &&
                              eyes.id != 'eyes_classic' &&
                              effectiveMood != PetMood.sleepy)
                            Positioned(
                              top: imgSize * (anchors.eyesCenterY - 0.075),
                              child: FittedCosmeticLayer(
                                itemId: eyes.id,
                                slot: CosmeticSlot.eyes,
                                width: imgSize * anchors.eyesSpan,
                                height: imgSize * 0.16,
                              ),
                            ),

                          // Fitted Accessory Cosmetic (scarf, bow, boba, umbrella, rainbow)
                          if (acc != null && acc.id != 'acc_none')
                            Positioned(
                              top: acc.id == 'acc_umbrella' ||
                                      acc.id == 'acc_boba'
                                  ? imgSize * (anchors.neckY - 0.04)
                                  : acc.id == 'acc_rainbow'
                                      ? imgSize * (anchors.hatTop - 0.16)
                                      : imgSize * anchors.neckY,
                              right: acc.id == 'acc_umbrella'
                                  ? imgSize * 0.02
                                  : acc.id == 'acc_boba'
                                      ? imgSize * 0.08
                                      : null,
                              child: Transform.rotate(
                                angle: secondarySway * 0.6,
                                child: FittedCosmeticLayer(
                                  itemId: acc.id,
                                  slot: CosmeticSlot.accessory,
                                  width: acc.id == 'acc_rainbow'
                                      ? imgSize * 0.68
                                      : acc.id == 'acc_scarf'
                                          ? imgSize * 0.44
                                          : imgSize * 0.24,
                                  height: acc.id == 'acc_rainbow'
                                      ? imgSize * 0.34
                                      : acc.id == 'acc_scarf'
                                          ? imgSize * 0.20
                                          : imgSize * 0.22,
                                ),
                              ),
                            ),

                          // Fitted Hat Cosmetic seated on Nubo's swirl with secondary sway
                          if (hat != null && hat.id != 'hat_none')
                            Positioned(
                              top: imgSize *
                                  (hat.id == 'hat_halo'
                                      ? anchors.hatTop - 0.08
                                      : anchors.hatTop - 0.06),
                              child: Transform.rotate(
                                angle: secondarySway,
                                child: FittedCosmeticLayer(
                                  itemId: hat.id,
                                  slot: CosmeticSlot.hat,
                                  width: hat.id == 'hat_sprout'
                                      ? imgSize * 0.26
                                      : hat.id == 'hat_wizard'
                                          ? imgSize * 0.48
                                          : imgSize * 0.38,
                                  height: hat.id == 'hat_wizard'
                                      ? imgSize * 0.30
                                      : imgSize * 0.22,
                                ),
                              ),
                            ),
                        ],
                      ),
                    ),
                  ),
                ),

                // 4. Ambient & interactive particles on top
                IgnorePointer(
                  child: CustomPaint(
                    size: Size(widget.size, widget.size),
                    painter: ParticlePainter(_particles),
                  ),
                ),
              ],
            );
          },
        ),
      ),
    );
  }
}

class _BlushSpot extends StatelessWidget {
  const _BlushSpot({required this.size, required this.opacity});

  final double size;
  final double opacity;

  @override
  Widget build(BuildContext context) {
    return Container(
      width: size,
      height: size * 0.62,
      decoration: BoxDecoration(
        borderRadius: BorderRadius.circular(999),
        gradient: RadialGradient(
          colors: [
            const Color(0xFFFF7A9E).withValues(alpha: opacity),
            const Color(0xFFFF7A9E).withValues(alpha: 0),
          ],
        ),
      ),
    );
  }
}
