import 'dart:async';
import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import '../theme/app_theme.dart';

/// Botón central de Perfil con soporte dual:
/// - Tap rápido: abre la pestaña de Mi Credencial y Perfil.
/// - Mantener presionado 2.5s: llena un anillo rojo de progreso y dispara
///   [onHoldComplete] para enviar una alerta de ayuda urgente sin confirmación.
class ProfileHoldFAB extends StatefulWidget {
  final bool isSelected;
  final bool hasActiveAlert;
  final VoidCallback onTap;
  final VoidCallback onHoldComplete;
  final Duration holdDuration;
  final Duration holdThreshold;

  const ProfileHoldFAB({
    super.key,
    required this.isSelected,
    this.hasActiveAlert = false,
    required this.onTap,
    required this.onHoldComplete,
    this.holdDuration = const Duration(milliseconds: 2500),
    this.holdThreshold = const Duration(milliseconds: 220),
  });

  @override
  State<ProfileHoldFAB> createState() => _ProfileHoldFABState();
}

class _ProfileHoldFABState extends State<ProfileHoldFAB>
    with TickerProviderStateMixin {
  late final AnimationController _holdController;
  late final AnimationController _pressScaleController;
  Timer? _thresholdTimer;
  OverlayEntry? _sosOverlayEntry;
  bool _isHolding = false;
  bool _midpointHapticFired = false;
  bool _completedThisGesture = false;

  @override
  void initState() {
    super.initState();
    _holdController = AnimationController(
      vsync: this,
      duration: widget.holdDuration,
      reverseDuration: const Duration(milliseconds: 180),
    );
    _holdController.addListener(_onHoldProgress);
    _holdController.addStatusListener(_onHoldStatus);

    _pressScaleController = AnimationController(
      vsync: this,
      duration: const Duration(milliseconds: 120),
      reverseDuration: const Duration(milliseconds: 180),
    );
  }

  @override
  void dispose() {
    _thresholdTimer?.cancel();
    _removeSosOverlay();
    _holdController.removeListener(_onHoldProgress);
    _holdController.removeStatusListener(_onHoldStatus);
    _holdController.dispose();
    _pressScaleController.dispose();
    super.dispose();
  }

  void _showSosOverlay() {
    if (_sosOverlayEntry != null || !mounted) return;
    final overlay = Overlay.maybeOf(context, rootOverlay: true);
    if (overlay == null) return;

    final errorColor = Theme.of(context).colorScheme.error;

    _sosOverlayEntry = OverlayEntry(
      builder: (ctx) => IgnorePointer(
        child: Material(
          type: MaterialType.transparency,
          child: Center(
            child: AnimatedBuilder(
              animation: _holdController,
              builder: (context, _) {
                final progress = _holdController.value.clamp(0.0, 1.0);
                final totalMs = widget.holdDuration.inMilliseconds;
                final remainingSec =
                    ((1.0 - progress) * totalMs / 1000.0).clamp(0.0, 99.9);

                return Container(
                  margin: const EdgeInsets.symmetric(horizontal: 32),
                  padding: const EdgeInsets.all(24),
                  decoration: BoxDecoration(
                    color: const Color(0xFF0F172A).withValues(alpha: 0.92),
                    borderRadius: BorderRadius.circular(24),
                    border: Border.all(
                      color: errorColor.withValues(alpha: 0.65),
                      width: 1.5,
                    ),
                    boxShadow: [
                      BoxShadow(
                        color: Colors.black.withValues(alpha: 0.45),
                        blurRadius: 24,
                        offset: const Offset(0, 8),
                      ),
                    ],
                  ),
                  child: Column(
                    mainAxisSize: MainAxisSize.min,
                    children: [
                      SizedBox(
                        width: 96,
                        height: 96,
                        child: Stack(
                          alignment: Alignment.center,
                          children: [
                            SizedBox(
                              width: 96,
                              height: 96,
                              child: CircularProgressIndicator(
                                value: progress,
                                strokeWidth: 6,
                                strokeCap: StrokeCap.round,
                                backgroundColor:
                                    errorColor.withValues(alpha: 0.24),
                                valueColor:
                                    AlwaysStoppedAnimation<Color>(errorColor),
                              ),
                            ),
                            Container(
                              width: 64,
                              height: 64,
                              decoration: BoxDecoration(
                                color: errorColor.withValues(alpha: 0.18),
                                shape: BoxShape.circle,
                              ),
                              child: Icon(
                                Icons.sos_rounded,
                                size: 36,
                                color: errorColor,
                              ),
                            ),
                          ],
                        ),
                      ),
                      const SizedBox(height: 16),
                      const Text(
                        'Enviando alerta SOS...',
                        style: TextStyle(
                          color: Colors.white,
                          fontSize: 16,
                          fontWeight: FontWeight.w800,
                        ),
                        textAlign: TextAlign.center,
                      ),
                      const SizedBox(height: 8),
                      Text(
                        'Mantené presionado (${remainingSec.toStringAsFixed(1)}s) • Soltá para cancelar',
                        style: const TextStyle(
                          color: Colors.white70,
                          fontSize: 12,
                          fontWeight: FontWeight.w500,
                        ),
                        textAlign: TextAlign.center,
                      ),
                    ],
                  ),
                );
              },
            ),
          ),
        ),
      ),
    );

    overlay.insert(_sosOverlayEntry!);
  }

  void _removeSosOverlay() {
    _sosOverlayEntry?.remove();
    _sosOverlayEntry = null;
  }

  void _onHoldProgress() {
    if (_isHolding && !_midpointHapticFired && _holdController.value >= 0.5) {
      _midpointHapticFired = true;
      HapticFeedback.selectionClick();
    }
  }

  void _onHoldStatus(AnimationStatus status) {
    if (status == AnimationStatus.completed && _isHolding) {
      _completedThisGesture = true;
      _isHolding = false;
      _removeSosOverlay();
      HapticFeedback.heavyImpact();
      _pressScaleController.reverse();
      _holdController.reset();
      widget.onHoldComplete();
    }
  }

  void _handlePointerDown(PointerDownEvent event) {
    _completedThisGesture = false;
    _midpointHapticFired = false;
    _pressScaleController.forward();

    _thresholdTimer?.cancel();
    _thresholdTimer = Timer(widget.holdThreshold, () {
      if (!mounted) return;
      setState(() => _isHolding = true);
      _showSosOverlay();
      HapticFeedback.mediumImpact();
      _holdController.forward(from: 0.0);
    });
  }

  void _handlePointerUp(PointerUpEvent event) {
    _thresholdTimer?.cancel();
    _pressScaleController.reverse();
    _removeSosOverlay();

    if (_completedThisGesture) {
      _completedThisGesture = false;
      return;
    }

    if (_isHolding) {
      setState(() => _isHolding = false);
      _holdController.reverse();
    } else {
      HapticFeedback.mediumImpact();
      widget.onTap();
    }
  }

  void _handlePointerCancel(PointerCancelEvent event) {
    _thresholdTimer?.cancel();
    _pressScaleController.reverse();
    _removeSosOverlay();
    if (_isHolding) {
      setState(() => _isHolding = false);
      _holdController.reverse();
    }
  }

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);
    final errorColor = theme.colorScheme.error;

    return Semantics(
      button: true,
      label:
          'Mi Credencial y Perfil. Mantener presionado 2.5 segundos para pedir ayuda urgente.',
      child: Tooltip(
        message: 'Mi Credencial y Perfil',
        child: Listener(
          behavior: HitTestBehavior.opaque,
          onPointerDown: _handlePointerDown,
          onPointerUp: _handlePointerUp,
          onPointerCancel: _handlePointerCancel,
          child: SizedBox(
            width: 64,
            height: 64,
            child: Stack(
              alignment: Alignment.center,
              children: [
                // Anillo de progreso rojo alrededor del FAB durante el hold
                AnimatedBuilder(
                  animation: _holdController,
                  builder: (context, child) {
                    final progress = _holdController.value;
                    if (progress <= 0.01 && !widget.hasActiveAlert) {
                      return const SizedBox.shrink();
                    }
                    return SizedBox(
                      width: 64,
                      height: 64,
                      child: CircularProgressIndicator(
                        value: progress > 0.01 ? progress : 1.0,
                        strokeWidth: 4,
                        strokeCap: StrokeCap.round,
                        backgroundColor:
                            errorColor.withValues(alpha: 0.2),
                        valueColor: AlwaysStoppedAnimation<Color>(errorColor),
                      ),
                    );
                  },
                ),
                AnimatedBuilder(
                  animation: _pressScaleController,
                  builder: (context, child) {
                    final scale = 1.0 - (_pressScaleController.value * 0.08);
                    return Transform.scale(scale: scale, child: child);
                  },
                  child: AnimatedContainer(
                    duration: const Duration(milliseconds: 160),
                    width: 56,
                    height: 56,
                    decoration: BoxDecoration(
                      shape: BoxShape.circle,
                      gradient: LinearGradient(
                        begin: Alignment.topLeft,
                        end: Alignment.bottomRight,
                        colors: _isHolding
                            ? [errorColor, const Color(0xFFDC2626)]
                            : [theme.colorScheme.primary, AppTheme.cyanAccent],
                      ),
                      boxShadow: [
                        BoxShadow(
                          color: (_isHolding
                                  ? errorColor
                                  : theme.colorScheme.primary)
                              .withValues(alpha: 0.42),
                          blurRadius: _isHolding ? 16 : 12,
                          offset: const Offset(0, 4),
                        ),
                      ],
                    ),
                    child: Center(
                      child: AnimatedSwitcher(
                        duration: const Duration(milliseconds: 160),
                        child: Icon(
                          _isHolding
                              ? Icons.sos_rounded
                              : (widget.isSelected
                                  ? Icons.badge_rounded
                                  : Icons.badge_outlined),
                          key: ValueKey('${_isHolding}_${widget.isSelected}'),
                          color: _isHolding
                              ? Colors.white
                              : const Color(0xFF121212),
                          size: 26,
                        ),
                      ),
                    ),
                  ),
                ),
              ],
            ),
          ),
        ),
      ),
    );
  }
}
