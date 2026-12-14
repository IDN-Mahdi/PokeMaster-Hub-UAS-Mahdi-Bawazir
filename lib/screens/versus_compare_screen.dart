import 'dart:io';
import 'dart:math';
import 'package:flutter/material.dart';
import '../models/pokemon_model.dart';
import '../services/device_capability_service.dart';
import '../services/persistence_service.dart';
import '../services/pokeapi_service.dart';

/// 1v1 Head-to-Head comparison screen with live PokeAPI specs and local SQLite history.
class VersusCompareScreen extends StatefulWidget {
  final int? initialPokemonId;

  const VersusCompareScreen({
    super.key,
    this.initialPokemonId,
  });

  @override
  State<VersusCompareScreen> createState() => _VersusCompareScreenState();
}

class _VersusCompareScreenState extends State<VersusCompareScreen> {
  static const Color _bgCanvas = Color(0xFF0B101D);
  static const Color _headerSurface = Color(0xFF101727);
  static const Color _surfaceCard = Color(0xFF141C2F);
  static const Color _surfaceElevated = Color(0xFF1D2740);
  static const Color _hairlineBorder = Color(0x0DFFFFFF);
  static const Color _fighterACyan = Color(0xFF38BDF8);
  static const Color _fighterBCrimson = Color(0xFFF43F5E);
  static const Color _goldAmber = Color(0xFFFBBF24);
  static const Color _emeraldMint = Color(0xFF10B981);

  final PokeApiService _apiService = PokeApiService();
  final PersistenceService _persistence = PersistenceService();
  final DeviceCapabilityService _deviceService = DeviceCapabilityService.instance;
  final Random _random = Random();

  late int _fighterAId;
  late int _fighterBId;
  String? _latestNameA;
  String? _latestNameB;
  bool _isShiny = false;
  String _typeEra = 'GEN6_9_18T';
  late Future<List<PokemonModel>> _pairFuture;
  List<SavedComparison> _savedComparisons = [];
  bool _loadingHistory = true;

  @override
  void initState() {
    super.initState();
    _fighterAId = widget.initialPokemonId ?? 445; // Garchomp default
    _fighterBId = _fighterAId == 248 ? 448 : 248; // Tyranitar / Lucario default
    _pairFuture = _apiService.fetchVersusPair(_fighterAId, _fighterBId);
    _loadLocalState();
  }

  Future<void> _loadLocalState() async {
    try {
      final era = await _persistence.getTypeEra();
      final shiny = await _persistence.getShinyMode();
      final history = await _persistence.getSavedComparisons();
      if (!mounted) return;
      setState(() {
        _typeEra = era;
        _isShiny = shiny;
        _savedComparisons = history;
        _loadingHistory = false;
      });
    } catch (e) {
      if (!mounted) return;
      setState(() => _loadingHistory = false);
      _showToast('Gagal memuat riwayat komparasi: $e');
    }
  }

  void _reloadPair({bool forceRefresh = false}) {
    setState(() {
      _pairFuture = _apiService.fetchVersusPair(
        _fighterAId,
        _fighterBId,
        forceRefresh: forceRefresh,
      );
    });
  }

  void _swapFighters() {
    setState(() {
      final temp = _fighterAId;
      _fighterAId = _fighterBId;
      _fighterBId = temp;
      _pairFuture = _apiService.fetchVersusPair(_fighterAId, _fighterBId);
    });
  }

  void _randomizeFighters() {
    final nextA = _random.nextInt(1025) + 1;
    int nextB = _random.nextInt(1025) + 1;
    if (nextB == nextA) nextB = (nextA % 1025) + 1;
    setState(() {
      _fighterAId = nextA;
      _fighterBId = nextB;
      _pairFuture = _apiService.fetchVersusPair(_fighterAId, _fighterBId);
    });
  }

  Future<void> _setTypeEra(String eraKey) async {
    try {
      await _persistence.saveTypeEra(eraKey);
      if (!mounted) return;
      setState(() => _typeEra = eraKey);
    } catch (e) {
      if (!mounted) return;
      _showToast('Gagal menyimpan era tipe: $e');
    }
  }

  void _showPermanentlyDeniedDialog(String title, String message) {
    showDialog<void>(
      context: context,
      builder: (ctx) => AlertDialog(
        backgroundColor: _surfaceCard,
        shape: RoundedRectangleBorder(
          borderRadius: BorderRadius.circular(16),
          side: const BorderSide(color: _hairlineBorder),
        ),
        title: Text(
          title,
          style: const TextStyle(color: Colors.white, fontSize: 15, fontWeight: FontWeight.w800),
        ),
        content: Text(
          message,
          style: const TextStyle(color: Colors.white70, fontSize: 13),
        ),
        actions: [
          TextButton(
            onPressed: () => Navigator.pop(ctx),
            child: const Text('Tutup'),
          ),
          ElevatedButton.icon(
            style: ElevatedButton.styleFrom(
              backgroundColor: _fighterACyan,
              foregroundColor: Colors.black,
            ),
            onPressed: () async {
              Navigator.pop(ctx);
              await _deviceService.openSystemAppSettings();
            },
            icon: const Icon(Icons.settings, size: 16),
            label: const Text('Buka Pengaturan Aplikasi'),
          ),
        ],
      ),
    );
  }

  Future<void> _openPickerDialog(bool isSlotA) async {
    final controller = TextEditingController();
    final int? pickedId = await showModalBottomSheet<int>(
      context: context,
      isScrollControlled: true,
      backgroundColor: _surfaceCard,
      shape: const RoundedRectangleBorder(
        borderRadius: BorderRadius.vertical(top: Radius.circular(20)),
      ),
      builder: (ctx) {
        String query = '';
        return StatefulBuilder(
          builder: (ctx, setModalState) {
            final List<int> filteredIds = [];
            final trimmed = query.trim().toLowerCase();
            for (int id = 1; id <= 1025; id++) {
              if (trimmed.isEmpty ||
                  id.toString().contains(trimmed) ||
                  '#${id.toString().padLeft(4, '0')}'.contains(trimmed)) {
                filteredIds.add(id);
                if (filteredIds.length >= 80) break;
              }
            }
            return SafeArea(
              child: SizedBox(
                height: MediaQuery.of(ctx).size.height * 0.72,
                child: Column(
                  children: [
                    Padding(
                      padding: const EdgeInsets.fromLTRB(16, 16, 16, 10),
                      child: Row(
                        children: [
                          Icon(
                            Icons.manage_search,
                            color: isSlotA ? _fighterACyan : _fighterBCrimson,
                          ),
                          const SizedBox(width: 8),
                          Expanded(
                            child: Text(
                              isSlotA
                                  ? 'Pilih Fighter A (1–1025)'
                                  : 'Pilih Fighter B (1–1025)',
                              maxLines: 1,
                              overflow: TextOverflow.ellipsis,
                              style: const TextStyle(
                                color: Colors.white,
                                fontSize: 15,
                                fontWeight: FontWeight.w700,
                              ),
                            ),
                          ),
                          IconButton(
                            onPressed: () => Navigator.pop(ctx),
                            icon: const Icon(Icons.close, color: Colors.white70),
                          ),
                        ],
                      ),
                    ),
                    Padding(
                      padding: const EdgeInsets.symmetric(horizontal: 16),
                      child: TextField(
                        controller: controller,
                        keyboardType: TextInputType.number,
                        style: const TextStyle(color: Colors.white),
                        decoration: InputDecoration(
                          hintText: 'Cari nomor Dex (1–1025), mis. 445, 248, 6...',
                          hintStyle: const TextStyle(color: Colors.white38, fontSize: 13),
                          prefixIcon: const Icon(Icons.search, color: Colors.white54),
                          filled: true,
                          fillColor: _bgCanvas,
                          border: OutlineInputBorder(
                            borderRadius: BorderRadius.circular(12),
                            borderSide: const BorderSide(color: _hairlineBorder),
                          ),
                        ),
                        onChanged: (val) => setModalState(() => query = val),
                      ),
                    ),
                    const SizedBox(height: 10),
                    Expanded(
                      child: GridView.builder(
                        padding: const EdgeInsets.all(14),
                        gridDelegate: const SliverGridDelegateWithFixedCrossAxisCount(
                          crossAxisCount: 4,
                          childAspectRatio: 0.9,
                          crossAxisSpacing: 8,
                          mainAxisSpacing: 8,
                        ),
                        itemCount: filteredIds.length,
                        itemBuilder: (_, idx) {
                          final id = filteredIds[idx];
                          return InkWell(
                            borderRadius: BorderRadius.circular(12),
                            onTap: () => Navigator.pop(ctx, id),
                            child: Container(
                              decoration: BoxDecoration(
                                color: _bgCanvas,
                                borderRadius: BorderRadius.circular(12),
                                border: Border.all(color: _hairlineBorder),
                              ),
                              padding: const EdgeInsets.all(6),
                              child: Column(
                                mainAxisAlignment: MainAxisAlignment.center,
                                children: [
                                  Image.network(
                                    'https://raw.githubusercontent.com/PokeAPI/sprites/master/sprites/pokemon/$id.png',
                                    width: 44,
                                    height: 44,
                                    errorBuilder: (_, __, ___) => const Icon(
                                      Icons.catching_pokemon,
                                      color: Colors.white38,
                                    ),
                                  ),
                                  const SizedBox(height: 2),
                                  Text(
                                    '#${id.toString().padLeft(4, '0')}',
                                    maxLines: 1,
                                    softWrap: false,
                                    style: const TextStyle(
                                      color: Colors.white70,
                                      fontSize: 10,
                                      fontWeight: FontWeight.w600,
                                    ),
                                  ),
                                ],
                              ),
                            ),
                          );
                        },
                      ),
                    ),
                  ],
                ),
              ),
            );
          },
        );
      },
    );
    controller.dispose();

    if (pickedId != null && mounted) {
      setState(() {
        if (isSlotA) {
          _fighterAId = pickedId;
          _latestNameA = null;
        } else {
          _fighterBId = pickedId;
          _latestNameB = null;
        }
        _pairFuture = _apiService.fetchVersusPair(_fighterAId, _fighterBId);
      });
    }
  }

  /// Dialog Save Matchup dengan opsi Attach Photo (Kamera/Galeri) & Notifikasi Lokal otomatis
  Future<void> _saveCurrentMatchup({String? nameA, String? nameB}) async {
    final noteController = TextEditingController();
    String? attachedPhotoPath;
    bool pickingPhoto = false;

    final confirmed = await showDialog<bool>(
      context: context,
      builder: (ctx) => StatefulBuilder(
        builder: (ctx, setDialogState) {
          Future<void> handlePickSource(bool fromCamera) async {
            setDialogState(() => pickingPhoto = true);
            final targetFile = 'matchup_proof_${DateTime.now().millisecondsSinceEpoch}.jpg';
            final result = fromCamera
                ? await _deviceService.pickImageFromCamera(targetFileName: targetFile)
                : await _deviceService.pickImageFromGallery(targetFileName: targetFile);
            if (!ctx.mounted) return;
            setDialogState(() => pickingPhoto = false);

            if (result.isSuccess && result.data != null) {
              setDialogState(() => attachedPhotoPath = result.data);
            } else if (result.status == DeviceActionStatus.permanentlyDenied) {
              _showPermanentlyDeniedDialog('Izin Perangkat Ditolak Permanen', result.message);
            } else if (result.status != DeviceActionStatus.cancelled) {
              _showToast(result.message);
            }
          }

          return AlertDialog(
            backgroundColor: _surfaceCard,
            shape: RoundedRectangleBorder(
              borderRadius: BorderRadius.circular(16),
              side: const BorderSide(color: _hairlineBorder),
            ),
            title: const Text(
              'Save Matchup to SQLite',
              style: TextStyle(color: Colors.white, fontSize: 16, fontWeight: FontWeight.w700),
            ),
            content: Column(
              mainAxisSize: MainAxisSize.min,
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                TextField(
                  controller: noteController,
                  style: const TextStyle(color: Colors.white),
                  decoration: const InputDecoration(
                    hintText: 'Catatan taktis (opsional), mis. Lead Gen 6+',
                    hintStyle: TextStyle(color: Colors.white38, fontSize: 13),
                  ),
                ),
                const SizedBox(height: 12),
                Container(
                  padding: const EdgeInsets.all(10),
                  decoration: BoxDecoration(
                    color: _bgCanvas,
                    borderRadius: BorderRadius.circular(10),
                    border: Border.all(color: _hairlineBorder),
                  ),
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Row(
                        children: [
                          if (attachedPhotoPath != null && File(attachedPhotoPath!).existsSync())
                            ClipRRect(
                              borderRadius: BorderRadius.circular(6),
                              child: Image.file(
                                File(attachedPhotoPath!),
                                width: 38,
                                height: 38,
                                fit: BoxFit.cover,
                              ),
                            )
                          else
                            const Icon(Icons.add_a_photo_outlined, color: Colors.white54, size: 22),
                          const SizedBox(width: 8),
                          Expanded(
                            child: Text(
                              attachedPhotoPath != null
                                  ? 'Bukti foto terlampir'
                                  : 'Attach Photo (Opsional)',
                              style: const TextStyle(
                                color: Colors.white,
                                fontSize: 12,
                                fontWeight: FontWeight.w700,
                              ),
                            ),
                          ),
                          if (pickingPhoto)
                            const SizedBox(
                              width: 16,
                              height: 16,
                              child: CircularProgressIndicator(strokeWidth: 2, color: _fighterACyan),
                            ),
                        ],
                      ),
                      const SizedBox(height: 8),
                      Wrap(
                        spacing: 6,
                        runSpacing: 6,
                        children: [
                          OutlinedButton.icon(
                            onPressed: pickingPhoto ? null : () => handlePickSource(true),
                            icon: const Icon(Icons.photo_camera, size: 14, color: _fighterACyan),
                            label: const Text('Camera', style: TextStyle(fontSize: 11, color: Colors.white)),
                          ),
                          OutlinedButton.icon(
                            onPressed: pickingPhoto ? null : () => handlePickSource(false),
                            icon: const Icon(Icons.photo_library, size: 14, color: _goldAmber),
                            label: const Text('Gallery', style: TextStyle(fontSize: 11, color: Colors.white)),
                          ),
                          if (attachedPhotoPath != null)
                            TextButton(
                              onPressed: () async {
                                final oldPath = attachedPhotoPath;
                                setDialogState(() => attachedPhotoPath = null);
                                await _deviceService.deleteInternalImage(oldPath);
                              },
                              child: const Text('Hapus', style: TextStyle(fontSize: 11, color: _fighterBCrimson)),
                            ),
                        ],
                      ),
                    ],
                  ),
                ),
              ],
            ),
            actions: [
              TextButton(
                onPressed: () => Navigator.pop(ctx, false),
                child: const Text('Batal'),
              ),
              ElevatedButton(
                style: ElevatedButton.styleFrom(
                  backgroundColor: _fighterACyan,
                  foregroundColor: Colors.black,
                ),
                onPressed: pickingPhoto ? null : () => Navigator.pop(ctx, true),
                child: const Text('Simpan'),
              ),
            ],
          );
        },
      ),
    );

    final noteText = noteController.text;
    noteController.dispose();

    if (confirmed != true) {
      await _deviceService.deleteInternalImage(attachedPhotoPath);
      return;
    }

    try {
      await _persistence.insertComparison(
        _fighterAId,
        _fighterBId,
        note: noteText,
        photoPath: attachedPhotoPath,
      );
      final updated = await _persistence.getSavedComparisons();
      if (!mounted) return;
      setState(() => _savedComparisons = updated);

      final labelA = nameA ?? _latestNameA ?? '#$_fighterAId';
      final labelB = nameB ?? _latestNameB ?? '#$_fighterBId';
      final notifRes = await _deviceService.showLocalNotification(
        'Matchup Saved: $labelA vs $labelB',
        'Tersimpan di SQLite lokal & pokemaster_autosave.json.',
      );
      if (!mounted) return;
      if (notifRes.status == DeviceActionStatus.permanentlyDenied) {
        _showPermanentlyDeniedDialog('Izin Notifikasi Ditolak Permanen', notifRes.message);
      } else if (notifRes.status == DeviceActionStatus.denied) {
        _showToast('Matchup tersimpan di SQLite (${notifRes.message})');
      } else {
        _showToast('Matchup $labelA vs $labelB tersimpan ke SQLite & JSON');
      }
    } catch (e) {
      if (!mounted) return;
      _showToast('Gagal menyimpan matchup: $e');
    }
  }

  Future<void> _deleteComparison(SavedComparison item) async {
    if (item.id == null) return;
    try {
      await _persistence.deleteComparison(item.id!);
      await _deviceService.deleteInternalImage(item.photoPath);
      final updated = await _persistence.getSavedComparisons();
      if (!mounted) return;
      setState(() => _savedComparisons = updated);
      _showToast('Riwayat komparasi dihapus');
    } catch (e) {
      if (!mounted) return;
      _showToast('Gagal menghapus riwayat: $e');
    }
  }

  void _showToast(String msg) {
    ScaffoldMessenger.of(context).showSnackBar(
      SnackBar(
        content: Text(msg),
        behavior: SnackBarBehavior.floating,
      ),
    );
  }

  List<String> _eraSyncedTypes(PokemonModel mon) {
    if (_typeEra == 'GEN6_9_18T') return mon.types;
    const preFairyNormalIds = {35, 36, 39, 40, 173, 174, 175, 176, 209, 210, 468};
    if (preFairyNormalIds.contains(mon.id)) {
      return mon.types.map((t) => t == 'Fairy' ? 'Normal' : t).toSet().toList();
    }
    if (_typeEra == 'GEN1_15T' && (mon.id == 81 || mon.id == 82)) {
      return ['Electric'];
    }
    final filtered = mon.types.where((t) => t != 'Fairy').toList();
    return filtered.isEmpty ? ['Normal'] : filtered;
  }

  double _typeEffectiveness(String attackType, List<String> defenderTypes) {
    const Map<String, Map<String, double>> chart = {
      'Normal': {'Rock': 0.5, 'Ghost': 0.0, 'Steel': 0.5},
      'Fire': {'Fire': 0.5, 'Water': 0.5, 'Grass': 2.0, 'Ice': 2.0, 'Bug': 2.0, 'Rock': 0.5, 'Dragon': 0.5, 'Steel': 2.0},
      'Water': {'Fire': 2.0, 'Water': 0.5, 'Grass': 0.5, 'Ground': 2.0, 'Rock': 2.0, 'Dragon': 0.5},
      'Electric': {'Water': 2.0, 'Electric': 0.5, 'Grass': 0.5, 'Ground': 0.0, 'Flying': 2.0, 'Dragon': 0.5},
      'Grass': {'Fire': 0.5, 'Water': 2.0, 'Grass': 0.5, 'Poison': 0.5, 'Ground': 2.0, 'Flying': 0.5, 'Bug': 0.5, 'Rock': 2.0, 'Dragon': 0.5, 'Steel': 0.5},
      'Ice': {'Fire': 0.5, 'Water': 0.5, 'Grass': 2.0, 'Ice': 0.5, 'Ground': 2.0, 'Flying': 2.0, 'Dragon': 2.0, 'Steel': 0.5},
      'Fighting': {'Normal': 2.0, 'Ice': 2.0, 'Poison': 0.5, 'Flying': 0.5, 'Psychic': 0.5, 'Bug': 0.5, 'Rock': 2.0, 'Ghost': 0.0, 'Dark': 2.0, 'Steel': 2.0, 'Fairy': 0.5},
      'Poison': {'Grass': 2.0, 'Poison': 0.5, 'Ground': 0.5, 'Rock': 0.5, 'Ghost': 0.5, 'Steel': 0.0, 'Fairy': 2.0},
      'Ground': {'Fire': 2.0, 'Electric': 2.0, 'Grass': 0.5, 'Poison': 2.0, 'Flying': 0.0, 'Bug': 0.5, 'Rock': 2.0, 'Steel': 2.0},
      'Flying': {'Electric': 0.5, 'Grass': 2.0, 'Fighting': 2.0, 'Bug': 2.0, 'Rock': 0.5, 'Steel': 0.5},
      'Psychic': {'Fighting': 2.0, 'Poison': 2.0, 'Psychic': 0.5, 'Dark': 0.0, 'Steel': 0.5},
      'Bug': {'Fire': 0.5, 'Grass': 2.0, 'Fighting': 0.5, 'Poison': 0.5, 'Flying': 0.5, 'Psychic': 2.0, 'Ghost': 0.5, 'Dark': 2.0, 'Steel': 0.5, 'Fairy': 0.5},
      'Rock': {'Fire': 2.0, 'Ice': 2.0, 'Fighting': 0.5, 'Ground': 0.5, 'Flying': 2.0, 'Bug': 2.0, 'Steel': 0.5},
      'Ghost': {'Normal': 0.0, 'Psychic': 2.0, 'Ghost': 2.0, 'Dark': 0.5},
      'Dragon': {'Dragon': 2.0, 'Steel': 0.5, 'Fairy': 0.0},
      'Dark': {'Fighting': 0.5, 'Psychic': 2.0, 'Ghost': 2.0, 'Dark': 0.5, 'Fairy': 0.5},
      'Steel': {'Fire': 0.5, 'Water': 0.5, 'Electric': 0.5, 'Ice': 2.0, 'Rock': 2.0, 'Steel': 0.5, 'Fairy': 2.0},
      'Fairy': {'Fire': 0.5, 'Fighting': 2.0, 'Poison': 0.5, 'Dragon': 2.0, 'Dark': 2.0, 'Steel': 0.5},
    };
    double multiplier = 1.0;
    for (final def in defenderTypes) {
      multiplier *= chart[attackType]?[def] ?? 1.0;
    }
    return multiplier;
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      backgroundColor: _bgCanvas,
      appBar: AppBar(
        backgroundColor: _headerSurface,
        elevation: 0,
        leading: IconButton(
          icon: const Icon(Icons.arrow_back_ios_new, size: 18, color: Color(0xFFF8FAFC)),
          tooltip: 'Kembali',
          onPressed: () => Navigator.pop(context),
        ),
        title: const Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Text(
              'Versus Compare Lab',
              maxLines: 1,
              softWrap: false,
              overflow: TextOverflow.ellipsis,
              style: TextStyle(fontSize: 16, fontWeight: FontWeight.w800, color: Colors.white),
            ),
            Text(
              '1v1 Head-to-Head Tactical Arena',
              maxLines: 1,
              softWrap: false,
              style: TextStyle(fontSize: 11, color: Colors.white54),
            ),
          ],
        ),
        actions: [
          IconButton(
            tooltip: 'Toggle Shiny',
            icon: Icon(
              _isShiny ? Icons.auto_awesome : Icons.auto_awesome_outlined,
              color: _isShiny ? _goldAmber : Colors.white60,
            ),
            onPressed: () async {
              final next = !_isShiny;
              await _persistence.saveShinyMode(next);
              if (!mounted) return;
              setState(() => _isShiny = next);
            },
          ),
          IconButton(
            tooltip: 'Save Matchup',
            icon: const Icon(Icons.bookmark_add_outlined, color: _fighterACyan),
            onPressed: () => _saveCurrentMatchup(),
          ),
        ],
      ),
      body: Column(
        children: [
          _buildEraAndActionRibbon(),
          Expanded(
            child: FutureBuilder<List<PokemonModel>>(
              future: _pairFuture,
              builder: (context, snapshot) {
                if (snapshot.connectionState == ConnectionState.waiting) {
                  return const Center(
                    child: Column(
                      mainAxisSize: MainAxisSize.min,
                      children: [
                        CircularProgressIndicator(color: _fighterACyan),
                        SizedBox(height: 12),
                        Text(
                          'Menyelaraskan data 1v1 dari PokéAPI v2...',
                          style: TextStyle(color: Colors.white70, fontSize: 13),
                        ),
                      ],
                    ),
                  );
                }

                if (snapshot.hasError) {
                  return Center(
                    child: Padding(
                      padding: const EdgeInsets.all(24),
                      child: Container(
                        padding: const EdgeInsets.all(20),
                        decoration: BoxDecoration(
                          color: _surfaceCard,
                          borderRadius: BorderRadius.circular(16),
                          border: Border.all(color: _fighterBCrimson.withValues(alpha: 0.5)),
                        ),
                        child: Column(
                          mainAxisSize: MainAxisSize.min,
                          children: [
                            const Icon(Icons.cloud_off, color: _fighterBCrimson, size: 36),
                            const SizedBox(height: 10),
                            const Text(
                              'Gagal Memuat Live API Deep Specs',
                              style: TextStyle(
                                color: Colors.white,
                                fontWeight: FontWeight.w700,
                                fontSize: 15,
                              ),
                            ),
                            const SizedBox(height: 6),
                            Text(
                              '${snapshot.error}',
                              textAlign: TextAlign.center,
                              style: const TextStyle(color: Colors.white60, fontSize: 12),
                            ),
                            const SizedBox(height: 14),
                            ElevatedButton.icon(
                              style: ElevatedButton.styleFrom(
                                backgroundColor: _fighterACyan,
                                foregroundColor: Colors.black,
                              ),
                              onPressed: () => _reloadPair(forceRefresh: true),
                              icon: const Icon(Icons.refresh, size: 18),
                              label: const Text('Coba Lagi'),
                            ),
                          ],
                        ),
                      ),
                    ),
                  );
                }

                final pair = snapshot.data!;
                final fighterA = pair[0];
                final fighterB = pair[1];
                _latestNameA = fighterA.name;
                _latestNameB = fighterB.name;
                final typesA = _eraSyncedTypes(fighterA);
                final typesB = _eraSyncedTypes(fighterB);

                return ListView(
                  padding: const EdgeInsets.fromLTRB(14, 10, 14, 28),
                  children: [
                    _buildDualFighterSelector(fighterA, fighterB, typesA, typesB),
                    const SizedBox(height: 14),
                    _buildMirrorStatComparison(fighterA, fighterB),
                    const SizedBox(height: 14),
                    _buildStabMatchupVerdict(fighterA, fighterB, typesA, typesB),
                    const SizedBox(height: 14),
                    _buildLiveApiDeepSpecs(fighterA, fighterB),
                    const SizedBox(height: 14),
                    _buildSavedComparisonsSection(fighterA.name, fighterB.name),
                  ],
                );
              },
            ),
          ),
        ],
      ),
    );
  }

  Widget _buildEraAndActionRibbon() {
    const eras = [
      ('GEN1_15T', 'Gen 1 (15T)'),
      ('GEN2_5_17T', 'Gen 2-5 (17T)'),
      ('GEN6_9_18T', 'Gen 6-9 (18T)'),
    ];
    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 8),
      decoration: const BoxDecoration(
        color: _headerSurface,
        border: Border(bottom: BorderSide(color: _hairlineBorder)),
      ),
      child: SingleChildScrollView(
        scrollDirection: Axis.horizontal,
        child: Row(
          children: [
            ...eras.map((entry) {
              final selected = _typeEra == entry.$1;
              return Padding(
                padding: const EdgeInsets.only(right: 6),
                child: ChoiceChip(
                  label: Text(
                    entry.$2,
                    maxLines: 1,
                    softWrap: false,
                    style: TextStyle(
                      fontSize: 11,
                      fontWeight: FontWeight.w700,
                      color: selected ? const Color(0xFF090D16) : Colors.white70,
                    ),
                  ),
                  selected: selected,
                  selectedColor: _fighterACyan,
                  backgroundColor: _surfaceElevated,
                  side: BorderSide.none,
                  shape: const StadiumBorder(),
                  onSelected: (_) => _setTypeEra(entry.$1),
                ),
              );
            }),
            const SizedBox(width: 4),
            TextButton.icon(
              style: TextButton.styleFrom(
                backgroundColor: _surfaceElevated,
                foregroundColor: Colors.white,
                shape: const StadiumBorder(),
                padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 6),
              ),
              onPressed: _swapFighters,
              icon: const Icon(Icons.swap_horiz, size: 16),
              label: const Text('Swap', maxLines: 1, softWrap: false, style: TextStyle(fontSize: 11)),
            ),
            const SizedBox(width: 6),
            TextButton.icon(
              style: TextButton.styleFrom(
                backgroundColor: _goldAmber.withValues(alpha: 0.16),
                foregroundColor: _goldAmber,
                shape: const StadiumBorder(),
                padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 6),
              ),
              onPressed: _randomizeFighters,
              icon: const Icon(Icons.shuffle, size: 16),
              label: const Text('Random', maxLines: 1, softWrap: false, style: TextStyle(fontSize: 11)),
            ),
          ],
        ),
      ),
    );
  }

  Widget _buildDualFighterSelector(
    PokemonModel a,
    PokemonModel b,
    List<String> typesA,
    List<String> typesB,
  ) {
    return Row(
      children: [
        Expanded(child: _buildFighterSlotCard(a, typesA, _fighterACyan, true)),
        Padding(
          padding: const EdgeInsets.symmetric(horizontal: 8),
          child: Container(
            width: 38,
            height: 38,
            alignment: Alignment.center,
            decoration: BoxDecoration(
              shape: BoxShape.circle,
              color: _surfaceCard,
              border: Border.all(color: _goldAmber, width: 1.5),
            ),
            child: const Text(
              'VS',
              maxLines: 1,
              softWrap: false,
              style: TextStyle(color: _goldAmber, fontSize: 12, fontWeight: FontWeight.w900),
            ),
          ),
        ),
        Expanded(child: _buildFighterSlotCard(b, typesB, _fighterBCrimson, false)),
      ],
    );
  }

  Widget _buildFighterSlotCard(
    PokemonModel mon,
    List<String> types,
    Color accent,
    bool isSlotA,
  ) {
    return InkWell(
      borderRadius: BorderRadius.circular(20),
      onTap: () => _openPickerDialog(isSlotA),
      child: Container(
        padding: const EdgeInsets.all(12),
        decoration: BoxDecoration(
          gradient: LinearGradient(
            begin: Alignment.topCenter,
            end: Alignment.bottomCenter,
            colors: [accent.withValues(alpha: 0.22), _surfaceCard],
          ),
          borderRadius: BorderRadius.circular(20),
          border: Border.all(color: accent.withValues(alpha: 0.35), width: 0.8),
        ),
        child: Column(
          children: [
            Row(
              mainAxisAlignment: MainAxisAlignment.spaceBetween,
              children: [
                Text(
                  isSlotA ? 'FIGHTER A' : 'FIGHTER B',
                  maxLines: 1,
                  softWrap: false,
                  style: TextStyle(color: accent, fontSize: 10, fontWeight: FontWeight.w800),
                ),
                Text(
                  '#${mon.id.toString().padLeft(4, '0')}',
                  maxLines: 1,
                  softWrap: false,
                  style: const TextStyle(color: Colors.white54, fontSize: 10),
                ),
              ],
            ),
            const SizedBox(height: 6),
            Image.network(
              _isShiny ? mon.shinySpriteUrl : mon.spriteUrl,
              height: 86,
              fit: BoxFit.contain,
              errorBuilder: (_, __, ___) => Icon(Icons.catching_pokemon, size: 54, color: accent),
            ),
            const SizedBox(height: 6),
            Text(
              mon.name,
              maxLines: 1,
              softWrap: false,
              overflow: TextOverflow.ellipsis,
              style: const TextStyle(color: Colors.white, fontSize: 14, fontWeight: FontWeight.w800),
            ),
            const SizedBox(height: 4),
            Wrap(
              spacing: 4,
              alignment: WrapAlignment.center,
              children: types
                  .map(
                    (t) => Container(
                      padding: const EdgeInsets.symmetric(horizontal: 6, vertical: 2),
                      decoration: BoxDecoration(
                        color: accent.withValues(alpha: 0.16),
                        borderRadius: BorderRadius.circular(6),
                        border: Border.all(color: accent.withValues(alpha: 0.4)),
                      ),
                      child: Text(
                        t.toUpperCase(),
                        maxLines: 1,
                        softWrap: false,
                        style: TextStyle(color: accent, fontSize: 9, fontWeight: FontWeight.w700),
                      ),
                    ),
                  )
                  .toList(),
            ),
            const SizedBox(height: 6),
            Text(
              'BST ${mon.bst} · Tap to Change',
              maxLines: 1,
              softWrap: false,
              overflow: TextOverflow.ellipsis,
              style: const TextStyle(color: Colors.white54, fontSize: 10),
            ),
          ],
        ),
      ),
    );
  }

  Widget _buildMirrorStatComparison(PokemonModel a, PokemonModel b) {
    final rows = [
      ('HP', a.hp, b.hp, 255),
      ('ATK', a.atk, b.atk, 200),
      ('DEF', a.def, b.def, 230),
      ('SPA', a.spa, b.spa, 200),
      ('SPD', a.spd, b.spd, 230),
      ('SPE', a.spe, b.spe, 200),
      ('BST', a.bst, b.bst, 720),
    ];

    final speedDelta = (a.spe - b.spe).abs();
    final String speedVerdict = a.spe == b.spe
        ? 'Speed Tie (${a.spe} vs ${b.spe}) — 50/50 Turn Priority'
        : a.spe > b.spe
            ? '${a.name} moves first (+$speedDelta Speed advantage)'
            : '${b.name} moves first (+$speedDelta Speed advantage)';

    return Container(
      padding: const EdgeInsets.all(14),
      decoration: BoxDecoration(
        color: _surfaceCard,
        borderRadius: BorderRadius.circular(16),
        border: Border.all(color: _hairlineBorder),
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          const Row(
            children: [
              Icon(Icons.equalizer, color: _fighterACyan, size: 18),
              SizedBox(width: 8),
              Text(
                'Mirror Base Stat Comparison',
                maxLines: 1,
                softWrap: false,
                style: TextStyle(color: Colors.white, fontSize: 14, fontWeight: FontWeight.w800),
              ),
            ],
          ),
          const SizedBox(height: 10),
          Container(
            width: double.infinity,
            padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 8),
            decoration: BoxDecoration(
              color: _bgCanvas,
              borderRadius: BorderRadius.circular(10),
              border: Border.all(
                color: a.spe >= b.spe
                    ? _fighterACyan.withValues(alpha: 0.4)
                    : _fighterBCrimson.withValues(alpha: 0.4),
              ),
            ),
            child: Row(
              children: [
                const Icon(Icons.bolt, color: _goldAmber, size: 16),
                const SizedBox(width: 6),
                Expanded(
                  child: Text(
                    'Speed Tier Verdict: $speedVerdict',
                    maxLines: 1,
                    overflow: TextOverflow.ellipsis,
                    style: const TextStyle(color: Colors.white, fontSize: 11, fontWeight: FontWeight.w700),
                  ),
                ),
              ],
            ),
          ),
          const SizedBox(height: 12),
          ...rows.map((r) {
            final label = r.$1;
            final valA = r.$2;
            final valB = r.$3;
            final maxVal = r.$4.toDouble();
            final fracA = (valA / maxVal).clamp(0.04, 1.0);
            final fracB = (valB / maxVal).clamp(0.04, 1.0);
            final delta = (valA - valB).abs();
            final aWins = valA > valB;
            final bWins = valB > valA;

            return Padding(
              padding: const EdgeInsets.only(bottom: 8),
              child: Row(
                children: [
                  SizedBox(
                    width: 44,
                    child: Text(
                      aWins ? '$valA (+$delta)' : '$valA',
                      maxLines: 1,
                      softWrap: false,
                      textAlign: TextAlign.right,
                      style: TextStyle(
                        color: aWins ? _fighterACyan : Colors.white60,
                        fontSize: 10,
                        fontWeight: aWins ? FontWeight.w800 : FontWeight.w500,
                      ),
                    ),
                  ),
                  const SizedBox(width: 6),
                  Expanded(
                    child: Align(
                      alignment: Alignment.centerRight,
                      child: FractionallySizedBox(
                        widthFactor: fracA,
                        child: Container(
                          height: 8,
                          decoration: BoxDecoration(
                            color: aWins ? _fighterACyan : _fighterACyan.withValues(alpha: 0.35),
                            borderRadius: const BorderRadius.horizontal(left: Radius.circular(4)),
                          ),
                        ),
                      ),
                    ),
                  ),
                  SizedBox(
                    width: 38,
                    child: Text(
                      label,
                      maxLines: 1,
                      softWrap: false,
                      textAlign: TextAlign.center,
                      style: const TextStyle(color: Colors.white70, fontSize: 10, fontWeight: FontWeight.w800),
                    ),
                  ),
                  Expanded(
                    child: Align(
                      alignment: Alignment.centerLeft,
                      child: FractionallySizedBox(
                        widthFactor: fracB,
                        child: Container(
                          height: 8,
                          decoration: BoxDecoration(
                            color: bWins ? _fighterBCrimson : _fighterBCrimson.withValues(alpha: 0.35),
                            borderRadius: const BorderRadius.horizontal(right: Radius.circular(4)),
                          ),
                        ),
                      ),
                    ),
                  ),
                  const SizedBox(width: 6),
                  SizedBox(
                    width: 44,
                    child: Text(
                      bWins ? '$valB (+$delta)' : '$valB',
                      maxLines: 1,
                      softWrap: false,
                      textAlign: TextAlign.left,
                      style: TextStyle(
                        color: bWins ? _fighterBCrimson : Colors.white60,
                        fontSize: 10,
                        fontWeight: bWins ? FontWeight.w800 : FontWeight.w500,
                      ),
                    ),
                  ),
                ],
              ),
            );
          }),
        ],
      ),
    );
  }

  Widget _buildStabMatchupVerdict(
    PokemonModel a,
    PokemonModel b,
    List<String> typesA,
    List<String> typesB,
  ) {
    final aHits = {for (final t in typesA) t: _typeEffectiveness(t, typesB)};
    final bHits = {for (final t in typesB) t: _typeEffectiveness(t, typesA)};
    final bestA = aHits.values.fold<double>(0.0, max);
    final bestB = bHits.values.fold<double>(0.0, max);

    final String verdict = bestA > bestB
        ? '${a.name} holds STAB Type Edge (${bestA}x vs ${bestB}x)'
        : bestB > bestA
            ? '${b.name} holds STAB Type Edge (${bestB}x vs ${bestA}x)'
            : 'Balanced STAB Matchup (${bestA}x each)';

    return Container(
      padding: const EdgeInsets.all(14),
      decoration: BoxDecoration(
        color: _surfaceCard,
        borderRadius: BorderRadius.circular(16),
        border: Border.all(color: _hairlineBorder),
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          const Row(
            children: [
              Icon(Icons.shield_outlined, color: _goldAmber, size: 18),
              SizedBox(width: 8),
              Text(
                'Head-to-Head STAB Matchup Verdict',
                maxLines: 1,
                softWrap: false,
                style: TextStyle(color: Colors.white, fontSize: 14, fontWeight: FontWeight.w800),
              ),
            ],
          ),
          const SizedBox(height: 8),
          Text(
            verdict,
            style: const TextStyle(color: _emeraldMint, fontSize: 12, fontWeight: FontWeight.w700),
          ),
          const SizedBox(height: 10),
          _buildStabRow('${a.name} STAB -> ${b.name}', aHits, _fighterACyan),
          const SizedBox(height: 8),
          _buildStabRow('${b.name} STAB -> ${a.name}', bHits, _fighterBCrimson),
        ],
      ),
    );
  }

  Widget _buildStabRow(String title, Map<String, double> stabMap, Color accent) {
    return Container(
      width: double.infinity,
      padding: const EdgeInsets.all(10),
      decoration: BoxDecoration(
        color: _bgCanvas,
        borderRadius: BorderRadius.circular(10),
        border: Border.all(color: _hairlineBorder),
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Text(
            title,
            maxLines: 1,
            overflow: TextOverflow.ellipsis,
            style: TextStyle(color: accent, fontSize: 11, fontWeight: FontWeight.w700),
          ),
          const SizedBox(height: 6),
          Wrap(
            spacing: 8,
            runSpacing: 6,
            children: stabMap.entries.map((e) {
              final mult = e.value;
              final Color pillColor = mult >= 2.0
                  ? _emeraldMint
                  : mult == 0.0
                      ? Colors.grey
                      : mult < 1.0
                          ? _fighterBCrimson
                          : Colors.white70;
              return Container(
                padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 4),
                decoration: BoxDecoration(
                  color: pillColor.withValues(alpha: 0.14),
                  borderRadius: BorderRadius.circular(8),
                  border: Border.all(color: pillColor.withValues(alpha: 0.45)),
                ),
                child: Text(
                  '${e.key} STAB: ${mult == mult.roundToDouble() ? mult.toInt() : mult}x',
                  maxLines: 1,
                  softWrap: false,
                  style: TextStyle(color: pillColor, fontSize: 11, fontWeight: FontWeight.w700),
                ),
              );
            }).toList(),
          ),
        ],
      ),
    );
  }

  Widget _buildLiveApiDeepSpecs(PokemonModel a, PokemonModel b) {
    return Container(
      padding: const EdgeInsets.all(14),
      decoration: BoxDecoration(
        color: _surfaceCard,
        borderRadius: BorderRadius.circular(16),
        border: Border.all(color: _hairlineBorder),
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Row(
            mainAxisAlignment: MainAxisAlignment.spaceBetween,
            children: [
              const Row(
                children: [
                  Icon(Icons.cloud_done_outlined, color: _emeraldMint, size: 18),
                  SizedBox(width: 8),
                  Text(
                    'Live PokéAPI v2 Deep Specs',
                    maxLines: 1,
                    softWrap: false,
                    style: TextStyle(color: Colors.white, fontSize: 14, fontWeight: FontWeight.w800),
                  ),
                ],
              ),
              IconButton(
                icon: const Icon(Icons.refresh, size: 18, color: _fighterACyan),
                tooltip: 'Force Refresh API',
                onPressed: () => _reloadPair(forceRefresh: true),
              ),
            ],
          ),
          Row(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Expanded(child: _buildSpecColumn(a, _fighterACyan)),
              const SizedBox(width: 10),
              Expanded(child: _buildSpecColumn(b, _fighterBCrimson)),
            ],
          ),
        ],
      ),
    );
  }

  Widget _buildSpecColumn(PokemonModel mon, Color accent) {
    return Container(
      padding: const EdgeInsets.all(10),
      decoration: BoxDecoration(
        color: _bgCanvas,
        borderRadius: BorderRadius.circular(10),
        border: Border.all(color: _hairlineBorder),
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Text(
            mon.name,
            maxLines: 1,
            overflow: TextOverflow.ellipsis,
            style: TextStyle(color: accent, fontSize: 12, fontWeight: FontWeight.w800),
          ),
          const SizedBox(height: 4),
          Text(
            'Height: ${mon.heightMeters} m · Weight: ${mon.weightKg} kg',
            style: const TextStyle(color: Colors.white70, fontSize: 11),
          ),
          Text(
            'Source: ${mon.fromOfflineCache ? "Offline JSON Cache" : "Live PokéAPI v2"}',
            style: const TextStyle(color: _emeraldMint, fontSize: 10, fontWeight: FontWeight.w600),
          ),
          const SizedBox(height: 6),
          Text(
            'Abilities: ${mon.abilities.join(", ")}',
            style: const TextStyle(color: Colors.white70, fontSize: 11),
          ),
          const SizedBox(height: 6),
          Text(
            mon.flavorText,
            maxLines: 3,
            overflow: TextOverflow.ellipsis,
            style: const TextStyle(color: Colors.white54, fontSize: 10.5, height: 1.35),
          ),
        ],
      ),
    );
  }

  Widget _buildSavedComparisonsSection(String nameA, String nameB) {
    return Container(
      padding: const EdgeInsets.all(14),
      decoration: BoxDecoration(
        color: _surfaceCard,
        borderRadius: BorderRadius.circular(16),
        border: Border.all(color: _hairlineBorder),
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Row(
            mainAxisAlignment: MainAxisAlignment.spaceBetween,
            children: [
              const Row(
                children: [
                  Icon(Icons.history, color: _fighterACyan, size: 18),
                  SizedBox(width: 8),
                  Text(
                    'Saved Comparisons (SQLite)',
                    maxLines: 1,
                    softWrap: false,
                    style: TextStyle(color: Colors.white, fontSize: 14, fontWeight: FontWeight.w800),
                  ),
                ],
              ),
              TextButton.icon(
                onPressed: () => _saveCurrentMatchup(nameA: nameA, nameB: nameB),
                icon: const Icon(Icons.add, size: 16, color: _fighterACyan),
                label: const Text('Save', style: TextStyle(color: _fighterACyan, fontSize: 12)),
              ),
            ],
          ),
          if (_loadingHistory)
            const Padding(
              padding: EdgeInsets.all(12),
              child: Center(child: CircularProgressIndicator(strokeWidth: 2)),
            )
          else if (_savedComparisons.isEmpty)
            const Padding(
              padding: EdgeInsets.symmetric(vertical: 12),
              child: Text(
                'Belum ada matchup tersimpan. Tekan tombol Save untuk menyimpan komparasi 1v1 + bukti foto ke SQLite & JSON.',
                style: TextStyle(color: Colors.white54, fontSize: 12),
              ),
            )
          else
            ..._savedComparisons.map((item) {
              final hasPhoto = item.photoPath != null && File(item.photoPath!).existsSync();
              return Container(
                margin: const EdgeInsets.only(top: 8),
                decoration: BoxDecoration(
                  color: _bgCanvas,
                  borderRadius: BorderRadius.circular(10),
                  border: Border.all(color: _hairlineBorder),
                ),
                child: ListTile(
                  dense: true,
                  leading: hasPhoto
                      ? ClipRRect(
                          borderRadius: BorderRadius.circular(6),
                          child: Image.file(
                            File(item.photoPath!),
                            width: 36,
                            height: 36,
                            fit: BoxFit.cover,
                          ),
                        )
                      : const Icon(Icons.compare_arrows, color: _goldAmber, size: 20),
                  title: Text(
                    'Dex #${item.fighterAId.toString().padLeft(4, '0')} vs #${item.fighterBId.toString().padLeft(4, '0')}',
                    style: const TextStyle(
                      color: Colors.white,
                      fontSize: 13,
                      fontWeight: FontWeight.w700,
                    ),
                  ),
                  subtitle: item.note.isNotEmpty
                      ? Text(item.note, style: const TextStyle(color: Colors.white54, fontSize: 11))
                      : null,
                  onTap: () {
                    setState(() {
                      _fighterAId = item.fighterAId;
                      _fighterBId = item.fighterBId;
                      _pairFuture = _apiService.fetchVersusPair(_fighterAId, _fighterBId);
                    });
                  },
                  trailing: IconButton(
                    icon: const Icon(Icons.delete_outline, color: _fighterBCrimson, size: 18),
                    onPressed: () => _deleteComparison(item),
                  ),
                ),
              );
            }),
        ],
      ),
    );
  }
}
