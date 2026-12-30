class DailyQuest {
  const DailyQuest({
    required this.id,
    required this.titleEn,
    required this.titleEs,
    required this.target,
    required this.progress,
    required this.rewardCoins,
    required this.rewardGems,
    required this.claimed,
    required this.emoji,
  });

  final String id;
  final String titleEn;
  final String titleEs;
  final int target;
  final int progress;
  final int rewardCoins;
  final int rewardGems;
  final bool claimed;
  final String emoji;

  bool get isCompleted => progress >= target;

  String localizedTitle(String languageCode) =>
      languageCode == 'es' ? titleEs : titleEn;

  DailyQuest copyWith({int? progress, bool? claimed}) => DailyQuest(
        id: id,
        titleEn: titleEn,
        titleEs: titleEs,
        target: target,
        progress: (progress ?? this.progress).clamp(0, target),
        rewardCoins: rewardCoins,
        rewardGems: rewardGems,
        claimed: claimed ?? this.claimed,
        emoji: emoji,
      );

  static List<DailyQuest> defaultQuests() => [
        const DailyQuest(
          id: 'quest_feed',
          titleEn: 'Feed Nubo 3 times',
          titleEs: 'Alimenta a Nubo 3 veces',
          target: 3,
          progress: 0,
          rewardCoins: 60,
          rewardGems: 2,
          claimed: false,
          emoji: '🍓',
        ),
        const DailyQuest(
          id: 'quest_bath',
          titleEn: 'Give Nubo a cozy bath',
          titleEs: 'Dale un baño a Nubo',
          target: 1,
          progress: 0,
          rewardCoins: 50,
          rewardGems: 2,
          claimed: false,
          emoji: '🫧',
        ),
        const DailyQuest(
          id: 'quest_arcade',
          titleEn: 'Play 1 Arcade mini-game',
          titleEs: 'Juega 1 minijuego Arcade',
          target: 1,
          progress: 0,
          rewardCoins: 80,
          rewardGems: 3,
          claimed: false,
          emoji: '🎮',
        ),
      ];

  Map<String, dynamic> toMap() => {
        'id': id,
        'progress': progress,
        'claimed': claimed,
      };
}

class StreakReward {
  const StreakReward({
    required this.day,
    required this.coins,
    required this.gems,
    required this.emoji,
  });

  final int day;
  final int coins;
  final int gems;
  final String emoji;

  static const List<StreakReward> sevenDayRewards = [
    StreakReward(day: 1, coins: 50, gems: 0, emoji: '🪙'),
    StreakReward(day: 2, coins: 80, gems: 2, emoji: '✨'),
    StreakReward(day: 3, coins: 120, gems: 3, emoji: '🎁'),
    StreakReward(day: 4, coins: 160, gems: 5, emoji: '🪙'),
    StreakReward(day: 5, coins: 220, gems: 8, emoji: '💎'),
    StreakReward(day: 6, coins: 300, gems: 10, emoji: '🎀'),
    StreakReward(day: 7, coins: 500, gems: 25, emoji: '🌟'),
  ];
}
