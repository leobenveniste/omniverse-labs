import 'package:flutter/material.dart';

enum CosmeticSlot { skin, eyes, hat, accessory, moodEffect, roomTheme }

enum ItemRarity { common, rare, epic, legendary }

enum CurrencyType { coins, gems, stardust }

class CosmeticItem {
  const CosmeticItem({
    required this.id,
    required this.nameEn,
    required this.nameEs,
    required this.slot,
    required this.rarity,
    required this.currency,
    required this.price,
    required this.emoji,
    required this.tint,
    this.isDefault = false,
  });

  final String id;
  final String nameEn;
  final String nameEs;
  final CosmeticSlot slot;
  final ItemRarity rarity;
  final CurrencyType currency;
  final int price;
  final String emoji;
  final Color tint;
  final bool isDefault;

  String localizedName(String languageCode) =>
      languageCode == 'es' ? nameEs : nameEn;

  int get duplicateStardust {
    switch (rarity) {
      case ItemRarity.common:
        return 10;
      case ItemRarity.rare:
        return 25;
      case ItemRarity.epic:
        return 60;
      case ItemRarity.legendary:
        return 140;
    }
  }
}

class EquippedLoadout {
  const EquippedLoadout({
    this.skin = 'skin_classic',
    this.eyes = 'eyes_classic',
    this.hat = 'hat_none',
    this.accessory = 'acc_none',
    this.moodEffect = 'fx_sparkles',
    this.roomTheme = 'room_cozy',
  });

  final String skin;
  final String eyes;
  final String hat;
  final String accessory;
  final String moodEffect;
  final String roomTheme;

  String idForSlot(CosmeticSlot slot) {
    switch (slot) {
      case CosmeticSlot.skin:
        return skin;
      case CosmeticSlot.eyes:
        return eyes;
      case CosmeticSlot.hat:
        return hat;
      case CosmeticSlot.accessory:
        return accessory;
      case CosmeticSlot.moodEffect:
        return moodEffect;
      case CosmeticSlot.roomTheme:
        return roomTheme;
    }
  }

  EquippedLoadout withSlot(CosmeticSlot slot, String itemId) {
    switch (slot) {
      case CosmeticSlot.skin:
        return copyWith(skin: itemId);
      case CosmeticSlot.eyes:
        return copyWith(eyes: itemId);
      case CosmeticSlot.hat:
        return copyWith(hat: itemId);
      case CosmeticSlot.accessory:
        return copyWith(accessory: itemId);
      case CosmeticSlot.moodEffect:
        return copyWith(moodEffect: itemId);
      case CosmeticSlot.roomTheme:
        return copyWith(roomTheme: itemId);
    }
  }

  EquippedLoadout copyWith({
    String? skin,
    String? eyes,
    String? hat,
    String? accessory,
    String? moodEffect,
    String? roomTheme,
  }) {
    return EquippedLoadout(
      skin: skin ?? this.skin,
      eyes: eyes ?? this.eyes,
      hat: hat ?? this.hat,
      accessory: accessory ?? this.accessory,
      moodEffect: moodEffect ?? this.moodEffect,
      roomTheme: roomTheme ?? this.roomTheme,
    );
  }

  Map<String, dynamic> toMap() => {
        'skin': skin,
        'eyes': eyes,
        'hat': hat,
        'accessory': accessory,
        'moodEffect': moodEffect,
        'roomTheme': roomTheme,
      };

  factory EquippedLoadout.fromMap(Map<String, dynamic> map) => EquippedLoadout(
        skin: (map['skin'] as String?) ?? 'skin_classic',
        eyes: (map['eyes'] as String?) ?? 'eyes_classic',
        hat: (map['hat'] as String?) ?? 'hat_none',
        accessory: (map['accessory'] as String?) ?? 'acc_none',
        moodEffect: (map['moodEffect'] as String?) ?? 'fx_sparkles',
        roomTheme: (map['roomTheme'] as String?) ?? 'room_cozy',
      );
}

class ShopBundle {
  const ShopBundle({
    required this.id,
    required this.sku,
    required this.nameEn,
    required this.nameEs,
    required this.priceLabel,
    required this.emoji,
    required this.bonusCoins,
    required this.bonusGems,
    required this.itemIds,
    required this.accentColor,
  });

  final String id;
  final String sku;
  final String nameEn;
  final String nameEs;
  final String priceLabel;
  final String emoji;
  final int bonusCoins;
  final int bonusGems;
  final List<String> itemIds;
  final Color accentColor;
}

class CurrencyPack {
  const CurrencyPack({
    required this.id,
    required this.sku,
    required this.currency,
    required this.amount,
    required this.priceLabel,
    required this.emoji,
    this.badge,
  });

  final String id;
  final String sku;
  final CurrencyType currency;
  final int amount;
  final String priceLabel;
  final String emoji;
  final String? badge;
}

/// Complete v1.0 Nubo Cosmetic, Room & IAP Catalog.
class NuboCatalog {
  NuboCatalog._();

  static const List<CosmeticItem> items = [
    // SKINS (6)
    CosmeticItem(
      id: 'skin_classic',
      nameEn: 'Pearl Cloud',
      nameEs: 'Nube Perla',
      slot: CosmeticSlot.skin,
      rarity: ItemRarity.common,
      currency: CurrencyType.coins,
      price: 0,
      emoji: '☁️',
      tint: Colors.white,
      isDefault: true,
    ),
    CosmeticItem(
      id: 'skin_cotton',
      nameEn: 'Cotton Candy',
      nameEs: 'Algodón Dulce',
      slot: CosmeticSlot.skin,
      rarity: ItemRarity.rare,
      currency: CurrencyType.coins,
      price: 350,
      emoji: '🩷',
      tint: Color(0xFFFFD6E8),
    ),
    CosmeticItem(
      id: 'skin_matcha',
      nameEn: 'Matcha Puff',
      nameEs: 'Matcha',
      slot: CosmeticSlot.skin,
      rarity: ItemRarity.rare,
      currency: CurrencyType.coins,
      price: 400,
      emoji: '🍵',
      tint: Color(0xFFD6F0D1),
    ),
    CosmeticItem(
      id: 'skin_sunset',
      nameEn: 'Sunset Peach',
      nameEs: 'Atardecer',
      slot: CosmeticSlot.skin,
      rarity: ItemRarity.epic,
      currency: CurrencyType.gems,
      price: 45,
      emoji: '🍑',
      tint: Color(0xFFFFD4B2),
    ),
    CosmeticItem(
      id: 'skin_storm',
      nameEn: 'Stormy Velvet',
      nameEs: 'Tormenta',
      slot: CosmeticSlot.skin,
      rarity: ItemRarity.epic,
      currency: CurrencyType.gems,
      price: 55,
      emoji: '🌩️',
      tint: Color(0xFFBCC5E8),
    ),
    CosmeticItem(
      id: 'skin_golden',
      nameEn: 'Golden Mochi',
      nameEs: 'Mochi Dorado',
      slot: CosmeticSlot.skin,
      rarity: ItemRarity.legendary,
      currency: CurrencyType.gems,
      price: 120,
      emoji: '✨',
      tint: Color(0xFFFFECAA),
    ),

    // EYES (5)
    CosmeticItem(
      id: 'eyes_classic',
      nameEn: 'Classic Glossy',
      nameEs: 'Clásicos',
      slot: CosmeticSlot.eyes,
      rarity: ItemRarity.common,
      currency: CurrencyType.coins,
      price: 0,
      emoji: '👀',
      tint: Color(0xFF4A3B32),
      isDefault: true,
    ),
    CosmeticItem(
      id: 'eyes_round_glasses',
      nameEn: 'Cozy Glasses',
      nameEs: 'Gafas Cozy',
      slot: CosmeticSlot.eyes,
      rarity: ItemRarity.common,
      currency: CurrencyType.coins,
      price: 180,
      emoji: '👓',
      tint: Color(0xFFD4A373),
    ),
    CosmeticItem(
      id: 'eyes_shades',
      nameEn: 'Sunset Shades',
      nameEs: 'Lentes de Sol',
      slot: CosmeticSlot.eyes,
      rarity: ItemRarity.rare,
      currency: CurrencyType.coins,
      price: 320,
      emoji: '🕶️',
      tint: Color(0xFF2B2D42),
    ),
    CosmeticItem(
      id: 'eyes_starry',
      nameEn: 'Starry Gaze',
      nameEs: 'Mirada Estelar',
      slot: CosmeticSlot.eyes,
      rarity: ItemRarity.epic,
      currency: CurrencyType.gems,
      price: 40,
      emoji: '🤩',
      tint: Color(0xFF9B72CF),
    ),
    CosmeticItem(
      id: 'eyes_mask',
      nameEn: 'Cloud Sleep Mask',
      nameEs: 'Antifaz',
      slot: CosmeticSlot.eyes,
      rarity: ItemRarity.rare,
      currency: CurrencyType.coins,
      price: 260,
      emoji: '😴',
      tint: Color(0xFFA0C4FF),
    ),

    // HATS (8)
    CosmeticItem(
      id: 'hat_none',
      nameEn: 'None',
      nameEs: 'Sin gorro',
      slot: CosmeticSlot.hat,
      rarity: ItemRarity.common,
      currency: CurrencyType.coins,
      price: 0,
      emoji: '🚫',
      tint: Colors.transparent,
      isDefault: true,
    ),
    CosmeticItem(
      id: 'hat_sprout',
      nameEn: 'Leaf Sprout',
      nameEs: 'Brote Verde',
      slot: CosmeticSlot.hat,
      rarity: ItemRarity.common,
      currency: CurrencyType.coins,
      price: 120,
      emoji: '🌱',
      tint: Color(0xFF6BCB77),
    ),
    CosmeticItem(
      id: 'hat_beanie',
      nameEn: 'Honey Beanie',
      nameEs: 'Gorrito Miel',
      slot: CosmeticSlot.hat,
      rarity: ItemRarity.common,
      currency: CurrencyType.coins,
      price: 200,
      emoji: '🧶',
      tint: Color(0xFFF4A261),
    ),
    CosmeticItem(
      id: 'hat_frog',
      nameEn: 'Frog Cap',
      nameEs: 'Gorro Rana',
      slot: CosmeticSlot.hat,
      rarity: ItemRarity.rare,
      currency: CurrencyType.coins,
      price: 420,
      emoji: '🐸',
      tint: Color(0xFF56B865),
    ),
    CosmeticItem(
      id: 'hat_beret',
      nameEn: 'Sakura Beret',
      nameEs: 'Boina Sakura',
      slot: CosmeticSlot.hat,
      rarity: ItemRarity.rare,
      currency: CurrencyType.coins,
      price: 380,
      emoji: '🌸',
      tint: Color(0xFFFFB7C5),
    ),
    CosmeticItem(
      id: 'hat_halo',
      nameEn: 'Angel Halo',
      nameEs: 'Aureola',
      slot: CosmeticSlot.hat,
      rarity: ItemRarity.epic,
      currency: CurrencyType.gems,
      price: 50,
      emoji: '😇',
      tint: Color(0xFFFFD166),
    ),
    CosmeticItem(
      id: 'hat_wizard',
      nameEn: 'Starry Wizard',
      nameEs: 'Mago Estelar',
      slot: CosmeticSlot.hat,
      rarity: ItemRarity.epic,
      currency: CurrencyType.gems,
      price: 60,
      emoji: '🧙',
      tint: Color(0xFF7B4FB3),
    ),
    CosmeticItem(
      id: 'hat_crown',
      nameEn: 'Royal Crown',
      nameEs: 'Corona Real',
      slot: CosmeticSlot.hat,
      rarity: ItemRarity.legendary,
      currency: CurrencyType.gems,
      price: 110,
      emoji: '👑',
      tint: Color(0xFFF5B700),
    ),

    // ACCESSORIES (6)
    CosmeticItem(
      id: 'acc_none',
      nameEn: 'None',
      nameEs: 'Sin accesorio',
      slot: CosmeticSlot.accessory,
      rarity: ItemRarity.common,
      currency: CurrencyType.coins,
      price: 0,
      emoji: '🚫',
      tint: Colors.transparent,
      isDefault: true,
    ),
    CosmeticItem(
      id: 'acc_scarf',
      nameEn: 'Cozy Scarf',
      nameEs: 'Bufanda Cozy',
      slot: CosmeticSlot.accessory,
      rarity: ItemRarity.common,
      currency: CurrencyType.coins,
      price: 150,
      emoji: '🧣',
      tint: Color(0xFFE76F51),
    ),
    CosmeticItem(
      id: 'acc_bow',
      nameEn: 'Blush Bowtie',
      nameEs: 'Moño Rosa',
      slot: CosmeticSlot.accessory,
      rarity: ItemRarity.common,
      currency: CurrencyType.coins,
      price: 140,
      emoji: '🎀',
      tint: Color(0xFFFF8FA3),
    ),
    CosmeticItem(
      id: 'acc_boba',
      nameEn: 'Pocket Boba',
      nameEs: 'Boba Portátil',
      slot: CosmeticSlot.accessory,
      rarity: ItemRarity.rare,
      currency: CurrencyType.coins,
      price: 290,
      emoji: '🧋',
      tint: Color(0xFFD4A373),
    ),
    CosmeticItem(
      id: 'acc_umbrella',
      nameEn: 'Tiny Umbrella',
      nameEs: 'Paragüitas',
      slot: CosmeticSlot.accessory,
      rarity: ItemRarity.epic,
      currency: CurrencyType.gems,
      price: 35,
      emoji: '☂️',
      tint: Color(0xFF5AA9E6),
    ),
    CosmeticItem(
      id: 'acc_rainbow',
      nameEn: 'Mini Rainbow',
      nameEs: 'Arcoíris Mini',
      slot: CosmeticSlot.accessory,
      rarity: ItemRarity.legendary,
      currency: CurrencyType.gems,
      price: 85,
      emoji: '🌈',
      tint: Color(0xFFFFB703),
    ),

    // MOOD EFFECTS (4)
    CosmeticItem(
      id: 'fx_sparkles',
      nameEn: 'Golden Sparkles',
      nameEs: 'Chispas Doradas',
      slot: CosmeticSlot.moodEffect,
      rarity: ItemRarity.common,
      currency: CurrencyType.coins,
      price: 0,
      emoji: '✨',
      tint: Color(0xFFFFD166),
      isDefault: true,
    ),
    CosmeticItem(
      id: 'fx_hearts',
      nameEn: 'Warm Hearts',
      nameEs: 'Corazones',
      slot: CosmeticSlot.moodEffect,
      rarity: ItemRarity.rare,
      currency: CurrencyType.coins,
      price: 280,
      emoji: '💖',
      tint: Color(0xFFFF8FA3),
    ),
    CosmeticItem(
      id: 'fx_sakura',
      nameEn: 'Sakura Petals',
      nameEs: 'Pétalos Sakura',
      slot: CosmeticSlot.moodEffect,
      rarity: ItemRarity.epic,
      currency: CurrencyType.gems,
      price: 40,
      emoji: '🌸',
      tint: Color(0xFFFFB7C5),
    ),
    CosmeticItem(
      id: 'fx_fireflies',
      nameEn: 'Night Fireflies',
      nameEs: 'Luciérnagas',
      slot: CosmeticSlot.moodEffect,
      rarity: ItemRarity.legendary,
      currency: CurrencyType.gems,
      price: 75,
      emoji: '🌟',
      tint: Color(0xFFE9FF70),
    ),

    // ROOM THEMES (4)
    CosmeticItem(
      id: 'room_cozy',
      nameEn: 'Cozy Pastel',
      nameEs: 'Pastel Acogedor',
      slot: CosmeticSlot.roomTheme,
      rarity: ItemRarity.common,
      currency: CurrencyType.coins,
      price: 0,
      emoji: '🏡',
      tint: Color(0xFFFFE8D6),
      isDefault: true,
    ),
    CosmeticItem(
      id: 'room_sakura',
      nameEn: 'Sakura Glow',
      nameEs: 'Brillo Sakura',
      slot: CosmeticSlot.roomTheme,
      rarity: ItemRarity.rare,
      currency: CurrencyType.coins,
      price: 550,
      emoji: '🌸',
      tint: Color(0xFFFFDCE5),
    ),
    CosmeticItem(
      id: 'room_lofi',
      nameEn: 'Lo-Fi Twilight',
      nameEs: 'Atardecer Lo-Fi',
      slot: CosmeticSlot.roomTheme,
      rarity: ItemRarity.epic,
      currency: CurrencyType.gems,
      price: 65,
      emoji: '🌆',
      tint: Color(0xFFD2C4FA),
    ),
    CosmeticItem(
      id: 'room_cafe',
      nameEn: 'Golden Café',
      nameEs: 'Café Dorado',
      slot: CosmeticSlot.roomTheme,
      rarity: ItemRarity.legendary,
      currency: CurrencyType.gems,
      price: 95,
      emoji: '☕',
      tint: Color(0xFFF3DFC1),
    ),
  ];

  static const List<CurrencyPack> coinPacks = [
    CurrencyPack(
      id: 'coins_1k',
      sku: 'nubo_coins_1000',
      currency: CurrencyType.coins,
      amount: 1000,
      priceLabel: r'$0.99',
      emoji: '🪙',
    ),
    CurrencyPack(
      id: 'coins_5k',
      sku: 'nubo_coins_5000',
      currency: CurrencyType.coins,
      amount: 5000,
      priceLabel: r'$2.99',
      emoji: '💰',
      badge: 'POPULAR',
    ),
    CurrencyPack(
      id: 'coins_15k',
      sku: 'nubo_coins_15000',
      currency: CurrencyType.coins,
      amount: 15000,
      priceLabel: r'$6.99',
      emoji: '🏆',
      badge: 'BEST VALUE',
    ),
  ];

  static const List<CurrencyPack> gemPacks = [
    CurrencyPack(
      id: 'gems_50',
      sku: 'nubo_gems_50',
      currency: CurrencyType.gems,
      amount: 50,
      priceLabel: r'$0.99',
      emoji: '💎',
    ),
    CurrencyPack(
      id: 'gems_150',
      sku: 'nubo_gems_150',
      currency: CurrencyType.gems,
      amount: 150,
      priceLabel: r'$2.99',
      emoji: '💎',
      badge: 'POPULAR',
    ),
    CurrencyPack(
      id: 'gems_400',
      sku: 'nubo_gems_400',
      currency: CurrencyType.gems,
      amount: 400,
      priceLabel: r'$6.99',
      emoji: '🔮',
    ),
    CurrencyPack(
      id: 'gems_1000',
      sku: 'nubo_gems_1000',
      currency: CurrencyType.gems,
      amount: 1000,
      priceLabel: r'$14.99',
      emoji: '✨',
      badge: 'BEST VALUE',
    ),
  ];

  static const List<ShopBundle> bundles = [
    ShopBundle(
      id: 'bundle_starter',
      sku: 'nubo_bundle_starter',
      nameEn: 'Cozy Welcome Pack',
      nameEs: 'Pack Bienvenida Cozy',
      priceLabel: r'$1.99',
      emoji: '🎁',
      bonusCoins: 1200,
      bonusGems: 40,
      itemIds: ['hat_beanie', 'acc_scarf', 'skin_cotton'],
      accentColor: Color(0xFFF4A261),
    ),
    ShopBundle(
      id: 'bundle_sakura',
      sku: 'nubo_bundle_sakura',
      nameEn: 'Sakura Dream Pack',
      nameEs: 'Pack Sueño Sakura',
      priceLabel: r'$3.99',
      emoji: '🌸',
      bonusCoins: 2000,
      bonusGems: 80,
      itemIds: ['hat_beret', 'fx_sakura', 'room_sakura'],
      accentColor: Color(0xFFFF8FA3),
    ),
    ShopBundle(
      id: 'bundle_storm',
      sku: 'nubo_bundle_storm',
      nameEn: 'Stormy Magic Pack',
      nameEs: 'Pack Magia Tormenta',
      priceLabel: r'$6.99',
      emoji: '🌩️',
      bonusCoins: 4500,
      bonusGems: 160,
      itemIds: ['skin_storm', 'hat_wizard', 'acc_umbrella'],
      accentColor: Color(0xFF9B72CF),
    ),
  ];

  static const String vipNoAdsSku = 'nubo_remove_ads_vip';

  static CosmeticItem? byId(String id) {
    for (final item in items) {
      if (item.id == id) return item;
    }
    return null;
  }

  static List<CosmeticItem> bySlot(CosmeticSlot slot) =>
      items.where((i) => i.slot == slot).toList();

  static List<String> get defaultOwnedIds =>
      items.where((i) => i.isDefault).map((i) => i.id).toList();
}
