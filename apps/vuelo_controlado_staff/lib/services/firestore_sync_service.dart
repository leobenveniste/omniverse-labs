import 'dart:async';
import 'dart:convert';
import 'package:cloud_firestore/cloud_firestore.dart';
import 'package:flutter/foundation.dart';
import '../models/user_model.dart';
import '../models/event_model.dart';
import '../models/case_model.dart';
import 'storage_service.dart';
import 'demo_data.dart';

class FirestoreSyncService {
  final StorageService _storage;
  final FirebaseFirestore _firestore;

  StreamSubscription<QuerySnapshot<Map<String, dynamic>>>? _usersSub;
  StreamSubscription<QuerySnapshot<Map<String, dynamic>>>? _eventsSub;
  StreamSubscription<QuerySnapshot<Map<String, dynamic>>>? _casesSub;

  VoidCallback? onUsersUpdated;
  VoidCallback? onEventsUpdated;
  VoidCallback? onCasesUpdated;
  bool Function()? isDemoMode;

  bool _initialized = false;
  final Set<String> _retryingCaseIds = {};
  String? lastSyncError;

  FirestoreSyncService(
    this._storage, {
    FirebaseFirestore? firestore,
  }) : _firestore = firestore ?? FirebaseFirestore.instance;

  Future<void> init() async {
    if (_initialized) return;
    _initialized = true;

    try {
      _firestore.settings = const Settings(
        persistenceEnabled: true,
        cacheSizeBytes: Settings.CACHE_SIZE_UNLIMITED,
      );

      _listenToUsers();
      _listenToEvents();
      _listenToCases();

      await _seedCloudIfEmpty();
    } catch (e) {
      debugPrint('FirestoreSyncService init notice: $e');
    }
  }

  void dispose() {
    _usersSub?.cancel();
    _eventsSub?.cancel();
    _casesSub?.cancel();
  }

  // --- ESCUCHA EN TIEMPO REAL: USUARIOS ---
  void _listenToUsers() {
    _usersSub = _firestore.collection('users').snapshots().listen(
      (snapshot) async {
        if (isDemoMode?.call() == true) return;
        final localUsers = _storage.loadUsers();
        final userMap = {for (var u in localUsers) u.id: u};
        bool changed = false;

        // 1. Procesar eliminaciones remotas
        for (final change in snapshot.docChanges) {
          if (change.type == DocumentChangeType.removed) {
            if (userMap.containsKey(change.doc.id)) {
              userMap.remove(change.doc.id);
              changed = true;
            }
          }
        }

        // 2. Procesar inserciones y actualizaciones
        for (final doc in snapshot.docs) {
          try {
            final data = Map<String, dynamic>.from(doc.data());
            data['id'] = doc.id;
            final cu = UserModel.fromJson(data);
            final existing = userMap[cu.id];
            if (existing == null ||
                jsonEncode(existing.toJson()) != jsonEncode(cu.toJson())) {
              userMap[cu.id] = cu;
              changed = true;
            }
          } catch (e) {
            debugPrint('Error parseando usuario de Firestore (${doc.id}): $e');
          }
        }

        if (changed || localUsers.length != userMap.length) {
          final merged = userMap.values.toList();
          await _storage.saveUsers(merged);

          final sessionUser = _storage.loadSessionUser();
          if (sessionUser != null && userMap.containsKey(sessionUser.id)) {
            await _storage.saveSessionUser(userMap[sessionUser.id]);
          } else if (sessionUser != null && !userMap.containsKey(sessionUser.id)) {
            await _storage.saveSessionUser(null);
          }

          onUsersUpdated?.call();
        }
      },
      onError: (err) {
        debugPrint('Firestore users listen error: $err');
      },
    );
  }

  // --- ESCUCHA EN TIEMPO REAL: EVENTOS ---
  void _listenToEvents() {
    _eventsSub = _firestore.collection('events').snapshots().listen(
      (snapshot) async {
        if (isDemoMode?.call() == true) return;
        final localEvents = _storage.loadEvents();
        final eventMap = {for (var e in localEvents) e.id: e};
        bool changed = false;

        // 1. Procesar eliminaciones remotas
        for (final change in snapshot.docChanges) {
          if (change.type == DocumentChangeType.removed) {
            if (eventMap.containsKey(change.doc.id)) {
              eventMap.remove(change.doc.id);
              changed = true;
            }
          }
        }

        // 2. Procesar inserciones y actualizaciones
        for (final doc in snapshot.docs) {
          try {
            final data = Map<String, dynamic>.from(doc.data());
            data['id'] = doc.id;
            final ce = EventModel.fromJson(data);
            final existing = eventMap[ce.id];
            if (existing == null ||
                jsonEncode(existing.toJson()) != jsonEncode(ce.toJson())) {
              eventMap[ce.id] = ce;
              changed = true;
            }
          } catch (e) {
            debugPrint('Error parseando evento de Firestore (${doc.id}): $e');
          }
        }

        if (changed || localEvents.length != eventMap.length) {
          final merged = eventMap.values.toList()
            ..sort((a, b) => b.date.compareTo(a.date));
          await _storage.saveEvents(merged);
          onEventsUpdated?.call();
        }
      },
      onError: (err) {
        debugPrint('Firestore events listen error: $err');
      },
    );
  }

  // --- ESCUCHA EN TIEMPO REAL: CASOS ---
  void _listenToCases() {
    _casesSub = _firestore.collection('cases').snapshots().listen(
      (snapshot) async {
        if (isDemoMode?.call() == true) return;
        final localCases = _storage.loadCases();
        final caseMap = {for (var c in localCases) c.id: c};
        final syncedIds = _storage.loadSyncedCaseIds();
        bool changed = false;
        bool syncedIdsChanged = false;

        // 1. Procesar inserciones y actualizaciones remotas.
        final remoteIds = <String>{};
        for (final doc in snapshot.docs) {
          remoteIds.add(doc.id);
          if (!doc.metadata.hasPendingWrites && !syncedIds.contains(doc.id)) {
            syncedIds.add(doc.id);
            syncedIdsChanged = true;
          }
          try {
            final data = Map<String, dynamic>.from(doc.data());
            data['id'] = doc.id;
            final cc = CaseModel.fromJson(data);
            final existing = caseMap[cc.id];
            if (existing == null ||
                (!doc.metadata.hasPendingWrites &&
                    jsonEncode(existing.toJson()) != jsonEncode(cc.toJson()))) {
              caseMap[cc.id] = cc;
              changed = true;
            }
          } catch (e) {
            debugPrint('Error parseando caso de Firestore (${doc.id}): $e');
          }
        }

        // 2. Si el snapshot viene del servidor:
        //    - Si ya estaba sincronizado antes y fue eliminado en el servidor, borrarlo localmente.
        //    - Si nunca se sincronizó (es local pendiente), conservarlo y reintentar subirlo.
        if (!snapshot.metadata.isFromCache) {
          for (final localCase in localCases) {
            if (!remoteIds.contains(localCase.id) &&
                !localCase.id.startsWith('demo_')) {
              if (syncedIds.contains(localCase.id)) {
                caseMap.remove(localCase.id);
                syncedIds.remove(localCase.id);
                changed = true;
                syncedIdsChanged = true;
              } else if (!_retryingCaseIds.contains(localCase.id)) {
                _retryingCaseIds.add(localCase.id);
                unawaited(
                  syncCase(localCase).whenComplete(() {
                    _retryingCaseIds.remove(localCase.id);
                  }),
                );
              }
            }
          }
        }

        if (syncedIdsChanged) {
          await _storage.saveSyncedCaseIds(syncedIds);
        }

        if (changed) {
          final merged = caseMap.values.toList()
            ..sort((a, b) => b.timestamp.compareTo(a.timestamp));
          await _storage.saveCases(merged);
          onCasesUpdated?.call();
        }
      },
      onError: (err) {
        debugPrint('Firestore cases listen error: $err');
      },
    );
  }

  // --- ESCRITURAS HACIA LA NUBE (OFFLINE RESILIENT) ---

  Future<bool> syncUser(UserModel user) async {
    if (isDemoMode?.call() == true ||
        user.id == DemoData.demoUserId ||
        user.id.startsWith('demo_')) {
      return true;
    }
    try {
      await _firestore
          .collection('users')
          .doc(user.id)
          .set(user.toJson(), SetOptions(merge: true));
      return true;
    } catch (e) {
      debugPrint('Error syncUser to Firestore: $e');
      return false;
    }
  }

  Future<bool> deleteUser(String userId) async {
    if (isDemoMode?.call() == true ||
        userId == DemoData.demoUserId ||
        userId.startsWith('demo_')) {
      return true;
    }
    try {
      await _firestore.collection('users').doc(userId).delete();
      return true;
    } catch (e) {
      debugPrint('Error deleteUser in Firestore: $e');
      return false;
    }
  }

  Future<bool> syncEvent(EventModel event) async {
    if (isDemoMode?.call() == true || event.id.startsWith('demo_')) {
      return true;
    }
    try {
      await _firestore
          .collection('events')
          .doc(event.id)
          .set(event.toJson(), SetOptions(merge: true));
      return true;
    } catch (e) {
      debugPrint('Error syncEvent to Firestore: $e');
      return false;
    }
  }

  Future<bool> deleteEvent(String eventId) async {
    if (isDemoMode?.call() == true || eventId.startsWith('demo_')) {
      return true;
    }
    try {
      await _firestore.collection('events').doc(eventId).delete();
      return true;
    } catch (e) {
      debugPrint('Error deleteEvent in Firestore: $e');
      return false;
    }
  }

  Future<bool> syncCase(CaseModel caseItem) async {
    if (isDemoMode?.call() == true || caseItem.id.startsWith('demo_')) {
      return true;
    }
    try {
      await _firestore
          .collection('cases')
          .doc(caseItem.id)
          .set(caseItem.toJson(), SetOptions(merge: true));
      final syncedIds = _storage.loadSyncedCaseIds();
      if (syncedIds.add(caseItem.id)) {
        await _storage.saveSyncedCaseIds(syncedIds);
      }
      lastSyncError = null;
      return true;
    } catch (e) {
      lastSyncError = e.toString();
      debugPrint('Error syncCase to Firestore: $e');
      return false;
    }
  }

  Future<bool> deleteCase(String caseId) async {
    if (isDemoMode?.call() == true || caseId.startsWith('demo_')) {
      return true;
    }
    try {
      await _firestore.collection('cases').doc(caseId).delete();
      final syncedIds = _storage.loadSyncedCaseIds();
      if (syncedIds.remove(caseId)) {
        await _storage.saveSyncedCaseIds(syncedIds);
      }
      lastSyncError = null;
      return true;
    } catch (e) {
      lastSyncError = e.toString();
      debugPrint('Error deleteCase in Firestore: $e');
      return false;
    }
  }

  /// Fuerza la sincronización de casos: sube pendientes locales y descarga todos los de Firestore
  Future<bool> refreshCases() async {
    if (isDemoMode?.call() == true) return true;
    try {
      bool allSent = true;
      final localCases = _storage.loadCases();
      for (final c in localCases) {
        if (!c.id.startsWith('demo_')) {
          final ok = await syncCase(c);
          if (!ok) allSent = false;
        }
      }

      final casesSnap = await _firestore
          .collection('cases')
          .get(const GetOptions(source: Source.server))
          .catchError((_) => _firestore.collection('cases').get());

      final caseMap = {for (var c in _storage.loadCases()) c.id: c};
      final syncedIds = _storage.loadSyncedCaseIds();
      final remoteIds = <String>{};
      for (final doc in casesSnap.docs) {
        remoteIds.add(doc.id);
        syncedIds.add(doc.id);
        try {
          final data = Map<String, dynamic>.from(doc.data());
          data['id'] = doc.id;
          final cc = CaseModel.fromJson(data);
          caseMap[cc.id] = cc;
        } catch (e) {
          debugPrint('Error parseando caso en refreshCases (${doc.id}): $e');
        }
      }

      if (!casesSnap.metadata.isFromCache) {
        final toRemove = <String>[];
        for (final id in caseMap.keys) {
          if (!remoteIds.contains(id) &&
              !id.startsWith('demo_') &&
              syncedIds.contains(id)) {
            toRemove.add(id);
          }
        }
        for (final id in toRemove) {
          caseMap.remove(id);
          syncedIds.remove(id);
        }
      }
      await _storage.saveSyncedCaseIds(syncedIds);

      final merged = caseMap.values.toList()
        ..sort((a, b) => b.timestamp.compareTo(a.timestamp));
      await _storage.saveCases(merged);
      onCasesUpdated?.call();
      return allSent;
    } catch (e) {
      debugPrint('Error en refreshCases: $e');
      return false;
    }
  }

  // --- SINCRONIZACIÓN FORZADA / ON DEMAND ---
  Future<bool> forceSyncAll() async {
    if (isDemoMode?.call() == true) return true;
    try {
      bool allSent = true;
      // 1. Enviar locales a la nube
      final localUsers = _storage.loadUsers();
      for (final u in localUsers) {
        if (u.id != 'user_demo_1') {
          final ok = await syncUser(u);
          if (!ok) allSent = false;
        }
      }

      final localEvents = _storage.loadEvents();
      for (final e in localEvents) {
        if (e.id != 'event_demo_1') {
          final ok = await syncEvent(e);
          if (!ok) allSent = false;
        }
      }

      final localCases = _storage.loadCases();
      for (final c in localCases) {
        final ok = await syncCase(c);
        if (!ok) allSent = false;
      }

      // 2. Traer y consolidar desde la nube
      final usersSnap = await _firestore.collection('users').get();
      if (usersSnap.docs.isNotEmpty) {
        final cloudUsers = <UserModel>[];
        for (final doc in usersSnap.docs) {
          try {
            final data = Map<String, dynamic>.from(doc.data());
            data['id'] = doc.id;
            cloudUsers.add(UserModel.fromJson(data));
          } catch (_) {}
        }
        final userMap = {for (var u in _storage.loadUsers()) u.id: u};
        for (final cu in cloudUsers) {
          userMap[cu.id] = cu;
        }
        await _storage.saveUsers(userMap.values.toList());
        onUsersUpdated?.call();
      }

      final eventsSnap = await _firestore.collection('events').get();
      if (eventsSnap.docs.isNotEmpty) {
        final cloudEvents = <EventModel>[];
        for (final doc in eventsSnap.docs) {
          try {
            final data = Map<String, dynamic>.from(doc.data());
            data['id'] = doc.id;
            cloudEvents.add(EventModel.fromJson(data));
          } catch (_) {}
        }
        final eventMap = {for (var e in _storage.loadEvents()) e.id: e};
        for (final ce in cloudEvents) {
          eventMap[ce.id] = ce;
        }
        await _storage.saveEvents(eventMap.values.toList());
        onEventsUpdated?.call();
      }

      final casesSnap = await _firestore.collection('cases').get();
      if (casesSnap.docs.isNotEmpty) {
        final cloudCases = <CaseModel>[];
        for (final doc in casesSnap.docs) {
          try {
            final data = Map<String, dynamic>.from(doc.data());
            data['id'] = doc.id;
            cloudCases.add(CaseModel.fromJson(data));
          } catch (_) {}
        }
        final caseMap = {for (var c in _storage.loadCases()) c.id: c};
        for (final cc in cloudCases) {
          caseMap[cc.id] = cc;
        }
        await _storage.saveCases(caseMap.values.toList());
        onCasesUpdated?.call();
      }

      return allSent;
    } catch (e) {
      debugPrint('Error en forceSyncAll: $e');
      return false;
    }
  }

  // --- SEED INICIAL EN FIRESTORE Y LIMPIEZA DE DEMOS ---
  Future<void> _seedCloudIfEmpty() async {
    if (isDemoMode?.call() == true) return;
    try {
      // Limpiar documentos demo residuales en la nube si existiesen
      try {
        await _firestore.collection('users').doc('user_demo_1').delete();
        await _firestore.collection('events').doc('event_demo_1').delete();
      } catch (_) {}

      // 1. Usuarios: Si la nube no tiene usuarios, sube los locales
      final userSnapshot =
          await _firestore.collection('users').limit(1).get();
      if (userSnapshot.docs.isEmpty) {
        final localUsers = _storage.loadUsers();
        for (final u in localUsers) {
          if (u.id != 'user_demo_1') {
            await syncUser(u);
          }
        }
      }

      // 2. Eventos: Si la nube no tiene eventos, sube los locales
      final eventSnapshot =
          await _firestore.collection('events').limit(1).get();
      if (eventSnapshot.docs.isEmpty) {
        final localEvents = _storage.loadEvents();
        for (final e in localEvents) {
          if (e.id != 'event_demo_1') {
            await syncEvent(e);
          }
        }
      }

      // 3. Casos: Si la nube no tiene casos, sube los locales
      final caseSnapshot =
          await _firestore.collection('cases').limit(1).get();
      if (caseSnapshot.docs.isEmpty) {
        final localCases = _storage.loadCases();
        for (final c in localCases) {
          await syncCase(c);
        }
      }
    } catch (e) {
      debugPrint('Firestore seed notice: $e');
    }
  }
}
