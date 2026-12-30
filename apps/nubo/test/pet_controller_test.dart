import 'package:flutter_test/flutter_test.dart';
import 'package:nubo/models/pet_state.dart';

void main() {
  group('PetState decay and mood', () {
    test('deterministic offline decay lowers stats when awake', () {
      final start = DateTime.utc(2026, 12, 28, 12, 0);
      final pet = PetState.initial().copyWith(lastUpdatedAt: start);
      final later = start.add(const Duration(hours: 2));

      final decayed = pet.applyDecay(later);

      expect(decayed.hunger, lessThan(pet.hunger));
      expect(decayed.hygiene, lessThan(pet.hygiene));
      expect(decayed.energy, lessThan(pet.energy));
      expect(decayed.happiness, lessThan(pet.happiness));
      expect(decayed.lastUpdatedAt, later);
    });

    test('sleeping restores energy and awards dream XP', () {
      final start = DateTime.utc(2026, 12, 28, 12, 0);
      final pet = PetState.initial().copyWith(
        energy: 40,
        isSleeping: true,
        lastUpdatedAt: start,
      );
      final later = start.add(const Duration(minutes: 30));

      final updated = pet.applyDecay(later);

      expect(updated.energy, greaterThan(pet.energy));
      expect(updated.xp, greaterThan(pet.xp));
    });

    test('mood reflects low hunger or sleeping state', () {
      final hungry = PetState.initial().copyWith(hunger: 15);
      expect(hungry.mood, PetMood.sad);

      final sleepy = PetState.initial().copyWith(isSleeping: true);
      expect(sleepy.mood, PetMood.sleepy);
    });
  });
}
