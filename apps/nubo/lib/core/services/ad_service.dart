/// Rewarded-video ad abstraction.
/// Never forces banners or disruptive ads inside cozy rooms.
/// Ready to plug in `google_mobile_ads` AdUnit IDs for production.
class AdService {
  Future<bool> showRewardedAd({required String placement}) async {
    // Brief simulated reward view until AdMob unit IDs are supplied.
    await Future<void>.delayed(const Duration(milliseconds: 550));
    return true;
  }
}
