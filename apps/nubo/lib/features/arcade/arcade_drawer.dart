import 'package:flutter/material.dart';

import '../../controllers/nubo_store.dart';
import '../../core/l10n/app_localizations.dart';
import '../../core/theme/nubo_theme.dart';
import '../leaderboards/leaderboards_screen.dart';
import 'match_rush_game.dart';
import 'sky_hop_game.dart';
import 'snack_drop_game.dart';

class ArcadeDrawer extends StatelessWidget {
  const ArcadeDrawer({super.key, required this.store});

  final NuboStore store;

  @override
  Widget build(BuildContext context) {
    final l10n = AppLocalizations.of(context);
    return Container(
      padding: const EdgeInsets.all(NuboSpacing.s24),
      decoration: const BoxDecoration(
        color: NuboColors.creamBg,
        borderRadius: BorderRadius.vertical(top: Radius.circular(28)),
      ),
      child: SafeArea(
        top: false,
        child: Column(
          mainAxisSize: MainAxisSize.min,
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Row(
              children: [
                Text(
                  l10n.arcadeTitle,
                  style: Theme.of(context).textTheme.titleMedium,
                ),
                const Spacer(),
                TextButton.icon(
                  onPressed: () {
                    Navigator.pop(context);
                    Navigator.push(
                      context,
                      MaterialPageRoute(
                        builder: (_) => LeaderboardsScreen(store: store),
                      ),
                    );
                  },
                  icon: const Icon(Icons.emoji_events_rounded, size: 18),
                  label: Text(l10n.leaderboardsTitle),
                ),
              ],
            ),
            const SizedBox(height: NuboSpacing.s16),
            _GameCard(
              emoji: '🍓',
              title: l10n.gameSnackDrop,
              subtitle: l10n.gameSnackDropDesc,
              best: store.bestSnackDrop,
              color: const Color(0xFFFFD6E0),
              onTap: () {
                Navigator.pop(context);
                Navigator.push(
                  context,
                  MaterialPageRoute(
                    builder: (_) => SnackDropGame(store: store),
                  ),
                );
              },
            ),
            const SizedBox(height: NuboSpacing.s12),
            _GameCard(
              emoji: '☁️',
              title: l10n.gameSkyHop,
              subtitle: l10n.gameSkyHopDesc,
              best: store.bestSkyHop,
              color: const Color(0xFFD6EEFF),
              onTap: () {
                Navigator.pop(context);
                Navigator.push(
                  context,
                  MaterialPageRoute(
                    builder: (_) => SkyHopGame(store: store),
                  ),
                );
              },
            ),
            const SizedBox(height: NuboSpacing.s12),
            _GameCard(
              emoji: '✨',
              title: l10n.gameMatchRush,
              subtitle: l10n.gameMatchRushDesc,
              best: store.bestMatchRush,
              color: const Color(0xFFE7DCFA),
              onTap: () {
                Navigator.pop(context);
                Navigator.push(
                  context,
                  MaterialPageRoute(
                    builder: (_) => MatchRushGame(store: store),
                  ),
                );
              },
            ),
          ],
        ),
      ),
    );
  }
}

class _GameCard extends StatelessWidget {
  const _GameCard({
    required this.emoji,
    required this.title,
    required this.subtitle,
    required this.best,
    required this.color,
    required this.onTap,
  });

  final String emoji;
  final String title;
  final String subtitle;
  final int best;
  final Color color;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    final l10n = AppLocalizations.of(context);
    return Material(
      color: Colors.white,
      borderRadius: NuboRadius.lg,
      child: InkWell(
        onTap: onTap,
        borderRadius: NuboRadius.lg,
        child: Padding(
          padding: const EdgeInsets.all(NuboSpacing.s16),
          child: Row(
            children: [
              Container(
                width: 56,
                height: 56,
                decoration: BoxDecoration(
                  color: color,
                  borderRadius: NuboRadius.md,
                ),
                alignment: Alignment.center,
                child: Text(emoji, style: const TextStyle(fontSize: 28)),
              ),
              const SizedBox(width: NuboSpacing.s12),
              Expanded(
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text(title, style: Theme.of(context).textTheme.titleMedium),
                    Text(subtitle, style: Theme.of(context).textTheme.bodySmall),
                  ],
                ),
              ),
              Column(
                crossAxisAlignment: CrossAxisAlignment.end,
                children: [
                  Text(
                    l10n.bestLabel,
                    style: Theme.of(context).textTheme.bodySmall,
                  ),
                  Text(
                    '$best',
                    style: Theme.of(context).textTheme.titleMedium,
                  ),
                ],
              ),
            ],
          ),
        ),
      ),
    );
  }
}
