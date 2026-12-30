/// Core Nubo pet state synced to Firestore with deterministic offline decay.
class PetState {
  const PetState({
    required this.name,
    required this.level,
    required this.xp,
    required this.hunger,
    required this.hygiene,
    required this.energy,
    required this.happiness,
    required this.isSleeping,
    required this.lastUpdatedAt,
  });

  final String name;
  final int level;
  final int xp;
  final double hunger; // 0..100
  final double hygiene; // 0..100
  final double energy; // 0..100
  final double happiness; // 0..100
  final bool isSleeping;
  final DateTime lastUpdatedAt;

  /// XP required to advance from [level] to [level + 1].
  static int xpForLevel(int level) => 100 + (level - 1) * 65;

  int get xpNeeded => xpForLevel(level);
  double get xpProgress => (xp / xpNeeded).clamp(0.0, 1.0);
  double get averageMood => (hunger + hygiene + energy + happiness) / 4.0;

  PetMood get mood {
    if (isSleeping) return PetMood.sleepy;
    if (hunger < 30 || hygiene < 30) return PetMood.sad;
    if (energy < 25) return PetMood.sleepy;
    if (averageMood >= 78) return PetMood.happy;
    return PetMood.idle;
  }

  factory PetState.initial() => PetState(
        name: 'Nubo',
        level: 1,
        xp: 0,
        hunger: 82,
        hygiene: 88,
        energy: 90,
        happiness: 85,
        isSleeping: false,
        lastUpdatedAt: DateTime.now().toUtc(),
      );

  PetState copyWith({
    String? name,
    int? level,
    int? xp,
    double? hunger,
    double? hygiene,
    double? energy,
    double? happiness,
    bool? isSleeping,
    DateTime? lastUpdatedAt,
  }) {
    return PetState(
      name: name ?? this.name,
      level: level ?? this.level,
      xp: xp ?? this.xp,
      hunger: (hunger ?? this.hunger).clamp(0.0, 100.0),
      hygiene: (hygiene ?? this.hygiene).clamp(0.0, 100.0),
      energy: (energy ?? this.energy).clamp(0.0, 100.0),
      happiness: (happiness ?? this.happiness).clamp(0.0, 100.0),
      isSleeping: isSleeping ?? this.isSleeping,
      lastUpdatedAt: lastUpdatedAt ?? this.lastUpdatedAt,
    );
  }

  /// Apply deterministic elapsed-time decay/recovery (capped to 48 hours).
  PetState applyDecay(DateTime now) {
    final elapsedMinutes = now
        .toUtc()
        .difference(lastUpdatedAt.toUtc())
        .inSeconds
        .clamp(0, 48 * 3600) /
        60.0;
    if (elapsedMinutes < 0.25) return this;

    final nextHunger = hunger - elapsedMinutes * 0.14;
    final nextHygiene = hygiene - elapsedMinutes * 0.08;
    final nextHappiness = happiness - elapsedMinutes * 0.10;
    final nextEnergy = isSleeping
        ? energy + elapsedMinutes * 1.4
        : energy - elapsedMinutes * 0.09;
    final dreamXp = isSleeping ? (elapsedMinutes * 0.6).floor() : 0;

    return copyWith(
      hunger: nextHunger,
      hygiene: nextHygiene,
      happiness: nextHappiness,
      energy: nextEnergy,
      xp: xp + dreamXp,
      lastUpdatedAt: now.toUtc(),
    );
  }

  Map<String, dynamic> toMap() => {
        'name': name,
        'level': level,
        'xp': xp,
        'hunger': hunger,
        'hygiene': hygiene,
        'energy': energy,
        'happiness': happiness,
        'isSleeping': isSleeping,
        'lastUpdatedAt': lastUpdatedAt.toIso8601String(),
      };

  factory PetState.fromMap(Map<String, dynamic> map) {
    final rawDate = map['lastUpdatedAt'];
    DateTime parsed;
    if (rawDate is String) {
      parsed = DateTime.tryParse(rawDate)?.toUtc() ?? DateTime.now().toUtc();
    } else {
      parsed = DateTime.now().toUtc();
    }
    return PetState(
      name: (map['name'] as String?) ?? 'Nubo',
      level: (map['level'] as num?)?.toInt() ?? 1,
      xp: (map['xp'] as num?)?.toInt() ?? 0,
      hunger: ((map['hunger'] as num?)?.toDouble() ?? 80).clamp(0.0, 100.0),
      hygiene: ((map['hygiene'] as num?)?.toDouble() ?? 85).clamp(0.0, 100.0),
      energy: ((map['energy'] as num?)?.toDouble() ?? 85).clamp(0.0, 100.0),
      happiness:
          ((map['happiness'] as num?)?.toDouble() ?? 85).clamp(0.0, 100.0),
      isSleeping: (map['isSleeping'] as bool?) ?? false,
      lastUpdatedAt: parsed,
    );
  }
}

enum PetMood { idle, happy, eating, sleepy, sad }
