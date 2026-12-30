import 'package:flutter/material.dart';

import '../../controllers/nubo_store.dart';
import '../../core/l10n/app_localizations.dart';
import '../../core/services/cloud_service.dart';
import '../../core/theme/nubo_theme.dart';
import '../../models/cosmetic_item.dart';

class LeaderboardsScreen extends StatefulWidget {
  const LeaderboardsScreen({super.key, required this.store});

  final NuboStore store;

  @override
  State<LeaderboardsScreen> createState() => _LeaderboardsScreenState();
}

class _LeaderboardsScreenState extends State<LeaderboardsScreen> {
  String _selectedGame = 'snack_drop';
  late Future<List<LeaderboardEntry>> _future;

  @override
  void initState() {
    super.initState();
    _future = widget.store.cloud.fetchLeaderboard(_selectedGame);
  }

  void _selectGame(String gameId) {
    setState(() {
      _selectedGame = gameId;
      _future = widget.store.cloud.fetchLeaderboard(gameId);
    });
  }

  @override
  Widget build(BuildContext context) {
    final l10n = AppLocalizations.of(context);
    return Scaffold(
      backgroundColor: NuboColors.creamBg,
      appBar: AppBar(
        backgroundColor: NuboColors.creamBg,
        elevation: 0,
        title: Text(l10n.leaderboardsTitle),
        actions: [
          IconButton(
            tooltip: 'Google Play Games',
            icon: const Icon(Icons.sports_esports_rounded),
            onPressed: () async {
              final ok = await widget.store.playGames
                  .showNativeLeaderboards(gameId: _selectedGame);
              if (!ok && context.mounted) {
                ScaffoldMessenger.of(context).showSnackBar(
                  const SnackBar(
                    content: Text(
                      'Connect your Play Games APP_ID in game_services.xml',
                    ),
                  ),
                );
              }
            },
          ),
        ],
      ),
      body: Column(
        children: [
          Padding(
            padding: const EdgeInsets.symmetric(horizontal: NuboSpacing.s16),
            child: Row(
              children: [
                _chip('snack_drop', l10n.gameSnackDrop),
                const SizedBox(width: NuboSpacing.s8),
                _chip('sky_hop', l10n.gameSkyHop),
                const SizedBox(width: NuboSpacing.s8),
                _chip('match_rush', l10n.gameMatchRush),
              ],
            ),
          ),
          const SizedBox(height: NuboSpacing.s12),
          Expanded(
            child: FutureBuilder<List<LeaderboardEntry>>(
              future: _future,
              builder: (context, snapshot) {
                if (!snapshot.hasData) {
                  return const Center(child: CircularProgressIndicator());
                }
                final entries = snapshot.data!;
                if (entries.isEmpty) {
                  return Center(child: Text(l10n.noLeaderboardYet));
                }
                return ListView.separated(
                  padding: const EdgeInsets.all(NuboSpacing.s16),
                  itemCount: entries.length,
                  separatorBuilder: (_, _) =>
                      const SizedBox(height: NuboSpacing.s8),
                  itemBuilder: (context, idx) {
                    final e = entries[idx];
                    final hat = NuboCatalog.byId(e.hatId)?.emoji ?? '☁️';
                    return Container(
                      padding: const EdgeInsets.all(NuboSpacing.s16),
                      decoration: BoxDecoration(
                        color: Colors.white,
                        borderRadius: NuboRadius.md,
                      ),
                      child: Row(
                        children: [
                          SizedBox(
                            width: 28,
                            child: Text(
                              '#${idx + 1}',
                              style: TextStyle(
                                fontWeight: FontWeight.w700,
                                color: idx == 0
                                    ? NuboColors.goldCoin
                                    : NuboColors.inkMuted,
                              ),
                            ),
                          ),
                          Text(
                            hat == '🚫' ? '☁️' : hat,
                            style: const TextStyle(fontSize: 24),
                          ),
                          const SizedBox(width: NuboSpacing.s12),
                          Expanded(
                            child: Text(
                              e.displayName,
                              style: Theme.of(context).textTheme.bodyMedium,
                            ),
                          ),
                          Text(
                            '${e.score}',
                            style: Theme.of(context).textTheme.titleMedium,
                          ),
                        ],
                      ),
                    );
                  },
                );
              },
            ),
          ),
        ],
      ),
    );
  }

  Widget _chip(String id, String label) {
    final selected = _selectedGame == id;
    return Expanded(
      child: ChoiceChip(
        label: Text(
          label,
          maxLines: 1,
          overflow: TextOverflow.ellipsis,
        ),
        selected: selected,
        selectedColor: NuboColors.honeyPrimary,
        backgroundColor: Colors.white,
        onSelected: (_) => _selectGame(id),
      ),
    );
  }
}
