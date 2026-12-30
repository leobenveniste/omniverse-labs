import 'package:flutter/material.dart';

import '../../controllers/nubo_store.dart';
import '../../core/l10n/app_localizations.dart';
import '../../core/theme/nubo_theme.dart';
import '../../models/cosmetic_item.dart';
import '../../rig/cosmetic_painter.dart';
import '../../rig/nubo_rig.dart';
import '../../widgets/cozy_ui.dart';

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

  Color _rarityColor(ItemRarity rarity) {
    switch (rarity) {
      case ItemRarity.common:
        return const Color(0xFFDCD3C9);
      case ItemRarity.rare:
        return NuboColors.skyBlue;
      case ItemRarity.epic:
        return NuboColors.berryGem;
      case ItemRarity.legendary:
        return NuboColors.goldCoin;
    }
  }

  static const _curatedSlots = [
    CosmeticSlot.hat,
    CosmeticSlot.accessory,
    CosmeticSlot.skin,
    CosmeticSlot.moodEffect,
  ];

  static const _curatedItemIds = {
    'hat_none',
    'hat_sprout',
    'hat_beanie',
    'hat_wizard',
    'hat_crown',
    'acc_none',
    'acc_scarf',
  };

  String? _previewAssetForItem(String id) {
    switch (id) {
      case 'hat_crown':
        return 'assets/characters/nubo_crown.png';
      case 'hat_beanie':
        return 'assets/characters/nubo_beanie.png';
      case 'hat_sprout':
        return 'assets/characters/nubo_sprout.png';
      case 'hat_wizard':
        return 'assets/characters/nubo_wizard.png';
      case 'acc_scarf':
        return 'assets/characters/nubo_scarf.png';
      default:
        return null;
    }
  }

  @override
  Widget build(BuildContext context) {
    final l10n = AppLocalizations.of(context);
    final store = widget.store;
    final items = NuboCatalog.bySlot(_activeSlot).where((item) {
      if (_activeSlot == CosmeticSlot.hat ||
          _activeSlot == CosmeticSlot.accessory) {
        return _curatedItemIds.contains(item.id);
      }
      return true;
    }).toList();

    return SizedBox(
      height: MediaQuery.of(context).size.height * 0.85,
      child: CozySheetFrame(
        title: l10n.wardrobeTitle,
        accent: NuboColors.berryGem,
        trailing: Row(
          mainAxisSize: MainAxisSize.min,
          children: [
            const CozyCoinIcon(size: 16),
            const SizedBox(width: NuboSpacing.s4),
            Text(
              '${store.coins}',
              style: const TextStyle(
                fontFamily: 'Fredoka',
                fontWeight: FontWeight.w600,
                fontSize: 14,
              ),
            ),
            const SizedBox(width: NuboSpacing.s12),
            const CozyGemIcon(size: 16),
            const SizedBox(width: NuboSpacing.s4),
            Text(
              '${store.gems}',
              style: const TextStyle(
                fontFamily: 'Fredoka',
                fontWeight: FontWeight.w600,
                fontSize: 14,
              ),
            ),
          ],
        ),
        child: Column(
          children: [
            // Live cozy spotlight preview of Nubo wearing fitted items
            Container(
              height: 196,
              margin: const EdgeInsets.symmetric(horizontal: NuboSpacing.s16),
              decoration: BoxDecoration(
                gradient: const RadialGradient(
                  center: Alignment(0, 0.1),
                  radius: 0.9,
                  colors: [
                    Colors.white,
                    NuboColors.apricotBg,
                    NuboColors.lavenderBg,
                  ],
                ),
                borderRadius: NuboRadius.lg,
                border: Border.all(color: Colors.white, width: 2),
                boxShadow: [
                  BoxShadow(
                    color: NuboColors.inkDark.withValues(alpha: 0.06),
                    blurRadius: 14,
                    offset: const Offset(0, 6),
                  ),
                ],
              ),
              child: Center(
                child: NuboRig(
                  mood: store.pet.mood,
                  equipped: store.equipped,
                  size: 184,
                ),
              ),
            ),
            const SizedBox(height: NuboSpacing.s12),
            // Plush slot filter pills
            SingleChildScrollView(
              scrollDirection: Axis.horizontal,
              padding: const EdgeInsets.symmetric(horizontal: NuboSpacing.s16),
              child: Row(
                children: _curatedSlots.map((slot) {
                  final selected = slot == _activeSlot;
                  return Padding(
                    padding: const EdgeInsets.only(right: NuboSpacing.s8),
                    child: CozyButton(
                      label: _slotLabel(slot, store.localeCode),
                      color: selected ? NuboColors.honeyPrimary : Colors.white,
                      lipColor: selected
                          ? NuboColors.honeyDark
                          : const Color(0xFFE5D4C3),
                      padding: const EdgeInsets.symmetric(
                        horizontal: NuboSpacing.s16,
                        vertical: NuboSpacing.s8,
                      ),
                      onPressed: () {
                        store.feedback.tap();
                        setState(() => _activeSlot = slot);
                      },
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
                  childAspectRatio: 0.84,
                ),
                itemCount: items.length,
                itemBuilder: (context, index) {
                  final item = items[index];
                  final owned = store.ownedItemIds.contains(item.id);
                  final equipped =
                      store.equipped.idForSlot(item.slot) == item.id;
                  final rarityCol = _rarityColor(item.rarity);

                  return Material(
                    color: Colors.transparent,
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
                          color: equipped ? NuboColors.apricotBg : Colors.white,
                          borderRadius: NuboRadius.md,
                          border: Border.all(
                            color:
                                equipped ? NuboColors.honeyPrimary : rarityCol,
                            width: equipped ? 2.5 : 1.5,
                          ),
                          boxShadow: [
                            BoxShadow(
                              color: (equipped
                                      ? NuboColors.honeyDark
                                      : rarityCol)
                                  .withValues(alpha: 0.35),
                              offset: const Offset(0, 3),
                              blurRadius: 0,
                            ),
                          ],
                        ),
                        child: Column(
                          mainAxisAlignment: MainAxisAlignment.center,
                          children: [
                            if (_previewAssetForItem(item.id) != null)
                              Image.asset(
                                _previewAssetForItem(item.id)!,
                                width: 62,
                                height: 62,
                                fit: BoxFit.contain,
                              )
                            else
                              CosmeticPreviewIcon(item: item, size: 48),
                            const SizedBox(height: NuboSpacing.s4),
                            Text(
                              item.localizedName(store.localeCode),
                              style: const TextStyle(
                                fontFamily: 'Fredoka',
                                fontSize: 12,
                                fontWeight: FontWeight.w600,
                              ),
                              maxLines: 1,
                              overflow: TextOverflow.ellipsis,
                              textAlign: TextAlign.center,
                            ),
                            const SizedBox(height: NuboSpacing.s4),
                            if (equipped)
                              Text(
                                l10n.btnEquipped,
                                style: const TextStyle(
                                  fontFamily: 'Fredoka',
                                  fontSize: 11,
                                  fontWeight: FontWeight.w600,
                                  color: NuboColors.honeyDark,
                                ),
                              )
                            else if (owned)
                              Text(
                                l10n.btnEquip,
                                style: const TextStyle(
                                  fontFamily: 'Fredoka',
                                  fontSize: 11,
                                  fontWeight: FontWeight.w600,
                                  color: NuboColors.sageHealthy,
                                ),
                              )
                            else
                              Row(
                                mainAxisSize: MainAxisSize.min,
                                children: [
                                  if (item.currency == CurrencyType.gems)
                                    const CozyGemIcon(size: 13)
                                  else
                                    const CozyCoinIcon(size: 13),
                                  const SizedBox(width: 3),
                                  Text(
                                    '${item.price}',
                                    style: const TextStyle(
                                      fontFamily: 'Fredoka',
                                      fontSize: 11,
                                      fontWeight: FontWeight.w600,
                                      color: NuboColors.inkMuted,
                                    ),
                                  ),
                                ],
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
      ),
    );
  }
}
