import 'dart:math';

import 'package:flutter/material.dart';
import 'package:flutter/scheduler.dart';

import '../../controllers/nubo_store.dart';
import '../../core/l10n/app_localizations.dart';
import '../../core/theme/nubo_theme.dart';
import 'game_over_dialog.dart';

class _CloudPlatform {
  _CloudPlatform({required this.x, required this.y, this.hasCoin = false});
  double x; // 0..1
  double y; // screen y normalized
  bool hasCoin;
}

class SkyHopGame extends StatefulWidget {
  const SkyHopGame({super.key, required this.store});

  final NuboStore store;

  @override
  State<SkyHopGame> createState() => _SkyHopGameState();
}

class _SkyHopGameState extends State<SkyHopGame>
    with SingleTickerProviderStateMixin {
  late final Ticker _ticker;
  final Random _rng = Random();
  final List<_CloudPlatform> _platforms = [];

  double _x = 0.5;
  double _y = 0.65;
  double _vy = -0.95;
  int _score = 0;
  int _bonusCoins = 0;
  Duration _lastElapsed = Duration.zero;
  bool _running = true;

  @override
  void initState() {
    super.initState();
    _seedPlatforms();
    _ticker = createTicker(_onTick)..start();
  }

  void _seedPlatforms() {
    _platforms.clear();
    _platforms.add(_CloudPlatform(x: 0.5, y: 0.82));
    for (var i = 1; i <= 7; i++) {
      _platforms.add(
        _CloudPlatform(
          x: 0.14 + _rng.nextDouble() * 0.72,
          y: 0.82 - i * 0.125,
          hasCoin: _rng.nextDouble() < 0.35,
        ),
      );
    }
  }

  void _restart() {
    setState(() {
      _x = 0.5;
      _y = 0.65;
      _vy = -0.95;
      _score = 0;
      _bonusCoins = 0;
      _running = true;
      _lastElapsed = Duration.zero;
      _seedPlatforms();
    });
  }

  void _onTick(Duration elapsed) {
    if (!_running) return;
    final dt = _lastElapsed == Duration.zero
        ? 0.016
        : ((elapsed - _lastElapsed).inMicroseconds / 1e6).clamp(0.0, 0.05);
    _lastElapsed = elapsed;

    const gravity = 2.15;
    _vy += gravity * dt;
    _y += _vy * dt;

    // Platform bounce when falling
    if (_vy > 0) {
      for (final p in _platforms) {
        final nearY = (_y + 0.06 - p.y).abs() < 0.04;
        final nearX = (_x - p.x).abs() < 0.16;
        if (nearY && nearX) {
          _vy = -1.05;
          widget.store.feedback.pet();
          if (p.hasCoin) {
            p.hasCoin = false;
            _bonusCoins += 5;
            _score += 10;
          }
          break;
        }
      }
    }

    // Scroll camera upward
    if (_y < 0.42) {
      final diff = 0.42 - _y;
      _y = 0.42;
      _score += (diff * 120).round();
      for (final p in _platforms) {
        p.y += diff;
      }
      _platforms.removeWhere((p) => p.y > 1.05);
      while (_platforms.length < 8) {
        final highest = _platforms.map((p) => p.y).reduce(min);
        _platforms.add(
          _CloudPlatform(
            x: 0.14 + _rng.nextDouble() * 0.72,
            y: highest - (0.11 + _rng.nextDouble() * 0.04),
            hasCoin: _rng.nextDouble() < 0.35,
          ),
        );
      }
    }

    if (_y > 1.06) {
      _finishGame();
      return;
    }
    setState(() {});
  }

  Future<void> _finishGame() async {
    _running = false;
    final coinsReward = (_score * 0.3).round().clamp(5, 250) + _bonusCoins;
    final xpReward = (_score * 0.2).round().clamp(5, 110);
    await widget.store.recordMiniGameResult(
      gameId: 'sky_hop',
      score: _score,
      coinsReward: coinsReward,
      xpReward: xpReward,
    );
    if (!mounted) return;
    await showDialog<void>(
      context: context,
      barrierDismissible: false,
      builder: (_) => GameOverDialog(
        store: widget.store,
        score: _score,
        bestScore: widget.store.bestSkyHop,
        coinsReward: coinsReward,
        xpReward: xpReward,
        onPlayAgain: _restart,
      ),
    );
  }

  @override
  void dispose() {
    _ticker.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final l10n = AppLocalizations.of(context);
    return Scaffold(
      body: Container(
        decoration: const BoxDecoration(
          gradient: LinearGradient(
            begin: Alignment.topCenter,
            end: Alignment.bottomCenter,
            colors: [Color(0xFFCDE8FF), Color(0xFFFFF8F0)],
          ),
        ),
        child: SafeArea(
          child: LayoutBuilder(
            builder: (context, constraints) {
              final w = constraints.maxWidth;
              final h = constraints.maxHeight;
              return GestureDetector(
                behavior: HitTestBehavior.opaque,
                onHorizontalDragUpdate: (d) {
                  setState(() {
                    _x = (_x + d.delta.dx / w).clamp(0.08, 0.92);
                  });
                },
                child: Stack(
                  children: [
                    Positioned(
                      top: NuboSpacing.s12,
                      left: NuboSpacing.s12,
                      right: NuboSpacing.s16,
                      child: Row(
                        children: [
                          IconButton(
                            icon: const Icon(Icons.arrow_back_rounded),
                            onPressed: () => Navigator.pop(context),
                          ),
                          Text(
                            '${l10n.scoreLabel}: $_score',
                            style: Theme.of(context).textTheme.titleMedium,
                          ),
                          const Spacer(),
                          Text('🪙 +$_bonusCoins'),
                        ],
                      ),
                    ),
                    ..._platforms.map(
                      (p) => Positioned(
                        left: p.x * w - 42,
                        top: p.y * h - 14,
                        child: Column(
                          mainAxisSize: MainAxisSize.min,
                          children: [
                            if (p.hasCoin)
                              const Text('🪙', style: TextStyle(fontSize: 18)),
                            Container(
                              width: 84,
                              height: 22,
                              decoration: BoxDecoration(
                                color: Colors.white,
                                borderRadius: NuboRadius.pill,
                                boxShadow: const [
                                  BoxShadow(
                                    color: Colors.black12,
                                    blurRadius: 8,
                                    offset: Offset(0, 4),
                                  ),
                                ],
                              ),
                            ),
                          ],
                        ),
                      ),
                    ),
                    Positioned(
                      left: _x * w - 38,
                      top: _y * h - 38,
                      child: Image.asset(
                        'assets/characters/nubo_idle.png',
                        width: 76,
                        height: 76,
                        errorBuilder: (_, _, _) => const Text(
                          '☁️',
                          style: TextStyle(fontSize: 52),
                        ),
                      ),
                    ),
                  ],
                ),
              );
            },
          ),
        ),
      ),
    );
  }
}
