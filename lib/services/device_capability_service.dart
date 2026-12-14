import 'dart:io';
import 'package:flutter/services.dart';
import 'package:flutter_local_notifications/flutter_local_notifications.dart';
import 'package:image_picker/image_picker.dart';
import 'package:path_provider/path_provider.dart';
import 'package:permission_handler/permission_handler.dart';

/// Status terstruktur hasil eksekusi Device Capabilities & Runtime Permission
enum DeviceActionStatus {
  success,
  denied,
  permanentlyDenied,
  cancelled,
  unavailable,
  error,
}

class DeviceActionResult<T> {
  final DeviceActionStatus status;
  final T? data;
  final String message;

  const DeviceActionResult({
    required this.status,
    this.data,
    required this.message,
  });

  bool get isSuccess => status == DeviceActionStatus.success;
}

/// Layanan Device Capabilities (Kamera, Galeri, Internal File Copy, & Notifikasi Lokal)
/// Dilengkapi Runtime Permission Handling 3 kondisi (Granted / Denied / Permanently Denied)
class DeviceCapabilityService {
  DeviceCapabilityService._();
  static final DeviceCapabilityService instance = DeviceCapabilityService._();

  static const String notificationChannelId = 'pokemaster_tactical_channel';
  static const String notificationChannelName = 'PokéMaster Tactical Alerts';
  static const String notificationChannelDesc =
      'Notifikasi lokal penyimpanan Matchup 1v1 dan Battle Alert PokéMaster Hub.';

  final ImagePicker _picker = ImagePicker();
  final FlutterLocalNotificationsPlugin _notifications =
      FlutterLocalNotificationsPlugin();
  bool _notificationsInitialized = false;

  /// Inisialisasi channel notifikasi lokal (dipanggil saat startup)
  Future<void> initNotifications() async {
    if (_notificationsInitialized) return;
    try {
      const androidInit = AndroidInitializationSettings('@mipmap/ic_launcher');
      const darwinInit = DarwinInitializationSettings();
      const initSettings = InitializationSettings(
        android: androidInit,
        iOS: darwinInit,
      );
      await _notifications.initialize(initSettings);

      final androidPlugin = _notifications
          .resolvePlatformSpecificImplementation<
              AndroidFlutterLocalNotificationsPlugin>();
      await androidPlugin?.createNotificationChannel(
        const AndroidNotificationChannel(
          notificationChannelId,
          notificationChannelName,
          description: notificationChannelDesc,
          importance: Importance.defaultImportance,
        ),
      );
      _notificationsInitialized = true;
    } catch (_) {
      // Aman jika berjalan di lingkungan tanpa platform channel aktif
    }
  }

  /// Menampilkan Notifikasi Lokal dengan pengecekan Permission.notification (Android 13+)
  Future<DeviceActionResult<void>> showLocalNotification(
    String title,
    String body,
  ) async {
    try {
      await initNotifications();
      final status = await Permission.notification.request();

      if (status.isPermanentlyDenied || status.isRestricted) {
        return const DeviceActionResult(
          status: DeviceActionStatus.permanentlyDenied,
          message:
              'Izin notifikasi ditolak permanen. Buka Pengaturan Aplikasi untuk mengaktifkan Battle Alert lokal.',
        );
      }
      if (!status.isGranted) {
        return const DeviceActionResult(
          status: DeviceActionStatus.denied,
          message:
              'Izin notifikasi ditolak. Aktifkan izin notifikasi untuk menerima konfirmasi lokal.',
        );
      }

      const androidDetails = AndroidNotificationDetails(
        notificationChannelId,
        notificationChannelName,
        channelDescription: notificationChannelDesc,
        importance: Importance.defaultImportance,
        priority: Priority.defaultPriority,
      );
      const details = NotificationDetails(
        android: androidDetails,
        iOS: DarwinNotificationDetails(),
      );

      final notifId = DateTime.now().millisecondsSinceEpoch & 0x7FFFFFFF;
      await _notifications.show(notifId, title, body, details);

      return const DeviceActionResult(
        status: DeviceActionStatus.success,
        message: 'Notifikasi lokal berhasil ditampilkan.',
      );
    } catch (e) {
      return DeviceActionResult(
        status: DeviceActionStatus.error,
        message: 'Gagal menampilkan notifikasi lokal: $e',
      );
    }
  }

  /// Mengambil foto langsung dari Kamera perangkat dan menyalinnya ke direktori internal
  Future<DeviceActionResult<String>> pickImageFromCamera({
    required String targetFileName,
  }) async {
    try {
      final status = await Permission.camera.request();
      if (status.isPermanentlyDenied || status.isRestricted) {
        return const DeviceActionResult(
          status: DeviceActionStatus.permanentlyDenied,
          message:
              'Izin kamera ditolak permanen. Buka Pengaturan Aplikasi untuk mengaktifkan akses kamera.',
        );
      }
      if (!status.isGranted) {
        return const DeviceActionResult(
          status: DeviceActionStatus.denied,
          message:
              'Izin kamera ditolak. Aktifkan izin kamera untuk mengambil foto secara langsung.',
        );
      }

      final XFile? picked = await _picker.pickImage(
        source: ImageSource.camera,
        imageQuality: 85,
        maxWidth: 1280,
      );
      if (picked == null) {
        return const DeviceActionResult(
          status: DeviceActionStatus.cancelled,
          message: 'Pengambilan foto dibatalkan.',
        );
      }

      final persistedPath = await _copyToInternalDocuments(picked, targetFileName);
      return DeviceActionResult(
        status: DeviceActionStatus.success,
        data: persistedPath,
        message: 'Foto kamera berhasil disimpan ke penyimpanan internal aplikasi.',
      );
    } on PlatformException catch (e) {
      if (e.code == 'camera_access_denied') {
        return const DeviceActionResult(
          status: DeviceActionStatus.denied,
          message: 'Akses kamera ditolak oleh sistem.',
        );
      }
      return DeviceActionResult(
        status: DeviceActionStatus.unavailable,
        message: 'Kamera tidak tersedia pada perangkat ini (${e.code}).',
      );
    } catch (e) {
      return DeviceActionResult(
        status: DeviceActionStatus.error,
        message: 'Gagal membuka kamera: $e',
      );
    }
  }

  /// Memilih foto dari Galeri perangkat dan menyalinnya ke direktori internal
  Future<DeviceActionResult<String>> pickImageFromGallery({
    required String targetFileName,
  }) async {
    try {
      PermissionStatus status = await Permission.photos.request();
      if (!status.isGranted && !status.isLimited && Platform.isAndroid) {
        final legacyStatus = await Permission.storage.request();
        if (legacyStatus.isGranted) {
          status = legacyStatus;
        }
      }

      if (status.isPermanentlyDenied || status.isRestricted) {
        return const DeviceActionResult(
          status: DeviceActionStatus.permanentlyDenied,
          message:
              'Izin galeri ditolak permanen. Buka Pengaturan Aplikasi untuk mengizinkan akses foto.',
        );
      }
      if (!status.isGranted && !status.isLimited) {
        return const DeviceActionResult(
          status: DeviceActionStatus.denied,
          message:
              'Izin galeri ditolak. Izinkan akses foto agar dapat memilih gambar dari perangkat.',
        );
      }

      final XFile? picked = await _picker.pickImage(
        source: ImageSource.gallery,
        imageQuality: 85,
        maxWidth: 1280,
      );
      if (picked == null) {
        return const DeviceActionResult(
          status: DeviceActionStatus.cancelled,
          message: 'Pemilihan foto dari galeri dibatalkan.',
        );
      }

      final persistedPath = await _copyToInternalDocuments(picked, targetFileName);
      return DeviceActionResult(
        status: DeviceActionStatus.success,
        data: persistedPath,
        message: 'Foto galeri berhasil disalin ke penyimpanan internal aplikasi.',
      );
    } on PlatformException catch (e) {
      return DeviceActionResult(
        status: DeviceActionStatus.unavailable,
        message: 'Galeri tidak tersedia pada perangkat (${e.code}).',
      );
    } catch (e) {
      return DeviceActionResult(
        status: DeviceActionStatus.error,
        message: 'Gagal memilih foto dari galeri: $e',
      );
    }
  }

  /// Menyalin berkas gambar terpilih ke `getApplicationDocumentsDirectory()` agar tahan offline & restart
  Future<String> _copyToInternalDocuments(XFile source, String targetFileName) async {
    final directory = await getApplicationDocumentsDirectory();
    final targetFile = File('${directory.path}/$targetFileName');
    final bytes = await source.readAsBytes();
    await targetFile.writeAsBytes(bytes, flush: true);
    return targetFile.path;
  }

  Future<void> deleteInternalImage(String? path) async {
    if (path == null || path.isEmpty) return;
    try {
      final file = File(path);
      if (await file.exists()) {
        await file.delete();
      }
    } catch (_) {}
  }

  /// Membuka halaman Pengaturan Aplikasi (fallback saat Permanently Denied)
  Future<bool> openSystemAppSettings() {
    return openAppSettings();
  }
}
