import 'dart:math';

import 'package:flutter_test/flutter_test.dart';
import 'package:nubo/models/capsule_pool.dart';
import 'package:nubo/models/cosmetic_item.dart';

void main() {
  group('CapsulePool & Catalog integrity', () {
    test('standard and starlight odds sum to exactly 100%', () {
      expect(CapsulePool.oddsSum(CapsulePool.standardOdds), 100);
      expect(CapsulePool.oddsSum(CapsulePool.starlightOdds), 100);
    });

    test('duplicate capsule pull converts to stardust', () {
      final allNonDefault = NuboCatalog.items
          .where((i) => !i.isDefault)
          .map((i) => i.id)
          .toSet();
      final result = CapsulePool.roll(
        isStarlight: true,
        ownedIds: allNonDefault,
        random: Random(42),
      );
      expect(result.isDuplicate, isTrue);
      expect(result.stardustAwarded, greaterThan(0));
    });

    test('default catalog items exist and are unique', () {
      final ids = NuboCatalog.items.map((e) => e.id).toList();
      expect(ids.length, ids.toSet().length);
      expect(NuboCatalog.defaultOwnedIds, isNotEmpty);
    });
  });
}
