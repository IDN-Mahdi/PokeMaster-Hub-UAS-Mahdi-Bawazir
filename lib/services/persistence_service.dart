import 'dart:convert';
import 'dart:io';
import 'package:path/path.dart';
import 'package:path_provider/path_provider.dart';
import 'package:shared_preferences/shared_preferences.dart';
import 'package:sqflite/sqflite.dart';
import '../models/pokemon_model.dart';

/// Local persistence backed by SharedPreferences, SQLite v4, and JSON snapshots.
class PersistenceService {
  static Database? _database;

  Future<void> saveTypeEra(String eraKey) async {
    final prefs = await SharedPreferences.getInstance();
    await prefs.setString('type_era', eraKey);
  }

  Future<String> getTypeEra() async {
    final prefs = await SharedPreferences.getInstance();
    return prefs.getString('type_era') ?? 'GEN6_9_18T';
  }

  Future<void> saveShinyMode(bool isShiny) async {
    final prefs = await SharedPreferences.getInstance();
    await prefs.setBool('is_shiny_mode', isShiny);
  }

  Future<bool> getShinyMode() async {
    final prefs = await SharedPreferences.getInstance();
    return prefs.getBool('is_shiny_mode') ?? false;
  }

  /// Menyimpan path foto profil Trainer ke SharedPreferences (`trainer_avatar_path`)
  Future<void> saveTrainerAvatarPath(String? path) async {
    final prefs = await SharedPreferences.getInstance();
    if (path == null || path.isEmpty) {
      await prefs.remove('trainer_avatar_path');
    } else {
      await prefs.setString('trainer_avatar_path', path);
    }
    await syncAutosaveSnapshot();
  }

  Future<String?> getTrainerAvatarPath() async {
    final prefs = await SharedPreferences.getInstance();
    final path = prefs.getString('trainer_avatar_path');
    if (path != null && path.isNotEmpty && await File(path).exists()) {
      return path;
    }
    return null;
  }

  Future<Database> get database async {
    if (_database != null) return _database!;
    _database = await _initDatabase();
    return _database!;
  }

  Future<Database> _initDatabase() async {
    final dbPath = await getDatabasesPath();
    final path = join(dbPath, 'pokemaster_hub.db');

    return openDatabase(
      path,
      version: 4,
      onCreate: (db, version) async {
        await db.execute('''
          CREATE TABLE pokemon_ratings (
            pokemon_id INTEGER PRIMARY KEY,
            status TEXT NOT NULL,
            tags TEXT NOT NULL,
            custom_tier TEXT,
            updated_at INTEGER NOT NULL
          )
        ''');

        await db.execute('''
          CREATE TABLE pokedex_tracker (
            pokemon_id INTEGER PRIMARY KEY,
            status TEXT NOT NULL,
            updated_at INTEGER NOT NULL
          )
        ''');

        await db.execute('''
          CREATE TABLE saved_comparisons (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            fighter_a_id INTEGER NOT NULL,
            fighter_b_id INTEGER NOT NULL,
            note TEXT NOT NULL,
            created_at INTEGER NOT NULL,
            photo_path TEXT
          )
        ''');
      },
      onUpgrade: (db, oldVersion, newVersion) async {
        if (oldVersion < 3) {
          await db.execute('''
            CREATE TABLE IF NOT EXISTS saved_comparisons (
              id INTEGER PRIMARY KEY AUTOINCREMENT,
              fighter_a_id INTEGER NOT NULL,
              fighter_b_id INTEGER NOT NULL,
              note TEXT NOT NULL,
              created_at INTEGER NOT NULL,
              photo_path TEXT
            )
          ''');
        }
        if (oldVersion < 4) {
          try {
            await db.execute(
              'ALTER TABLE saved_comparisons ADD COLUMN photo_path TEXT',
            );
          } catch (_) {
            // Kolom sudah ada pada instalasi baru
          }
        }
      },
    );
  }

  Future<void> upsertRating(
    int id,
    String status,
    List<String> tags,
    String? customTier,
  ) async {
    final db = await database;
    await db.insert(
      'pokemon_ratings',
      {
        'pokemon_id': id,
        'status': status,
        'tags': tags.join(','),
        'custom_tier': customTier,
        'updated_at': DateTime.now().millisecondsSinceEpoch,
      },
      conflictAlgorithm: ConflictAlgorithm.replace,
    );
  }

  Future<Map<int, String>> getAllRatings() async {
    final db = await database;
    final rows = await db.query('pokemon_ratings');
    return {
      for (final r in rows) (r['pokemon_id'] as int): (r['status'] as String),
    };
  }

  Future<int> insertComparison(
    int fighterAId,
    int fighterBId, {
    String note = '',
    String? photoPath,
  }) async {
    final db = await database;
    final insertedId = await db.insert('saved_comparisons', {
      'fighter_a_id': fighterAId,
      'fighter_b_id': fighterBId,
      'note': note.trim(),
      'created_at': DateTime.now().millisecondsSinceEpoch,
      'photo_path': photoPath,
    });
    await syncAutosaveSnapshot();
    return insertedId;
  }

  Future<List<SavedComparison>> getSavedComparisons() async {
    final db = await database;
    final rows = await db.query(
      'saved_comparisons',
      orderBy: 'created_at DESC',
    );
    return rows.map((r) => SavedComparison.fromMap(r)).toList();
  }

  Future<void> deleteComparison(int comparisonId) async {
    final db = await database;
    await db.delete(
      'saved_comparisons',
      where: 'id = ?',
      whereArgs: [comparisonId],
    );
    await syncAutosaveSnapshot();
  }

  Future<File> get _autosaveFile async {
    final directory = await getApplicationDocumentsDirectory();
    return File('${directory.path}/pokemaster_autosave.json');
  }

  Future<void> exportAutosaveJson(Map<String, dynamic> state) async {
    final file = await _autosaveFile;
    await file.writeAsString(const JsonEncoder.withIndent('  ').convert(state));
  }

  Future<void> syncAutosaveSnapshot() async {
    try {
      final era = await getTypeEra();
      final ratings = await getAllRatings();
      final comparisons = await getSavedComparisons();
      final avatarPath = await getTrainerAvatarPath();
      await exportAutosaveJson({
        'version': 4,
        'savedAt': DateTime.now().millisecondsSinceEpoch,
        'typeEra': era,
        if (avatarPath != null) 'trainerAvatarPath': avatarPath,
        'ratings': ratings.map((k, v) => MapEntry(k.toString(), v)),
        'savedComparisons': comparisons.map((c) => c.toMap()).toList(),
      });
    } catch (_) {
      // Abaikan kegagalan I/O non-kritis agar UI tetap responsif
    }
  }

  Future<Map<String, dynamic>?> importAutosaveJson() async {
    try {
      final file = await _autosaveFile;
      if (await file.exists()) {
        final content = await file.readAsString();
        return jsonDecode(content) as Map<String, dynamic>;
      }
    } catch (_) {
      // Fallback aman apabila file belum tersedia atau korup
    }
    return null;
  }
}
