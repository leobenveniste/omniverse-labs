import 'dart:math';

import 'cosmetic_item.dart';

class RarityRate {
  const RarityRate({required this.rarity, required this.percentage});

  final ItemRarity rarity;
  final int percentage; // Whole percent, sums to 100
}

class CapsuleResult {
  const CapsuleResult({
    required this.item,
    required this.isDuplicate,
    required this.stardustAwarded,
  });

  final CosmeticItem item;
  final bool isDuplicate;
  final int stardustAwarded;
}

class CapsulePool {
  CapsulePool._();

  static const int standardCoinCost = 150;
  static const int starlightGemCost = 25;

  /// Disclosed odds for Google Play Store compliance (sum = 100%).
  static const List<RarityRate> standardOdds = [
    RarityRate(rarity: ItemRarity.common, percentage: 60),
    RarityRate(rarity: ItemRarity.rare, percentage: 28),
    RarityRate(rarity: ItemRarity.epic, percentage: 10),
    RarityRate(rarity: ItemRarity.legendary, percentage: 2),
  ];

  /// Higher-tier pool guaranteed Rare or better (sum = 100%).
  static const List<RarityRate> starlightOdds = [
    RarityRate(rarity: ItemRarity.rare, percentage: 55),
    RarityRate(rarity: ItemRarity.epic, percentage: 35),
    RarityRate(rarity: ItemRarity.legendary, percentage: 10),
  ];

  static int oddsSum(List<RarityRate> odds) =>
      odds.fold(0, (sum, entry) => sum + entry.percentage);

  static ItemRarity rollRarity(List<RarityRate> odds, Random random) {
    final roll = random.nextInt(100);
    int cumulative = 0;
    for (final rate in odds) {
      cumulative += rate.percentage;
      if (roll < cumulative) return rate.rarity;
    }
    return odds.last.rarity;
  }

  static CapsuleResult roll({
    required bool isStarlight,
    required Set<String> ownedIds,
    Random? random,
  }) {
    final rng = random ?? Random();
    final odds = isStarlight ? starlightOdds : standardOdds;
    final rarity = rollRarity(odds, rng);

    final pool = NuboCatalog.items
        .where((i) => !i.isDefault && i.rarity == rarity)
        .toList();
    final fallback =
        NuboCatalog.items.where((i) => !i.isDefault).toList();
    final candidates = pool.isNotEmpty ? pool : fallback;
    final item = candidates[rng.nextInt(candidates.length)];
    final isDuplicate = ownedIds.contains(item.id);
    return CapsuleResult(
      item: item,
      isDuplicate: isDuplicate,
      stardustAwarded: isDuplicate ? item.duplicateStardust : 0,
    );
  }
}
