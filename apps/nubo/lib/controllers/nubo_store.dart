import 'dart:async';
import 'dart:convert';

import 'package:flutter/foundation.dart';
import 'package:shared_preferences/shared_preferences.dart';

import '../core/services/ad_service.dart';
import '../core/services/audio_haptic_service.dart';
import '../core/services/billing_service.dart';
import '../core/services/cloud_service.dart';
import '../core/services/play_games_service.dart';
import '../models/capsule_pool.dart';
import '../models/cosmetic_item.dart';
import '../models/daily_quest.dart';
import '../models/food_item.dart';
import '../models/pet_state.dart';

/// Unified state store for Nubo: pet care, economy, cosmetics, quests,
/// mini-game scores, audio/haptics, localization, and cloud sync.
class NuboStore extends ChangeNotifier {
  NuboStore({
    CloudService? cloud,
    AudioHapticService? feedback,
    AdService? ads,
    PlayGamesService? playGames,
  })  : cloud = cloud ?? CloudService(),
        feedback = feedback ?? AudioHapticService(),
        ads = ads ?? AdService(),
        playGames = playGames ?? PlayGamesService() {
    billing = BillingService(onPurchaseGranted: _grantSkuPurchase);
  }

  final CloudService cloud;
  final AudioHapticService feedback;
  final AdService ads;
  final PlayGamesService playGames;
  late final BillingService billing;

  static const _localKey = 'nubo_local_save_v1';
  static const _ageVerifiedKey = 'nubo_age_verified_v1';
  static const _childModeKey = 'nubo_child_mode_v1';

  CloudUser? user;
  bool get isGuest => user?.isGuest ?? false;
  bool ageVerified = false;
  bool isChildMode = false;
  bool isBusy = false;
  bool isInitialized = false;
  String localeCode = 'en';

  PetState pet = PetState.initial();
  int coins = 320;
  int gems = 35;
  int stardust = 0;
  bool isVip = false;
  bool adsRemoved = false;

  Set<String> ownedItemIds = NuboCatalog.defaultOwnedIds.toSet();
  EquippedLoadout equipped = const EquippedLoadout();

  int streakDay = 1;
  int consecutiveStreak = 0;
  int bestStreak = 0;
  int totalMealsFed = 0;
  int totalBathsCompleted = 0;
  Set<String> unlockedAchievements = {};
  String? lastStreakClaimDate;
  String? lastFreeAdSpinDate;
  List<DailyQuest> quests = DailyQuest.defaultQuests();

  int bestSnackDrop = 0;
  int bestSkyHop = 0;
  int bestMatchRush = 0;

  // Ephemeral UI feedback triggers
  int? lastLevelUp;
  String? lastUnlockedAchievement;
  String? toastMessage;
  Timer? _syncTimer;

  Future<void> initialize() async {
    await _loadAgePrefs();
    await _loadLocal();
    await cloud.initialize();
    await billing.initialize();
    if (!isChildMode) {
      user = cloud.currentUser;
      if (user != null) {
        await _pullFromCloud(user!.uid);
        unawaited(playGames.signIn());
      }
    }
    pet = pet.applyDecay(DateTime.now());
    isInitialized = true;
    notifyListeners();
  }

  Future<void> _loadAgePrefs() async {
    final prefs = await SharedPreferences.getInstance();
    ageVerified = prefs.getBool(_ageVerifiedKey) ?? false;
    isChildMode = prefs.getBool(_childModeKey) ?? false;
    ads.childDirected = isChildMode;
  }

  Future<void> setAgeFromBirthYear(int birthYear) async {
    final age = DateTime.now().year - birthYear;
    ageVerified = true;
    isChildMode = age < 13;
    ads.childDirected = isChildMode;
    final prefs = await SharedPreferences.getInstance();
    await prefs.setBool(_ageVerifiedKey, true);
    await prefs.setBool(_childModeKey, isChildMode);
    if (isChildMode) {
      enterGuestMode();
      return;
    }
    feedback.tap();
    notifyListeners();
  }

  Future<void> signInWithGoogle() async {
    if (isChildMode) {
      enterGuestMode();
      return;
    }
    isBusy = true;
    notifyListeners();
    try {
      user = await cloud.signInWithGoogle();
      unawaited(playGames.signIn());
      await _pullFromCloud(user!.uid);
      pet = pet.applyDecay(DateTime.now());
      await _saveLocal();
      _scheduleCloudSync();
      feedback.celebrate();
    } finally {
      isBusy = false;
      notifyListeners();
    }
  }

  void enterGuestMode() {
    _syncTimer?.cancel();
    pet = PetState.initial();
    coins = 320;
    gems = 35;
    stardust = 0;
    isVip = false;
    adsRemoved = false;
    ownedItemIds = NuboCatalog.defaultOwnedIds.toSet();
    equipped = const EquippedLoadout();
    streakDay = 1;
    consecutiveStreak = 0;
    bestStreak = 0;
    totalMealsFed = 0;
    totalBathsCompleted = 0;
    unlockedAchievements = {};
    lastStreakClaimDate = null;
    lastFreeAdSpinDate = null;
    quests = DailyQuest.defaultQuests();
    bestSnackDrop = 0;
    bestSkyHop = 0;
    bestMatchRush = 0;
    lastLevelUp = null;
    lastUnlockedAchievement = null;
    user = const CloudUser(
      uid: 'guest_local_user',
      displayName: 'Guest',
      isGuest: true,
    );
    feedback.tap();
    notifyListeners();
  }

  Future<void> signOut() async {
    _syncTimer?.cancel();
    if (!isGuest) {
      await cloud.signOut();
    }
    user = null;
    notifyListeners();
  }

  Future<void> deleteAccount() async {
    if (isGuest) {
      _syncTimer?.cancel();
      user = null;
      notifyListeners();
      return;
    }
    final uid = user?.uid;
    if (uid != null) {
      await cloud.deleteAccount(uid);
    }
    final prefs = await SharedPreferences.getInstance();
    await prefs.remove(_localKey);
    user = null;
    pet = PetState.initial();
    coins = 320;
    gems = 35;
    stardust = 0;
    isVip = false;
    adsRemoved = false;
    ownedItemIds = NuboCatalog.defaultOwnedIds.toSet();
    equipped = const EquippedLoadout();
    streakDay = 1;
    lastStreakClaimDate = null;
    quests = DailyQuest.defaultQuests();
    bestSnackDrop = 0;
    bestSkyHop = 0;
    bestMatchRush = 0;
    notifyListeners();
  }

  // ---- Preferences ----
  void toggleSound(bool value) {
    feedback.soundEnabled = value;
    _saveLocal();
    notifyListeners();
  }

  void toggleHaptics(bool value) {
    feedback.hapticsEnabled = value;
    _saveLocal();
    notifyListeners();
  }

  void setLocale(String code) {
    localeCode = code;
    _saveLocal();
    _scheduleCloudSync();
    notifyListeners();
  }

  void clearLevelUp() {
    lastLevelUp = null;
    notifyListeners();
  }

  void clearAchievementBanner() {
    lastUnlockedAchievement = null;
    notifyListeners();
  }

  int achievementProgress(String key) {
    switch (key) {
      case 'first_meal':
        return totalMealsFed >= 1 ? 1 : 0;
      case 'master_chef':
        return totalMealsFed;
      case 'sparkling_clean':
        return totalBathsCompleted >= 1 ? 1 : 0;
      case 'streak_3':
      case 'streak_7':
      case 'streak_30':
        return bestStreak;
      case 'level_5':
        return pet.level;
      case 'fashion_cloud':
        return ownedItemIds.length;
      case 'snack_drop_pro':
        return bestSnackDrop >= 200 ? 1 : 0;
      case 'sky_hop_ace':
        return bestSkyHop >= 300 ? 1 : 0;
      default:
        return 0;
    }
  }

  void _unlockAchievement(String key) {
    if (unlockedAchievements.contains(key)) return;
    final def = PlayGamesCatalog.byKey(key);
    if (def == null) return;
    unlockedAchievements.add(key);
    gems += def.rewardGems;
    lastUnlockedAchievement = def.title(localeCode);
    if (!isGuest) {
      unawaited(playGames.unlockAchievement(key));
    }
    feedback.celebrate();
  }

  // ---- Care Actions ----
  void petNubo() {
    if (pet.isSleeping) return;
    feedback.pet();
    pet = pet.copyWith(
      happiness: pet.happiness + 4,
      lastUpdatedAt: DateTime.now().toUtc(),
    );
    coins += 1;
    _addXp(2);
    _schedulePersist();
    notifyListeners();
  }

  bool feedNubo(FoodItem food) {
    if (food.coinCost > coins) {
      feedback.error();
      return false;
    }
    coins -= food.coinCost;
    pet = pet.copyWith(
      hunger: pet.hunger + food.hungerGain,
      happiness: pet.happiness + food.happinessGain,
      isSleeping: false,
      lastUpdatedAt: DateTime.now().toUtc(),
    );
    _addXp(food.xpGain);
    totalMealsFed += 1;
    if (!isGuest) {
      unawaited(playGames.incrementAchievement('master_chef'));
    }
    _unlockAchievement('first_meal');
    if (totalMealsFed >= 25) _unlockAchievement('master_chef');
    _advanceQuest('quest_feed', 1);
    feedback.coin();
    _schedulePersist();
    notifyListeners();
    return true;
  }

  void scrubCleanStep(double amount) {
    pet = pet.copyWith(
      hygiene: pet.hygiene + amount,
      happiness: pet.happiness + amount * 0.25,
      lastUpdatedAt: DateTime.now().toUtc(),
    );
    if (pet.hygiene >= 96) {
      _advanceQuest('quest_bath', 1);
    }
    _addXp(1);
    _schedulePersist();
    notifyListeners();
  }

  void finishBathSparkle() {
    pet = pet.copyWith(
      hygiene: 100,
      happiness: pet.happiness + 10,
      lastUpdatedAt: DateTime.now().toUtc(),
    );
    coins += 12;
    _addXp(14);
    totalBathsCompleted += 1;
    _unlockAchievement('sparkling_clean');
    _advanceQuest('quest_bath', 1);
    feedback.celebrate();
    _schedulePersist();
    notifyListeners();
  }

  void toggleSleep() {
    feedback.tap();
    pet = pet.copyWith(
      isSleeping: !pet.isSleeping,
      lastUpdatedAt: DateTime.now().toUtc(),
    );
    _schedulePersist();
    notifyListeners();
  }

  Future<bool> watchAdPowerNap() async {
    final ok = await ads.showRewardedAd(placement: 'power_nap');
    if (!ok) return false;
    pet = pet.copyWith(
      energy: 100,
      happiness: pet.happiness + 10,
      isSleeping: false,
      lastUpdatedAt: DateTime.now().toUtc(),
    );
    _addXp(15);
    feedback.celebrate();
    _schedulePersist();
    notifyListeners();
    return true;
  }

  void _addXp(int amount) {
    var currentXp = pet.xp + amount;
    var currentLevel = pet.level;
    while (currentXp >= PetState.xpForLevel(currentLevel)) {
      currentXp -= PetState.xpForLevel(currentLevel);
      currentLevel += 1;
      coins += 50 + currentLevel * 10;
      gems += 5;
      lastLevelUp = currentLevel;
      if (currentLevel >= 5) _unlockAchievement('level_5');
      feedback.celebrate();
    }
    pet = pet.copyWith(level: currentLevel, xp: currentXp);
  }

  // ---- Economy / Wardrobe / Capsule ----
  bool buyCosmetic(CosmeticItem item) {
    if (ownedItemIds.contains(item.id)) {
      equipItem(item);
      return true;
    }
    if (item.currency == CurrencyType.coins) {
      if (coins < item.price) {
        feedback.error();
        return false;
      }
      coins -= item.price;
    } else if (item.currency == CurrencyType.gems) {
      if (gems < item.price) {
        feedback.error();
        return false;
      }
      gems -= item.price;
    } else {
      if (stardust < item.price) {
        feedback.error();
        return false;
      }
      stardust -= item.price;
    }
    ownedItemIds.add(item.id);
    if (ownedItemIds.length >= 10) _unlockAchievement('fashion_cloud');
    equipped = equipped.withSlot(item.slot, item.id);
    feedback.celebrate();
    _schedulePersist(immediateCloud: true);
    notifyListeners();
    return true;
  }

  void equipItem(CosmeticItem item) {
    if (!ownedItemIds.contains(item.id)) return;
    feedback.tap();
    equipped = equipped.withSlot(item.slot, item.id);
    _schedulePersist();
    notifyListeners();
  }

  CapsuleResult? spinCapsule({required bool isStarlight, bool isFreeAd = false}) {
    if (!isFreeAd) {
      if (isStarlight) {
        if (gems < CapsulePool.starlightGemCost) {
          feedback.error();
          return null;
        }
        gems -= CapsulePool.starlightGemCost;
      } else {
        if (coins < CapsulePool.standardCoinCost) {
          feedback.error();
          return null;
        }
        coins -= CapsulePool.standardCoinCost;
      }
    }

    final result = CapsulePool.roll(
      isStarlight: isStarlight,
      ownedIds: ownedItemIds,
    );
    if (result.isDuplicate) {
      stardust += result.stardustAwarded;
    } else {
      ownedItemIds.add(result.item.id);
      if (ownedItemIds.length >= 10) _unlockAchievement('fashion_cloud');
    }
    if (isFreeAd) {
      lastFreeAdSpinDate = _todayIso();
    }
    feedback.celebrate();
    _schedulePersist(immediateCloud: true);
    notifyListeners();
    return result;
  }

  bool get canClaimFreeAdSpin => lastFreeAdSpinDate != _todayIso();

  bool get canClaimDailyStreak => lastStreakClaimDate != _todayIso();

  void claimDailyStreak() {
    if (!canClaimDailyStreak) return;
    final yesterday = DateTime.now().subtract(const Duration(days: 1));
    final yesterdayIso =
        '${yesterday.year}-${yesterday.month.toString().padLeft(2, '0')}-${yesterday.day.toString().padLeft(2, '0')}';
    consecutiveStreak = lastStreakClaimDate == yesterdayIso
        ? consecutiveStreak + 1
        : 1;
    if (consecutiveStreak > bestStreak) {
      bestStreak = consecutiveStreak;
    }
    if (!isGuest) {
      unawaited(
        playGames.submitScore(gameId: 'longest_streak', score: bestStreak),
      );
    }
    if (bestStreak >= 3) _unlockAchievement('streak_3');
    if (bestStreak >= 7) _unlockAchievement('streak_7');
    if (bestStreak >= 30) _unlockAchievement('streak_30');

    final reward = StreakReward.sevenDayRewards[(streakDay - 1).clamp(0, 6)];
    coins += reward.coins + (isVip ? 10 : 0);
    gems += reward.gems;
    lastStreakClaimDate = _todayIso();
    streakDay = streakDay >= 7 ? 1 : streakDay + 1;
    feedback.celebrate();
    _schedulePersist(immediateCloud: true);
    notifyListeners();
  }

  void claimQuest(String questId) {
    final idx = quests.indexWhere((q) => q.id == questId);
    if (idx == -1) return;
    final q = quests[idx];
    if (!q.isCompleted || q.claimed) return;
    coins += q.rewardCoins;
    gems += q.rewardGems;
    quests[idx] = q.copyWith(claimed: true);
    _addXp(25);
    feedback.celebrate();
    _schedulePersist(immediateCloud: true);
    notifyListeners();
  }

  void _advanceQuest(String questId, int delta) {
    final idx = quests.indexWhere((q) => q.id == questId);
    if (idx == -1) return;
    final q = quests[idx];
    if (q.isCompleted) return;
    quests[idx] = q.copyWith(progress: q.progress + delta);
  }

  // ---- Mini-Game Rewards & Leaderboards ----
  Future<void> recordMiniGameResult({
    required String gameId,
    required int score,
    required int coinsReward,
    required int xpReward,
  }) async {
    coins += coinsReward;
    _addXp(xpReward);
    pet = pet.copyWith(
      happiness: pet.happiness + 12,
      energy: pet.energy - 8,
      lastUpdatedAt: DateTime.now().toUtc(),
    );
    _advanceQuest('quest_arcade', 1);

    if (gameId == 'snack_drop') {
      if (score > bestSnackDrop) bestSnackDrop = score;
      if (score >= 200) _unlockAchievement('snack_drop_pro');
    } else if (gameId == 'sky_hop') {
      if (score > bestSkyHop) bestSkyHop = score;
      if (score >= 300) _unlockAchievement('sky_hop_ace');
    } else if (gameId == 'match_rush' && score > bestMatchRush) {
      bestMatchRush = score;
    }
    final currentUser = user;
    if (currentUser != null && !currentUser.isGuest) {
      unawaited(playGames.submitScore(gameId: gameId, score: score));
      await cloud.submitLeaderboardScore(
        gameId: gameId,
        user: currentUser,
        score: score,
        skinId: equipped.skin,
        hatId: equipped.hat,
      );
    }
    _schedulePersist(immediateCloud: true);
    notifyListeners();
  }

  Future<bool> grantDoubleCoinsAd(int extraCoins) async {
    final ok = await ads.showRewardedAd(placement: 'double_coins');
    if (!ok) return false;
    coins += extraCoins;
    feedback.celebrate();
    _schedulePersist();
    notifyListeners();
    return true;
  }

  // ---- Billing Grants ----
  Future<void> _grantSkuPurchase(String sku) async {
    for (final pack in NuboCatalog.coinPacks) {
      if (pack.sku == sku) {
        coins += pack.amount;
        feedback.celebrate();
        _schedulePersist(immediateCloud: true);
        notifyListeners();
        return;
      }
    }
    for (final pack in NuboCatalog.gemPacks) {
      if (pack.sku == sku) {
        gems += pack.amount;
        feedback.celebrate();
        _schedulePersist(immediateCloud: true);
        notifyListeners();
        return;
      }
    }
    for (final bundle in NuboCatalog.bundles) {
      if (bundle.sku == sku) {
        coins += bundle.bonusCoins;
        gems += bundle.bonusGems;
        ownedItemIds.addAll(bundle.itemIds);
        feedback.celebrate();
        _schedulePersist(immediateCloud: true);
        notifyListeners();
        return;
      }
    }
    if (sku == NuboCatalog.vipNoAdsSku) {
      isVip = true;
      adsRemoved = true;
      gems += 30;
      feedback.celebrate();
      _schedulePersist(immediateCloud: true);
      notifyListeners();
    }
  }

  // ---- Persistence ----
  String _todayIso() {
    final now = DateTime.now();
    return '${now.year}-${now.month.toString().padLeft(2, '0')}-${now.day.toString().padLeft(2, '0')}';
  }

  Map<String, dynamic> _toPayload() => {
        'profile': {
          'displayName': user?.displayName ?? 'Cozy Traveler',
          'photoUrl': user?.photoUrl,
          'locale': localeCode,
        },
        'pet': pet.toMap(),
        'currency': {
          'coins': coins,
          'gems': gems,
          'stardust': stardust,
          'isVip': isVip,
          'adsRemoved': adsRemoved,
        },
        'equipped': equipped.toMap(),
        'inventory': {
          'ownedItemIds': ownedItemIds.toList(),
        },
        'streak': {
          'currentDay': streakDay,
          'consecutiveStreak': consecutiveStreak,
          'bestStreak': bestStreak,
          'lastClaimDate': lastStreakClaimDate,
          'lastFreeAdSpinDate': lastFreeAdSpinDate,
          'dailyQuests': quests.map((q) => q.toMap()).toList(),
        },
        'playGames': {
          'totalMealsFed': totalMealsFed,
          'totalBathsCompleted': totalBathsCompleted,
          'unlockedAchievements': unlockedAchievements.toList(),
        },
        'stats': {
          'bestSnackDrop': bestSnackDrop,
          'bestSkyHop': bestSkyHop,
          'bestMatchRush': bestMatchRush,
        },
        'prefs': {
          'soundEnabled': feedback.soundEnabled,
          'hapticsEnabled': feedback.hapticsEnabled,
        },
      };

  void _applyPayload(Map<String, dynamic> data) {
    final petMap = data['pet'] as Map<String, dynamic>?;
    if (petMap != null) pet = PetState.fromMap(petMap);

    final curr = data['currency'] as Map<String, dynamic>?;
    if (curr != null) {
      coins = (curr['coins'] as num?)?.toInt() ?? coins;
      gems = (curr['gems'] as num?)?.toInt() ?? gems;
      stardust = (curr['stardust'] as num?)?.toInt() ?? stardust;
      isVip = (curr['isVip'] as bool?) ?? isVip;
      adsRemoved = (curr['adsRemoved'] as bool?) ?? adsRemoved;
    }

    final eq = data['equipped'] as Map<String, dynamic>?;
    if (eq != null) equipped = EquippedLoadout.fromMap(eq);

    final inv = data['inventory'] as Map<String, dynamic>?;
    if (inv != null && inv['ownedItemIds'] is List) {
      ownedItemIds = {
        ...NuboCatalog.defaultOwnedIds,
        ...(inv['ownedItemIds'] as List).cast<String>(),
      };
    }

    final st = data['streak'] as Map<String, dynamic>?;
    if (st != null) {
      streakDay = (st['currentDay'] as num?)?.toInt() ?? streakDay;
      consecutiveStreak =
          (st['consecutiveStreak'] as num?)?.toInt() ?? consecutiveStreak;
      bestStreak = (st['bestStreak'] as num?)?.toInt() ?? bestStreak;
      lastStreakClaimDate = st['lastClaimDate'] as String?;
      lastFreeAdSpinDate = st['lastFreeAdSpinDate'] as String?;
      if (st['dailyQuests'] is List) {
        final rawQuests = (st['dailyQuests'] as List)
            .whereType<Map<String, dynamic>>()
            .toList();
        quests = DailyQuest.defaultQuests().map((dq) {
          final match = rawQuests.where((m) => m['id'] == dq.id);
          if (match.isEmpty) return dq;
          return dq.copyWith(
            progress: (match.first['progress'] as num?)?.toInt() ?? 0,
            claimed: (match.first['claimed'] as bool?) ?? false,
          );
        }).toList();
      }
    }

    final pg = data['playGames'] as Map<String, dynamic>?;
    if (pg != null) {
      totalMealsFed = (pg['totalMealsFed'] as num?)?.toInt() ?? totalMealsFed;
      totalBathsCompleted =
          (pg['totalBathsCompleted'] as num?)?.toInt() ?? totalBathsCompleted;
      if (pg['unlockedAchievements'] is List) {
        unlockedAchievements =
            (pg['unlockedAchievements'] as List).cast<String>().toSet();
      }
    }

    final stats = data['stats'] as Map<String, dynamic>?;
    if (stats != null) {
      bestSnackDrop = (stats['bestSnackDrop'] as num?)?.toInt() ?? 0;
      bestSkyHop = (stats['bestSkyHop'] as num?)?.toInt() ?? 0;
      bestMatchRush = (stats['bestMatchRush'] as num?)?.toInt() ?? 0;
    }

    final prefs = data['prefs'] as Map<String, dynamic>?;
    if (prefs != null) {
      feedback.soundEnabled = (prefs['soundEnabled'] as bool?) ?? true;
      feedback.hapticsEnabled = (prefs['hapticsEnabled'] as bool?) ?? true;
    }

    final prof = data['profile'] as Map<String, dynamic>?;
    if (prof != null && prof['locale'] is String) {
      localeCode = prof['locale'] as String;
    }
  }

  Future<void> _loadLocal() async {
    final prefs = await SharedPreferences.getInstance();
    final raw = prefs.getString(_localKey);
    if (raw == null) return;
    try {
      _applyPayload(jsonDecode(raw) as Map<String, dynamic>);
    } catch (e) {
      debugPrint('Failed loading local Nubo save: $e');
    }
  }

  Future<void> _saveLocal() async {
    if (isGuest) return;
    final prefs = await SharedPreferences.getInstance();
    await prefs.setString(_localKey, jsonEncode(_toPayload()));
  }

  Future<void> _pullFromCloud(String uid) async {
    final data = await cloud.fetchUserDoc(uid);
    if (data != null) {
      _applyPayload(data);
    }
  }

  void _schedulePersist({bool immediateCloud = false}) {
    if (isGuest) return;
    _saveLocal();
    if (immediateCloud) {
      _syncTimer?.cancel();
      final uid = user?.uid;
      if (uid != null) {
        cloud.saveUserDoc(uid, _toPayload());
      }
    } else {
      _scheduleCloudSync();
    }
  }

  void _scheduleCloudSync() {
    if (isGuest) return;
    _syncTimer?.cancel();
    _syncTimer = Timer(const Duration(seconds: 4), () {
      final uid = user?.uid;
      if (uid != null) {
        cloud.saveUserDoc(uid, _toPayload());
      }
    });
  }

  @override
  void dispose() {
    _syncTimer?.cancel();
    billing.dispose();
    super.dispose();
  }
}
