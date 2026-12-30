import 'dart:math';

import 'package:flutter/material.dart';
import 'package:flutter/scheduler.dart';

import '../../controllers/nubo_store.dart';
import '../../core/l10n/app_localizations.dart';
import '../../core/theme/nubo_theme.dart';
import 'game_over_dialog.dart';

class _FallingItem {
  _FallingItem({
    required this.x,
    required this.y,
    required this.speed,
    required this.emoji,
    required this.isBad,
    required this.points,
  });

  double x; // 0..1 normalized
  double y; // 0..1 normalized
  double speed;
  String emoji;
  bool isBad;
  int points;
}

class SnackDropGame extends StatefulWidget {
  const SnackDropGame({super.key, required this.store});

  final NuboStore store;

  @override
  State<SnackDropGame> createState() => _SnackDropGameState();
}

class _SnackDropGameState extends State<SnackDropGame>
    with SingleTickerProviderStateMixin {
  late final Ticker _ticker;
  final Random _rng = Random();
  final List<_FallingItem> _items = [];

  double _playerX = 0.5;
  int _score = 0;
  int _lives = 3;
  int _combo = 0;
  double _spawnTimer = 0;
  Duration _lastElapsed = Duration.zero;
  bool _running = true;

  @override
  void initState() {
    super.initState();
    _ticker = createTicker(_onTick)..start();
  }

  void _restart() {
    setState(() {
      _items.clear();
      _playerX = 0.5;
      _score = 0;
      _lives = 3;
      _combo = 0;
      _spawnTimer = 0;
      _running = true;
      _lastElapsed = Duration.zero;
    });
  }

  void _onTick(Duration elapsed) {
    if (!_running) return;
    final dt = _lastElapsed == Duration.zero
        ? 0.016
        : ((elapsed - _lastElapsed).inMicroseconds / 1e6).clamp(0.0, 0.05);
    _lastElapsed = elapsed;

    final difficulty = 1.0 + (_score / 180.0).clamp(0.0, 1.5);
    _spawnTimer += dt * difficulty;
    if (_spawnTimer >= 0.65) {
      _spawnTimer = 0;
      final bad = _rng.nextDouble() < 0.22;
      final treats = const ['🍓', '🍪', '🧋', '🍰', '⭐'];
      _items.add(
        _FallingItem(
          x: 0.1 + _rng.nextDouble() * 0.8,
          y: -0.05,
          speed: (0.34 + _rng.nextDouble() * 0.18) * difficulty,
          emoji: bad ? '🌩️' : treats[_rng.nextInt(treats.length)],
          isBad: bad,
          points: bad ? 0 : 10,
        ),
      );
    }

    for (var i = _items.length - 1; i >= 0; i--) {
      final item = _items[i];
      item.y += item.speed * dt;

      // Catch window near Nubo
      if (item.y >= 0.76 && item.y <= 0.88 && (item.x - _playerX).abs() < 0.13) {
        _items.removeAt(i);
        if (item.isBad) {
          widget.store.feedback.error();
          _lives -= 1;
          _combo = 0;
          if (_lives <= 0) {
            _finishGame();
            return;
          }
        } else {
          widget.store.feedback.pet();
          _combo += 1;
          _score += item.points + (_combo >= 5 ? 5 : 0);
        }
      } else if (item.y > 1.05) {
        _items.removeAt(i);
      }
    }
    setState(() {});
  }

  Future<void> _finishGame() async {
    _running = false;
    final coinsReward = (_score * 0.6).round().clamp(5, 300);
    final xpReward = (_score * 0.35).round().clamp(5, 120);
    await widget.store.recordMiniGameResult(
      gameId: 'snack_drop',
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
        bestScore: widget.store.bestSnackDrop,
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
            colors: [Color(0xFFFFE5EC), Color(0xFFFFF8F0)],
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
                    _playerX = (_playerX + d.delta.dx / w).clamp(0.1, 0.9);
                  });
                },
                child: Stack(
                  children: [
                    // HUD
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
                          Text(
                            '❤️' * _lives,
                            style: const TextStyle(fontSize: 18),
                          ),
                        ],
                      ),
                    ),
                    // Falling items
                    ..._items.map(
                      (item) => Positioned(
                        left: item.x * w - 20,
                        top: item.y * h - 20,
                        child: Text(
                          item.emoji,
                          style: const TextStyle(fontSize: 36),
                        ),
                      ),
                    ),
                    // Nubo player
                    Positioned(
                      left: _playerX * w - 48,
                      top: h * 0.78,
                      child: Image.asset(
                        'assets/characters/nubo_happy.png',
                        width: 96,
                        height: 96,
                        errorBuilder: (_, _, _) => const Text(
                          '☁️',
                          style: TextStyle(fontSize: 64),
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
