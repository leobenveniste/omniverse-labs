import 'dart:async';

import 'package:flutter/foundation.dart';
import 'package:flutter/widgets.dart';
import 'package:flutter_localizations/flutter_localizations.dart';
import 'package:intl/intl.dart' as intl;

import 'app_localizations_en.dart';
import 'app_localizations_es.dart';

// ignore_for_file: type=lint

/// Callers can lookup localized strings with an instance of AppLocalizations
/// returned by `AppLocalizations.of(context)`.
///
/// Applications need to include `AppLocalizations.delegate()` in their app's
/// `localizationDelegates` list, and the locales they support in the app's
/// `supportedLocales` list. For example:
///
/// ```dart
/// import 'l10n/app_localizations.dart';
///
/// return MaterialApp(
///   localizationsDelegates: AppLocalizations.localizationsDelegates,
///   supportedLocales: AppLocalizations.supportedLocales,
///   home: MyApplicationHome(),
/// );
/// ```
///
/// ## Update pubspec.yaml
///
/// Please make sure to update your pubspec.yaml to include the following
/// packages:
///
/// ```yaml
/// dependencies:
///   # Internationalization support.
///   flutter_localizations:
///     sdk: flutter
///   intl: any # Use the pinned version from flutter_localizations
///
///   # Rest of dependencies
/// ```
///
/// ## iOS Applications
///
/// iOS applications define key application metadata, including supported
/// locales, in an Info.plist file that is built into the application bundle.
/// To configure the locales supported by your app, you’ll need to edit this
/// file.
///
/// First, open your project’s ios/Runner.xcworkspace Xcode workspace file.
/// Then, in the Project Navigator, open the Info.plist file under the Runner
/// project’s Runner folder.
///
/// Next, select the Information Property List item, select Add Item from the
/// Editor menu, then select Localizations from the pop-up menu.
///
/// Select and expand the newly-created Localizations item then, for each
/// locale your application supports, add a new item and select the locale
/// you wish to add from the pop-up menu in the Value field. This list should
/// be consistent with the languages listed in the AppLocalizations.supportedLocales
/// property.
abstract class AppLocalizations {
  AppLocalizations(String locale)
    : localeName = intl.Intl.canonicalizedLocale(locale.toString());

  final String localeName;

  static AppLocalizations of(BuildContext context) {
    return Localizations.of<AppLocalizations>(context, AppLocalizations)!;
  }

  static const LocalizationsDelegate<AppLocalizations> delegate =
      _AppLocalizationsDelegate();

  /// A list of this localizations delegate along with the default localizations
  /// delegates.
  ///
  /// Returns a list of localizations delegates containing this delegate along with
  /// GlobalMaterialLocalizations.delegate, GlobalCupertinoLocalizations.delegate,
  /// and GlobalWidgetsLocalizations.delegate.
  ///
  /// Additional delegates can be added by appending to this list in
  /// MaterialApp. This list does not have to be used at all if a custom list
  /// of delegates is preferred or required.
  static const List<LocalizationsDelegate<dynamic>> localizationsDelegates =
      <LocalizationsDelegate<dynamic>>[
        delegate,
        GlobalMaterialLocalizations.delegate,
        GlobalCupertinoLocalizations.delegate,
        GlobalWidgetsLocalizations.delegate,
      ];

  /// A list of this localizations delegate's supported locales.
  static const List<Locale> supportedLocales = <Locale>[
    Locale('en'),
    Locale('es'),
  ];

  /// No description provided for @appTitle.
  ///
  /// In en, this message translates to:
  /// **'Nubo'**
  String get appTitle;

  /// No description provided for @onboardingTagline.
  ///
  /// In en, this message translates to:
  /// **'Your cozy cloud companion'**
  String get onboardingTagline;

  /// No description provided for @signInWithGoogle.
  ///
  /// In en, this message translates to:
  /// **'Continue with Google'**
  String get signInWithGoogle;

  /// No description provided for @signInSubtitle.
  ///
  /// In en, this message translates to:
  /// **'Sync Nubo, outfits, and high scores safely to the cloud.'**
  String get signInSubtitle;

  /// No description provided for @roomLiving.
  ///
  /// In en, this message translates to:
  /// **'Living'**
  String get roomLiving;

  /// No description provided for @roomKitchen.
  ///
  /// In en, this message translates to:
  /// **'Kitchen'**
  String get roomKitchen;

  /// No description provided for @roomBath.
  ///
  /// In en, this message translates to:
  /// **'Spa'**
  String get roomBath;

  /// No description provided for @roomBedroom.
  ///
  /// In en, this message translates to:
  /// **'Bedroom'**
  String get roomBedroom;

  /// No description provided for @statHunger.
  ///
  /// In en, this message translates to:
  /// **'Food'**
  String get statHunger;

  /// No description provided for @statHygiene.
  ///
  /// In en, this message translates to:
  /// **'Clean'**
  String get statHygiene;

  /// No description provided for @statEnergy.
  ///
  /// In en, this message translates to:
  /// **'Rest'**
  String get statEnergy;

  /// No description provided for @statHappiness.
  ///
  /// In en, this message translates to:
  /// **'Joy'**
  String get statHappiness;

  /// No description provided for @levelBadge.
  ///
  /// In en, this message translates to:
  /// **'Lv {level}'**
  String levelBadge(int level);

  /// No description provided for @shopTitle.
  ///
  /// In en, this message translates to:
  /// **'Cozy Shop'**
  String get shopTitle;

  /// No description provided for @wardrobeTitle.
  ///
  /// In en, this message translates to:
  /// **'Wardrobe'**
  String get wardrobeTitle;

  /// No description provided for @capsuleTitle.
  ///
  /// In en, this message translates to:
  /// **'Starlight Capsule'**
  String get capsuleTitle;

  /// No description provided for @arcadeTitle.
  ///
  /// In en, this message translates to:
  /// **'Arcade'**
  String get arcadeTitle;

  /// No description provided for @leaderboardsTitle.
  ///
  /// In en, this message translates to:
  /// **'Leaderboards'**
  String get leaderboardsTitle;

  /// No description provided for @questsTitle.
  ///
  /// In en, this message translates to:
  /// **'Daily Gifts & Quests'**
  String get questsTitle;

  /// No description provided for @settingsTitle.
  ///
  /// In en, this message translates to:
  /// **'Settings'**
  String get settingsTitle;

  /// No description provided for @tabCoins.
  ///
  /// In en, this message translates to:
  /// **'Coins'**
  String get tabCoins;

  /// No description provided for @tabGems.
  ///
  /// In en, this message translates to:
  /// **'Gems'**
  String get tabGems;

  /// No description provided for @tabBundles.
  ///
  /// In en, this message translates to:
  /// **'Bundles'**
  String get tabBundles;

  /// No description provided for @tabCosmetics.
  ///
  /// In en, this message translates to:
  /// **'Outfits'**
  String get tabCosmetics;

  /// No description provided for @tabRooms.
  ///
  /// In en, this message translates to:
  /// **'Rooms'**
  String get tabRooms;

  /// No description provided for @btnBuy.
  ///
  /// In en, this message translates to:
  /// **'Buy'**
  String get btnBuy;

  /// No description provided for @btnEquip.
  ///
  /// In en, this message translates to:
  /// **'Equip'**
  String get btnEquip;

  /// No description provided for @btnEquipped.
  ///
  /// In en, this message translates to:
  /// **'Equipped'**
  String get btnEquipped;

  /// No description provided for @btnOwned.
  ///
  /// In en, this message translates to:
  /// **'Owned'**
  String get btnOwned;

  /// No description provided for @btnClaim.
  ///
  /// In en, this message translates to:
  /// **'Claim'**
  String get btnClaim;

  /// No description provided for @btnClaimed.
  ///
  /// In en, this message translates to:
  /// **'Claimed'**
  String get btnClaimed;

  /// No description provided for @btnSpinCoins.
  ///
  /// In en, this message translates to:
  /// **'Spin · {cost} Coins'**
  String btnSpinCoins(int cost);

  /// No description provided for @btnSpinGems.
  ///
  /// In en, this message translates to:
  /// **'Star Spin · {cost} Gems'**
  String btnSpinGems(int cost);

  /// No description provided for @btnViewOdds.
  ///
  /// In en, this message translates to:
  /// **'Drop Rates'**
  String get btnViewOdds;

  /// No description provided for @oddsTitle.
  ///
  /// In en, this message translates to:
  /// **'Capsule Drop Rates'**
  String get oddsTitle;

  /// No description provided for @btnWatchAd2x.
  ///
  /// In en, this message translates to:
  /// **'Watch Ad · 2× Coins'**
  String get btnWatchAd2x;

  /// No description provided for @btnWatchAdFreeSpin.
  ///
  /// In en, this message translates to:
  /// **'Free Daily Spin (Ad)'**
  String get btnWatchAdFreeSpin;

  /// No description provided for @btnWatchAdNap.
  ///
  /// In en, this message translates to:
  /// **'Instant Power Nap (Ad)'**
  String get btnWatchAdNap;

  /// No description provided for @btnPlayAgain.
  ///
  /// In en, this message translates to:
  /// **'Play Again'**
  String get btnPlayAgain;

  /// No description provided for @btnDone.
  ///
  /// In en, this message translates to:
  /// **'Done'**
  String get btnDone;

  /// No description provided for @btnRestorePurchases.
  ///
  /// In en, this message translates to:
  /// **'Restore Purchases'**
  String get btnRestorePurchases;

  /// No description provided for @btnDeleteAccount.
  ///
  /// In en, this message translates to:
  /// **'Delete Account'**
  String get btnDeleteAccount;

  /// No description provided for @deleteAccountConfirmTitle.
  ///
  /// In en, this message translates to:
  /// **'Delete your account?'**
  String get deleteAccountConfirmTitle;

  /// No description provided for @deleteAccountConfirmBody.
  ///
  /// In en, this message translates to:
  /// **'This permanently removes your Nubo, cloud inventory, and leaderboard scores.'**
  String get deleteAccountConfirmBody;

  /// No description provided for @btnCancel.
  ///
  /// In en, this message translates to:
  /// **'Cancel'**
  String get btnCancel;

  /// No description provided for @btnDelete.
  ///
  /// In en, this message translates to:
  /// **'Delete'**
  String get btnDelete;

  /// No description provided for @btnSignOut.
  ///
  /// In en, this message translates to:
  /// **'Sign Out'**
  String get btnSignOut;

  /// No description provided for @toggleSound.
  ///
  /// In en, this message translates to:
  /// **'Cozy Sound Effects'**
  String get toggleSound;

  /// No description provided for @toggleHaptics.
  ///
  /// In en, this message translates to:
  /// **'Haptic Feedback'**
  String get toggleHaptics;

  /// No description provided for @toggleLanguage.
  ///
  /// In en, this message translates to:
  /// **'Language'**
  String get toggleLanguage;

  /// No description provided for @hintPetNubo.
  ///
  /// In en, this message translates to:
  /// **'Rub Nubo for sparkles & joy'**
  String get hintPetNubo;

  /// No description provided for @hintDragFood.
  ///
  /// In en, this message translates to:
  /// **'Drag a treat to Nubo!'**
  String get hintDragFood;

  /// No description provided for @hintScrubBath.
  ///
  /// In en, this message translates to:
  /// **'Scrub Nubo to make bubbles!'**
  String get hintScrubBath;

  /// No description provided for @hintTapLamp.
  ///
  /// In en, this message translates to:
  /// **'Tap the lamp to toggle sleep'**
  String get hintTapLamp;

  /// No description provided for @sleepZzz.
  ///
  /// In en, this message translates to:
  /// **'Sweet dreams… +Dream XP'**
  String get sleepZzz;

  /// No description provided for @wakeUp.
  ///
  /// In en, this message translates to:
  /// **'Rise & shine!'**
  String get wakeUp;

  /// No description provided for @gameSnackDrop.
  ///
  /// In en, this message translates to:
  /// **'Snack Drop'**
  String get gameSnackDrop;

  /// No description provided for @gameSnackDropDesc.
  ///
  /// In en, this message translates to:
  /// **'Catch sweet treats, dodge burnt toast!'**
  String get gameSnackDropDesc;

  /// No description provided for @gameSkyHop.
  ///
  /// In en, this message translates to:
  /// **'Sky Hop'**
  String get gameSkyHop;

  /// No description provided for @gameSkyHopDesc.
  ///
  /// In en, this message translates to:
  /// **'Bounce up fluffy clouds for coins!'**
  String get gameSkyHopDesc;

  /// No description provided for @gameMatchRush.
  ///
  /// In en, this message translates to:
  /// **'Match Rush'**
  String get gameMatchRush;

  /// No description provided for @gameMatchRushDesc.
  ///
  /// In en, this message translates to:
  /// **'Pop 3+ cozy tiles before time runs out!'**
  String get gameMatchRushDesc;

  /// No description provided for @scoreLabel.
  ///
  /// In en, this message translates to:
  /// **'Score'**
  String get scoreLabel;

  /// No description provided for @bestLabel.
  ///
  /// In en, this message translates to:
  /// **'Best'**
  String get bestLabel;

  /// No description provided for @coinsEarned.
  ///
  /// In en, this message translates to:
  /// **'+{amount} Coins'**
  String coinsEarned(int amount);

  /// No description provided for @xpEarned.
  ///
  /// In en, this message translates to:
  /// **'+{amount} XP'**
  String xpEarned(int amount);

  /// No description provided for @vipPassTitle.
  ///
  /// In en, this message translates to:
  /// **'Remove Interstitials + Cloud Badge'**
  String get vipPassTitle;

  /// No description provided for @vipPassDesc.
  ///
  /// In en, this message translates to:
  /// **'Zero interruptions, +10 daily bonus Coins & Golden Cloud flair.'**
  String get vipPassDesc;

  /// No description provided for @notEnoughCurrency.
  ///
  /// In en, this message translates to:
  /// **'Not enough {currency}!'**
  String notEnoughCurrency(String currency);

  /// No description provided for @levelUpTitle.
  ///
  /// In en, this message translates to:
  /// **'Level Up! Lv {level}'**
  String levelUpTitle(int level);

  /// No description provided for @duplicateStardust.
  ///
  /// In en, this message translates to:
  /// **'Duplicate! Converted to +{amount} Stardust'**
  String duplicateStardust(int amount);

  /// No description provided for @cloudSyncActive.
  ///
  /// In en, this message translates to:
  /// **'Cloud Sync Active'**
  String get cloudSyncActive;

  /// No description provided for @cloudDemoNotice.
  ///
  /// In en, this message translates to:
  /// **'Local Cloud Sandbox (connect google-services.json for live sync)'**
  String get cloudDemoNotice;

  /// No description provided for @noLeaderboardYet.
  ///
  /// In en, this message translates to:
  /// **'Be the first cloud on the board!'**
  String get noLeaderboardYet;

  /// No description provided for @continueAsGuest.
  ///
  /// In en, this message translates to:
  /// **'Play as Guest'**
  String get continueAsGuest;

  /// No description provided for @guestNotice.
  ///
  /// In en, this message translates to:
  /// **'Guest mode: full access, progress won\'t be saved.'**
  String get guestNotice;

  /// No description provided for @guestBadge.
  ///
  /// In en, this message translates to:
  /// **'Guest · Not Saved'**
  String get guestBadge;

  /// No description provided for @btnSignInSave.
  ///
  /// In en, this message translates to:
  /// **'Sign In to Save Progress'**
  String get btnSignInSave;

  /// No description provided for @ageGateTitle.
  ///
  /// In en, this message translates to:
  /// **'Enter your birth year'**
  String get ageGateTitle;

  /// No description provided for @ageGateHint.
  ///
  /// In en, this message translates to:
  /// **'YYYY'**
  String get ageGateHint;

  /// No description provided for @ageGateInvalid.
  ///
  /// In en, this message translates to:
  /// **'Please enter a valid year.'**
  String get ageGateInvalid;

  /// No description provided for @btnContinue.
  ///
  /// In en, this message translates to:
  /// **'Continue'**
  String get btnContinue;

  /// No description provided for @btnPlayNow.
  ///
  /// In en, this message translates to:
  /// **'Play'**
  String get btnPlayNow;

  /// No description provided for @childModeNotice.
  ///
  /// In en, this message translates to:
  /// **'Child-safe guest mode is active. No account or personal data is collected.'**
  String get childModeNotice;

  /// No description provided for @parentalGateTitle.
  ///
  /// In en, this message translates to:
  /// **'Grown-up check'**
  String get parentalGateTitle;

  /// No description provided for @parentalGateBody.
  ///
  /// In en, this message translates to:
  /// **'Ask a parent or guardian to answer: {a} × {b} = ?'**
  String parentalGateBody(int a, int b);

  /// No description provided for @parentalGateError.
  ///
  /// In en, this message translates to:
  /// **'That\'s not quite right. Try again.'**
  String get parentalGateError;
}

class _AppLocalizationsDelegate
    extends LocalizationsDelegate<AppLocalizations> {
  const _AppLocalizationsDelegate();

  @override
  Future<AppLocalizations> load(Locale locale) {
    return SynchronousFuture<AppLocalizations>(lookupAppLocalizations(locale));
  }

  @override
  bool isSupported(Locale locale) =>
      <String>['en', 'es'].contains(locale.languageCode);

  @override
  bool shouldReload(_AppLocalizationsDelegate old) => false;
}

AppLocalizations lookupAppLocalizations(Locale locale) {
  // Lookup logic when only language code is specified.
  switch (locale.languageCode) {
    case 'en':
      return AppLocalizationsEn();
    case 'es':
      return AppLocalizationsEs();
  }

  throw FlutterError(
    'AppLocalizations.delegate failed to load unsupported locale "$locale". This is likely '
    'an issue with the localizations generation tool. Please file an issue '
    'on GitHub with a reproducible sample app and the gen-l10n configuration '
    'that was used.',
  );
}
