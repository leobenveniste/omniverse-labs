/// Rewarded-video ad abstraction.
/// Never forces banners or disruptive ads inside cozy rooms.
///
/// Google Play Families Policy readiness:
/// When plugging in a Google Play Families Self-Certified Ad SDK (such as
/// `google_mobile_ads` / AdMob), apply `childDirected` to request settings:
/// - `TagForChildDirectedTreatment.yes` when `childDirected == true`
/// - `MaxAdContentRating.g` for child-safe / all-ages compliance
class AdService {
  bool childDirected = false;

  Future<bool> showRewardedAd({required String placement}) async {
    // Brief simulated reward view until certified AdMob unit IDs are supplied.
    await Future<void>.delayed(const Duration(milliseconds: 550));
    return true;
  }
}
