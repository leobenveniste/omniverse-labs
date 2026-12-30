import 'package:flutter/foundation.dart';
import 'package:games_services/games_services.dart';

class NuboAchievementDef {
  const NuboAchievementDef({
    required this.key,
    required this.androidId,
    required this.titleEn,
    required this.titleEs,
    required this.descEn,
    required this.descEs,
    required this.emoji,
    required this.rewardGems,
    this.targetSteps = 1,
  });

  final String key;
  final String androidId;
  final String titleEn;
  final String titleEs;
  final String descEn;
  final String descEs;
  final String emoji;
  final int rewardGems;
  final int targetSteps;

  bool get isIncremental => targetSteps > 1;

  String title(String lang) => lang == 'es' ? titleEs : titleEn;
  String desc(String lang) => lang == 'es' ? descEs : descEn;
}

class PlayGamesCatalog {
  PlayGamesCatalog._();

  // Replace placeholder CgkI... IDs with real IDs from Google Play Console.
  static const String lbSnackDrop = 'CgkI_NUBO_LB_SNACK_DROP';
  static const String lbSkyHop = 'CgkI_NUBO_LB_SKY_HOP';
  static const String lbMatchRush = 'CgkI_NUBO_LB_MATCH_RUSH';
  static const String lbLongestStreak = 'CgkI_NUBO_LB_LONGEST_STREAK';

  static String leaderboardIdFor(String gameId) {
    switch (gameId) {
      case 'snack_drop':
        return lbSnackDrop;
      case 'sky_hop':
        return lbSkyHop;
      case 'match_rush':
        return lbMatchRush;
      case 'longest_streak':
        return lbLongestStreak;
      default:
        return lbSnackDrop;
    }
  }

  static const List<NuboAchievementDef> achievements = [
    NuboAchievementDef(
      key: 'first_meal',
      androidId: 'CgkI_NUBO_ACH_FIRST_MEAL',
      titleEn: 'First Bite',
      titleEs: 'Primer Bocado',
      descEn: 'Feed Nubo for the first time.',
      descEs: 'Alimenta a Nubo por primera vez.',
      emoji: '🍓',
      rewardGems: 5,
    ),
    NuboAchievementDef(
      key: 'master_chef',
      androidId: 'CgkI_NUBO_ACH_MASTER_CHEF',
      titleEn: 'Cozy Chef',
      titleEs: 'Chef Acogedor',
      descEn: 'Feed Nubo 25 treats.',
      descEs: 'Alimenta a Nubo con 25 snacks.',
      emoji: '🍜',
      rewardGems: 15,
      targetSteps: 25,
    ),
    NuboAchievementDef(
      key: 'sparkling_clean',
      androidId: 'CgkI_NUBO_ACH_SPARKLE_BATH',
      titleEn: 'Squeaky Cloud',
      titleEs: 'Nube Reluciente',
      descEn: 'Finish a full bubble bath.',
      descEs: 'Completa un baño de espuma.',
      emoji: '🫧',
      rewardGems: 5,
    ),
    NuboAchievementDef(
      key: 'streak_3',
      androidId: 'CgkI_NUBO_ACH_STREAK_3',
      titleEn: 'Warming Up',
      titleEs: 'Tomando Ritmo',
      descEn: 'Reach a 3-day care streak.',
      descEs: 'Alcanza una racha de 3 días.',
      emoji: '🔥',
      rewardGems: 10,
      targetSteps: 3,
    ),
    NuboAchievementDef(
      key: 'streak_7',
      androidId: 'CgkI_NUBO_ACH_STREAK_7',
      titleEn: 'Best Friends',
      titleEs: 'Mejores Amigos',
      descEn: 'Reach a 7-day care streak.',
      descEs: 'Alcanza una racha de 7 días.',
      emoji: '💖',
      rewardGems: 25,
      targetSteps: 7,
    ),
    NuboAchievementDef(
      key: 'streak_30',
      androidId: 'CgkI_NUBO_ACH_STREAK_30',
      titleEn: 'Cloud Legend',
      titleEs: 'Leyenda Nube',
      descEn: 'Reach a 30-day care streak.',
      descEs: 'Alcanza una racha de 30 días.',
      emoji: '👑',
      rewardGems: 80,
      targetSteps: 30,
    ),
    NuboAchievementDef(
      key: 'level_5',
      androidId: 'CgkI_NUBO_ACH_LEVEL_5',
      titleEn: 'Growing Puff',
      titleEs: 'Nube Crecida',
      descEn: 'Reach Level 5 with Nubo.',
      descEs: 'Alcanza el Nivel 5 con Nubo.',
      emoji: '⭐',
      rewardGems: 20,
      targetSteps: 5,
    ),
    NuboAchievementDef(
      key: 'fashion_cloud',
      androidId: 'CgkI_NUBO_ACH_FASHION',
      titleEn: 'Fashion Cloud',
      titleEs: 'Nube Fashion',
      descEn: 'Collect 10 outfits or rooms.',
      descEs: 'Colecciona 10 atuendos o salas.',
      emoji: '🎀',
      rewardGems: 20,
      targetSteps: 10,
    ),
    NuboAchievementDef(
      key: 'snack_drop_pro',
      androidId: 'CgkI_NUBO_ACH_SNACK_200',
      titleEn: 'Sugar Rush',
      titleEs: 'Lluvia Dulce Pro',
      descEn: 'Score 200+ in Snack Drop.',
      descEs: 'Consigue 200+ en Lluvia Dulce.',
      emoji: '🍰',
      rewardGems: 15,
    ),
    NuboAchievementDef(
      key: 'sky_hop_ace',
      androidId: 'CgkI_NUBO_ACH_SKY_300',
      titleEn: 'Sky Ace',
      titleEs: 'As del Cielo',
      descEn: 'Score 300+ in Sky Hop.',
      descEs: 'Consigue 300+ en Salto Nuboso.',
      emoji: '☁️',
      rewardGems: 15,
    ),
  ];

  static NuboAchievementDef? byKey(String key) {
    for (final a in achievements) {
      if (a.key == key) return a;
    }
    return null;
  }
}

/// Wrapper for Google Play Games Services v2:
/// - Sign-in & player profile
/// - Achievements (unlock & incremental)
/// - Native Leaderboards (including Longest Streak)
/// - Cloud Saved Games backup
/// Gracefully no-ops in local/sandbox builds before real Play Console IDs are set.
class PlayGamesService {
  bool _isSignedIn = false;
  String? _playerName;

  bool get isSignedIn => _isSignedIn;
  String? get playerName => _playerName;

  Future<bool> signIn() async {
    try {
      await GameAuth.signIn();
      _isSignedIn = await GameAuth.isSignedIn;
      if (_isSignedIn) {
        _playerName = await Player.getPlayerName();
      }
      return _isSignedIn;
    } catch (e) {
      debugPrint('Nubo PlayGamesService signIn sandbox fallback: $e');
      _isSignedIn = false;
      return false;
    }
  }

  Future<void> unlockAchievement(String key) async {
    final def = PlayGamesCatalog.byKey(key);
    if (def == null || !_isSignedIn) return;
    try {
      await Achievements.unlock(
        achievement: Achievement(androidID: def.androidId),
      );
    } catch (e) {
      debugPrint('PlayGames unlockAchievement ($key): $e');
    }
  }

  Future<void> incrementAchievement(String key, {int steps = 1}) async {
    final def = PlayGamesCatalog.byKey(key);
    if (def == null || !_isSignedIn) return;
    try {
      await Achievements.increment(
        achievement: Achievement(androidID: def.androidId, steps: steps),
      );
    } catch (e) {
      debugPrint('PlayGames incrementAchievement ($key): $e');
    }
  }

  Future<void> submitScore({required String gameId, required int score}) async {
    if (!_isSignedIn) return;
    try {
      await Leaderboards.submitScore(
        score: Score(
          androidLeaderboardID: PlayGamesCatalog.leaderboardIdFor(gameId),
          value: score,
        ),
      );
    } catch (e) {
      debugPrint('PlayGames submitScore ($gameId): $e');
    }
  }

  Future<bool> showNativeAchievements() async {
    if (!_isSignedIn) return false;
    try {
      await Achievements.showAchievements();
      return true;
    } catch (e) {
      debugPrint('PlayGames showAchievements: $e');
      return false;
    }
  }

  Future<bool> showNativeLeaderboards({String? gameId}) async {
    if (!_isSignedIn) return false;
    try {
      await Leaderboards.showLeaderboards(
        androidLeaderboardID: gameId == null
            ? ''
            : PlayGamesCatalog.leaderboardIdFor(gameId),
      );
      return true;
    } catch (e) {
      debugPrint('PlayGames showLeaderboards: $e');
      return false;
    }
  }

  Future<void> saveCloudBackup(String jsonPayload) async {
    if (!_isSignedIn) return;
    try {
      await SaveGame.saveGame(data: jsonPayload, name: 'nubo_cloud_save');
    } catch (e) {
      debugPrint('PlayGames saveCloudBackup: $e');
    }
  }

  Future<String?> loadCloudBackup() async {
    if (!_isSignedIn) return null;
    try {
      return await SaveGame.loadGame(name: 'nubo_cloud_save');
    } catch (e) {
      debugPrint('PlayGames loadCloudBackup: $e');
      return null;
    }
  }
}
