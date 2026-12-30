// ignore: unused_import
import 'package:intl/intl.dart' as intl;
import 'app_localizations.dart';

// ignore_for_file: type=lint

/// The translations for English (`en`).
class AppLocalizationsEn extends AppLocalizations {
  AppLocalizationsEn([String locale = 'en']) : super(locale);

  @override
  String get appTitle => 'Nubo';

  @override
  String get onboardingTagline => 'Your cozy cloud companion';

  @override
  String get signInWithGoogle => 'Continue with Google';

  @override
  String get signInSubtitle =>
      'Sync Nubo, outfits, and high scores safely to the cloud.';

  @override
  String get roomLiving => 'Living';

  @override
  String get roomKitchen => 'Kitchen';

  @override
  String get roomBath => 'Spa';

  @override
  String get roomBedroom => 'Bedroom';

  @override
  String get statHunger => 'Food';

  @override
  String get statHygiene => 'Clean';

  @override
  String get statEnergy => 'Rest';

  @override
  String get statHappiness => 'Joy';

  @override
  String levelBadge(int level) {
    return 'Lv $level';
  }

  @override
  String get shopTitle => 'Cozy Shop';

  @override
  String get wardrobeTitle => 'Wardrobe';

  @override
  String get capsuleTitle => 'Starlight Capsule';

  @override
  String get arcadeTitle => 'Arcade';

  @override
  String get leaderboardsTitle => 'Leaderboards';

  @override
  String get questsTitle => 'Daily Gifts & Quests';

  @override
  String get settingsTitle => 'Settings';

  @override
  String get tabCoins => 'Coins';

  @override
  String get tabGems => 'Gems';

  @override
  String get tabBundles => 'Bundles';

  @override
  String get tabCosmetics => 'Outfits';

  @override
  String get tabRooms => 'Rooms';

  @override
  String get btnBuy => 'Buy';

  @override
  String get btnEquip => 'Equip';

  @override
  String get btnEquipped => 'Equipped';

  @override
  String get btnOwned => 'Owned';

  @override
  String get btnClaim => 'Claim';

  @override
  String get btnClaimed => 'Claimed';

  @override
  String btnSpinCoins(int cost) {
    return 'Spin · $cost Coins';
  }

  @override
  String btnSpinGems(int cost) {
    return 'Star Spin · $cost Gems';
  }

  @override
  String get btnViewOdds => 'Drop Rates';

  @override
  String get oddsTitle => 'Capsule Drop Rates';

  @override
  String get btnWatchAd2x => 'Watch Ad · 2× Coins';

  @override
  String get btnWatchAdFreeSpin => 'Free Daily Spin (Ad)';

  @override
  String get btnWatchAdNap => 'Instant Power Nap (Ad)';

  @override
  String get btnPlayAgain => 'Play Again';

  @override
  String get btnDone => 'Done';

  @override
  String get btnRestorePurchases => 'Restore Purchases';

  @override
  String get btnDeleteAccount => 'Delete Account';

  @override
  String get deleteAccountConfirmTitle => 'Delete your account?';

  @override
  String get deleteAccountConfirmBody =>
      'This permanently removes your Nubo, cloud inventory, and leaderboard scores.';

  @override
  String get btnCancel => 'Cancel';

  @override
  String get btnDelete => 'Delete';

  @override
  String get btnSignOut => 'Sign Out';

  @override
  String get toggleSound => 'Cozy Sound Effects';

  @override
  String get toggleHaptics => 'Haptic Feedback';

  @override
  String get toggleLanguage => 'Language';

  @override
  String get hintPetNubo => 'Rub Nubo for sparkles & joy';

  @override
  String get hintDragFood => 'Drag a treat to Nubo!';

  @override
  String get hintScrubBath => 'Scrub Nubo to make bubbles!';

  @override
  String get hintTapLamp => 'Tap the lamp to toggle sleep';

  @override
  String get sleepZzz => 'Sweet dreams… +Dream XP';

  @override
  String get wakeUp => 'Rise & shine!';

  @override
  String get gameSnackDrop => 'Snack Drop';

  @override
  String get gameSnackDropDesc => 'Catch sweet treats, dodge burnt toast!';

  @override
  String get gameSkyHop => 'Sky Hop';

  @override
  String get gameSkyHopDesc => 'Bounce up fluffy clouds for coins!';

  @override
  String get gameMatchRush => 'Match Rush';

  @override
  String get gameMatchRushDesc => 'Pop 3+ cozy tiles before time runs out!';

  @override
  String get scoreLabel => 'Score';

  @override
  String get bestLabel => 'Best';

  @override
  String coinsEarned(int amount) {
    return '+$amount Coins';
  }

  @override
  String xpEarned(int amount) {
    return '+$amount XP';
  }

  @override
  String get vipPassTitle => 'Remove Interstitials + Cloud Badge';

  @override
  String get vipPassDesc =>
      'Zero interruptions, +10 daily bonus Coins & Golden Cloud flair.';

  @override
  String notEnoughCurrency(String currency) {
    return 'Not enough $currency!';
  }

  @override
  String levelUpTitle(int level) {
    return 'Level Up! Lv $level';
  }

  @override
  String duplicateStardust(int amount) {
    return 'Duplicate! Converted to +$amount Stardust';
  }

  @override
  String get cloudSyncActive => 'Cloud Sync Active';

  @override
  String get cloudDemoNotice =>
      'Local Cloud Sandbox (connect google-services.json for live sync)';

  @override
  String get noLeaderboardYet => 'Be the first cloud on the board!';

  @override
  String get continueAsGuest => 'Play as Guest';

  @override
  String get guestNotice =>
      'Guest mode: full access, progress won\'t be saved.';

  @override
  String get guestBadge => 'Guest · Not Saved';

  @override
  String get btnSignInSave => 'Sign In to Save Progress';

  @override
  String get ageGateTitle => 'Enter your birth year';

  @override
  String get ageGateHint => 'YYYY';

  @override
  String get ageGateInvalid => 'Please enter a valid year.';

  @override
  String get btnContinue => 'Continue';

  @override
  String get btnPlayNow => 'Play';

  @override
  String get childModeNotice =>
      'Child-safe guest mode is active. No account or personal data is collected.';

  @override
  String get parentalGateTitle => 'Grown-up check';

  @override
  String parentalGateBody(int a, int b) {
    return 'Ask a parent or guardian to answer: $a × $b = ?';
  }

  @override
  String get parentalGateError => 'That\'s not quite right. Try again.';
}
