import 'package:flutter/material.dart';

import '../../controllers/nubo_store.dart';
import '../../core/services/play_games_service.dart';
import '../../core/theme/nubo_theme.dart';

class AchievementsSheet extends StatelessWidget {
  const AchievementsSheet({super.key, required this.store});

  final NuboStore store;

  @override
  Widget build(BuildContext context) {
    final es = store.localeCode == 'es';
    return AnimatedBuilder(
      animation: store,
      builder: (context, _) {
        final total = PlayGamesCatalog.achievements.length;
        final unlockedCount = store.unlockedAchievements.length;

        return Container(
          height: MediaQuery.of(context).size.height * 0.84,
          padding: const EdgeInsets.all(NuboSpacing.s16),
          decoration: const BoxDecoration(
            color: NuboColors.creamBg,
            borderRadius: BorderRadius.vertical(top: Radius.circular(28)),
          ),
          child: Column(
            children: [
              Container(
                width: 40,
                height: 4,
                decoration: BoxDecoration(
                  color: Colors.black12,
                  borderRadius: NuboRadius.pill,
                ),
              ),
              const SizedBox(height: NuboSpacing.s16),
              Row(
                children: [
                  Text(
                    es ? 'Logros y Rachas' : 'Achievements & Streaks',
                    style: Theme.of(context).textTheme.titleMedium,
                  ),
                  const Spacer(),
                  Chip(
                    label: Text('$unlockedCount / $total'),
                    backgroundColor: Colors.white,
                  ),
                ],
              ),
              const SizedBox(height: NuboSpacing.s12),
              // Streak hero card
              Container(
                padding: const EdgeInsets.all(NuboSpacing.s16),
                decoration: BoxDecoration(
                  gradient: const LinearGradient(
                    colors: [Color(0xFFF4A261), Color(0xFFE76F51)],
                  ),
                  borderRadius: NuboRadius.lg,
                ),
                child: Row(
                  children: [
                    const Text('🔥', style: TextStyle(fontSize: 36)),
                    const SizedBox(width: NuboSpacing.s12),
                    Expanded(
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          Text(
                            es
                                ? 'Racha actual: ${store.consecutiveStreak} días'
                                : 'Current streak: ${store.consecutiveStreak} days',
                            style: const TextStyle(
                              color: Colors.white,
                              fontSize: 16,
                              fontWeight: FontWeight.w700,
                            ),
                          ),
                          Text(
                            es
                                ? 'Mejor racha: ${store.bestStreak} días'
                                : 'Longest streak: ${store.bestStreak} days',
                            style: const TextStyle(
                              color: Colors.white70,
                              fontSize: 12,
                            ),
                          ),
                        ],
                      ),
                    ),
                    Column(
                      children: [
                        Icon(
                          store.playGames.isSignedIn
                              ? Icons.verified_rounded
                              : Icons.sports_esports_rounded,
                          color: Colors.white,
                        ),
                        Text(
                          store.playGames.isSignedIn
                              ? 'Play Games'
                              : (es ? 'Local' : 'Local'),
                          style: const TextStyle(
                            color: Colors.white,
                            fontSize: 10,
                            fontWeight: FontWeight.w700,
                          ),
                        ),
                      ],
                    ),
                  ],
                ),
              ),
              const SizedBox(height: NuboSpacing.s12),
              // Native Google Play Games overlays
              Row(
                children: [
                  Expanded(
                    child: OutlinedButton.icon(
                      onPressed: () async {
                        final ok =
                            await store.playGames.showNativeAchievements();
                        if (!ok && context.mounted) {
                          ScaffoldMessenger.of(context).showSnackBar(
                            SnackBar(
                              content: Text(
                                es
                                    ? 'Conecta tu APP_ID de Play Games en game_services.xml'
                                    : 'Add your Play Games APP_ID in game_services.xml',
                              ),
                            ),
                          );
                        }
                      },
                      icon: const Icon(Icons.emoji_events_rounded, size: 18),
                      label: Text(es ? 'Play Logros' : 'Play Trophies'),
                    ),
                  ),
                  const SizedBox(width: NuboSpacing.s8),
                  Expanded(
                    child: OutlinedButton.icon(
                      onPressed: () async {
                        final ok =
                            await store.playGames.showNativeLeaderboards();
                        if (!ok && context.mounted) {
                          ScaffoldMessenger.of(context).showSnackBar(
                            SnackBar(
                              content: Text(
                                es
                                    ? 'Conecta tu APP_ID de Play Games en game_services.xml'
                                    : 'Add your Play Games APP_ID in game_services.xml',
                              ),
                            ),
                          );
                        }
                      },
                      icon: const Icon(Icons.leaderboard_rounded, size: 18),
                      label: Text(es ? 'Play Rankings' : 'Play Boards'),
                    ),
                  ),
                ],
              ),
              const SizedBox(height: NuboSpacing.s12),
              Expanded(
                child: ListView.separated(
                  itemCount: PlayGamesCatalog.achievements.length,
                  separatorBuilder: (_, _) =>
                      const SizedBox(height: NuboSpacing.s8),
                  itemBuilder: (context, idx) {
                    final ach = PlayGamesCatalog.achievements[idx];
                    final unlocked =
                        store.unlockedAchievements.contains(ach.key);
                    final progress =
                        store.achievementProgress(ach.key).clamp(0, ach.targetSteps);
                    return Container(
                      padding: const EdgeInsets.all(NuboSpacing.s12),
                      decoration: BoxDecoration(
                        color: unlocked ? NuboColors.apricotBg : Colors.white,
                        borderRadius: NuboRadius.md,
                        border: Border.all(
                          color: unlocked
                              ? NuboColors.honeyPrimary
                              : Colors.black12,
                          width: unlocked ? 1.5 : 1,
                        ),
                      ),
                      child: Row(
                        children: [
                          Text(ach.emoji, style: const TextStyle(fontSize: 28)),
                          const SizedBox(width: NuboSpacing.s12),
                          Expanded(
                            child: Column(
                              crossAxisAlignment: CrossAxisAlignment.start,
                              children: [
                                Text(
                                  ach.title(store.localeCode),
                                  style: Theme.of(context).textTheme.bodyMedium,
                                ),
                                Text(
                                  ach.desc(store.localeCode),
                                  style: Theme.of(context).textTheme.bodySmall,
                                ),
                                if (ach.isIncremental) ...[
                                  const SizedBox(height: NuboSpacing.s4),
                                  ClipRRect(
                                    borderRadius: NuboRadius.pill,
                                    child: LinearProgressIndicator(
                                      value: progress / ach.targetSteps,
                                      minHeight: 6,
                                      backgroundColor: Colors.black12,
                                      valueColor:
                                          const AlwaysStoppedAnimation<Color>(
                                        NuboColors.sageHealthy,
                                      ),
                                    ),
                                  ),
                                ],
                              ],
                            ),
                          ),
                          const SizedBox(width: NuboSpacing.s8),
                          Column(
                            children: [
                              Icon(
                                unlocked
                                    ? Icons.check_circle_rounded
                                    : Icons.lock_outline_rounded,
                                color: unlocked
                                    ? NuboColors.sageHealthy
                                    : NuboColors.inkMuted,
                              ),
                              Text(
                                '💎${ach.rewardGems}',
                                style: const TextStyle(
                                  fontSize: 10,
                                  fontWeight: FontWeight.w700,
                                ),
                              ),
                            ],
                          ),
                        ],
                      ),
                    );
                  },
                ),
              ),
            ],
          ),
        );
      },
    );
  }
}
