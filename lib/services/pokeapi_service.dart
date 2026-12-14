import 'dart:convert';
import 'dart:io';
import 'package:http/http.dart' as http;
import 'package:path_provider/path_provider.dart';
import '../models/pokemon_model.dart';

/// Layanan Live REST API PokéAPI v2 dengan Offline JSON Disk Cache
class PokeApiService {
  static const String baseUrl = 'https://pokeapi.co/api/v2';

  Future<File> _cacheFileFor(int id) async {
    final dir = await getApplicationDocumentsDirectory();
    return File('${dir.path}/pokemon_cache_$id.json');
  }

  Future<PokemonModel?> readOfflineCache(int id) async {
    try {
      final file = await _cacheFileFor(id);
      if (await file.exists()) {
        final raw = await file.readAsString();
        final Map<String, dynamic> decoded = jsonDecode(raw) as Map<String, dynamic>;
        return PokemonModel.fromJson(decoded, fromOfflineCache: true);
      }
    } catch (_) {
      // Abaikan jika file cache rusak atau belum tersedia
    }
    return null;
  }

  Future<void> _writeOfflineCache(PokemonModel model) async {
    try {
      final file = await _cacheFileFor(model.id);
      await file.writeAsString(jsonEncode(model.toJson()));
    } catch (_) {
      // Cache disk bersifat opsional; jangan hentikan alur utama
    }
  }

  /// Melakukan HTTP GET ke endpoint pokemon/{id} & pokemon-species/{id}
  /// lalu menyimpan hasilnya ke cache disk JSON lokal (Offline-First fallback)
  Future<PokemonModel> fetchPokemonDetail(int id, {bool forceRefresh = false}) async {
    if (!forceRefresh) {
      final cached = await readOfflineCache(id);
      if (cached != null) {
        return cached;
      }
    }

    try {
      final pokemonUri = Uri.parse('$baseUrl/pokemon/$id');
      final response = await http.get(pokemonUri).timeout(const Duration(seconds: 10));

      if (response.statusCode == 200) {
        final Map<String, dynamic> data = jsonDecode(response.body) as Map<String, dynamic>;
        final String flavor = await fetchFlavorText(id);
        final model = PokemonModel.fromJson(data, flavorText: flavor);
        await _writeOfflineCache(model);
        return model;
      } else {
        throw Exception('HTTP ${response.statusCode} saat mengambil Pokémon #$id');
      }
    } catch (e) {
      final fallback = await readOfflineCache(id);
      if (fallback != null) {
        return fallback;
      }
      throw Exception('Gagal menghubungi PokéAPI v2 untuk #$id: $e');
    }
  }

  /// Mengambil dua spesies sekaligus secara paralel untuk Versus Compare Lab (1v1)
  Future<List<PokemonModel>> fetchVersusPair(
    int fighterAId,
    int fighterBId, {
    bool forceRefresh = false,
  }) async {
    final results = await Future.wait<PokemonModel>([
      fetchPokemonDetail(fighterAId, forceRefresh: forceRefresh),
      fetchPokemonDetail(fighterBId, forceRefresh: forceRefresh),
    ]);
    return results;
  }

  /// Melakukan HTTP GET ke https://pokeapi.co/api/v2/pokemon-species/{id}
  Future<String> fetchFlavorText(int id) async {
    try {
      final uri = Uri.parse('$baseUrl/pokemon-species/$id');
      final response = await http.get(uri).timeout(const Duration(seconds: 8));

      if (response.statusCode == 200) {
        final Map<String, dynamic> data = jsonDecode(response.body) as Map<String, dynamic>;
        final entries = data['flavor_text_entries'] as List<dynamic>? ?? [];
        for (final entry in entries) {
          if (entry['language']['name'] == 'en') {
            return entry['flavor_text']
                .toString()
                .replaceAll('\n', ' ')
                .replaceAll('\f', ' ')
                .trim();
          }
        }
      }
    } catch (_) {
      // Fallback aman apabila endpoint species timeout
    }
    return 'Entri Pokédex resmi tersinkronisasi untuk analisis taktis.';
  }
}
