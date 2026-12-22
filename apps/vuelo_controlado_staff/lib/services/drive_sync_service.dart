import 'dart:convert';
import 'dart:io';
import 'package:csv/csv.dart';
import 'package:http/http.dart' as http;
import 'package:intl/intl.dart';
import 'package:path_provider/path_provider.dart';
import 'package:share_plus/share_plus.dart';
import '../models/case_model.dart';
import '../models/event_model.dart';

class DriveSyncResult {
  final bool success;
  final String message;
  final String? localFilePath;
  final String? folderUrl;
  final int syncedCount;

  DriveSyncResult({
    required this.success,
    required this.message,
    this.localFilePath,
    this.folderUrl,
    required this.syncedCount,
  });
}

class DriveSyncService {
  static const String webhookUrl =
      'https://script.google.com/macros/s/AKfycbxklX1lKnr9vcgk91ALkzuPA0fOvQYkmLL2fds3xxy-PlMYnldROCmm9wEwjbdOx_xhSw/exec';

  static bool get isConfigured => webhookUrl.isNotEmpty;

  /// Genera el archivo CSV/Planilla con codificación UTF-8 BOM
  /// para compatibilidad total con Google Drive y Microsoft Excel.
  static Future<File> generateCasesSpreadsheet({
    required EventModel event,
    required List<CaseModel> cases,
  }) async {
    final List<List<dynamic>> rows = [];

    // Encabezados
    rows.add(CaseModel.spreadsheetHeaders);

    // Filas de casos
    for (final c in cases) {
      rows.add(c.toSpreadsheetRow());
    }

    // Usar Csv encoder de package:csv v8
    final csvString = csv.encode(rows);

    // Agregar UTF-8 BOM para apertura perfecta en Excel y Google Sheets
    final bytes = [0xEF, 0xBB, 0xBF, ...utf8.encode(csvString)];

    final tempDir = await getTemporaryDirectory();
    final dateFormatted = DateFormat('yyyy-MM-dd').format(event.date);
    final cleanEventName = event.name
        .replaceAll(RegExp(r'[^\w\s-]'), '')
        .trim()
        .replaceAll(RegExp(r'\s+'), '_');

    final fileName = 'Casos_${cleanEventName}_$dateFormatted.csv';
    final file = File('${tempDir.path}/$fileName');
    await file.writeAsBytes(bytes);

    return file;
  }

  /// Sincroniza los casos a Google Drive mediante el Google Apps Script Web App.
  /// Crea la carpeta del evento, un Google Doc por ficha y actualiza la planilla del evento.
  static Future<DriveSyncResult> syncCasesToDrive({
    required EventModel event,
    required List<CaseModel> cases,
    http.Client? httpClient,
  }) async {
    if (cases.isEmpty) {
      return DriveSyncResult(
        success: false,
        message: 'No hay casos registrados en este evento para sincronizar.',
        syncedCount: 0,
      );
    }

    final targetUrl = webhookUrl.trim();
    if (targetUrl.isEmpty) {
      return DriveSyncResult(
        success: false,
        message: 'La URL de sincronización con Google Drive no está configurada.',
        syncedCount: 0,
      );
    }

    final uri = Uri.tryParse(targetUrl);
    if (uri == null || !uri.hasScheme || !uri.hasAuthority) {
      return DriveSyncResult(
        success: false,
        message: 'La URL de Google Apps Script configurada no es válida.',
        syncedCount: 0,
      );
    }

    String? localFilePath;
    try {
      final file = await generateCasesSpreadsheet(
        event: event,
        cases: cases,
      );
      localFilePath = file.path;
    } catch (_) {
      // No bloquear la subida a Drive si falla el respaldo CSV temporal
    }

    final client = httpClient ?? http.Client();
    final shouldCloseClient = httpClient == null;

    try {
      final payload = jsonEncode({
        'eventId': event.id,
        'eventName': event.name,
        'eventDate': DateFormat('yyyy-MM-dd').format(event.date),
        'cases': cases.map((c) => c.toJson()).toList(),
      });

      var response = await client
          .post(
            uri,
            headers: const {'Content-Type': 'application/json'},
            body: payload,
          )
          .timeout(const Duration(seconds: 25));

      // Google Apps Script (/exec) responde 302 hacia script.googleusercontent.com
      if (response.statusCode == 302 ||
          response.statusCode == 301 ||
          response.statusCode == 307) {
        final location = response.headers['location'];
        if (location != null && location.isNotEmpty) {
          response = await client
              .get(Uri.parse(location))
              .timeout(const Duration(seconds: 20));
        }
      }

      if (response.statusCode < 200 || response.statusCode >= 300) {
        return DriveSyncResult(
          success: false,
          message:
              'Error HTTP ${response.statusCode} al sincronizar con Google Drive.',
          localFilePath: localFilePath,
          syncedCount: 0,
        );
      }

      final decoded = jsonDecode(response.body);
      if (decoded is Map<String, dynamic>) {
        final ok = decoded['success'] == true;
        final msg = (decoded['message'] as String?) ??
            (ok
                ? '${cases.length} ficha(s) sincronizada(s) con Google Drive.'
                : 'No se pudo completar la sincronización con Google Drive.');
        final count = (decoded['syncedCount'] as num?)?.toInt() ??
            (ok ? cases.length : 0);
        final folderUrl = decoded['folderUrl'] as String?;

        return DriveSyncResult(
          success: ok,
          message: msg,
          localFilePath: localFilePath,
          folderUrl: folderUrl,
          syncedCount: count,
        );
      }

      return DriveSyncResult(
        success: false,
        message: 'Respuesta inesperada del script de Google Drive.',
        localFilePath: localFilePath,
        syncedCount: 0,
      );
    } catch (e) {
      return DriveSyncResult(
        success: false,
        message: 'Error al sincronizar con Google Drive: $e',
        localFilePath: localFilePath,
        syncedCount: 0,
      );
    } finally {
      if (shouldCloseClient) {
        client.close();
      }
    }
  }

  /// Abre el menú nativo de Android / iOS para guardar directo en la app de Google Drive
  /// o enviar por WhatsApp / Correo como resguardo inmediato
  static Future<void> shareCasesFile({
    required EventModel event,
    required List<CaseModel> cases,
  }) async {
    final file = await generateCasesSpreadsheet(
      event: event,
      cases: cases,
    );

    final xFile = XFile(file.path, mimeType: 'text/csv');
    await SharePlus.instance.share(
      ShareParams(
        files: [xFile],
        text: 'Planilla de casos - ${event.name} (${cases.length} casos)',
      ),
    );
  }
}
