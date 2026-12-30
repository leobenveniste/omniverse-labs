import 'package:flutter/material.dart';

import '../../controllers/nubo_store.dart';
import '../../core/l10n/app_localizations.dart';
import '../../core/theme/nubo_theme.dart';
import '../../models/cosmetic_item.dart';
import '../../widgets/parental_gate_dialog.dart';

class ShopScreen extends StatelessWidget {
  const ShopScreen({super.key, required this.store});

  final NuboStore store;

  Future<void> _purchaseWithGate(
    BuildContext context,
    String sku, {
    required bool isConsumable,
  }) async {
    if (store.isChildMode) {
      final allowed = await ParentalGateDialog.show(context);
      if (!allowed || !context.mounted) return;
    }
    await store.billing.buySku(sku, isConsumable: isConsumable);
  }

  @override
  Widget build(BuildContext context) {
    final l10n = AppLocalizations.of(context);
    return DefaultTabController(
      length: 3,
      child: Scaffold(
        backgroundColor: NuboColors.creamBg,
        appBar: AppBar(
          backgroundColor: NuboColors.creamBg,
          elevation: 0,
          title: Text(l10n.shopTitle),
          actions: [
            Center(
              child: Padding(
                padding: const EdgeInsets.only(right: NuboSpacing.s16),
                child: Text(
                  '🪙 ${store.coins}   💎 ${store.gems}',
                  style: const TextStyle(
                    fontWeight: FontWeight.w700,
                    fontSize: 14,
                  ),
                ),
              ),
            ),
          ],
          bottom: TabBar(
            labelColor: NuboColors.inkDark,
            indicatorColor: NuboColors.honeyPrimary,
            tabs: [
              Tab(text: l10n.tabBundles),
              Tab(text: l10n.tabGems),
              Tab(text: l10n.tabCoins),
            ],
          ),
        ),
        body: AnimatedBuilder(
          animation: store,
          builder: (context, _) {
            return TabBarView(
              children: [
                _buildBundlesTab(context, l10n),
                _buildPacksTab(context, NuboCatalog.gemPacks),
                _buildPacksTab(context, NuboCatalog.coinPacks),
              ],
            );
          },
        ),
      ),
    );
  }

  Widget _buildBundlesTab(BuildContext context, AppLocalizations l10n) {
    return ListView(
      padding: const EdgeInsets.all(NuboSpacing.s16),
      children: [
        // VIP / Remove Interstitials Pass
        Container(
          padding: const EdgeInsets.all(NuboSpacing.s16),
          margin: const EdgeInsets.only(bottom: NuboSpacing.s16),
          decoration: BoxDecoration(
            gradient: const LinearGradient(
              colors: [Color(0xFF9B72CF), Color(0xFF7B4FB3)],
            ),
            borderRadius: NuboRadius.lg,
          ),
          child: Row(
            children: [
              const Text('👑', style: TextStyle(fontSize: 36)),
              const SizedBox(width: NuboSpacing.s12),
              Expanded(
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text(
                      l10n.vipPassTitle,
                      style: const TextStyle(
                        color: Colors.white,
                        fontSize: 16,
                        fontWeight: FontWeight.w700,
                      ),
                    ),
                    const SizedBox(height: NuboSpacing.s4),
                    Text(
                      l10n.vipPassDesc,
                      style: const TextStyle(
                        color: Colors.white70,
                        fontSize: 12,
                      ),
                    ),
                  ],
                ),
              ),
              const SizedBox(width: NuboSpacing.s8),
              ElevatedButton(
                style: ElevatedButton.styleFrom(
                  backgroundColor: Colors.white,
                  foregroundColor: NuboColors.berryGemDark,
                  padding: const EdgeInsets.symmetric(
                    horizontal: NuboSpacing.s16,
                    vertical: NuboSpacing.s12,
                  ),
                ),
                onPressed: store.isVip
                    ? null
                    : () => _purchaseWithGate(
                          context,
                          NuboCatalog.vipNoAdsSku,
                          isConsumable: false,
                        ),
                child: Text(store.isVip ? l10n.btnOwned : r'$2.99'),
              ),
            ],
          ),
        ),
        ...NuboCatalog.bundles.map((bundle) {
          final name = store.localeCode == 'es' ? bundle.nameEs : bundle.nameEn;
          return Container(
            margin: const EdgeInsets.only(bottom: NuboSpacing.s12),
            padding: const EdgeInsets.all(NuboSpacing.s16),
            decoration: BoxDecoration(
              color: Colors.white,
              borderRadius: NuboRadius.lg,
              border: Border.all(
                color: bundle.accentColor.withValues(alpha: 0.45),
                width: 1.5,
              ),
            ),
            child: Row(
              children: [
                Container(
                  width: 56,
                  height: 56,
                  decoration: BoxDecoration(
                    color: bundle.accentColor.withValues(alpha: 0.16),
                    borderRadius: NuboRadius.md,
                  ),
                  alignment: Alignment.center,
                  child: Text(
                    bundle.emoji,
                    style: const TextStyle(fontSize: 28),
                  ),
                ),
                const SizedBox(width: NuboSpacing.s12),
                Expanded(
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Text(
                        name,
                        style: Theme.of(context).textTheme.titleMedium,
                      ),
                      const SizedBox(height: NuboSpacing.s4),
                      Text(
                        '🪙 ${bundle.bonusCoins}  •  💎 ${bundle.bonusGems}  •  +${bundle.itemIds.length} items',
                        style: Theme.of(context).textTheme.bodySmall,
                      ),
                    ],
                  ),
                ),
                ElevatedButton(
                  onPressed: () => _purchaseWithGate(
                    context,
                    bundle.sku,
                    isConsumable: false,
                  ),
                  child: Text(bundle.priceLabel),
                ),
              ],
            ),
          );
        }),
      ],
    );
  }

  Widget _buildPacksTab(BuildContext context, List<CurrencyPack> packs) {
    return GridView.builder(
      padding: const EdgeInsets.all(NuboSpacing.s16),
      gridDelegate: const SliverGridDelegateWithFixedCrossAxisCount(
        crossAxisCount: 2,
        crossAxisSpacing: NuboSpacing.s12,
        mainAxisSpacing: NuboSpacing.s12,
        childAspectRatio: 0.92,
      ),
      itemCount: packs.length,
      itemBuilder: (context, idx) {
        final pack = packs[idx];
        return Container(
          padding: const EdgeInsets.all(NuboSpacing.s16),
          decoration: BoxDecoration(
            color: Colors.white,
            borderRadius: NuboRadius.lg,
            border: Border.all(color: Colors.black12),
          ),
          child: Column(
            mainAxisAlignment: MainAxisAlignment.center,
            children: [
              if (pack.badge != null)
                Container(
                  padding: const EdgeInsets.symmetric(
                    horizontal: NuboSpacing.s8,
                    vertical: NuboSpacing.s4,
                  ),
                  margin: const EdgeInsets.only(bottom: NuboSpacing.s8),
                  decoration: BoxDecoration(
                    color: NuboColors.berryGem.withValues(alpha: 0.14),
                    borderRadius: NuboRadius.pill,
                  ),
                  child: Text(
                    pack.badge!,
                    style: const TextStyle(
                      fontSize: 10,
                      fontWeight: FontWeight.w700,
                      color: NuboColors.berryGemDark,
                    ),
                  ),
                ),
              Text(pack.emoji, style: const TextStyle(fontSize: 38)),
              const SizedBox(height: NuboSpacing.s8),
              Text(
                '${pack.amount}',
                style: Theme.of(context).textTheme.titleMedium,
              ),
              const SizedBox(height: NuboSpacing.s12),
              SizedBox(
                width: double.infinity,
                child: ElevatedButton(
                  onPressed: () => _purchaseWithGate(
                    context,
                    pack.sku,
                    isConsumable: true,
                  ),
                  child: Text(pack.priceLabel),
                ),
              ),
            ],
          ),
        );
      },
    );
  }
}
