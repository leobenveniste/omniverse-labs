import 'package:flutter/material.dart';

import '../../controllers/nubo_store.dart';
import '../../core/l10n/app_localizations.dart';
import '../../core/theme/nubo_theme.dart';
import '../../models/cosmetic_item.dart';
import '../../rig/nubo_rig.dart';

class WardrobeSheet extends StatefulWidget {
  const WardrobeSheet({super.key, required this.store});

  final NuboStore store;

  @override
  State<WardrobeSheet> createState() => _WardrobeSheetState();
}

class _WardrobeSheetState extends State<WardrobeSheet> {
  CosmeticSlot _activeSlot = CosmeticSlot.hat;

  String _slotLabel(CosmeticSlot slot, String lang) {
    final es = lang == 'es';
    switch (slot) {
      case CosmeticSlot.skin:
        return es ? 'Piel' : 'Skin';
      case CosmeticSlot.eyes:
        return es ? 'Ojos' : 'Eyes';
      case CosmeticSlot.hat:
        return es ? 'Gorros' : 'Hats';
      case CosmeticSlot.accessory:
        return es ? 'Extras' : 'Extras';
      case CosmeticSlot.moodEffect:
        return es ? 'Aura' : 'Aura';
      case CosmeticSlot.roomTheme:
        return es ? 'Salas' : 'Rooms';
    }
  }

  @override
  Widget build(BuildContext context) {
    final l10n = AppLocalizations.of(context);
    final store = widget.store;
    final items = NuboCatalog.bySlot(_activeSlot);

    return Container(
      height: MediaQuery.of(context).size.height * 0.82,
      decoration: const BoxDecoration(
        color: NuboColors.creamBg,
        borderRadius: BorderRadius.vertical(top: Radius.circular(28)),
      ),
      child: Column(
        children: [
          const SizedBox(height: NuboSpacing.s12),
          Container(
            width: 40,
            height: 4,
            decoration: BoxDecoration(
              color: Colors.black12,
              borderRadius: NuboRadius.pill,
            ),
          ),
          Padding(
            padding: const EdgeInsets.all(NuboSpacing.s16),
            child: Row(
              children: [
                Text(
                  l10n.wardrobeTitle,
                  style: Theme.of(context).textTheme.titleMedium,
                ),
                const Spacer(),
                Text(
                  '🪙 ${store.coins}   💎 ${store.gems}',
                  style: Theme.of(context).textTheme.bodyMedium,
                ),
              ],
            ),
          ),
          // Live preview of Nubo wearing equipped items
          SizedBox(
            height: 184,
            child: Center(
              child: NuboRig(
                mood: store.pet.mood,
                equipped: store.equipped,
                size: 180,
              ),
            ),
          ),
          // Slot filter chips
          SingleChildScrollView(
            scrollDirection: Axis.horizontal,
            padding: const EdgeInsets.symmetric(
              horizontal: NuboSpacing.s16,
              vertical: NuboSpacing.s8,
            ),
            child: Row(
              children: CosmeticSlot.values.map((slot) {
                final selected = slot == _activeSlot;
                return Padding(
                  padding: const EdgeInsets.only(right: NuboSpacing.s8),
                  child: ChoiceChip(
                    label: Text(_slotLabel(slot, store.localeCode)),
                    selected: selected,
                    selectedColor: NuboColors.honeyPrimary,
                    backgroundColor: Colors.white,
                    onSelected: (_) => setState(() => _activeSlot = slot),
                  ),
                );
              }).toList(),
            ),
          ),
          const SizedBox(height: NuboSpacing.s8),
          Expanded(
            child: GridView.builder(
              padding: const EdgeInsets.all(NuboSpacing.s16),
              gridDelegate: const SliverGridDelegateWithFixedCrossAxisCount(
                crossAxisCount: 3,
                crossAxisSpacing: NuboSpacing.s12,
                mainAxisSpacing: NuboSpacing.s12,
                childAspectRatio: 0.85,
              ),
              itemCount: items.length,
              itemBuilder: (context, index) {
                final item = items[index];
                final owned = store.ownedItemIds.contains(item.id);
                final equipped =
                    store.equipped.idForSlot(item.slot) == item.id;

                return Material(
                  color: equipped ? NuboColors.apricotBg : Colors.white,
                  borderRadius: NuboRadius.md,
                  child: InkWell(
                    borderRadius: NuboRadius.md,
                    onTap: () {
                      final ok = store.buyCosmetic(item);
                      if (!ok && context.mounted) {
                        ScaffoldMessenger.of(context).showSnackBar(
                          SnackBar(
                            content: Text(
                              l10n.notEnoughCurrency(
                                item.currency == CurrencyType.gems
                                    ? l10n.tabGems
                                    : l10n.tabCoins,
                              ),
                            ),
                          ),
                        );
                      }
                      setState(() {});
                    },
                    child: Container(
                      padding: const EdgeInsets.all(NuboSpacing.s8),
                      decoration: BoxDecoration(
                        borderRadius: NuboRadius.md,
                        border: Border.all(
                          color: equipped
                              ? NuboColors.honeyPrimary
                              : Colors.black12,
                          width: equipped ? 2.5 : 1,
                        ),
                      ),
                      child: Column(
                        mainAxisAlignment: MainAxisAlignment.center,
                        children: [
                          Text(
                            item.emoji,
                            style: const TextStyle(fontSize: 32),
                          ),
                          const SizedBox(height: NuboSpacing.s4),
                          Text(
                            item.localizedName(store.localeCode),
                            style: const TextStyle(
                              fontSize: 12,
                              fontWeight: FontWeight.w600,
                            ),
                            maxLines: 1,
                            overflow: TextOverflow.ellipsis,
                            textAlign: TextAlign.center,
                          ),
                          const SizedBox(height: NuboSpacing.s4),
                          Text(
                            equipped
                                ? l10n.btnEquipped
                                : owned
                                    ? l10n.btnEquip
                                    : '${item.currency == CurrencyType.gems ? "💎" : "🪙"} ${item.price}',
                            style: TextStyle(
                              fontSize: 11,
                              fontWeight: FontWeight.w700,
                              color: equipped
                                  ? NuboColors.honeyDark
                                  : owned
                                      ? NuboColors.sageHealthy
                                      : NuboColors.inkMuted,
                            ),
                          ),
                        ],
                      ),
                    ),
                  ),
                );
              },
            ),
          ),
        ],
      ),
    );
  }
}
