import 'package:flutter/material.dart';

import '../../controllers/nubo_store.dart';
import '../../core/l10n/app_localizations.dart';
import '../../core/theme/nubo_theme.dart';
import '../../models/daily_quest.dart';

class DailyQuestsSheet extends StatelessWidget {
  const DailyQuestsSheet({super.key, required this.store});

  final NuboStore store;

  @override
  Widget build(BuildContext context) {
    final l10n = AppLocalizations.of(context);

    return AnimatedBuilder(
      animation: store,
      builder: (context, _) => Container(
        height: MediaQuery.of(context).size.height * 0.72,
        padding: const EdgeInsets.all(NuboSpacing.s16),
        decoration: const BoxDecoration(
          color: NuboColors.creamBg,
          borderRadius: BorderRadius.vertical(top: Radius.circular(28)),
        ),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Center(
              child: Container(
                width: 40,
                height: 4,
                decoration: BoxDecoration(
                  color: Colors.black12,
                  borderRadius: NuboRadius.pill,
                ),
              ),
            ),
            const SizedBox(height: NuboSpacing.s16),
            Text(
              l10n.questsTitle,
              style: Theme.of(context).textTheme.titleMedium,
            ),
            const SizedBox(height: NuboSpacing.s12),
            // 7-day gift streak row
            SizedBox(
              height: 92,
              child: ListView.separated(
                scrollDirection: Axis.horizontal,
                itemCount: StreakReward.sevenDayRewards.length,
                separatorBuilder: (_, _) =>
                    const SizedBox(width: NuboSpacing.s8),
                itemBuilder: (context, idx) {
                  final reward = StreakReward.sevenDayRewards[idx];
                  final isToday = reward.day == store.streakDay;
                  final past = reward.day < store.streakDay;
                  return Container(
                    width: 68,
                    padding: const EdgeInsets.all(NuboSpacing.s8),
                    decoration: BoxDecoration(
                      color: isToday
                          ? NuboColors.apricotBg
                          : past
                              ? NuboColors.surfaceTint
                              : Colors.white,
                      borderRadius: NuboRadius.md,
                      border: Border.all(
                        color: isToday
                            ? NuboColors.honeyPrimary
                            : Colors.black12,
                        width: isToday ? 2 : 1,
                      ),
                    ),
                    child: Column(
                      mainAxisAlignment: MainAxisAlignment.center,
                      children: [
                        Text(
                          'D${reward.day}',
                          style: const TextStyle(
                            fontSize: 11,
                            fontWeight: FontWeight.w700,
                          ),
                        ),
                        Text(
                          reward.emoji,
                          style: const TextStyle(fontSize: 22),
                        ),
                        Text(
                          '🪙${reward.coins}',
                          style: const TextStyle(fontSize: 10),
                        ),
                      ],
                    ),
                  );
                },
              ),
            ),
            const SizedBox(height: NuboSpacing.s12),
            SizedBox(
              width: double.infinity,
              child: ElevatedButton(
                onPressed: store.canClaimDailyStreak
                    ? store.claimDailyStreak
                    : null,
                child: Text(
                  store.canClaimDailyStreak ? l10n.btnClaim : l10n.btnClaimed,
                ),
              ),
            ),
            const SizedBox(height: NuboSpacing.s24),
            Expanded(
              child: ListView.separated(
                itemCount: store.quests.length,
                separatorBuilder: (_, _) =>
                    const SizedBox(height: NuboSpacing.s12),
                itemBuilder: (context, idx) {
                  final q = store.quests[idx];
                  return Container(
                    padding: const EdgeInsets.all(NuboSpacing.s16),
                    decoration: BoxDecoration(
                      color: Colors.white,
                      borderRadius: NuboRadius.md,
                    ),
                    child: Row(
                      children: [
                        Text(q.emoji, style: const TextStyle(fontSize: 28)),
                        const SizedBox(width: NuboSpacing.s12),
                        Expanded(
                          child: Column(
                            crossAxisAlignment: CrossAxisAlignment.start,
                            children: [
                              Text(
                                q.localizedTitle(store.localeCode),
                                style: Theme.of(context).textTheme.bodyMedium,
                              ),
                              const SizedBox(height: NuboSpacing.s4),
                              Text(
                                '${q.progress}/${q.target}  •  🪙${q.rewardCoins}  💎${q.rewardGems}',
                                style: Theme.of(context).textTheme.bodySmall,
                              ),
                            ],
                          ),
                        ),
                        ElevatedButton(
                          style: ElevatedButton.styleFrom(
                            padding: const EdgeInsets.symmetric(
                              horizontal: NuboSpacing.s16,
                              vertical: NuboSpacing.s8,
                            ),
                          ),
                          onPressed: q.isCompleted && !q.claimed
                              ? () => store.claimQuest(q.id)
                              : null,
                          child: Text(
                            q.claimed ? l10n.btnClaimed : l10n.btnClaim,
                          ),
                        ),
                      ],
                    ),
                  );
                },
              ),
            ),
          ],
        ),
      ),
    );
  }
}
