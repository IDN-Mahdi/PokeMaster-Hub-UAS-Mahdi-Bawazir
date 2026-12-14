import 'dart:io';
import 'package:flutter/material.dart';
import 'models/pokemon_model.dart';
import 'screens/versus_compare_screen.dart';
import 'services/device_capability_service.dart';
import 'services/persistence_service.dart';
import 'services/pokeapi_service.dart';

Future<void> main() async {
  WidgetsFlutterBinding.ensureInitialized();
  await DeviceCapabilityService.instance.initNotifications();
  runApp(const PokeMasterApp());
}

class PokeMasterApp extends StatelessWidget {
  const PokeMasterApp({super.key});

  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      title: 'PokéMaster Hub: National 1025 & HGSS Tactical Suite',
      debugShowCheckedModeBanner: false,
      theme: ThemeData.dark().copyWith(
        scaffoldBackgroundColor: const Color(0xFF0B101D),
        cardColor: const Color(0xFF141C2F),
        colorScheme: const ColorScheme.dark(
          primary: Color(0xFF38BDF8),
          secondary: Color(0xFFFBBF24),
          surface: Color(0xFF141C2F),
        ),
      ),
      initialRoute: '/',
      routes: {
        '/': (context) => const MainShellScreen(),
        '/party-lab': (context) => const PartyLabScreen(),
      },
      // Named Route dengan Parameter Passing untuk Halaman Baru UAS: Versus Compare Lab
      onGenerateRoute: (settings) {
        if (settings.name == '/versus-compare') {
          final int? initialId = settings.arguments as int?;
          return MaterialPageRoute(
            settings: settings,
            builder: (_) => VersusCompareScreen(initialPokemonId: initialId),
          );
        }
        return null;
      },
    );
  }
}

/// Halaman Induk dengan Tactical Navigation Drawer + BottomNavigationBar (5 Tab)
class MainShellScreen extends StatefulWidget {
  const MainShellScreen({super.key});

  @override
  State<MainShellScreen> createState() => _MainShellScreenState();
}

class _MainShellScreenState extends State<MainShellScreen> {
  int _selectedIndex = 0;
  final PersistenceService _persistence = PersistenceService();
  String _typeEra = 'GEN6_9_18T';
  Map<int, String> _ratings = {};

  @override
  void initState() {
    super.initState();
    _loadInitialPersistence();
  }

  Future<void> _loadInitialPersistence() async {
    try {
      final era = await _persistence.getTypeEra();
      final savedRatings = await _persistence.getAllRatings();
      if (!mounted) return;
      setState(() {
        _typeEra = era;
        _ratings = savedRatings;
      });
    } catch (e) {
      if (!mounted) return;
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(content: Text('Gagal memuat data lokal: $e')),
      );
    }
  }

  Future<void> _toggleFavorite(int pokemonId) async {
    try {
      final nextStatus = _ratings[pokemonId] == 'LIKE' ? 'NONE' : 'LIKE';
      await _persistence.upsertRating(pokemonId, nextStatus, ['Favorite'], 'S');
      await _persistence.syncAutosaveSnapshot();
      if (!mounted) return;
      setState(() {
        _ratings[pokemonId] = nextStatus;
      });
    } catch (e) {
      if (!mounted) return;
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(content: Text('Gagal menyimpan favorit: $e')),
      );
    }
  }

  Future<void> _cycleEra() async {
    const order = ['GEN1_15T', 'GEN2_5_17T', 'GEN6_9_18T'];
    final next = order[(order.indexOf(_typeEra) + 1) % order.length];
    try {
      await _persistence.saveTypeEra(next);
      if (!mounted) return;
      setState(() => _typeEra = next);
    } catch (e) {
      if (!mounted) return;
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(content: Text('Gagal mengubah era: $e')),
      );
    }
  }

  String _eraLabel(String key) {
    switch (key) {
      case 'GEN1_15T':
        return 'Gen 1 (15T)';
      case 'GEN2_5_17T':
        return 'Gen 2-5 (17T)';
      default:
        return 'Gen 6-9 (18T)';
    }
  }

  void _openVersusCompare({int? initialPokemonId}) {
    Navigator.pushNamed(
      context,
      '/versus-compare',
      arguments: initialPokemonId,
    );
  }

  @override
  Widget build(BuildContext context) {
    final pages = [
      NationalDexGridPage(
        ratings: _ratings,
        onToggleFavorite: _toggleFavorite,
      ),
      const JohtoCuratorPage(),
      const PartyLabScreen(),
      MatchupQuickPage(onOpenVersus: () => _openVersusCompare()),
      const TrainerProfileScreen(),
    ];

    return Scaffold(
      drawer: _buildTacticalDrawer(),
      appBar: AppBar(
        backgroundColor: const Color(0xFF101727),
        elevation: 0,
        title: const Text(
          'PokéMaster Hub',
          maxLines: 1,
          softWrap: false,
          overflow: TextOverflow.ellipsis,
          style: TextStyle(fontWeight: FontWeight.w800),
        ),
        actions: [
          IconButton(
            tooltip: 'Versus Compare Lab (1v1)',
            icon: const Icon(Icons.compare_arrows, color: Color(0xFF38BDF8)),
            onPressed: () => _openVersusCompare(),
          ),
          TextButton(
            onPressed: _cycleEra,
            child: Text(
              _eraLabel(_typeEra),
              maxLines: 1,
              softWrap: false,
              style: const TextStyle(color: Color(0xFFFBBF24), fontSize: 12, fontWeight: FontWeight.w700),
            ),
          ),
        ],
      ),
      body: pages[_selectedIndex],
      bottomNavigationBar: BottomNavigationBar(
        type: BottomNavigationBarType.fixed,
        currentIndex: _selectedIndex,
        backgroundColor: const Color(0xFF101727),
        selectedItemColor: const Color(0xFF38BDF8),
        unselectedItemColor: const Color(0xFF64748B),
        onTap: (idx) => setState(() => _selectedIndex = idx),
        items: const [
          BottomNavigationBarItem(icon: Icon(Icons.grid_view), label: 'Pokédex'),
          BottomNavigationBarItem(icon: Icon(Icons.auto_awesome_mosaic), label: 'Johto'),
          BottomNavigationBarItem(icon: Icon(Icons.groups), label: 'Party Lab'),
          BottomNavigationBarItem(icon: Icon(Icons.shield_outlined), label: 'Matchup'),
          BottomNavigationBarItem(icon: Icon(Icons.person_outline), label: 'Trainer'),
        ],
      ),
    );
  }

  /// Global Slide-Out Tactical Navigation Drawer (Akses Cepat Halaman Baru UAS)
  Drawer _buildTacticalDrawer() {
    return Drawer(
      backgroundColor: const Color(0xFF101727),
      child: SafeArea(
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Container(
              width: double.infinity,
              padding: const EdgeInsets.all(20),
              decoration: const BoxDecoration(
                gradient: LinearGradient(
                  begin: Alignment.topLeft,
                  end: Alignment.bottomRight,
                  colors: [Color(0xFF1B2748), Color(0xFF101727)],
                ),
                border: Border(bottom: BorderSide(color: Color(0x0DFFFFFF))),
              ),
              child: const Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Icon(Icons.catching_pokemon, color: Color(0xFF38BDF8), size: 32),
                  SizedBox(height: 10),
                  Text(
                    'PokéMaster Hub',
                    style: TextStyle(color: Color(0xFFF8FAFC), fontSize: 18, fontWeight: FontWeight.w800),
                  ),
                  SizedBox(height: 2),
                  Text(
                    'National 1025 & Tactical Suite · Final UAS',
                    style: TextStyle(color: Color(0xFF94A3B8), fontSize: 11),
                  ),
                ],
              ),
            ),
            const SizedBox(height: 12),
            Padding(
              padding: const EdgeInsets.symmetric(horizontal: 12),
              child: Material(
                color: const Color(0xFF1D2740),
                borderRadius: BorderRadius.circular(16),
                child: ListTile(
                  shape: RoundedRectangleBorder(
                    borderRadius: BorderRadius.circular(16),
                  ),
                  leading: const Icon(Icons.compare_arrows, color: Color(0xFF38BDF8)),
                  title: const Text(
                    'Versus Compare Lab',
                    maxLines: 1,
                    overflow: TextOverflow.ellipsis,
                    style: TextStyle(color: Color(0xFFF8FAFC), fontWeight: FontWeight.w800, fontSize: 14),
                  ),
                  subtitle: const Text(
                    '1v1 Head-to-Head Stats & STAB',
                    style: TextStyle(color: Color(0xFF94A3B8), fontSize: 11),
                  ),
                  trailing: Container(
                    padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 3),
                    decoration: BoxDecoration(
                      gradient: const LinearGradient(
                        colors: [Color(0xFFFBBF24), Color(0xFFF97316)],
                      ),
                      borderRadius: BorderRadius.circular(999),
                    ),
                    child: const Text(
                      'NEW',
                      style: TextStyle(color: Color(0xFF090D16), fontSize: 9.5, fontWeight: FontWeight.w900),
                    ),
                  ),
                  onTap: () {
                    Navigator.pop(context);
                    _openVersusCompare();
                  },
                ),
              ),
            ),
            const Divider(color: Color(0x0DFFFFFF), height: 24),
            ListTile(
              leading: const Icon(Icons.grid_view, color: Colors.white70),
              title: const Text('National Pokédex (Picker & Tracker)'),
              onTap: () {
                Navigator.pop(context);
                setState(() => _selectedIndex = 0);
              },
            ),
            ListTile(
              leading: const Icon(Icons.groups, color: Colors.white70),
              title: const Text('6-Slot Party Lab'),
              onTap: () {
                Navigator.pop(context);
                setState(() => _selectedIndex = 2);
              },
            ),
            ListTile(
              leading: const Icon(Icons.shield_outlined, color: Colors.white70),
              title: const Text('Matchup Calculator'),
              onTap: () {
                Navigator.pop(context);
                setState(() => _selectedIndex = 3);
              },
            ),
            ListTile(
              leading: const Icon(Icons.person_outline, color: Colors.white70),
              title: const Text('Trainer Passport & Device Alerts'),
              onTap: () {
                Navigator.pop(context);
                setState(() => _selectedIndex = 4);
              },
            ),
            const Spacer(),
            ListTile(
              leading: const Icon(Icons.save_alt, color: Color(0xFF10B981)),
              title: const Text('Sync Backup JSON Sekarang'),
              onTap: () async {
                Navigator.pop(context);
                await _persistence.syncAutosaveSnapshot();
                if (!mounted) return;
                ScaffoldMessenger.of(context).showSnackBar(
                  const SnackBar(content: Text('pokemaster_autosave.json berhasil disinkronkan')),
                );
              },
            ),
          ],
        ),
      ),
    );
  }
}

/// Trainer profile screen with custom photo and local alert trigger.
class TrainerProfileScreen extends StatefulWidget {
  const TrainerProfileScreen({super.key});

  @override
  State<TrainerProfileScreen> createState() => _TrainerProfileScreenState();
}

class _TrainerProfileScreenState extends State<TrainerProfileScreen> {
  static const Color _bgCanvas = Color(0xFF0B101D);
  static const Color _surfaceCard = Color(0xFF141C2F);
  static const Color _hairlineBorder = Color(0x0DFFFFFF);
  static const Color _accentCyan = Color(0xFF38BDF8);
  static const Color _accentAmber = Color(0xFFFBBF24);

  final PersistenceService _persistence = PersistenceService();
  final DeviceCapabilityService _deviceService = DeviceCapabilityService.instance;

  String? _avatarPath;
  int _avatarVersion = 0;
  bool _isProcessing = false;

  @override
  void initState() {
    super.initState();
    _loadTrainerAvatar();
  }

  Future<void> _loadTrainerAvatar() async {
    try {
      final path = await _persistence.getTrainerAvatarPath();
      if (!mounted) return;
      setState(() => _avatarPath = path);
    } catch (_) {}
  }

  void _showSnack(String msg) {
    ScaffoldMessenger.of(context).showSnackBar(
      SnackBar(content: Text(msg), behavior: SnackBarBehavior.floating),
    );
  }

  void _showSettingsDialog(String title, String message) {
    showDialog<void>(
      context: context,
      builder: (ctx) => AlertDialog(
        backgroundColor: _surfaceCard,
        shape: RoundedRectangleBorder(
          borderRadius: BorderRadius.circular(16),
          side: const BorderSide(color: _hairlineBorder),
        ),
        title: Text(title, style: const TextStyle(color: Colors.white, fontSize: 15, fontWeight: FontWeight.w800)),
        content: Text(message, style: const TextStyle(color: Colors.white70, fontSize: 13)),
        actions: [
          TextButton(onPressed: () => Navigator.pop(ctx), child: const Text('Tutup')),
          ElevatedButton.icon(
            style: ElevatedButton.styleFrom(backgroundColor: _accentCyan, foregroundColor: Colors.black),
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

  Future<void> _handleAvatarAction(String action) async {
    if (action == 'reset') {
      setState(() => _isProcessing = true);
      if (_avatarPath != null) {
        await FileImage(File(_avatarPath!)).evict();
      }
      await _deviceService.deleteInternalImage(_avatarPath);
      await _persistence.saveTrainerAvatarPath(null);
      if (!mounted) return;
      setState(() {
        _avatarPath = null;
        _avatarVersion++;
        _isProcessing = false;
      });
      _showSnack('Avatar Trainer dikembalikan ke bawaan.');
      return;
    }

    setState(() => _isProcessing = true);
    final result = action == 'camera'
        ? await _deviceService.pickImageFromCamera(targetFileName: 'trainer_avatar.jpg')
        : await _deviceService.pickImageFromGallery(targetFileName: 'trainer_avatar.jpg');

    if (!mounted) return;
    if (result.isSuccess && result.data != null) {
      await FileImage(File(result.data!)).evict();
      await _persistence.saveTrainerAvatarPath(result.data);
      if (!mounted) return;
      setState(() {
        _avatarPath = result.data;
        _avatarVersion++;
        _isProcessing = false;
      });
      _showSnack(result.message);
    } else {
      setState(() => _isProcessing = false);
      if (result.status == DeviceActionStatus.permanentlyDenied) {
        _showSettingsDialog('Izin Akses Ditolak Permanen', result.message);
      } else {
        _showSnack(result.message);
      }
    }
  }

  void _openPhotoSourceSheet() {
    showModalBottomSheet<void>(
      context: context,
      backgroundColor: _surfaceCard,
      shape: const RoundedRectangleBorder(
        borderRadius: BorderRadius.vertical(top: Radius.circular(20)),
      ),
      builder: (ctx) => SafeArea(
        child: Padding(
          padding: const EdgeInsets.fromLTRB(16, 16, 16, 20),
          child: Column(
            mainAxisSize: MainAxisSize.min,
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              const Text(
                'Custom Trainer Portrait',
                style: TextStyle(color: Colors.white, fontSize: 16, fontWeight: FontWeight.w800),
              ),
              const SizedBox(height: 4),
              const Text(
                'Disalin ke direktori internal aplikasi agar tahan offline & restart.',
                style: TextStyle(color: Colors.white54, fontSize: 12),
              ),
              const SizedBox(height: 12),
              ListTile(
                leading: const Icon(Icons.photo_camera, color: _accentCyan),
                title: const Text('Take Photo (Camera)', style: TextStyle(color: Colors.white)),
                onTap: () {
                  Navigator.pop(ctx);
                  _handleAvatarAction('camera');
                },
              ),
              ListTile(
                leading: const Icon(Icons.photo_library, color: _accentAmber),
                title: const Text('Choose from Gallery', style: TextStyle(color: Colors.white)),
                onTap: () {
                  Navigator.pop(ctx);
                  _handleAvatarAction('gallery');
                },
              ),
              if (_avatarPath != null)
                ListTile(
                  leading: const Icon(Icons.restart_alt, color: Color(0xFFF43F5E)),
                  title: const Text('Reset to Default Avatar', style: TextStyle(color: Color(0xFFF43F5E))),
                  onTap: () {
                    Navigator.pop(ctx);
                    _handleAvatarAction('reset');
                  },
                ),
            ],
          ),
        ),
      ),
    );
  }

  Future<void> _triggerTestBattleAlert() async {
    final res = await _deviceService.showLocalNotification(
      'PokéMaster Tactical Alert',
      'Battle Ready! Uji notifikasi lokal PokéMaster Hub berhasil dijalankan.',
    );
    if (!mounted) return;
    if (res.status == DeviceActionStatus.permanentlyDenied) {
      _showSettingsDialog('Izin Notifikasi Ditolak Permanen', res.message);
    } else {
      _showSnack(res.message);
    }
  }

  @override
  Widget build(BuildContext context) {
    final bool hasCustomFile = _avatarPath != null && File(_avatarPath!).existsSync();
    return ListView(
      padding: const EdgeInsets.all(16),
      children: [
        Container(
          padding: const EdgeInsets.all(18),
          decoration: BoxDecoration(
            gradient: const LinearGradient(
              begin: Alignment.topLeft,
              end: Alignment.bottomRight,
              colors: [Color(0xFF1B2748), Color(0xFF141C2F)],
            ),
            borderRadius: BorderRadius.circular(22),
            border: Border.all(color: _hairlineBorder),
          ),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Row(
                children: [
                  GestureDetector(
                    onTap: _openPhotoSourceSheet,
                    child: Stack(
                      alignment: Alignment.center,
                      children: [
                        Container(
                          width: 70,
                          height: 70,
                          padding: const EdgeInsets.all(2.5),
                          decoration: const BoxDecoration(
                            shape: BoxShape.circle,
                            gradient: LinearGradient(
                              colors: [_accentCyan, _accentAmber],
                            ),
                          ),
                          child: ClipOval(
                            child: Container(
                              color: _bgCanvas,
                              child: hasCustomFile
                                  ? Image.file(
                                      File(_avatarPath!),
                                      fit: BoxFit.cover,
                                      key: ValueKey('$_avatarPath-$_avatarVersion'),
                                    )
                                  : const Icon(Icons.person, color: _accentCyan, size: 34),
                            ),
                          ),
                        ),
                        if (_isProcessing)
                          const CircularProgressIndicator(strokeWidth: 2, color: _accentCyan),
                      ],
                    ),
                  ),
                  const SizedBox(width: 14),
                  const Expanded(
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        Text(
                          'Trainer Passport',
                          style: TextStyle(color: _accentAmber, fontSize: 11, fontWeight: FontWeight.w700),
                        ),
                        SizedBox(height: 2),
                        Text(
                          'Mahdi Bawazir',
                          style: TextStyle(color: Color(0xFFF8FAFC), fontSize: 18, fontWeight: FontWeight.w800),
                        ),
                        Text(
                          'NIM 240605110021 · National 1025 Tactician',
                          style: TextStyle(color: Color(0xFF94A3B8), fontSize: 11),
                        ),
                      ],
                    ),
                  ),
                ],
              ),
              const SizedBox(height: 16),
              Row(
                children: [
                  Expanded(
                    child: ElevatedButton.icon(
                      style: ElevatedButton.styleFrom(
                        backgroundColor: _accentCyan.withOpacity(0.16),
                        foregroundColor: _accentCyan,
                        elevation: 0,
                        shape: const StadiumBorder(),
                      ),
                      onPressed: _isProcessing ? null : _openPhotoSourceSheet,
                      icon: const Icon(Icons.photo_camera, size: 16),
                      label: const Text('Change Photo', maxLines: 1, softWrap: false),
                    ),
                  ),
                  const SizedBox(width: 10),
                  Expanded(
                    child: ElevatedButton.icon(
                      style: ElevatedButton.styleFrom(
                        backgroundColor: _accentAmber.withOpacity(0.16),
                        foregroundColor: _accentAmber,
                        elevation: 0,
                        shape: const StadiumBorder(),
                      ),
                      onPressed: _triggerTestBattleAlert,
                      icon: const Icon(Icons.notifications_active, size: 16),
                      label: const Text('Battle Alert', maxLines: 1, softWrap: false),
                    ),
                  ),
                ],
              ),
            ],
          ),
        ),
      ],
    );
  }
}

/// National Pokédex grid (1025 species).
class NationalDexGridPage extends StatelessWidget {
  final Map<int, String> ratings;
  final Future<void> Function(int) onToggleFavorite;

  const NationalDexGridPage({
    super.key,
    required this.ratings,
    required this.onToggleFavorite,
  });

  @override
  Widget build(BuildContext context) {
    return GridView.builder(
      padding: const EdgeInsets.all(12),
      gridDelegate: const SliverGridDelegateWithFixedCrossAxisCount(
        crossAxisCount: 2,
        childAspectRatio: 0.85,
        crossAxisSpacing: 10,
        mainAxisSpacing: 10,
      ),
      itemCount: 1025,
      itemBuilder: (context, index) {
        final id = index + 1;
        final isLiked = ratings[id] == 'LIKE';
        return Card(
          shape: RoundedRectangleBorder(
            borderRadius: BorderRadius.circular(14),
            side: const BorderSide(color: Color(0x14FFFFFF)),
          ),
          child: InkWell(
            borderRadius: BorderRadius.circular(14),
            onTap: () {
              Navigator.push(
                context,
                MaterialPageRoute(
                  builder: (_) => PokemonDetailScreen(pokemonId: id),
                ),
              );
            },
            child: Column(
              mainAxisAlignment: MainAxisAlignment.center,
              children: [
                Text(
                  '#${id.toString().padLeft(4, '0')}',
                  style: const TextStyle(color: Colors.grey, fontSize: 12),
                ),
                Image.network(
                  'https://raw.githubusercontent.com/PokeAPI/sprites/master/sprites/pokemon/$id.png',
                  width: 84,
                  height: 84,
                ),
                IconButton(
                  icon: Icon(
                    isLiked ? Icons.favorite : Icons.favorite_border,
                    color: isLiked ? Colors.amber : Colors.white54,
                  ),
                  onPressed: () => onToggleFavorite(id),
                ),
              ],
            ),
          ),
        );
      },
    );
  }
}

/// Johto HGSS curator overview.
class JohtoCuratorPage extends StatelessWidget {
  const JohtoCuratorPage({super.key});

  @override
  Widget build(BuildContext context) {
    return ListView(
      padding: const EdgeInsets.all(16),
      children: const [
        ListTile(
          leading: Icon(Icons.account_tree_outlined, color: Color(0xFF38BDF8)),
          title: Text('129 Johto Evolution Families'),
          subtitle: Text('Seen, Caught, Unwanted, & Favorite Matrix'),
        ),
        ListTile(
          leading: Icon(Icons.view_module_outlined, color: Color(0xFFF59E0B)),
          title: Text('17/18 Type Specialists Board'),
          subtitle: Text('Quick Set All & Dual-Type Slot Transfer'),
        ),
        ListTile(
          leading: Icon(Icons.checklist, color: Color(0xFF10B981)),
          title: Text('256 Johto Pokédex Tracker'),
          subtitle: Text('Real-time Caught / Seen / Uncaught Progress'),
        ),
      ],
    );
  }
}

/// Party Lab screen.
class PartyLabScreen extends StatelessWidget {
  const PartyLabScreen({super.key});

  @override
  Widget build(BuildContext context) {
    return const Center(
      child: Padding(
        padding: EdgeInsets.all(20),
        child: Text(
          '6-Slot Party Lab: Interactive Threat Radar, Coverage Matrix, & Shiny Tracker',
          textAlign: TextAlign.center,
        ),
      ),
    );
  }
}

/// Matchup quick entry to Versus Compare Lab.
class MatchupQuickPage extends StatelessWidget {
  final VoidCallback onOpenVersus;
  const MatchupQuickPage({super.key, required this.onOpenVersus});

  @override
  Widget build(BuildContext context) {
    return Center(
      child: Padding(
        padding: const EdgeInsets.all(24),
        child: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            const Icon(Icons.compare_arrows, size: 48, color: Color(0xFF38BDF8)),
            const SizedBox(height: 12),
            const Text(
              'Matchup & 1v1 Head-to-Head Lab',
              style: TextStyle(fontSize: 17, fontWeight: FontWeight.w800),
            ),
            const SizedBox(height: 8),
            const Text(
              'Bandingkan dua spesies secara langsung dengan mirror Base Stats, Speed Tier Verdict, dan kalkulasi STAB.',
              textAlign: TextAlign.center,
              style: TextStyle(color: Colors.white60, fontSize: 13),
            ),
            const SizedBox(height: 16),
            ElevatedButton.icon(
              style: ElevatedButton.styleFrom(
                backgroundColor: const Color(0xFF38BDF8),
                foregroundColor: Colors.black,
              ),
              onPressed: onOpenVersus,
              icon: const Icon(Icons.compare_arrows),
              label: const Text('Buka Versus Compare Lab'),
            ),
          ],
        ),
      ),
    );
  }
}

/// RUTE DETAIL SPESIES: FutureBuilder 3-State + Tombol Kontekstual "Compare 1v1"
class PokemonDetailScreen extends StatefulWidget {
  final int pokemonId;
  const PokemonDetailScreen({super.key, required this.pokemonId});

  @override
  State<PokemonDetailScreen> createState() => _PokemonDetailScreenState();
}

class _PokemonDetailScreenState extends State<PokemonDetailScreen> {
  final PokeApiService _apiService = PokeApiService();
  late Future<PokemonModel> _pokemonFuture;

  @override
  void initState() {
    super.initState();
    _pokemonFuture = _apiService.fetchPokemonDetail(widget.pokemonId);
  }

  void _refreshFromApi() {
    setState(() {
      _pokemonFuture = _apiService.fetchPokemonDetail(
        widget.pokemonId,
        forceRefresh: true,
      );
    });
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(
        title: Text('Detail Pokémon #${widget.pokemonId}'),
        actions: [
          IconButton(
            icon: const Icon(Icons.refresh),
            onPressed: _refreshFromApi,
          ),
        ],
      ),
      body: FutureBuilder<PokemonModel>(
        future: _pokemonFuture,
        builder: (context, snapshot) {
          if (snapshot.connectionState == ConnectionState.waiting) {
            return const Center(
              child: CircularProgressIndicator(color: Color(0xFF38BDF8)),
            );
          }
          if (snapshot.hasError) {
            return Center(
              child: Padding(
                padding: const EdgeInsets.all(24.0),
                child: Column(
                  mainAxisSize: MainAxisSize.min,
                  children: [
                    Text(
                      'Gagal memuat data API:\n${snapshot.error}',
                      textAlign: TextAlign.center,
                      style: const TextStyle(color: Colors.redAccent),
                    ),
                    const SizedBox(height: 12),
                    ElevatedButton(
                      onPressed: _refreshFromApi,
                      child: const Text('Coba Lagi'),
                    ),
                  ],
                ),
              ),
            );
          }
          final pokemon = snapshot.data!;
          return ListView(
            padding: const EdgeInsets.all(16),
            children: [
              Center(
                child: Image.network(pokemon.spriteUrl, height: 160),
              ),
              const SizedBox(height: 12),
              Text(
                '${pokemon.name} (BST ${pokemon.bst})',
                textAlign: TextAlign.center,
                style: const TextStyle(fontSize: 22, fontWeight: FontWeight.bold),
              ),
              const SizedBox(height: 6),
              Text(
                'Tipe: ${pokemon.types.join(" / ")} | Tinggi: ${pokemon.heightMeters} m | Berat: ${pokemon.weightKg} kg',
                textAlign: TextAlign.center,
              ),
              const SizedBox(height: 14),
              SizedBox(
                width: double.infinity,
                child: ElevatedButton.icon(
                  style: ElevatedButton.styleFrom(
                    backgroundColor: const Color(0xFF38BDF8),
                    foregroundColor: Colors.black,
                    padding: const EdgeInsets.symmetric(vertical: 12),
                    shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(12)),
                  ),
                  icon: const Icon(Icons.compare_arrows),
                  label: const Text(
                    'Compare 1v1',
                    style: TextStyle(fontWeight: FontWeight.w800),
                  ),
                  onPressed: () {
                    Navigator.pushNamed(
                      context,
                      '/versus-compare',
                      arguments: pokemon.id,
                    );
                  },
                ),
              ),
              const SizedBox(height: 12),
              Card(
                child: Padding(
                  padding: const EdgeInsets.all(12),
                  child: Text(pokemon.flavorText),
                ),
              ),
            ],
          );
        },
      ),
    );
  }
}
