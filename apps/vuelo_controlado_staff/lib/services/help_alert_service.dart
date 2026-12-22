import 'dart:async';
import 'dart:convert';
import 'package:cloud_firestore/cloud_firestore.dart';
import 'package:flutter/foundation.dart';
import 'package:http/http.dart' as http;
import 'package:uuid/uuid.dart';
import '../models/event_model.dart';
import '../models/help_alert_model.dart';
import '../models/user_model.dart';
import 'auth_service.dart';
import 'event_service.dart';

/// Resultado de intentar disparar una alerta de ayuda urgente.
class HelpAlertDispatchResult {
  final bool success;
  final bool alreadyActive;
  final String? errorMessage;
  final HelpAlertModel? alert;
  final int recipientCount;

  const HelpAlertDispatchResult({
    required this.success,
    this.alreadyActive = false,
    this.errorMessage,
    this.alert,
    this.recipientCount = 0,
  });
}

/// Servicio encargado de emitir, escuchar y gestionar alertas de ayuda urgente
/// en tiempo real para eventos en curso.
class HelpAlertService extends ChangeNotifier {
  static const String _defaultPushWorkerUrl = String.fromEnvironment(
    'PUSH_WORKER_URL',
    defaultValue: '',
  );

  final EventService _eventService;
  final AuthService _authService;
  final FirebaseFirestore? _firestore;
  final http.Client _httpClient;
  final String _pushWorkerUrl;

  StreamSubscription<QuerySnapshot<Map<String, dynamic>>>? _alertsSub;
  final List<HelpAlertModel> _activeAlerts = [];
  final Set<String> _acknowledgedModalIds = {};

  HelpAlertService({
    required EventService eventService,
    required AuthService authService,
    FirebaseFirestore? firestore,
    http.Client? httpClient,
    String? pushWorkerUrl,
    bool enableFirestoreListener = true,
  })  : _eventService = eventService,
        _authService = authService,
        _firestore = firestore,
        _httpClient = httpClient ?? http.Client(),
        _pushWorkerUrl = pushWorkerUrl ?? _defaultPushWorkerUrl {
    _eventService.addListener(_onDependenciesChanged);
    _authService.addListener(_onDependenciesChanged);
    if (enableFirestoreListener && _firestore != null) {
      _listenToActiveAlerts();
    }
  }

  bool get isDemoMode => _authService.isDemoMode;

  /// Alertas activas relevantes para el usuario actual (eventos en curso donde participa).
  List<HelpAlertModel> get activeAlertsForCurrentUser {
    final user = _authService.currentUser;
    if (user == null) return const [];

    return _activeAlerts.where((alert) {
      if (!alert.isActive) return false;
      final event = _eventService.getEventById(alert.eventId);
      if (event == null || !event.isOngoing) return false;
      return alert.senderId == user.id || isUserInEventPool(event, user.id);
    }).toList()
      ..sort((a, b) => b.createdAt.compareTo(a.createdAt));
  }

  /// Alerta entrante más reciente de otro compañero que aún no abrió el modal automático.
  HelpAlertModel? get nextUnseenIncomingAlert {
    final user = _authService.currentUser;
    if (user == null) return null;

    for (final alert in activeAlertsForCurrentUser) {
      if (alert.senderId != user.id &&
          !_acknowledgedModalIds.contains(alert.id)) {
        return alert;
      }
    }
    return null;
  }

  void markModalSeen(String alertId) {
    _acknowledgedModalIds.add(alertId);
  }

  /// Determina si un usuario forma parte del equipo activo del evento (sin ausentes).
  static bool isUserInEventPool(EventModel event, String userId) {
    if (event.absentStaffIds.contains(userId)) return false;
    final pool = event.confirmedStaffIds.isNotEmpty
        ? event.confirmedStaffIds
        : event.staffIds;
    return pool.contains(userId);
  }

  /// Devuelve la lista de destinatarios (excluyendo ausentes y al emisor).
  static List<String> getRecipientIds(EventModel event, String senderId) {
    final pool = event.confirmedStaffIds.isNotEmpty
        ? event.confirmedStaffIds
        : event.staffIds;
    return pool
        .toSet()
        .where((id) => id != senderId && !event.absentStaffIds.contains(id))
        .toList();
  }

  /// Busca el evento "En Curso" (`isOngoing`) en el que participa el usuario.
  EventModel? findActiveEventForUser(String userId) {
    final ongoing = _eventService.events
        .where((e) => e.isOngoing && isUserInEventPool(e, userId))
        .toList();
    if (ongoing.isEmpty) return null;
    ongoing.sort((a, b) => b.startDateTime.compareTo(a.startDateTime));
    return ongoing.first;
  }

  void _listenToActiveAlerts() {
    _alertsSub?.cancel();
    _alertsSub = _firestore
        ?.collection('help_alerts')
        .where('status', isEqualTo: HelpAlertModel.statusActive)
        .snapshots()
        .listen(
      (snapshot) {
        if (isDemoMode) return;
        _activeAlerts
          ..clear()
          ..addAll(
            snapshot.docs.map((doc) {
              final data = Map<String, dynamic>.from(doc.data());
              data['id'] = doc.id;
              return HelpAlertModel.fromJson(data);
            }),
          );
        notifyListeners();
      },
      onError: (e) {
        debugPrint('HelpAlertService listener notice: $e');
      },
    );
  }

  void _onDependenciesChanged() {
    notifyListeners();
  }

  /// Envía inmediatamente una alerta de ayuda urgente al evento en curso del usuario.
  Future<HelpAlertDispatchResult> sendUrgentHelpAlert(UserModel sender) async {
    final activeEvent = findActiveEventForUser(sender.id);
    if (activeEvent == null) {
      return const HelpAlertDispatchResult(
        success: false,
        errorMessage: 'No estás asignado a ningún evento en curso en este momento.',
      );
    }

    // Evitar duplicados si el usuario ya tiene una alerta activa en este evento
    final existingOwn = _activeAlerts.where(
      (a) =>
          a.isActive &&
          a.eventId == activeEvent.id &&
          a.senderId == sender.id,
    );
    if (existingOwn.isNotEmpty) {
      return HelpAlertDispatchResult(
        success: true,
        alreadyActive: true,
        alert: existingOwn.first,
        recipientCount: getRecipientIds(activeEvent, sender.id).length,
      );
    }

    final pair = activeEvent.getPairForUser(sender.id);
    String? partnerName;
    if (pair != null) {
      partnerName = pair.user1Id == sender.id ? pair.user2Name : pair.user1Name;
    }

    final alert = HelpAlertModel(
      id: const Uuid().v4(),
      eventId: activeEvent.id,
      eventName: activeEvent.name,
      senderId: sender.id,
      senderName: sender.fullName,
      partnerName: partnerName,
      status: HelpAlertModel.statusActive,
      createdAt: DateTime.now(),
    );

    final recipientCount = getRecipientIds(activeEvent, sender.id).length;

    // Actualizar estado local inmediatamente para respuesta instantánea
    _activeAlerts.add(alert);
    notifyListeners();

    if (!isDemoMode && _firestore != null) {
      try {
        await _firestore
            .collection('help_alerts')
            .doc(alert.id)
            .set(alert.toJson());
      } catch (e) {
        _activeAlerts.removeWhere((a) => a.id == alert.id);
        notifyListeners();
        return HelpAlertDispatchResult(
          success: false,
          errorMessage: 'No se pudo enviar la alerta. Verificá tu conexión.',
        );
      }

      // Disparar Push FCM vía Cloudflare Worker en segundo plano (no bloqueante)
      unawaited(_triggerPushWorker(alert.id, activeEvent.id));
    }

    return HelpAlertDispatchResult(
      success: true,
      alert: alert,
      recipientCount: recipientCount,
    );
  }

  /// Agrega o actualiza una nota rápida opcional después de enviada la alerta.
  Future<void> updateAlertNote(String alertId, String note) async {
    final trimmed = note.trim();
    if (trimmed.isEmpty) return;

    final idx = _activeAlerts.indexWhere((a) => a.id == alertId);
    if (idx != -1) {
      _activeAlerts[idx] = _activeAlerts[idx].copyWith(note: trimmed);
      notifyListeners();
    }

    if (!isDemoMode && _firestore != null) {
      try {
        await _firestore
            .collection('help_alerts')
            .doc(alertId)
            .update({'note': trimmed});
      } catch (e) {
        debugPrint('Error actualizando nota de alerta: $e');
      }
    }
  }

  /// Registra que un compañero va en camino a asistir.
  Future<void> markOnMyWay(String alertId, UserModel user) async {
    final idx = _activeAlerts.indexWhere((a) => a.id == alertId);
    if (idx == -1) return;

    final current = _activeAlerts[idx];
    if (current.isUserResponding(user.id)) return;

    final updatedIds = [...current.respondingUserIds, user.id];
    final updatedNames = [...current.respondingUserNames, user.fullName];

    _activeAlerts[idx] = current.copyWith(
      respondingUserIds: updatedIds,
      respondingUserNames: updatedNames,
    );
    notifyListeners();

    if (!isDemoMode && _firestore != null) {
      try {
        await _firestore.collection('help_alerts').doc(alertId).update({
          'respondingUserIds': FieldValue.arrayUnion([user.id]),
          'respondingUserNames': FieldValue.arrayUnion([user.fullName]),
        });
      } catch (e) {
        debugPrint('Error registrando respuesta a alerta: $e');
      }
    }
  }

  /// Marca la alerta como resuelta.
  Future<void> resolveAlert(String alertId, UserModel user) async {
    final now = DateTime.now();
    _activeAlerts.removeWhere((a) => a.id == alertId);
    notifyListeners();

    if (!isDemoMode && _firestore != null) {
      try {
        await _firestore.collection('help_alerts').doc(alertId).update({
          'status': HelpAlertModel.statusResolved,
          'resolvedByUserId': user.id,
          'resolvedByUserName': user.fullName,
          'resolvedAt': now.toIso8601String(),
        });
      } catch (e) {
        debugPrint('Error resolviendo alerta: $e');
      }
    }
  }

  Future<void> _triggerPushWorker(String alertId, String eventId) async {
    if (_pushWorkerUrl.isEmpty) return;
    try {
      final base = _pushWorkerUrl.endsWith('/')
          ? _pushWorkerUrl.substring(0, _pushWorkerUrl.length - 1)
          : _pushWorkerUrl;
      await _httpClient
          .post(
            Uri.parse('$base/notify-help-alert'),
            headers: {'Content-Type': 'application/json'},
            body: jsonEncode({'alertId': alertId, 'eventId': eventId}),
          )
          .timeout(const Duration(seconds: 8));
    } catch (e) {
      debugPrint('Push worker notice: $e');
    }
  }

  @override
  void dispose() {
    _alertsSub?.cancel();
    _eventService.removeListener(_onDependenciesChanged);
    _authService.removeListener(_onDependenciesChanged);
    _httpClient.close();
    super.dispose();
  }
}
