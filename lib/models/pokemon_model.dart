/// Model Class Resmi untuk Deserialisasi JSON PokéAPI v2 & Penyimpanan Lokal
class PokemonModel {
  final int id;
  final String name;
  final List<String> types;
  final double heightMeters;
  final double weightKg;
  final int baseExperience;
  final Map<String, int> baseStats;
  final List<String> abilities;
  final List<String> moves;
  final String spriteUrl;
  final String shinySpriteUrl;
  final String cryUrl;
  final String flavorText;
  final bool fromOfflineCache;

  const PokemonModel({
    required this.id,
    required this.name,
    required this.types,
    required this.heightMeters,
    required this.weightKg,
    required this.baseExperience,
    required this.baseStats,
    required this.abilities,
    required this.moves,
    required this.spriteUrl,
    required this.shinySpriteUrl,
    required this.cryUrl,
    this.flavorText = '',
    this.fromOfflineCache = false,
  });

  int get hp => baseStats['hp'] ?? 50;
  int get atk => baseStats['attack'] ?? 50;
  int get def => baseStats['defense'] ?? 50;
  int get spa => baseStats['special-attack'] ?? 50;
  int get spd => baseStats['special-defense'] ?? 50;
  int get spe => baseStats['speed'] ?? 50;
  int get bst => hp + atk + def + spa + spd + spe;

  /// Factory Constructor untuk Deserialisasi JSON langsung dari PokéAPI v2
  factory PokemonModel.fromJson(
    Map<String, dynamic> json, {
    String flavorText = '',
    bool fromOfflineCache = false,
  }) {
    final int id = json['id'] as int? ?? 1;
    final String rawName = (json['name'] ?? 'pokemon').toString();
    final String formattedName = rawName.isNotEmpty
        ? '${rawName[0].toUpperCase()}${rawName.substring(1)}'
        : 'Pokemon';

    final List<String> parsedTypes = (json['types'] as List<dynamic>? ?? [])
        .map((t) {
          if (t is String) return t;
          final typeName = t['type']['name'].toString();
          return '${typeName[0].toUpperCase()}${typeName.substring(1)}';
        })
        .toList();

    final Map<String, int> parsedStats = {};
    if (json['stats'] is List) {
      for (final sItem in (json['stats'] as List<dynamic>)) {
        final statName = sItem['stat']['name'].toString();
        final baseStat = sItem['base_stat'] as int? ?? 50;
        parsedStats[statName] = baseStat;
      }
    } else if (json['baseStats'] is Map) {
      (json['baseStats'] as Map).forEach((k, v) {
        parsedStats[k.toString()] = (v as num?)?.toInt() ?? 50;
      });
    }

    final List<String> parsedAbilities = (json['abilities'] as List<dynamic>? ?? [])
        .map((a) => a is String ? a : a['ability']['name'].toString())
        .toList();

    final List<String> parsedMoves = (json['moves'] as List<dynamic>? ?? [])
        .take(15)
        .map((m) => m is String ? m : m['move']['name'].toString())
        .toList();

    final double heightM = json['heightMeters'] != null
        ? (json['heightMeters'] as num).toDouble()
        : ((json['height'] as num? ?? 10) / 10.0);
    final double weightK = json['weightKg'] != null
        ? (json['weightKg'] as num).toDouble()
        : ((json['weight'] as num? ?? 100) / 10.0);

    return PokemonModel(
      id: id,
      name: formattedName,
      types: parsedTypes.isEmpty ? ['Normal'] : parsedTypes,
      heightMeters: heightM,
      weightKg: weightK,
      baseExperience: json['baseExperience'] as int? ??
          json['base_experience'] as int? ??
          64,
      baseStats: parsedStats,
      abilities: parsedAbilities,
      moves: parsedMoves,
      spriteUrl:
          'https://raw.githubusercontent.com/PokeAPI/sprites/master/sprites/pokemon/other/official-artwork/$id.png',
      shinySpriteUrl:
          'https://raw.githubusercontent.com/PokeAPI/sprites/master/sprites/pokemon/other/official-artwork/shiny/$id.png',
      cryUrl:
          'https://raw.githubusercontent.com/PokeAPI/cries/main/cries/pokemon/latest/$id.ogg',
      flavorText: flavorText.isNotEmpty
          ? flavorText
          : (json['flavorText']?.toString() ?? ''),
      fromOfflineCache: fromOfflineCache,
    );
  }

  /// Konversi Objek Dart kembali ke Map JSON untuk Offline Disk Cache
  Map<String, dynamic> toJson() => {
        'id': id,
        'name': name,
        'types': types,
        'heightMeters': heightMeters,
        'weightKg': weightKg,
        'baseExperience': baseExperience,
        'baseStats': baseStats,
        'abilities': abilities,
        'moves': moves,
        'spriteUrl': spriteUrl,
        'shinySpriteUrl': shinySpriteUrl,
        'cryUrl': cryUrl,
        'flavorText': flavorText,
      };
}

/// Model Data untuk Riwayat Komparasi 1v1 (Tabel SQLite `saved_comparisons`)
class SavedComparison {
  final int? id;
  final int fighterAId;
  final int fighterBId;
  final String note;
  final int createdAt;
  final String? photoPath;

  const SavedComparison({
    this.id,
    required this.fighterAId,
    required this.fighterBId,
    this.note = '',
    required this.createdAt,
    this.photoPath,
  });

  factory SavedComparison.fromMap(Map<String, dynamic> map) {
    final rawPhoto = map['photo_path']?.toString();
    return SavedComparison(
      id: map['id'] as int?,
      fighterAId: map['fighter_a_id'] as int? ?? 1,
      fighterBId: map['fighter_b_id'] as int? ?? 6,
      note: map['note']?.toString() ?? '',
      createdAt: map['created_at'] as int? ?? 0,
      photoPath: (rawPhoto != null && rawPhoto.isNotEmpty) ? rawPhoto : null,
    );
  }

  Map<String, dynamic> toMap() => {
        if (id != null) 'id': id,
        'fighter_a_id': fighterAId,
        'fighter_b_id': fighterBId,
        'note': note,
        'created_at': createdAt,
        if (photoPath != null && photoPath!.isNotEmpty) 'photo_path': photoPath,
      };
}
