import 'dart:async';

import 'package:flutter/material.dart';

import '../../controllers/nubo_store.dart';
import '../../core/l10n/app_localizations.dart';
import '../../core/theme/nubo_theme.dart';
import '../../models/food_item.dart';
import '../../models/pet_state.dart';
import '../../rig/nubo_rig.dart';
import '../../rig/particle_system.dart';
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
        ?.triggerBounce(kind: ParticleKind.heart, count: 7);
    _eatTimer = Timer(const Duration(milliseconds: 1100), () {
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
              // 4 Pixar-style 3D Diorama Rooms in PageView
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

              // Top Cozy HUD (Level, Coins, Gems, Settings)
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
                              color: (isNight
                                      ? NuboColors.nightSurface
                                      : Colors.white)
                                  .withValues(alpha: 0.9),
                              borderRadius: NuboRadius.pill,
                            ),
                            child: Row(
                              mainAxisSize: MainAxisSize.min,
                              children: [
                                if (store.isVip)
                                  const Text('👑 ', style: TextStyle(fontSize: 12)),
                                Text(
                                  l10n.levelBadge(store.pet.level),
                                  style: TextStyle(
                                    fontSize: 13,
                                    fontWeight: FontWeight.w700,
                                    color: isNight
                                        ? NuboColors.inkLight
                                        : NuboColors.inkDark,
                                  ),
                                ),
                              ],
                            ),
                          ),
                          const Spacer(),
                          CurrencyPill(
                            emoji: '🪙',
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
                            emoji: '💎',
                            amount: store.gems,
                            color: NuboColors.berryGem,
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
                      // 4 Radial / Bar Need Pills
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

              // Side Quick Actions (Right side floating chips)
              Positioned(
                right: NuboSpacing.s16,
                top: MediaQuery.of(context).padding.top + 128,
                child: Column(
                  children: [
                    QuickActionChip(
                      icon: Icons.checkroom_rounded,
                      label: l10n.wardrobeTitle,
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

              // Bottom Floating Room Dock + Arcade Button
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
                          .withValues(alpha: 0.94),
                      borderRadius: NuboRadius.pill,
                      boxShadow: [
                        BoxShadow(
                          color: Colors.black.withValues(alpha: 0.12),
                          blurRadius: 20,
                          offset: const Offset(0, 8),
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
                          dark: isNight,
                          onTap: () => _goToRoom(0),
                        ),
                        _DockItem(
                          icon: Icons.cookie_rounded,
                          label: l10n.roomKitchen,
                          selected: _roomIndex == 1,
                          dark: isNight,
                          onTap: () => _goToRoom(1),
                        ),
                        _DockItem(
                          icon: Icons.bathtub_rounded,
                          label: l10n.roomBath,
                          selected: _roomIndex == 2,
                          dark: isNight,
                          onTap: () => _goToRoom(2),
                        ),
                        _DockItem(
                          icon: Icons.bed_rounded,
                          label: l10n.roomBedroom,
                          selected: _roomIndex == 3,
                          dark: isNight,
                          onTap: () => _goToRoom(3),
                        ),
                        _DockItem(
                          icon: Icons.sports_esports_rounded,
                          label: l10n.arcadeTitle,
                          selected: false,
                          accent: true,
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
    return Stack(
      fit: StackFit.expand,
      children: [
        Image.asset(
          _roomAsset(index, isNight),
          fit: BoxFit.cover,
          errorBuilder: (_, _, _) => Container(
            decoration: BoxDecoration(
              gradient: LinearGradient(
                begin: Alignment.topCenter,
                end: Alignment.bottomCenter,
                colors: isNight
                    ? const [NuboColors.nightIndigo, Color(0xFF141729)]
                    : const [NuboColors.creamBg, NuboColors.apricotBg],
              ),
            ),
          ),
        ),
        // Soft atmospheric vignette so HUD stays crisp & WCAG readable
        Container(
          decoration: BoxDecoration(
            gradient: LinearGradient(
              begin: Alignment.topCenter,
              end: Alignment.bottomCenter,
              colors: [
                (isNight ? Colors.black : Colors.white)
                    .withValues(alpha: isNight ? 0.28 : 0.14),
                Colors.transparent,
                Colors.transparent,
                (isNight ? Colors.black : const Color(0xFF4A3B32))
                    .withValues(alpha: isNight ? 0.35 : 0.12),
              ],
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
        const Spacer(flex: 5),
        NuboRig(
          key: _livingRigKey,
          mood: store.pet.mood,
          equipped: store.equipped,
          size: 270,
          onPet: store.petNubo,
        ),
        const SizedBox(height: NuboSpacing.s8),
        _HintPill(text: l10n.hintPetNubo),
        const Spacer(flex: 4),
      ],
    );
  }

  Widget _buildKitchenRoom(AppLocalizations l10n) {
    final store = widget.store;
    return Column(
      children: [
        const Spacer(flex: 5),
        DragTarget<FoodItem>(
          onAcceptWithDetails: (details) => _triggerEating(details.data),
          builder: (context, candidates, _) => AnimatedScale(
            scale: candidates.isNotEmpty ? 1.08 : 1.0,
            duration: const Duration(milliseconds: 160),
            child: NuboRig(
              key: _kitchenRigKey,
              mood: _isEating ? PetMood.eating : store.pet.mood,
              equipped: store.equipped,
              size: 250,
              isEatingOverride: _isEating,
              onPet: store.petNubo,
            ),
          ),
        ),
        const SizedBox(height: NuboSpacing.s8),
        _HintPill(text: l10n.hintDragFood),
        const SizedBox(height: NuboSpacing.s12),
        SizedBox(
          height: 86,
          child: ListView.separated(
            scrollDirection: Axis.horizontal,
            padding: const EdgeInsets.symmetric(horizontal: NuboSpacing.s16),
            itemCount: FoodCatalog.items.length,
            separatorBuilder: (_, _) => const SizedBox(width: NuboSpacing.s8),
            itemBuilder: (context, idx) {
              final food = FoodCatalog.items[idx];
              final card = Container(
                width: 72,
                padding: const EdgeInsets.all(NuboSpacing.s8),
                decoration: BoxDecoration(
                  color: Colors.white.withValues(alpha: 0.94),
                  borderRadius: NuboRadius.md,
                  boxShadow: const [
                    BoxShadow(
                      color: Colors.black12,
                      blurRadius: 8,
                      offset: Offset(0, 4),
                    ),
                  ],
                ),
                child: Column(
                  mainAxisAlignment: MainAxisAlignment.center,
                  children: [
                    Text(food.emoji, style: const TextStyle(fontSize: 28)),
                    Text(
                      food.coinCost == 0 ? 'FREE' : '🪙${food.coinCost}',
                      style: const TextStyle(
                        fontSize: 10,
                        fontWeight: FontWeight.w700,
                      ),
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
        const Spacer(flex: 5),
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
                count: 10,
              );
            }
          },
          child: NuboRig(
            key: _bathRigKey,
            mood: store.pet.hygiene > 80 ? PetMood.happy : store.pet.mood,
            equipped: store.equipped,
            size: 270,
            onPet: () {
              _bathRigKey.currentState?.spawnBubbleAt(const Offset(135, 135));
              store.scrubCleanStep(4);
            },
          ),
        ),
        const SizedBox(height: NuboSpacing.s8),
        _HintPill(text: l10n.hintScrubBath),
        const Spacer(flex: 4),
      ],
    );
  }

  Widget _buildBedroom(AppLocalizations l10n) {
    final store = widget.store;
    final sleeping = store.pet.isSleeping;
    return Column(
      children: [
        const Spacer(flex: 4),
        // Hanging crescent moon lamp switch
        IconButton(
          iconSize: 48,
          tooltip: l10n.hintTapLamp,
          onPressed: store.toggleSleep,
          icon: Icon(
            sleeping ? Icons.nights_stay_rounded : Icons.wb_sunny_rounded,
            color: sleeping ? const Color(0xFFFFE599) : NuboColors.honeyPrimary,
          ),
        ),
        NuboRig(
          key: _bedRigKey,
          mood: sleeping ? PetMood.sleepy : store.pet.mood,
          equipped: store.equipped,
          size: 260,
          isNight: sleeping,
          onPet: store.toggleSleep,
        ),
        const SizedBox(height: NuboSpacing.s8),
        _HintPill(
          text: sleeping ? l10n.sleepZzz : l10n.hintTapLamp,
          dark: sleeping,
        ),
        if (store.pet.energy < 85 && !sleeping) ...[
          const SizedBox(height: NuboSpacing.s12),
          ElevatedButton.icon(
            style: ElevatedButton.styleFrom(
              backgroundColor: NuboColors.berryGem,
              foregroundColor: Colors.white,
            ),
            onPressed: store.watchAdPowerNap,
            icon: const Icon(Icons.play_circle_outline_rounded),
            label: Text(l10n.btnWatchAdNap),
          ),
        ],
        const Spacer(flex: 4),
      ],
    );
  }
}

class _HintPill extends StatelessWidget {
  const _HintPill({required this.text, this.dark = false});

  final String text;
  final bool dark;

  @override
  Widget build(BuildContext context) {
    return Container(
      padding: const EdgeInsets.symmetric(
        horizontal: NuboSpacing.s16,
        vertical: NuboSpacing.s8,
      ),
      decoration: BoxDecoration(
        color: (dark ? NuboColors.nightSurface : Colors.white)
            .withValues(alpha: 0.85),
        borderRadius: NuboRadius.pill,
      ),
      child: Text(
        text,
        style: TextStyle(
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
    this.accent = false,
    this.dark = false,
  });

  final IconData icon;
  final String label;
  final bool selected;
  final VoidCallback onTap;
  final bool accent;
  final bool dark;

  @override
  Widget build(BuildContext context) {
    final color = accent
        ? NuboColors.berryGem
        : selected
            ? NuboColors.honeyDark
            : (dark ? NuboColors.inkLightMuted : NuboColors.inkMuted);
    return InkWell(
      onTap: onTap,
      borderRadius: NuboRadius.pill,
      child: AnimatedContainer(
        duration: const Duration(milliseconds: 200),
        padding: const EdgeInsets.symmetric(
          horizontal: NuboSpacing.s12,
          vertical: NuboSpacing.s8,
        ),
        decoration: BoxDecoration(
          color: selected
              ? NuboColors.honeyPrimary.withValues(alpha: 0.22)
              : accent
                  ? NuboColors.berryGem.withValues(alpha: 0.14)
                  : Colors.transparent,
          borderRadius: NuboRadius.pill,
        ),
        child: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            Icon(icon, size: 22, color: color),
            Text(
              label,
              style: TextStyle(
                fontSize: 10,
                fontWeight: FontWeight.w700,
                color: color,
              ),
            ),
          ],
        ),
      ),
    );
  }
}
