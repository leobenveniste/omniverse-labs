import 'package:flutter/services.dart';

/// Cozy tactile feedback service for haptics and sound triggers.
/// Audio assets can be dropped in later without changing call sites.
class AudioHapticService {
  bool soundEnabled = true;
  bool hapticsEnabled = true;

  void tap() {
    if (hapticsEnabled) HapticFeedback.lightImpact();
    if (soundEnabled) SystemSound.play(SystemSoundType.click);
  }

  void pet() {
    if (hapticsEnabled) HapticFeedback.selectionClick();
  }

  void coin() {
    if (hapticsEnabled) HapticFeedback.mediumImpact();
  }

  void celebrate() {
    if (hapticsEnabled) HapticFeedback.heavyImpact();
  }

  void error() {
    if (hapticsEnabled) HapticFeedback.vibrate();
  }
}
