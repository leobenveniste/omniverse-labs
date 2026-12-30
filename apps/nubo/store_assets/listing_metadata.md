# Nubo — Google Play Store Listing Metadata

> Ready-to-paste copy and Play Console configuration for **Nubo** (`com.omniverselabs.nubo`).

---

## English (`en-US`)

- **App title** *(20 / 30 chars)*:
  `Nubo: Cozy Cloud Pet`
- **Short description** *(70 / 80 chars)*:
  `Care for your cozy 3D cloud pet across 4 rooms, mini-games & outfits!`
- **Full description**:

```text
Meet Nubo — your pure, cozy 3D cloud companion!

Step into a soothing pastel world built for quick daily smiles. Feed Nubo sweet treats, give bubbly spa baths, tuck your little cloud in for Dream XP, dress it up in adorable outfits, and chase high scores across three bite-sized arcade mini-games.

FOUR COZY ROOMS
• Living Room — Pet Nubo for sparkles, laughter, and instant joy.
• Kitchen — Drag tasty snacks and treats to keep hunger happy.
• Spa — Scrub Nubo clean to burst fluffy bubbles and earn rewards.
• Bedroom — Dim the lamp at night and watch Nubo drift into Dream XP.

THREE MINI-GAMES IN THE ARCADE
• Snack Drop — Catch sweet treats and dodge burnt toast.
• Sky Hop — Bounce up fluffy clouds to collect shiny Coins.
• Match Rush — Pop 3+ cozy tiles before the timer runs out.

OUTFITS, ROOMS & STARLIGHT CAPSULE
• Collect cute skins, hats, and cozy room themes in the Wardrobe.
• Spin the Starlight Capsule with Coins or Gems for surprise rewards.
• Transparent drop rates and duplicate Stardust conversion built right in.

DAILY GIFTS, QUESTS & CLOUD SYNC
• Complete simple daily quests and keep your streak glowing for bonus Gems.
• Sign in with Google to safely sync Nubo, outfits, and high scores in the cloud.
• Compete gently on leaderboards and unlock Google Play Games achievements.

Designed for calm, feel-good sessions anytime you need a soft break.
```

---

## Spanish — Latin America (`es-419`)

- **App title** *(21 / 30 chars)*:
  `Nubo: Tu Mascota Nube`
- **Short description** *(71 / 80 chars)*:
  `Cuida a tu nube 3D en 4 salas acogedoras, con minijuegos y atuendos.`
- **Full description**:

```text
Conoce a Nubo — ¡tu compañero nube 3D más tierno y acogedor!

Entra a un mundo pastel relajante pensado para sacarte una sonrisa cada día. Dale snacks deliciosos, prepárale baños llenos de espuma, acuéstalo para ganar XP de sueño, vístelo con atuendos adorables y supera tus récords en tres minijuegos arcade rápidos.

CUATRO SALAS ACOGEDORAS
• Salón — Acaricia a Nubo para llenar la pantalla de brillos y alegría.
• Cocina — Arrastra dulces y treats para mantenerlo bien alimentado.
• Spa — Frota a Nubo para hacer burbujas esponjosas y ganar recompensas.
• Dormitorio — Apaga la lámpara de noche y deja que Nubo descanse.

TRES MINIJUEGOS EN EL ARCADE
• Lluvia Dulce — Atrapa dulces y esquiva las tostadas quemadas.
• Salto Nuboso — Salta entre nubes esponjosas para juntar Monedas.
• Combo Cozy — Une 3 o más fichas antes de que se acabe el tiempo.

ATUENDOS, SALAS Y CÁPSULA ESTELAR
• Colecciona skins, sombreros y estilos de salas en el Vestidor.
• Gira la Cápsula Estelar con Monedas o Gemas para descubrir sorpresas.
• Incluye probabilidades visibles y conversión de repetidos a Polvo Estelar.

REGALOS DIARIOS, MISIONES Y NUBE
• Completa misiones diarias simples y mantén tu racha para ganar Gemas extra.
• Inicia sesión con Google para guardar a Nubo, sus atuendos y tus récords.
• Sube en los rankings y desbloquea logros con Google Play Games.

Hecho para momentos tranquilos y reconfortantes cada vez que necesites una pausa.
```

---

## Store Assets Inventory

| Asset | `en-US` Path | `es-419` Path | Spec |
| :--- | :--- | :--- | :--- |
| App Icon | `store_assets/play_store/icon_512x512.png` | *(shared)* | 512×512 PNG (opaque RGB) |
| Feature Graphic | `store_assets/play_store/feature_graphic_1024x500.png` (`.jpg`) | `store_assets/play_store/es/feature_graphic_1024x500.png` (`.jpg`) | 1024×500 PNG/JPG |
| Screenshot 1 | `store_assets/play_store/screenshot_01_welcome.png` | `store_assets/play_store/es/screenshot_01_welcome.png` | 1080×1920 PNG |
| Screenshot 2 | `store_assets/play_store/screenshot_02_kitchen.png` | `store_assets/play_store/es/screenshot_02_kitchen.png` | 1080×1920 PNG |
| Screenshot 3 | `store_assets/play_store/screenshot_03_spa.png` | `store_assets/play_store/es/screenshot_03_spa.png` | 1080×1920 PNG |
| Screenshot 4 | `store_assets/play_store/screenshot_04_bedroom.png` | `store_assets/play_store/es/screenshot_04_bedroom.png` | 1080×1920 PNG |
| Screenshot 5 | `store_assets/play_store/screenshot_05_arcade.png` | `store_assets/play_store/es/screenshot_05_arcade.png` | 1080×1920 PNG |

---

## Play Console Settings & Compliance Checklist

- **Package name**: `com.omniverselabs.nubo`
- **App or Game**: Game
- **Category**: Casual (alternate: Simulation)
- **Tags**: Virtual Pet, Cozy, Casual, Single player, Mini-games
- **Privacy Policy URL**: `https://leobenveniste.github.io/omniverse-labs/nubo-privacy.html` *(source: `docs/nubo-privacy.html`)*
- **Terms of Service URL**: `https://leobenveniste.github.io/omniverse-labs/nubo-terms.html` *(source: `docs/nubo-terms.html`)*
- **Content Rating (IARC)**: All Ages / Everyone (check in-app purchases & digital goods box).
- **Data Safety declarations** *(based on `pubspec.yaml` SDKs)*:
  - `google_sign_in` + `firebase_auth`: Email / Name / User ID / Profile photo URL — *App functionality & Account management* (encrypted in transit; deletion supported in Settings → Delete Account).
  - `cloud_firestore`: Game progress, inventory, and leaderboard scores — *App functionality*.
  - `in_app_purchase`: Purchase history — *App functionality*.
  - `games_services`: Google Play Games achievements & leaderboards.
