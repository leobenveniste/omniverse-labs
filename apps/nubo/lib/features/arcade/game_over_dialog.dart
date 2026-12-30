import 'package:flutter/material.dart';

import '../../controllers/nubo_store.dart';
import '../../core/l10n/app_localizations.dart';
import '../../core/theme/nubo_theme.dart';

class GameOverDialog extends StatefulWidget {
  const GameOverDialog({
    super.key,
    required this.store,
    required this.score,
    required this.bestScore,
    required this.coinsReward,
    required this.xpReward,
    required this.onPlayAgain,
  });

  final NuboStore store;
  final int score;
  final int bestScore;
  final int coinsReward;
  final int xpReward;
  final VoidCallback onPlayAgain;

  @override
  State<GameOverDialog> createState() => _GameOverDialogState();
}

class _GameOverDialogState extends State<GameOverDialog> {
  bool _doubled = false;
  bool _loadingAd = false;

  @override
  Widget build(BuildContext context) {
    final l10n = AppLocalizations.of(context);
    final totalCoins = _doubled ? widget.coinsReward * 2 : widget.coinsReward;

    return AlertDialog(
      backgroundColor: NuboColors.creamBg,
      shape: const RoundedRectangleBorder(borderRadius: NuboRadius.lg),
      title: Text(
        '${l10n.scoreLabel}: ${widget.score}',
        textAlign: TextAlign.center,
      ),
      content: Column(
        mainAxisSize: MainAxisSize.min,
        children: [
          Text(
            '${l10n.bestLabel}: ${widget.bestScore}',
            style: Theme.of(context).textTheme.bodySmall,
          ),
          const SizedBox(height: NuboSpacing.s16),
          Row(
            mainAxisAlignment: MainAxisAlignment.center,
            children: [
              Chip(
                label: Text('🪙 ${l10n.coinsEarned(totalCoins)}'),
                backgroundColor: Colors.white,
              ),
              const SizedBox(width: NuboSpacing.s8),
              Chip(
                label: Text('✨ ${l10n.xpEarned(widget.xpReward)}'),
                backgroundColor: Colors.white,
              ),
            ],
          ),
          if (!_doubled && widget.coinsReward > 0) ...[
            const SizedBox(height: NuboSpacing.s16),
            SizedBox(
              width: double.infinity,
              child: ElevatedButton.icon(
                style: ElevatedButton.styleFrom(
                  backgroundColor: NuboColors.berryGem,
                  foregroundColor: Colors.white,
                ),
                onPressed: _loadingAd
                    ? null
                    : () async {
                        setState(() => _loadingAd = true);
                        final ok = await widget.store
                            .grantDoubleCoinsAd(widget.coinsReward);
                        if (!mounted) return;
                        setState(() {
                          _loadingAd = false;
                          if (ok) _doubled = true;
                        });
                      },
                icon: const Icon(Icons.play_circle_outline_rounded),
                label: Text(l10n.btnWatchAd2x),
              ),
            ),
          ],
        ],
      ),
      actions: [
        TextButton(
          onPressed: () {
            Navigator.pop(context); // dialog
            Navigator.pop(context); // game screen
          },
          child: Text(l10n.btnDone),
        ),
        ElevatedButton(
          onPressed: () {
            Navigator.pop(context);
            widget.onPlayAgain();
          },
          child: Text(l10n.btnPlayAgain),
        ),
      ],
    );
  }
}
