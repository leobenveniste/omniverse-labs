import 'dart:math';

import 'package:flutter/material.dart';

import '../../controllers/nubo_store.dart';
import '../../core/l10n/app_localizations.dart';
import '../../core/theme/nubo_theme.dart';
import '../../models/capsule_pool.dart';
import '../../models/cosmetic_item.dart';

class CapsuleScreen extends StatefulWidget {
  const CapsuleScreen({super.key, required this.store});

  final NuboStore store;

  @override
  State<CapsuleScreen> createState() => _CapsuleScreenState();
}

class _CapsuleScreenState extends State<CapsuleScreen>
    with SingleTickerProviderStateMixin {
  late final AnimationController _spinCtrl;
  CapsuleResult? _lastResult;
  bool _isSpinning = false;

  @override
  void initState() {
    super.initState();
    _spinCtrl = AnimationController(
      vsync: this,
      duration: const Duration(milliseconds: 900),
    );
  }

  @override
  void dispose() {
    _spinCtrl.dispose();
    super.dispose();
  }

  Future<void> _spin({required bool isStarlight, bool isFreeAd = false}) async {
    if (_isSpinning) return;
    if (isFreeAd) {
      final ok = await widget.store.ads.showRewardedAd(placement: 'capsule_ad');
      if (!ok) return;
    }
    final result = widget.store.spinCapsule(
      isStarlight: isStarlight,
      isFreeAd: isFreeAd,
    );
    if (result == null) {
      if (!mounted) return;
      final l10n = AppLocalizations.of(context);
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(
          content: Text(
            l10n.notEnoughCurrency(isStarlight ? l10n.tabGems : l10n.tabCoins),
          ),
        ),
      );
      return;
    }

    setState(() {
      _isSpinning = true;
      _lastResult = null;
    });
    await _spinCtrl.forward(from: 0);
    if (!mounted) return;
    setState(() {
      _isSpinning = false;
      _lastResult = result;
    });
  }

  void _showOddsModal(BuildContext context) {
    final l10n = AppLocalizations.of(context);
    showModalBottomSheet<void>(
      context: context,
      backgroundColor: NuboColors.creamBg,
      shape: const RoundedRectangleBorder(
        borderRadius: BorderRadius.vertical(top: Radius.circular(24)),
      ),
      builder: (_) => Padding(
        padding: const EdgeInsets.all(NuboSpacing.s24),
        child: Column(
          mainAxisSize: MainAxisSize.min,
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Text(
              l10n.oddsTitle,
              style: Theme.of(context).textTheme.titleMedium,
            ),
            const SizedBox(height: NuboSpacing.s16),
            const Text(
              'Standard Capsule (Coins)',
              style: TextStyle(fontWeight: FontWeight.w700),
            ),
            const SizedBox(height: NuboSpacing.s8),
            ...CapsulePool.standardOdds.map(
              (r) => Padding(
                padding: const EdgeInsets.only(bottom: NuboSpacing.s4),
                child: Row(
                  mainAxisAlignment: MainAxisAlignment.spaceBetween,
                  children: [
                    Text(r.rarity.name.toUpperCase()),
                    Text('${r.percentage}%'),
                  ],
                ),
              ),
            ),
            const Divider(height: 24),
            const Text(
              'Starlight Capsule (Gems)',
              style: TextStyle(fontWeight: FontWeight.w700),
            ),
            const SizedBox(height: NuboSpacing.s8),
            ...CapsulePool.starlightOdds.map(
              (r) => Padding(
                padding: const EdgeInsets.only(bottom: NuboSpacing.s4),
                child: Row(
                  mainAxisAlignment: MainAxisAlignment.spaceBetween,
                  children: [
                    Text(r.rarity.name.toUpperCase()),
                    Text('${r.percentage}%'),
                  ],
                ),
              ),
            ),
            const SizedBox(height: NuboSpacing.s16),
          ],
        ),
      ),
    );
  }

  Color _rarityColor(ItemRarity rarity) {
    switch (rarity) {
      case ItemRarity.common:
        return NuboColors.inkMuted;
      case ItemRarity.rare:
        return NuboColors.skyBlue;
      case ItemRarity.epic:
        return NuboColors.berryGem;
      case ItemRarity.legendary:
        return NuboColors.goldCoin;
    }
  }

  @override
  Widget build(BuildContext context) {
    final l10n = AppLocalizations.of(context);
    final store = widget.store;

    return Scaffold(
      backgroundColor: NuboColors.lavenderBg,
      appBar: AppBar(
        backgroundColor: NuboColors.lavenderBg,
        elevation: 0,
        title: Text(l10n.capsuleTitle),
        actions: [
          TextButton.icon(
            onPressed: () => _showOddsModal(context),
            icon: const Icon(Icons.info_outline_rounded, size: 18),
            label: Text(l10n.btnViewOdds),
          ),
        ],
      ),
      body: AnimatedBuilder(
        animation: store,
        builder: (context, _) => Padding(
          padding: const EdgeInsets.all(NuboSpacing.s24),
          child: Column(
            children: [
              Row(
                mainAxisAlignment: MainAxisAlignment.center,
                children: [
                  Text('🪙 ${store.coins}   '),
                  Text('💎 ${store.gems}   '),
                  Text('✨ ${store.stardust}'),
                ],
              ),
              const Spacer(),
              AnimatedBuilder(
                animation: _spinCtrl,
                builder: (context, child) {
                  final angle = _isSpinning ? sin(_spinCtrl.value * pi * 6) * 0.25 : 0.0;
                  final scale = _isSpinning ? 1.0 + sin(_spinCtrl.value * pi) * 0.16 : 1.0;
                  return Transform.rotate(
                    angle: angle,
                    child: Transform.scale(scale: scale, child: child),
                  );
                },
                child: Container(
                  width: 196,
                  height: 196,
                  decoration: BoxDecoration(
                    shape: BoxShape.circle,
                    gradient: const LinearGradient(
                      begin: Alignment.topLeft,
                      end: Alignment.bottomRight,
                      colors: [Color(0xFFFFFFFF), Color(0xFFDCD3F8)],
                    ),
                    boxShadow: [
                      BoxShadow(
                        color: NuboColors.berryGem.withValues(alpha: 0.28),
                        blurRadius: 32,
                        offset: const Offset(0, 12),
                      ),
                    ],
                  ),
                  alignment: Alignment.center,
                  child: _lastResult == null
                      ? const Text('🔮', style: TextStyle(fontSize: 82))
                      : Column(
                          mainAxisAlignment: MainAxisAlignment.center,
                          children: [
                            Text(
                              _lastResult!.item.emoji,
                              style: const TextStyle(fontSize: 64),
                            ),
                            Text(
                              _lastResult!.item.rarity.name.toUpperCase(),
                              style: TextStyle(
                                fontSize: 11,
                                fontWeight: FontWeight.w700,
                                color: _rarityColor(_lastResult!.item.rarity),
                              ),
                            ),
                          ],
                        ),
                ),
              ),
              const SizedBox(height: NuboSpacing.s16),
              if (_lastResult != null) ...[
                Text(
                  _lastResult!.item.localizedName(store.localeCode),
                  style: Theme.of(context).textTheme.titleMedium,
                ),
                if (_lastResult!.isDuplicate)
                  Text(
                    l10n.duplicateStardust(_lastResult!.stardustAwarded),
                    style: Theme.of(context).textTheme.bodySmall,
                  ),
              ],
              const Spacer(),
              SizedBox(
                width: double.infinity,
                child: ElevatedButton(
                  onPressed: _isSpinning ? null : () => _spin(isStarlight: false),
                  child: Text(l10n.btnSpinCoins(CapsulePool.standardCoinCost)),
                ),
              ),
              const SizedBox(height: NuboSpacing.s12),
              SizedBox(
                width: double.infinity,
                child: ElevatedButton(
                  style: ElevatedButton.styleFrom(
                    backgroundColor: NuboColors.berryGem,
                    foregroundColor: Colors.white,
                  ),
                  onPressed: _isSpinning ? null : () => _spin(isStarlight: true),
                  child: Text(l10n.btnSpinGems(CapsulePool.starlightGemCost)),
                ),
              ),
              if (store.canClaimFreeAdSpin) ...[
                const SizedBox(height: NuboSpacing.s12),
                TextButton.icon(
                  onPressed: _isSpinning
                      ? null
                      : () => _spin(isStarlight: false, isFreeAd: true),
                  icon: const Icon(Icons.play_circle_outline_rounded),
                  label: Text(l10n.btnWatchAdFreeSpin),
                ),
              ],
            ],
          ),
        ),
      ),
    );
  }
}
