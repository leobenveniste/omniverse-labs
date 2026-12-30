class FoodItem {
  const FoodItem({
    required this.id,
    required this.nameEn,
    required this.nameEs,
    required this.emoji,
    required this.coinCost,
    required this.hungerGain,
    required this.happinessGain,
    required this.xpGain,
  });

  final String id;
  final String nameEn;
  final String nameEs;
  final String emoji;
  final int coinCost;
  final double hungerGain;
  final double happinessGain;
  final int xpGain;

  String localizedName(String languageCode) =>
      languageCode == 'es' ? nameEs : nameEn;
}

class FoodCatalog {
  FoodCatalog._();

  static const List<FoodItem> items = [
    FoodItem(
      id: 'food_cookie',
      nameEn: 'Cloud Cookie',
      nameEs: 'Galleta Nube',
      emoji: '🍪',
      coinCost: 0,
      hungerGain: 12,
      happinessGain: 5,
      xpGain: 6,
    ),
    FoodItem(
      id: 'food_strawberry',
      nameEn: 'Berry',
      nameEs: 'Fresa',
      emoji: '🍓',
      coinCost: 10,
      hungerGain: 18,
      happinessGain: 8,
      xpGain: 10,
    ),
    FoodItem(
      id: 'food_onigiri',
      nameEn: 'Onigiri',
      nameEs: 'Onigiri',
      emoji: '🍙',
      coinCost: 15,
      hungerGain: 24,
      happinessGain: 7,
      xpGain: 12,
    ),
    FoodItem(
      id: 'food_boba',
      nameEn: 'Boba Tea',
      nameEs: 'Té Boba',
      emoji: '🧋',
      coinCost: 22,
      hungerGain: 20,
      happinessGain: 16,
      xpGain: 16,
    ),
    FoodItem(
      id: 'food_pancake',
      nameEn: 'Honey Pancakes',
      nameEs: 'Hotcakes',
      emoji: '🥞',
      coinCost: 28,
      hungerGain: 34,
      happinessGain: 14,
      xpGain: 18,
    ),
    FoodItem(
      id: 'food_ramen',
      nameEn: 'Warm Ramen',
      nameEs: 'Ramen Caliente',
      emoji: '🍜',
      coinCost: 35,
      hungerGain: 45,
      happinessGain: 16,
      xpGain: 22,
    ),
    FoodItem(
      id: 'food_donut',
      nameEn: 'Glazed Donut',
      nameEs: 'Dona Glaseada',
      emoji: '🍩',
      coinCost: 20,
      hungerGain: 20,
      happinessGain: 15,
      xpGain: 14,
    ),
    FoodItem(
      id: 'food_dango',
      nameEn: 'Sweet Dango',
      nameEs: 'Dango Dulce',
      emoji: '🍡',
      coinCost: 25,
      hungerGain: 22,
      happinessGain: 18,
      xpGain: 16,
    ),
    FoodItem(
      id: 'food_cake',
      nameEn: 'Shortcake',
      nameEs: 'Pastel',
      emoji: '🍰',
      coinCost: 45,
      hungerGain: 40,
      happinessGain: 26,
      xpGain: 30,
    ),
    FoodItem(
      id: 'food_matcha',
      nameEn: 'Matcha Latte',
      nameEs: 'Matcha Latte',
      emoji: '🍵',
      coinCost: 30,
      hungerGain: 18,
      happinessGain: 22,
      xpGain: 20,
    ),
  ];
}
