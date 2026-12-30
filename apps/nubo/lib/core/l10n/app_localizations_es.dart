// ignore: unused_import
import 'package:intl/intl.dart' as intl;
import 'app_localizations.dart';

// ignore_for_file: type=lint

/// The translations for Spanish Castilian (`es`).
class AppLocalizationsEs extends AppLocalizations {
  AppLocalizationsEs([String locale = 'es']) : super(locale);

  @override
  String get appTitle => 'Nubo';

  @override
  String get onboardingTagline => 'Tu compañero nube más acogedor';

  @override
  String get signInWithGoogle => 'Continuar con Google';

  @override
  String get signInSubtitle =>
      'Sincroniza a Nubo, sus atuendos y tus récords en la nube.';

  @override
  String get roomLiving => 'Salón';

  @override
  String get roomKitchen => 'Cocina';

  @override
  String get roomBath => 'Spa';

  @override
  String get roomBedroom => 'Dormitorio';

  @override
  String get statHunger => 'Comida';

  @override
  String get statHygiene => 'Limpio';

  @override
  String get statEnergy => 'Energía';

  @override
  String get statHappiness => 'Alegría';

  @override
  String levelBadge(int level) {
    return 'Nv $level';
  }

  @override
  String get shopTitle => 'Tienda';

  @override
  String get wardrobeTitle => 'Vestidor';

  @override
  String get capsuleTitle => 'Cápsula Estelar';

  @override
  String get arcadeTitle => 'Arcade';

  @override
  String get leaderboardsTitle => 'Rankings';

  @override
  String get questsTitle => 'Regalos y Misiones';

  @override
  String get settingsTitle => 'Ajustes';

  @override
  String get tabCoins => 'Monedas';

  @override
  String get tabGems => 'Gemas';

  @override
  String get tabBundles => 'Packs';

  @override
  String get tabCosmetics => 'Atuendos';

  @override
  String get tabRooms => 'Salas';

  @override
  String get btnBuy => 'Comprar';

  @override
  String get btnEquip => 'Equipar';

  @override
  String get btnEquipped => 'Equipado';

  @override
  String get btnOwned => 'Obtenido';

  @override
  String get btnClaim => 'Reclamar';

  @override
  String get btnClaimed => 'Reclamado';

  @override
  String btnSpinCoins(int cost) {
    return 'Girar · $cost Monedas';
  }

  @override
  String btnSpinGems(int cost) {
    return 'Giro Estelar · $cost Gemas';
  }

  @override
  String get btnViewOdds => 'Probabilidades';

  @override
  String get oddsTitle => 'Probabilidades de la Cápsula';

  @override
  String get btnWatchAd2x => 'Ver anuncio · 2× Monedas';

  @override
  String get btnWatchAdFreeSpin => 'Giro diario gratis (Anuncio)';

  @override
  String get btnWatchAdNap => 'Siesta instantánea (Anuncio)';

  @override
  String get btnPlayAgain => 'Jugar otra vez';

  @override
  String get btnDone => 'Listo';

  @override
  String get btnRestorePurchases => 'Restaurar compras';

  @override
  String get btnDeleteAccount => 'Eliminar cuenta';

  @override
  String get deleteAccountConfirmTitle => '¿Eliminar tu cuenta?';

  @override
  String get deleteAccountConfirmBody =>
      'Esto borrará permanentemente a Nubo, tu inventario y tus récords en la nube.';

  @override
  String get btnCancel => 'Cancelar';

  @override
  String get btnDelete => 'Eliminar';

  @override
  String get btnSignOut => 'Cerrar sesión';

  @override
  String get toggleSound => 'Efectos de sonido';

  @override
  String get toggleHaptics => 'Vibración háptica';

  @override
  String get toggleLanguage => 'Idioma';

  @override
  String get hintPetNubo => 'Acaricia a Nubo para ganar alegría';

  @override
  String get hintDragFood => '¡Arrastra un snack hacia Nubo!';

  @override
  String get hintScrubBath => '¡Frota a Nubo para hacer espuma!';

  @override
  String get hintTapLamp => 'Toca la lámpara para dormir';

  @override
  String get sleepZzz => 'Dulces sueños… +XP de sueño';

  @override
  String get wakeUp => '¡Arriba, nube!';

  @override
  String get gameSnackDrop => 'Lluvia Dulce';

  @override
  String get gameSnackDropDesc => '¡Atrapa dulces y esquiva tostadas quemadas!';

  @override
  String get gameSkyHop => 'Salto Nuboso';

  @override
  String get gameSkyHopDesc => '¡Salta entre nubes esponjosas!';

  @override
  String get gameMatchRush => 'Combo Cozy';

  @override
  String get gameMatchRushDesc =>
      '¡Une 3+ fichas antes de que acabe el tiempo!';

  @override
  String get scoreLabel => 'Puntos';

  @override
  String get bestLabel => 'Récord';

  @override
  String coinsEarned(int amount) {
    return '+$amount Monedas';
  }

  @override
  String xpEarned(int amount) {
    return '+$amount XP';
  }

  @override
  String get vipPassTitle => 'Sin interrupciones + Insignia';

  @override
  String get vipPassDesc =>
      'Sin anuncios intersticiales, +10 Monedas diarias y brillo dorado.';

  @override
  String notEnoughCurrency(String currency) {
    return '¡No tienes suficientes $currency!';
  }

  @override
  String levelUpTitle(int level) {
    return '¡Subiste de nivel! Nv $level';
  }

  @override
  String duplicateStardust(int amount) {
    return '¡Repetido! Convertido en +$amount Polvo Estelar';
  }

  @override
  String get cloudSyncActive => 'Nube activa';

  @override
  String get cloudDemoNotice =>
      'Modo nube local (añade google-services.json para sincronización real)';

  @override
  String get noLeaderboardYet => '¡Sé la primera nube en el ranking!';

  @override
  String get continueAsGuest => 'Jugar como invitado';

  @override
  String get guestNotice =>
      'Modo invitado: acceso total, el progreso no se guarda.';

  @override
  String get guestBadge => 'Invitado · Sin guardar';

  @override
  String get btnSignInSave => 'Inicia sesión para guardar';

  @override
  String get ageGateTitle => 'Ingresa tu año de nacimiento';

  @override
  String get ageGateHint => 'AAAA';

  @override
  String get ageGateInvalid => 'Ingresa un año válido.';

  @override
  String get btnContinue => 'Continuar';

  @override
  String get btnPlayNow => 'Jugar';

  @override
  String get childModeNotice =>
      'Modo infantil seguro activo. No se recopilan datos personales ni cuentas.';

  @override
  String get parentalGateTitle => 'Verificación de adultos';

  @override
  String parentalGateBody(int a, int b) {
    return 'Pídele a un adulto que responda: $a × $b = ?';
  }

  @override
  String get parentalGateError => 'Respuesta incorrecta. Intenta de nuevo.';
}
