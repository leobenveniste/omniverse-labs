import 'package:flutter_test/flutter_test.dart';
import 'package:nubo/controllers/nubo_store.dart';
import 'package:nubo/core/services/play_games_service.dart';
import 'package:nubo/models/food_item.dart';
import 'package:shared_preferences/shared_preferences.dart';

void main() {
  TestWidgetsFlutterBinding.ensureInitialized();

  setUp(() {
    SharedPreferences.setMockInitialValues({});
  });

  group('Play Games Achievements & Streaks', () {
    test('all achievements have unique keys and android IDs', () {
      final keys = PlayGamesCatalog.achievements.map((a) => a.key).toSet();
      final ids = PlayGamesCatalog.achievements.map((a) => a.androidId).toSet();
      expect(keys.length, PlayGamesCatalog.achievements.length);
      expect(ids.length, PlayGamesCatalog.achievements.length);
    });

    test('feeding Nubo unlocks first_meal achievement and awards gems', () {
      final store = NuboStore();
      final startGems = store.gems;
      store.feedNubo(FoodCatalog.items.first);

      expect(store.totalMealsFed, 1);
      expect(store.unlockedAchievements.contains('first_meal'), isTrue);
      expect(store.gems, greaterThan(startGems));
      expect(store.quests.first.progress, 1);
      store.dispose();
    });

    test('claiming daily streak increments consecutive and best streak', () {
      final store = NuboStore();
      store.claimDailyStreak();

      expect(store.consecutiveStreak, 1);
      expect(store.bestStreak, 1);
      expect(store.canClaimDailyStreak, isFalse);
      store.dispose();
    });
  });
}
