import 'dart:async';

import 'package:flutter/material.dart';

import '../../controllers/nubo_store.dart';
import '../../core/l10n/app_localizations.dart';
import '../../core/theme/nubo_theme.dart';
import '../../models/food_item.dart';
import '../../models/pet_state.dart';
import '../../rig/nubo_rig.dart';
import '../../rig/particle_system.dart';
import '../../widgets/cozy_ui.dart';
import '../../widgets/hud_widgets.dart';
import '../achievements/achievements_sheet.dart';
import '../arcade/arcade_drawer.dart';
import '../capsule/capsule_screen.dart';
import '../quests/daily_quests_sheet.dart';
import '../settings/settings_sheet.dart';
import '../shop/shop_screen.dart';
import '../wardrobe/wardrobe_sheet.dart';

class HomeShell extends StatefulWidget {
  const HomeShell({super.key, required this.store});

  final NuboStore store;

  @override
  State<HomeShell> createState() => _HomeShellState();
}

class _HomeShellState extends State<HomeShell> {
  final PageController _pageController = PageController();
  final GlobalKey<NuboRigState> _livingRigKey = GlobalKey<NuboRigState>();
  final GlobalKey<NuboRigState> _kitchenRigKey = GlobalKey<NuboRigState>();
  final GlobalKey<NuboRigState> _bathRigKey = GlobalKey<NuboRigState>();
  final GlobalKey<NuboRigState> _bedRigKey = GlobalKey<NuboRigState>();

  int _roomIndex = 0;
  bool _isEating = false;
  double _scrubProgress = 0;
  Timer? _eatTimer;

  void _goToRoom(int idx) {
    widget.store.feedback.tap();
    setState(() => _roomIndex = idx);
    _pageController.animateToPage(
      idx,
      duration: const Duration(milliseconds: 340),
      curve: Curves.easeOutCubic,
    );
  }

  void _triggerEating(FoodItem food) {
    final ok = widget.store.feedNubo(food);
    if (!ok) {
      final l10n = AppLocalizations.of(context);
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(content: Text(l10n.notEnoughCurrency(l10n.tabCoins))),
      );
      return;
    }
    _eatTimer?.cancel();
    setState(() => _isEating = true);
    _kitchenRigKey.currentState
        ?.triggerBounce(kind: ParticleKind.heart, count: 8);
    _eatTimer = Timer(const Duration(milliseconds: 1150), () {
      if (mounted) setState(() => _isEating = false);
    });
  }

  String _roomAsset(int idx, bool isNight) {
    switch (idx) {
      case 0:
        return 'assets/rooms/room_living.png';
      case 1:
        return 'assets/rooms/room_kitchen.png';
      case 2:
        return 'assets/rooms/room_bath.png';
      case 3:
      default:
        return isNight
            ? 'assets/rooms/room_bedroom_night.png'
            : 'assets/rooms/room_bedroom_day.png';
    }
  }

  @override
  void dispose() {
    _eatTimer?.cancel();
    _pageController.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final l10n = AppLocalizations.of(context);
    final store = widget.store;

    return AnimatedBuilder(
      animation: store,
      builder: (context, _) {
        final isNight = _roomIndex == 3 && store.pet.isSleeping;
        final accent = NuboColors.roomAccent(_roomIndex, isNight: isNight);
        final accentDark =
            NuboColors.roomAccentDark(_roomIndex, isNight: isNight);

        final lvlUp = store.lastLevelUp;
        if (lvlUp != null) {
          WidgetsBinding.instance.addPostFrameCallback((_) {
            if (!mounted) return;
            ScaffoldMessenger.of(context).showSnackBar(
              SnackBar(
                content: Text('🎉 ${l10n.levelUpTitle(lvlUp)}'),
                backgroundColor: NuboColors.berryGemDark,
              ),
            );
            store.clearLevelUp();
          });
        }

        final unlockedAch = store.lastUnlockedAchievement;
        if (unlockedAch != null) {
          WidgetsBinding.instance.addPostFrameCallback((_) {
            if (!mounted) return;
            ScaffoldMessenger.of(context).showSnackBar(
              SnackBar(
                content: Text('🏆 Achievement unlocked: $unlockedAch'),
                backgroundColor: NuboColors.honeyDark,
              ),
            );
            store.clearAchievementBanner();
          });
        }

        final hasQuestBadge = store.canClaimDailyStreak ||
            store.quests.any((q) => q.isCompleted && !q.claimed);

        return Scaffold(
          body: Stack(
            children: [
              // 4 Full-Bleed, Edge-to-Edge, Distinct-Palette 3D Rooms
              PageView(
                controller: _pageController,
                onPageChanged: (i) => setState(() => _roomIndex = i),
                children: [
                  _buildRoomFrame(
                    index: 0,
                    isNight: false,
                    child: _buildLivingRoom(l10n),
                  ),
                  _buildRoomFrame(
                    index: 1,
                    isNight: false,
                    child: _buildKitchenRoom(l10n),
                  ),
                  _buildRoomFrame(
                    index: 2,
                    isNight: false,
                    child: _buildBathRoom(l10n),
                  ),
                  _buildRoomFrame(
                    index: 3,
                    isNight: store.pet.isSleeping,
                    child: _buildBedroom(l10n),
                  ),
                ],
              ),

              // Top Plush Cozy HUD (Level, Coins, Gems, Need Meters)
              SafeArea(
                child: Padding(
                  padding: const EdgeInsets.fromLTRB(
                    NuboSpacing.s16,
                    NuboSpacing.s12,
                    NuboSpacing.s16,
                    0,
                  ),
                  child: Column(
                    mainAxisSize: MainAxisSize.min,
                    children: [
                      Row(
                        children: [
                          Container(
                            padding: const EdgeInsets.symmetric(
                              horizontal: NuboSpacing.s12,
                              vertical: NuboSpacing.s8,
                            ),
                            decoration: BoxDecoration(
                              gradient: LinearGradient(
                                begin: Alignment.topCenter,
                                end: Alignment.bottomCenter,
                                colors: [
                                  Color.lerp(accent, Colors.white, 0.25)!,
                                  accent,
                                ],
                              ),
                              borderRadius: NuboRadius.pill,
                              border: Border.all(
                                color: Colors.white.withValues(alpha: 0.7),
                                width: 1.5,
                              ),
                              boxShadow: [
                                BoxShadow(
                                  color: accentDark,
                                  offset: const Offset(0, 3),
                                  blurRadius: 0,
                                ),
                              ],
                            ),
                            child: Row(
                              mainAxisSize: MainAxisSize.min,
                              children: [
                                Icon(
                                  store.isVip
                                      ? Icons.workspace_premium_rounded
                                      : Icons.star_rounded,
                                  size: 16,
                                  color: isNight
                                      ? NuboColors.inkDark
                                      : Colors.white,
                                ),
                                const SizedBox(width: NuboSpacing.s4),
                                Text(
                                  l10n.levelBadge(store.pet.level),
                                  style: TextStyle(
                                    fontFamily: 'Fredoka',
                                    fontSize: 13,
                                    fontWeight: FontWeight.w600,
                                    color: isNight
                                        ? NuboColors.inkDark
                                        : Colors.white,
                                  ),
                                ),
                              ],
                            ),
                          ),
                          const Spacer(),
                          CurrencyPill(
                            amount: store.coins,
                            color: NuboColors.goldCoin,
                            dark: isNight,
                            onTap: () => Navigator.push(
                              context,
                              MaterialPageRoute(
                                builder: (_) => ShopScreen(store: store),
                              ),
                            ),
                          ),
                          const SizedBox(width: NuboSpacing.s8),
                          CurrencyPill(
                            amount: store.gems,
                            color: NuboColors.berryGem,
                            isGem: true,
                            dark: isNight,
                            onTap: () => Navigator.push(
                              context,
                              MaterialPageRoute(
                                builder: (_) => ShopScreen(store: store),
                              ),
                            ),
                          ),
                        ],
                      ),
                      const SizedBox(height: NuboSpacing.s12),
                      Row(
                        mainAxisAlignment: MainAxisAlignment.spaceBetween,
                        children: [
                          StatPill(
                            icon: Icons.restaurant_rounded,
                            label: l10n.statHunger,
                            value: store.pet.hunger,
                            dark: isNight,
                          ),
                          StatPill(
                            icon: Icons.bubble_chart_rounded,
                            label: l10n.statHygiene,
                            value: store.pet.hygiene,
                            dark: isNight,
                          ),
                          StatPill(
                            icon: Icons.bedtime_rounded,
                            label: l10n.statEnergy,
                            value: store.pet.energy,
                            dark: isNight,
                          ),
                          StatPill(
                            icon: Icons.favorite_rounded,
                            label: l10n.statHappiness,
                            value: store.pet.happiness,
                            dark: isNight,
                          ),
                        ],
                      ),
                    ],
                  ),
                ),
              ),

              // Side Quick Action Bubble Medallions
              Positioned(
                right: NuboSpacing.s16,
                top: MediaQuery.of(context).padding.top + 128,
                child: Column(
                  children: [
                    QuickActionChip(
                      icon: Icons.checkroom_rounded,
                      label: l10n.wardrobeTitle,
                      accent: NuboColors.berryGem,
                      dark: isNight,
                      onTap: () => showModalBottomSheet<void>(
                        context: context,
                        isScrollControlled: true,
                        backgroundColor: Colors.transparent,
                        builder: (_) => WardrobeSheet(store: store),
                      ),
                    ),
                    const SizedBox(height: NuboSpacing.s8),
                    QuickActionChip(
                      icon: Icons.storefront_rounded,
                      label: l10n.shopTitle,
                      accent: NuboColors.honeyDark,
                      dark: isNight,
                      onTap: () => Navigator.push(
                        context,
                        MaterialPageRoute(
                          builder: (_) => ShopScreen(store: store),
                        ),
                      ),
                    ),
                    const SizedBox(height: NuboSpacing.s8),
                    QuickActionChip(
                      icon: Icons.auto_awesome_rounded,
                      label: l10n.capsuleTitle,
                      accent: NuboColors.skyDark,
                      dark: isNight,
                      onTap: () => Navigator.push(
                        context,
                        MaterialPageRoute(
                          builder: (_) => CapsuleScreen(store: store),
                        ),
                      ),
                    ),
                    const SizedBox(height: NuboSpacing.s8),
                    QuickActionChip(
                      icon: Icons.card_giftcard_rounded,
                      label: l10n.questsTitle,
                      accent: NuboColors.coralAlert,
                      badge: hasQuestBadge,
                      dark: isNight,
                      onTap: () => showModalBottomSheet<void>(
                        context: context,
                        isScrollControlled: true,
                        backgroundColor: Colors.transparent,
                        builder: (_) => DailyQuestsSheet(store: store),
                      ),
                    ),
                    const SizedBox(height: NuboSpacing.s8),
                    QuickActionChip(
                      icon: Icons.emoji_events_rounded,
                      label: store.localeCode == 'es' ? 'Logros' : 'Trophies',
                      accent: NuboColors.goldDark,
                      dark: isNight,
                      onTap: () => showModalBottomSheet<void>(
                        context: context,
                        isScrollControlled: true,
                        backgroundColor: Colors.transparent,
                        builder: (_) => AchievementsSheet(store: store),
                      ),
                    ),
                    const SizedBox(height: NuboSpacing.s8),
                    QuickActionChip(
                      icon: Icons.settings_rounded,
                      label: l10n.settingsTitle,
                      accent: NuboColors.inkMuted,
                      dark: isNight,
                      onTap: () => showModalBottomSheet<void>(
                        context: context,
                        backgroundColor: Colors.transparent,
                        builder: (_) => SettingsSheet(store: store),
                      ),
                    ),
                  ],
                ),
              ),

              // Sculpted Plush Cloud Bottom Room Dock + Arcade Button
              Align(
                alignment: Alignment.bottomCenter,
                child: SafeArea(
                  minimum: const EdgeInsets.only(bottom: NuboSpacing.s16),
                  child: Container(
                    padding: const EdgeInsets.symmetric(
                      horizontal: NuboSpacing.s8,
                      vertical: NuboSpacing.s8,
                    ),
                    margin: const EdgeInsets.symmetric(
                      horizontal: NuboSpacing.s16,
                    ),
                    decoration: BoxDecoration(
                      color: (isNight ? NuboColors.nightSurface : Colors.white)
                          .withValues(alpha: 0.96),
                      borderRadius: NuboRadius.pill,
                      border: Border.all(
                        color: isNight ? NuboColors.nightBorder : Colors.white,
                        width: 2,
                      ),
                      boxShadow: [
                        BoxShadow(
                          color: isNight
                              ? const Color(0xFF101426)
                              : const Color(0xFFDDC8B6),
                          offset: const Offset(0, 4),
                          blurRadius: 0,
                        ),
                        BoxShadow(
                          color: Colors.black
                              .withValues(alpha: isNight ? 0.42 : 0.14),
                          blurRadius: 24,
                          offset: const Offset(0, 10),
                        ),
                      ],
                    ),
                    child: Row(
                      mainAxisAlignment: MainAxisAlignment.spaceEvenly,
                      children: [
                        _DockItem(
                          icon: Icons.chair_rounded,
                          label: l10n.roomLiving,
                          selected: _roomIndex == 0,
                          accentColor: NuboColors.roomLivingAccent,
                          darkColor: NuboColors.roomLivingDark,
                          dark: isNight,
                          onTap: () => _goToRoom(0),
                        ),
                        _DockItem(
                          icon: Icons.cookie_rounded,
                          label: l10n.roomKitchen,
                          selected: _roomIndex == 1,
                          accentColor: NuboColors.roomKitchenAccent,
                          darkColor: NuboColors.roomKitchenDark,
                          dark: isNight,
                          onTap: () => _goToRoom(1),
                        ),
                        _DockItem(
                          icon: Icons.bathtub_rounded,
                          label: l10n.roomBath,
                          selected: _roomIndex == 2,
                          accentColor: NuboColors.roomBathAccent,
                          darkColor: NuboColors.roomBathDark,
                          dark: isNight,
                          onTap: () => _goToRoom(2),
                        ),
                        _DockItem(
                          icon: Icons.bed_rounded,
                          label: l10n.roomBedroom,
                          selected: _roomIndex == 3,
                          accentColor: isNight
                              ? NuboColors.roomBedNightAccent
                              : NuboColors.roomBedDayAccent,
                          darkColor: isNight
                              ? NuboColors.roomBedNightDark
                              : NuboColors.roomBedDayDark,
                          dark: isNight,
                          onTap: () => _goToRoom(3),
                        ),
                        _DockItem(
                          icon: Icons.sports_esports_rounded,
                          label: l10n.arcadeTitle,
                          selected: false,
                          isArcade: true,
                          accentColor: NuboColors.berryGem,
                          darkColor: NuboColors.berryGemDark,
                          dark: isNight,
                          onTap: () => showModalBottomSheet<void>(
                            context: context,
                            backgroundColor: Colors.transparent,
                            builder: (_) => ArcadeDrawer(store: store),
                          ),
                        ),
                      ],
                    ),
                  ),
                ),
              ),
            ],
          ),
        );
      },
    );
  }

  Widget _buildRoomFrame({
    required int index,
    required bool isNight,
    required Widget child,
  }) {
    final lighting = RoomLighting.forRoom(index, isNight: isNight);
    return Stack(
      fit: StackFit.expand,
      children: [
        Image.asset(
          _roomAsset(index, isNight),
          fit: BoxFit.cover,
          alignment: Alignment.center,
          errorBuilder: (_, _, _) => Container(
            decoration: BoxDecoration(
              gradient: LinearGradient(
                begin: Alignment.topCenter,
                end: Alignment.bottomCenter,
                colors: isNight
                    ? const [NuboColors.nightIndigo, Color(0xFF141729)]
                    : [lighting.ambientTint, NuboColors.creamBg],
              ),
            ),
          ),
        ),
        // Soft atmospheric edge vignette so HUD remains WCAG legible
        IgnorePointer(
          child: Container(
            decoration: BoxDecoration(
              gradient: LinearGradient(
                begin: Alignment.topCenter,
                end: Alignment.bottomCenter,
                stops: const [0.0, 0.24, 0.72, 1.0],
                colors: [
                  (isNight ? Colors.black : Colors.white)
                      .withValues(alpha: isNight ? 0.34 : 0.16),
                  Colors.transparent,
                  Colors.transparent,
                  (isNight ? Colors.black : lighting.shadowColor)
                      .withValues(alpha: isNight ? 0.42 : 0.18),
                ],
              ),
            ),
          ),
        ),
        child,
      ],
    );
  }

  Widget _buildLivingRoom(AppLocalizations l10n) {
    final store = widget.store;
    return Column(
      children: [
        const Spacer(flex: 6),
        NuboRig(
          key: _livingRigKey,
          mood: store.pet.mood,
          equipped: store.equipped,
          size: 276,
          lighting: RoomLighting.forRoom(0),
          onPet: store.petNubo,
        ),
        const SizedBox(height: NuboSpacing.s8),
        _HintPill(
          text: l10n.hintPetNubo,
          accent: NuboColors.roomLivingAccent,
        ),
        const Spacer(flex: 4),
      ],
    );
  }

  Widget _buildKitchenRoom(AppLocalizations l10n) {
    final store = widget.store;
    return Column(
      children: [
        const Spacer(flex: 6),
        DragTarget<FoodItem>(
          onAcceptWithDetails: (details) => _triggerEating(details.data),
          builder: (context, candidates, _) => AnimatedScale(
            scale: candidates.isNotEmpty ? 1.08 : 1.0,
            duration: const Duration(milliseconds: 160),
            child: NuboRig(
              key: _kitchenRigKey,
              mood: _isEating ? PetMood.eating : store.pet.mood,
              equipped: store.equipped,
              size: 256,
              lighting: RoomLighting.forRoom(1),
              isEatingOverride: _isEating,
              onPet: store.petNubo,
            ),
          ),
        ),
        const SizedBox(height: NuboSpacing.s8),
        _HintPill(
          text: l10n.hintDragFood,
          accent: NuboColors.roomKitchenAccent,
        ),
        const SizedBox(height: NuboSpacing.s12),
        SizedBox(
          height: 88,
          child: ListView.separated(
            scrollDirection: Axis.horizontal,
            padding: const EdgeInsets.symmetric(horizontal: NuboSpacing.s16),
            itemCount: FoodCatalog.items.length,
            separatorBuilder: (_, _) => const SizedBox(width: NuboSpacing.s8),
            itemBuilder: (context, idx) {
              final food = FoodCatalog.items[idx];
              final card = Container(
                width: 74,
                padding: const EdgeInsets.all(NuboSpacing.s8),
                decoration: BoxDecoration(
                  color: Colors.white.withValues(alpha: 0.96),
                  borderRadius: NuboRadius.md,
                  border: Border.all(
                    color: NuboColors.roomKitchenAccent.withValues(alpha: 0.35),
                    width: 1.5,
                  ),
                  boxShadow: [
                    BoxShadow(
                      color:
                          NuboColors.roomKitchenDark.withValues(alpha: 0.25),
                      offset: const Offset(0, 3),
                      blurRadius: 0,
                    ),
                  ],
                ),
                child: Column(
                  mainAxisAlignment: MainAxisAlignment.center,
                  children: [
                    Text(food.emoji, style: const TextStyle(fontSize: 28)),
                    const SizedBox(height: 2),
                    if (food.coinCost == 0)
                      const Text(
                        'FREE',
                        style: TextStyle(
                          fontFamily: 'Fredoka',
                          fontSize: 10,
                          fontWeight: FontWeight.w600,
                          color: NuboColors.roomKitchenDark,
                        ),
                      )
                    else
                      Row(
                        mainAxisSize: MainAxisSize.min,
                        children: [
                          const CozyCoinIcon(size: 11),
                          const SizedBox(width: 2),
                          Text(
                            '${food.coinCost}',
                            style: const TextStyle(
                              fontFamily: 'Fredoka',
                              fontSize: 11,
                              fontWeight: FontWeight.w600,
                              color: NuboColors.inkDark,
                            ),
                          ),
                        ],
                      ),
                  ],
                ),
              );
              return Draggable<FoodItem>(
                data: food,
                feedback: Material(
                  color: Colors.transparent,
                  child: Text(food.emoji, style: const TextStyle(fontSize: 52)),
                ),
                childWhenDragging: Opacity(opacity: 0.35, child: card),
                child: GestureDetector(
                  onTap: () => _triggerEating(food),
                  child: card,
                ),
              );
            },
          ),
        ),
        const Spacer(flex: 3),
      ],
    );
  }

  Widget _buildBathRoom(AppLocalizations l10n) {
    final store = widget.store;
    return Column(
      children: [
        const Spacer(flex: 6),
        GestureDetector(
          onPanUpdate: (d) {
            _bathRigKey.currentState?.spawnBubbleAt(d.localPosition);
            store.scrubCleanStep(1.2);
            _scrubProgress += 0.04;
            if (_scrubProgress >= 1.0) {
              _scrubProgress = 0;
              store.finishBathSparkle();
              _bathRigKey.currentState?.triggerBounce(
                kind: ParticleKind.sparkle,
                count: 12,
              );
            }
          },
          child: NuboRig(
            key: _bathRigKey,
            mood: store.pet.hygiene > 80 ? PetMood.happy : store.pet.mood,
            equipped: store.equipped,
            size: 276,
            lighting: RoomLighting.forRoom(2),
            onPet: () {
              _bathRigKey.currentState?.spawnBubbleAt(const Offset(138, 138));
              store.scrubCleanStep(4);
            },
          ),
        ),
        const SizedBox(height: NuboSpacing.s8),
        _HintPill(
          text: l10n.hintScrubBath,
          accent: NuboColors.roomBathAccent,
        ),
        const Spacer(flex: 4),
      ],
    );
  }

  Widget _buildBedroom(AppLocalizations l10n) {
    final store = widget.store;
    final sleeping = store.pet.isSleeping;
    final accent =
        sleeping ? NuboColors.roomBedNightAccent : NuboColors.roomBedDayAccent;
    final accentDark =
        sleeping ? NuboColors.roomBedNightDark : NuboColors.roomBedDayDark;

    return Column(
      children: [
        const Spacer(flex: 5),
        // Plush hanging moon/sun lamp switch
        Tooltip(
          message: l10n.hintTapLamp,
          child: GestureDetector(
            onTap: store.toggleSleep,
            child: Container(
              width: 60,
              height: 60,
              decoration: BoxDecoration(
                shape: BoxShape.circle,
                color: sleeping ? NuboColors.nightSurface : Colors.white,
                border: Border.all(
                  color: accent,
                  width: 2.5,
                ),
                boxShadow: [
                  BoxShadow(
                    color: accent.withValues(alpha: sleeping ? 0.55 : 0.35),
                    blurRadius: 20,
                    spreadRadius: 2,
                  ),
                  BoxShadow(
                    color: accentDark,
                    offset: const Offset(0, 3),
                    blurRadius: 0,
                  ),
                ],
              ),
              child: Icon(
                sleeping ? Icons.nights_stay_rounded : Icons.wb_sunny_rounded,
                size: 32,
                color: sleeping
                    ? const Color(0xFFFFE599)
                    : NuboColors.honeyPrimary,
              ),
            ),
          ),
        ),
        const SizedBox(height: NuboSpacing.s8),
        NuboRig(
          key: _bedRigKey,
          mood: sleeping ? PetMood.sleepy : store.pet.mood,
          equipped: store.equipped,
          size: 268,
          isNight: sleeping,
          lighting: RoomLighting.forRoom(3, isNight: sleeping),
          onPet: store.toggleSleep,
        ),
        const SizedBox(height: NuboSpacing.s8),
        _HintPill(
          text: sleeping ? l10n.sleepZzz : l10n.hintTapLamp,
          dark: sleeping,
          accent: accent,
        ),
        if (store.pet.energy < 85 && !sleeping) ...[
          const SizedBox(height: NuboSpacing.s12),
          CozyButton(
            label: l10n.btnWatchAdNap,
            icon: Icons.play_circle_outline_rounded,
            color: NuboColors.berryGem,
            lipColor: NuboColors.berryGemDark,
            foregroundColor: Colors.white,
            onPressed: store.watchAdPowerNap,
          ),
        ],
        const Spacer(flex: 4),
      ],
    );
  }
}

class _HintPill extends StatelessWidget {
  const _HintPill({
    required this.text,
    this.dark = false,
    this.accent = NuboColors.honeyPrimary,
  });

  final String text;
  final bool dark;
  final Color accent;

  @override
  Widget build(BuildContext context) {
    return Container(
      padding: const EdgeInsets.symmetric(
        horizontal: NuboSpacing.s16,
        vertical: NuboSpacing.s8,
      ),
      decoration: BoxDecoration(
        color: (dark ? NuboColors.nightSurface : Colors.white)
            .withValues(alpha: dark ? 0.9 : 0.92),
        borderRadius: NuboRadius.pill,
        border: Border.all(
          color: accent.withValues(alpha: 0.45),
          width: 1.5,
        ),
        boxShadow: [
          BoxShadow(
            color: Colors.black.withValues(alpha: dark ? 0.35 : 0.08),
            blurRadius: 10,
            offset: const Offset(0, 4),
          ),
        ],
      ),
      child: Text(
        text,
        style: TextStyle(
          fontFamily: 'Fredoka',
          fontSize: 12,
          fontWeight: FontWeight.w600,
          color: dark ? NuboColors.inkLight : NuboColors.inkDark,
        ),
      ),
    );
  }
}

class _DockItem extends StatelessWidget {
  const _DockItem({
    required this.icon,
    required this.label,
    required this.selected,
    required this.onTap,
    required this.accentColor,
    required this.darkColor,
    this.isArcade = false,
    this.dark = false,
  });

  final IconData icon;
  final String label;
  final bool selected;
  final VoidCallback onTap;
  final Color accentColor;
  final Color darkColor;
  final bool isArcade;
  final bool dark;

  @override
  Widget build(BuildContext context) {
    final active = selected || isArcade;
    final fg = active
        ? (isArcade || !dark ? Colors.white : NuboColors.inkDark)
        : (dark ? NuboColors.inkLightMuted : NuboColors.inkMuted);

    return GestureDetector(
      onTap: onTap,
      child: AnimatedContainer(
        duration: const Duration(milliseconds: 220),
        curve: Curves.easeOutCubic,
        padding: EdgeInsets.symmetric(
          horizontal: active ? NuboSpacing.s12 : NuboSpacing.s8,
          vertical: NuboSpacing.s8,
        ),
        decoration: BoxDecoration(
          gradient: active
              ? LinearGradient(
                  begin: Alignment.topCenter,
                  end: Alignment.bottomCenter,
                  colors: [
                    Color.lerp(accentColor, Colors.white, 0.22)!,
                    accentColor,
                  ],
                )
              : null,
          borderRadius: NuboRadius.pill,
          border: active
              ? Border.all(
                  color: Colors.white.withValues(alpha: 0.55),
                  width: 1.5,
                )
              : null,
          boxShadow: active
              ? [
                  BoxShadow(
                    color: darkColor,
                    offset: const Offset(0, 3),
                    blurRadius: 0,
                  ),
                ]
              : null,
        ),
        child: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            Icon(icon, size: 22, color: fg),
            const SizedBox(height: 2),
            Text(
              label,
              style: TextStyle(
                fontFamily: 'Fredoka',
                fontSize: 10,
                fontWeight: FontWeight.w600,
                color: fg,
              ),
            ),
          ],
        ),
      ),
    );
  }
}
