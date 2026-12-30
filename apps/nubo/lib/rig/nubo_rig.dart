import 'dart:math';

import 'package:flutter/material.dart';

import '../models/cosmetic_item.dart';
import '../models/pet_state.dart';
import 'particle_system.dart';

/// Interactive 2.5D Pixar-style Nubo presentation rig:
/// - Smooth floating bob + ground shadow scaling
/// - Spring squash-and-stretch on tap/feed/pet
/// - Skin tint grading & glow aura
/// - Anchored cosmetic slots (hat, eyes/glasses, accessory, moodEffect)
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
  });

  final PetMood mood;
  final EquippedLoadout equipped;
  final double size;
  final VoidCallback? onPet;
  final bool isEatingOverride;
  final bool isNight;

  @override
  State<NuboRig> createState() => NuboRigState();
}

class NuboRigState extends State<NuboRig> with TickerProviderStateMixin {
  late final AnimationController _floatCtrl;
  late final AnimationController _bounceCtrl;
  final List<Particle> _particles = [];
  final Random _rng = Random();
  double _lastTick = 0;
  double _spawnAccum = 0;
  Offset _tilt = Offset.zero;

  @override
  void initState() {
    super.initState();
    _floatCtrl = AnimationController(
      vsync: this,
      duration: const Duration(milliseconds: 2800),
    )..repeat();
    _floatCtrl.addListener(_tickParticles);

    _bounceCtrl = AnimationController(
      vsync: this,
      duration: const Duration(milliseconds: 420),
    );
  }

  /// Trigger a joyful squash-and-stretch bounce with particle burst.
  void triggerBounce({ParticleKind kind = ParticleKind.heart, int count = 6}) {
    _bounceCtrl.forward(from: 0);
    final center = Offset(widget.size / 2, widget.size * 0.45);
    for (var i = 0; i < count; i++) {
      final angle = -pi * 0.15 - _rng.nextDouble() * pi * 0.7;
      final speed = 45 + _rng.nextDouble() * 65;
      _particles.add(
        Particle(
          x: center.dx + (_rng.nextDouble() - 0.5) * 80,
          y: center.dy + (_rng.nextDouble() - 0.5) * 60,
          vx: cos(angle) * speed,
          vy: sin(angle) * speed,
          size: kind == ParticleKind.heart ? 10 + _rng.nextDouble() * 5 : 9 + _rng.nextDouble() * 6,
          life: 0,
          maxLife: 0.9 + _rng.nextDouble() * 0.6,
          kind: kind,
          color: _colorForKind(kind),
        ),
      );
    }
  }

  /// Spawn interactive soap bubbles at a local offset during Bath/Spa scrubbing.
  void spawnBubbleAt(Offset localPos) {
    for (var i = 0; i < 2; i++) {
      _particles.add(
        Particle(
          x: localPos.dx + (_rng.nextDouble() - 0.5) * 26,
          y: localPos.dy + (_rng.nextDouble() - 0.5) * 26,
          vx: (_rng.nextDouble() - 0.5) * 28,
          vy: -35 - _rng.nextDouble() * 35,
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
        return widget.isNight ? const Color(0xFFE0E7FF) : const Color(0xFF7B83A6);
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
    if (_spawnAccum > (widget.mood == PetMood.sleepy ? 0.85 : 0.48)) {
      _spawnAccum = 0;
      final kind = _ambientKind();
      final isRain = kind == ParticleKind.raindrop;
      _particles.add(
        Particle(
          x: widget.size * (0.18 + _rng.nextDouble() * 0.64),
          y: isRain ? widget.size * 0.55 : widget.size * 0.25 + _rng.nextDouble() * widget.size * 0.35,
          vx: isRain ? (_rng.nextDouble() - 0.5) * 10 : (_rng.nextDouble() - 0.5) * 20,
          vy: isRain ? 45 + _rng.nextDouble() * 25 : -24 - _rng.nextDouble() * 22,
          size: kind == ParticleKind.zzz ? 10 : 6 + _rng.nextDouble() * 6,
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
    _bounceCtrl.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final skin = NuboCatalog.byId(widget.equipped.skin);
    final hat = NuboCatalog.byId(widget.equipped.hat);
    final eyes = NuboCatalog.byId(widget.equipped.eyes);
    final acc = NuboCatalog.byId(widget.equipped.accessory);
    final hasTint = skin != null && skin.id != 'skin_classic';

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
      onPanUpdate: (details) {
        setState(() {
          _tilt = Offset(
            (_tilt.dx + details.delta.dx * 0.15).clamp(-10, 10),
            (_tilt.dy + details.delta.dy * 0.15).clamp(-8, 8),
          );
        });
      },
      onPanEnd: (_) {
        setState(() => _tilt = Offset.zero);
        triggerBounce(kind: ParticleKind.heart, count: 4);
        widget.onPet?.call();
      },
      child: SizedBox(
        width: widget.size,
        height: widget.size,
        child: AnimatedBuilder(
          animation: Listenable.merge([_floatCtrl, _bounceCtrl]),
          builder: (context, _) {
            final t = _floatCtrl.value * 2 * pi;
            final bobY = sin(t) * 9.0;
            final bounceT = _bounceCtrl.value;
            final squash = _bounceCtrl.isAnimating
                ? sin(bounceT * pi * 3) * (1 - bounceT) * 0.16
                : 0.0;
            final scaleX = 1.0 + squash;
            final scaleY = 1.0 - squash;
            final shadowScale = 1.0 - (bobY + 9) / 140.0;

            return Stack(
              clipBehavior: Clip.none,
              alignment: Alignment.center,
              children: [
                // Dynamic soft Pixar ground shadow
                Positioned(
                  bottom: widget.size * 0.04,
                  child: Transform.scale(
                    scale: shadowScale,
                    child: Container(
                      width: widget.size * 0.56,
                      height: widget.size * 0.11,
                      decoration: BoxDecoration(
                        borderRadius: BorderRadius.circular(999),
                        boxShadow: [
                          BoxShadow(
                            color: (widget.isNight
                                    ? Colors.black
                                    : const Color(0xFF4A3B32))
                                .withValues(alpha: widget.isNight ? 0.45 : 0.18),
                            blurRadius: 22,
                            spreadRadius: 4,
                          ),
                        ],
                      ),
                    ),
                  ),
                ),

                // Subtle glowing rim aura when happy or wearing legendary skin
                if (widget.mood == PetMood.happy ||
                    widget.equipped.skin == 'skin_golden')
                  Container(
                    width: widget.size * 0.72,
                    height: widget.size * 0.72,
                    decoration: BoxDecoration(
                      shape: BoxShape.circle,
                      boxShadow: [
                        BoxShadow(
                          color: (hasTint ? skin.tint : const Color(0xFFFFE599))
                              .withValues(alpha: 0.35),
                          blurRadius: 42,
                          spreadRadius: 6,
                        ),
                      ],
                    ),
                  ),

                // Floating 3D Nubo Character + anchored cosmetics
                Transform.translate(
                  offset: Offset(_tilt.dx, bobY + _tilt.dy),
                  child: Transform(
                    alignment: Alignment.bottomCenter,
                    transform: Matrix4.identity()
                      ..setEntry(3, 2, 0.001)
                      ..rotateY(_tilt.dx * -0.025)
                      ..rotateX(_tilt.dy * 0.02)
                      ..scaleByDouble(scaleX, scaleY, 1.0, 1.0),
                    child: Stack(
                      clipBehavior: Clip.none,
                      alignment: Alignment.center,
                      children: [
                        ColorFiltered(
                          colorFilter: hasTint
                              ? ColorFilter.mode(
                                  skin.tint.withValues(alpha: 0.42),
                                  BlendMode.modulate,
                                )
                              : const ColorFilter.mode(
                                  Colors.transparent,
                                  BlendMode.dst,
                                ),
                          child: Image.asset(
                            _assetForMood(),
                            width: widget.size * 0.92,
                            height: widget.size * 0.92,
                            fit: BoxFit.contain,
                            filterQuality: FilterQuality.high,
                            errorBuilder: (context, error, stack) => Container(
                              width: widget.size * 0.65,
                              height: widget.size * 0.65,
                              decoration: BoxDecoration(
                                shape: BoxShape.circle,
                                color: skin?.tint ?? Colors.white,
                                boxShadow: const [
                                  BoxShadow(
                                    color: Colors.black12,
                                    blurRadius: 16,
                                    offset: Offset(0, 8),
                                  ),
                                ],
                              ),
                              alignment: Alignment.center,
                              child: const Text(
                                '☁️',
                                style: TextStyle(fontSize: 64),
                              ),
                            ),
                          ),
                        ),

                        // Anchored Eye / Glasses cosmetic slot
                        if (eyes != null &&
                            eyes.id != 'eyes_classic' &&
                            widget.mood != PetMood.sleepy)
                          Positioned(
                            top: widget.size * 0.30,
                            child: Text(
                              eyes.emoji,
                              style: TextStyle(fontSize: widget.size * 0.22),
                            ),
                          ),

                        // Anchored Hat cosmetic slot
                        if (hat != null && hat.id != 'hat_none')
                          Positioned(
                            top: widget.size * 0.02,
                            child: Transform.rotate(
                              angle: sin(t) * 0.04,
                              child: Text(
                                hat.emoji,
                                style: TextStyle(
                                  fontSize: widget.size * 0.25,
                                  shadows: const [
                                    Shadow(
                                      color: Colors.black26,
                                      blurRadius: 10,
                                      offset: Offset(0, 4),
                                    ),
                                  ],
                                ),
                              ),
                            ),
                          ),

                        // Anchored Accessory cosmetic slot
                        if (acc != null && acc.id != 'acc_none')
                          Positioned(
                            bottom: widget.size * 0.19,
                            right: acc.id == 'acc_umbrella' ||
                                    acc.id == 'acc_boba'
                                ? widget.size * 0.04
                                : null,
                            child: Text(
                              acc.emoji,
                              style: TextStyle(
                                fontSize: widget.size * 0.19,
                                shadows: const [
                                  Shadow(
                                    color: Colors.black26,
                                    blurRadius: 8,
                                    offset: Offset(0, 3),
                                  ),
                                ],
                              ),
                            ),
                          ),
                      ],
                    ),
                  ),
                ),

                // Ambient & interactive particles on top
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
