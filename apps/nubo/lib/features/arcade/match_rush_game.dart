import 'dart:async';
import 'dart:math';

import 'package:flutter/material.dart';

import '../../controllers/nubo_store.dart';
import '../../core/l10n/app_localizations.dart';
import '../../core/theme/nubo_theme.dart';
import 'game_over_dialog.dart';

class MatchRushGame extends StatefulWidget {
  const MatchRushGame({super.key, required this.store});

  final NuboStore store;

  @override
  State<MatchRushGame> createState() => _MatchRushGameState();
}

class _MatchRushGameState extends State<MatchRushGame> {
  static const int _cols = 5;
  static const int _rows = 6;
  static const List<String> _symbols = ['☁️', '⭐', '🍓', '🍵', '🌙'];

  final Random _rng = Random();
  late List<List<String>> _grid;
  Timer? _timer;
  int _secondsLeft = 45;
  int _score = 0;

  @override
  void initState() {
    super.initState();
    _initGrid();
    _startTimer();
  }

  void _initGrid() {
    _grid = List.generate(
      _rows,
      (_) => List.generate(_cols, (_) => _symbols[_rng.nextInt(_symbols.length)]),
    );
  }

  void _startTimer() {
    _timer?.cancel();
    _timer = Timer.periodic(const Duration(seconds: 1), (t) {
      if (_secondsLeft <= 1) {
        t.cancel();
        _finishGame();
      } else {
        setState(() => _secondsLeft -= 1);
      }
    });
  }

  void _restart() {
    setState(() {
      _score = 0;
      _secondsLeft = 45;
      _initGrid();
    });
    _startTimer();
  }

  void _tapTile(int r, int c) {
    final target = _grid[r][c];
    final visited = <String>{};
    final group = <Point<int>>[];

    void dfs(int cr, int cc) {
      if (cr < 0 || cr >= _rows || cc < 0 || cc >= _cols) return;
      final key = '$cr,$cc';
      if (visited.contains(key)) return;
      if (_grid[cr][cc] != target) return;
      visited.add(key);
      group.add(Point(cr, cc));
      dfs(cr + 1, cc);
      dfs(cr - 1, cc);
      dfs(cr, cc + 1);
      dfs(cr, cc - 1);
    }

    dfs(r, c);
    if (group.length < 3) {
      widget.store.feedback.tap();
      return;
    }

    widget.store.feedback.coin();
    setState(() {
      _score += group.length * 10 + (group.length >= 5 ? 25 : 0);
      for (final p in group) {
        _grid[p.x][p.y] = '';
      }
      // Collapse columns
      for (var col = 0; col < _cols; col++) {
        final colItems = <String>[];
        for (var row = _rows - 1; row >= 0; row--) {
          if (_grid[row][col].isNotEmpty) colItems.add(_grid[row][col]);
        }
        while (colItems.length < _rows) {
          colItems.add(_symbols[_rng.nextInt(_symbols.length)]);
        }
        for (var row = 0; row < _rows; row++) {
          _grid[_rows - 1 - row][col] = colItems[row];
        }
      }
    });
  }

  Future<void> _finishGame() async {
    final coinsReward = (_score * 0.35).round().clamp(10, 320);
    final xpReward = (_score * 0.25).round().clamp(5, 120);
    await widget.store.recordMiniGameResult(
      gameId: 'match_rush',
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
        bestScore: widget.store.bestMatchRush,
        coinsReward: coinsReward,
        xpReward: xpReward,
        onPlayAgain: _restart,
      ),
    );
  }

  @override
  void dispose() {
    _timer?.cancel();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final l10n = AppLocalizations.of(context);
    return Scaffold(
      backgroundColor: NuboColors.lavenderBg,
      appBar: AppBar(
        backgroundColor: NuboColors.lavenderBg,
        elevation: 0,
        title: Text(l10n.gameMatchRush),
        actions: [
          Center(
            child: Padding(
              padding: const EdgeInsets.only(right: NuboSpacing.s16),
              child: Text(
                '⏱ $_secondsLeft s   ⭐ $_score',
                style: const TextStyle(fontWeight: FontWeight.w700),
              ),
            ),
          ),
        ],
      ),
      body: Padding(
        padding: const EdgeInsets.all(NuboSpacing.s16),
        child: Center(
          child: AspectRatio(
            aspectRatio: _cols / _rows,
            child: GridView.builder(
              physics: const NeverScrollableScrollPhysics(),
              gridDelegate: const SliverGridDelegateWithFixedCrossAxisCount(
                crossAxisCount: _cols,
                crossAxisSpacing: NuboSpacing.s8,
                mainAxisSpacing: NuboSpacing.s8,
              ),
              itemCount: _rows * _cols,
              itemBuilder: (context, idx) {
                final r = idx ~/ _cols;
                final c = idx % _cols;
                final sym = _grid[r][c];
                return Material(
                  color: Colors.white,
                  borderRadius: NuboRadius.md,
                  child: InkWell(
                    borderRadius: NuboRadius.md,
                    onTap: () => _tapTile(r, c),
                    child: Center(
                      child: Text(sym, style: const TextStyle(fontSize: 30)),
                    ),
                  ),
                );
              },
            ),
          ),
        ),
      ),
    );
  }
}
