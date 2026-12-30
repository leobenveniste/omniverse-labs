import 'dart:async';

import 'package:flutter/foundation.dart';
import 'package:in_app_purchase/in_app_purchase.dart';

import '../../models/cosmetic_item.dart';

/// Google Play Billing wrapper for Nubo's hybrid IAP store.
/// Includes a safe sandbox purchase simulator when store SKUs aren't live yet.
class BillingService {
  BillingService({required this.onPurchaseGranted});

  final Future<void> Function(String sku) onPurchaseGranted;
  InAppPurchase? _iap;
  StreamSubscription<List<PurchaseDetails>>? _sub;
  bool _storeAvailable = false;

  bool get storeAvailable => _storeAvailable;

  static Set<String> get allSkus => {
        ...NuboCatalog.coinPacks.map((e) => e.sku),
        ...NuboCatalog.gemPacks.map((e) => e.sku),
        ...NuboCatalog.bundles.map((e) => e.sku),
        NuboCatalog.vipNoAdsSku,
      };

  Future<void> initialize() async {
    try {
      final iap = InAppPurchase.instance;
      _iap = iap;
      _storeAvailable = await iap.isAvailable();
      if (_storeAvailable) {
        _sub = iap.purchaseStream.listen(_handlePurchaseUpdates);
      }
    } catch (e) {
      _storeAvailable = false;
      debugPrint('Nubo BillingService: sandbox mode ($e)');
    }
  }

  Future<void> _handlePurchaseUpdates(List<PurchaseDetails> updates) async {
    final iap = _iap;
    for (final purchase in updates) {
      if (purchase.status == PurchaseStatus.purchased ||
          purchase.status == PurchaseStatus.restored) {
        await onPurchaseGranted(purchase.productID);
      }
      if (purchase.pendingCompletePurchase && iap != null) {
        await iap.completePurchase(purchase);
      }
    }
  }

  Future<bool> buySku(String sku, {bool isConsumable = true}) async {
    final iap = _iap;
    if (!_storeAvailable || iap == null) {
      // Safe local dev sandbox purchase simulation
      await Future<void>.delayed(const Duration(milliseconds: 250));
      await onPurchaseGranted(sku);
      return true;
    }

    final response = await iap.queryProductDetails({sku});
    if (response.productDetails.isEmpty) {
      // Fallback for unconfigured Play Console SKUs in debug builds
      if (kDebugMode) {
        await onPurchaseGranted(sku);
        return true;
      }
      return false;
    }

    final param = PurchaseParam(productDetails: response.productDetails.first);
    if (isConsumable) {
      return iap.buyConsumable(purchaseParam: param);
    } else {
      return iap.buyNonConsumable(purchaseParam: param);
    }
  }

  Future<void> restorePurchases() async {
    final iap = _iap;
    if (!_storeAvailable || iap == null) return;
    await iap.restorePurchases();
  }

  void dispose() {
    _sub?.cancel();
  }
}
