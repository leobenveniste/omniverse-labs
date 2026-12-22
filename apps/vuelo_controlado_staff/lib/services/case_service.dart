import 'package:flutter/material.dart';
import 'package:uuid/uuid.dart';
import '../models/case_model.dart';
import '../models/user_model.dart';
import '../models/event_model.dart';
import 'storage_service.dart';
import 'firestore_sync_service.dart';
import 'auth_service.dart';
import 'demo_data.dart';
import 'drive_sync_service.dart';

class CaseService extends ChangeNotifier {
  final StorageService _storage;
  final FirestoreSyncService? firestoreSync;
  final AuthService? authService;
  List<CaseModel> _cases = [];
  List<CaseModel> _demoCases = [];

  CaseService(
    this._storage, {
    this.firestoreSync,
    this.authService,
  }) {
    _cases = _storage.loadCases();
    _demoCases = DemoData.getDemoCases();
    authService?.addListener(_onAuthChanged);
  }

  void _onAuthChanged() {
    if (isDemoMode && _demoCases.isEmpty) {
      _demoCases = DemoData.getDemoCases();
    }
    notifyListeners();
  }

  @override
  void dispose() {
    authService?.removeListener(_onAuthChanged);
    super.dispose();
  }

  bool get isDemoMode => authService?.isDemoMode ?? false;

  void resetDemoData() {
    _demoCases = DemoData.getDemoCases();
    notifyListeners();
  }

  /// Recarga casos cuando Firestore detecta cambios remotos
  void reloadCasesFromStorage() {
    if (isDemoMode) return;
    _cases = _storage.loadCases();
    notifyListeners();
  }

  List<CaseModel> get allCases =>
      List.unmodifiable(isDemoMode ? _demoCases : _cases);

  List<CaseModel> getCasesForEvent(String eventId) {
    final list = isDemoMode ? _demoCases : _cases;
    return list.where((c) => c.eventId == eventId).toList()
      ..sort((a, b) => b.timestamp.compareTo(a.timestamp));
  }

  int getPendingSyncCount(String eventId) {
    final list = isDemoMode ? _demoCases : _cases;
    return list.where((c) => c.eventId == eventId && !c.isSyncedToDrive).length;
  }

  /// Registra una nueva ficha de caso 100% offline
  Future<bool> createCase({
    EventModel? event,
    String? eventId,
    String? eventName,
    required UserModel currentUser,
    String? personName,
    String? personAge,
    String? personGender,
    String? interventionType,
    List<String>? substances,
    String? symptoms,
    String? actionsTaken,
    String? observations,
    CaseModel? caseModelOverride,
  }) async {
    final targetEventId = event?.id ?? eventId ?? '';
    final targetEventName = event?.name ?? eventName ?? '';

    final CaseModel newCase;
    if (caseModelOverride != null) {
      newCase = CaseModel(
        id: caseModelOverride.id.isNotEmpty
            ? caseModelOverride.id
            : const Uuid().v4(),
        eventId: targetEventId,
        eventName: targetEventName,
        registeredByUserId: currentUser.id,
        registeredByUserName: currentUser.fullName,
        timestamp: DateTime.now(),
        gender: caseModelOverride.gender,
        ageRange: caseModelOverride.ageRange,
        moment: caseModelOverride.moment,
        duration: caseModelOverride.duration,
        arrivalMode: caseModelOverride.arrivalMode,
        accompaniedBy: caseModelOverride.accompaniedBy,
        consumedSubstances: caseModelOverride.consumedSubstances,
        substanceEntries: caseModelOverride.substanceEntries,
        mdmaPillName: caseModelOverride.mdmaPillName,
        otherSubstanceName: caseModelOverride.otherSubstanceName,
        isFirstTimeConsuming: caseModelOverride.isFirstTimeConsuming,
        underlyingCondition: caseModelOverride.underlyingCondition,
        physicalSymptoms: caseModelOverride.physicalSymptoms,
        otherPhysicalSymptoms: caseModelOverride.otherPhysicalSymptoms,
        psychologicalSymptoms: caseModelOverride.psychologicalSymptoms,
        healthTeamIntervened: caseModelOverride.healthTeamIntervened,
        isComplexCase: caseModelOverride.isComplexCase,
        resolution: caseModelOverride.resolution,
        otherResolution: caseModelOverride.otherResolution,
        attendingStaff: caseModelOverride.attendingStaff.isNotEmpty
            ? caseModelOverride.attendingStaff
            : currentUser.fullName,
        relevantInfo: caseModelOverride.relevantInfo,
        isSyncedToDrive: false,
      );
    } else {
      final Map<String, String> subMap = {};
      if (substances != null) {
        for (final s in substances) {
          subMap[s] = '';
        }
      }
      newCase = CaseModel(
        id: const Uuid().v4(),
        eventId: targetEventId,
        eventName: targetEventName,
        registeredByUserId: currentUser.id,
        registeredByUserName: currentUser.fullName,
        timestamp: DateTime.now(),
        gender: personGender ?? 'No especifica',
        ageRange: personAge ?? '18 – 25',
        moment: 'Main',
        duration: 'hasta 30\'',
        arrivalMode: 'Solx',
        consumedSubstances: (substances != null && substances.isNotEmpty) ? 'Si' : 'No',
        substanceEntries: subMap,
        isFirstTimeConsuming: 'No',
        underlyingCondition: 'No',
        physicalSymptoms: const [],
        psychologicalSymptoms: const [],
        resolution: interventionType ?? 'Recuperación íntegra',
        attendingStaff: currentUser.fullName,
        relevantInfo: observations ?? '',
        isSyncedToDrive: false,
      );
    }

    if (isDemoMode) {
      _demoCases.insert(0, newCase);
      await clearDraft(targetEventId);
      notifyListeners();
      return true;
    }

    _cases.insert(0, newCase);
    await _storage.saveCases(_cases);
    firestoreSync?.syncCase(newCase);
    notifyListeners();
    return true;
  }

  /// Actualiza una ficha de caso existente 100% offline
  Future<bool> updateCase(CaseModel updatedCase) async {
    if (isDemoMode) {
      final index = _demoCases.indexWhere((c) => c.id == updatedCase.id);
      if (index != -1) {
        _demoCases[index] = updatedCase;
      } else {
        _demoCases.insert(0, updatedCase);
      }
      notifyListeners();
      return true;
    }

    final index = _cases.indexWhere((c) => c.id == updatedCase.id);
    if (index != -1) {
      _cases[index] = updatedCase;
    } else {
      _cases.insert(0, updatedCase);
    }

    await _storage.saveCases(_cases);
    firestoreSync?.syncCase(updatedCase);
    notifyListeners();
    return true;
  }

  /// Elimina una ficha de caso (solo SuperAdmin, Organización y Producción)
  Future<bool> deleteCase(String caseId, UserModel currentUser) async {
    if (!currentUser.canDeleteCases) return false;

    if (isDemoMode) {
      _demoCases.removeWhere((c) => c.id == caseId);
      notifyListeners();
      return true;
    }

    final initialLen = _cases.length;
    _cases.removeWhere((c) => c.id == caseId);
    if (_cases.length != initialLen) {
      await _storage.saveCases(_cases);
    }
    await firestoreSync?.deleteCase(caseId);
    notifyListeners();
    return true;
  }

  /// Marca casos como sincronizados con Google Drive
  Future<void> markCasesAsSynced(String eventId, {Set<String>? onlyIds}) async {
    final now = DateTime.now();

    if (isDemoMode) {
      for (int i = 0; i < _demoCases.length; i++) {
        final c = _demoCases[i];
        if (c.eventId == eventId &&
            !c.isSyncedToDrive &&
            (onlyIds == null || onlyIds.contains(c.id))) {
          _demoCases[i] = c.copyWith(
            isSyncedToDrive: true,
            syncedAt: now,
          );
        }
      }
      notifyListeners();
      return;
    }

    bool changed = false;

    for (int i = 0; i < _cases.length; i++) {
      final c = _cases[i];
      if (c.eventId == eventId &&
          !c.isSyncedToDrive &&
          (onlyIds == null || onlyIds.contains(c.id))) {
        _cases[i] = c.copyWith(
          isSyncedToDrive: true,
          syncedAt: now,
        );
        firestoreSync?.syncCase(_cases[i]);
        changed = true;
      }
    }

    if (changed) {
      await _storage.saveCases(_cases);
      notifyListeners();
    }
  }

  /// Sincroniza las fichas de un evento con Google Drive (via Apps Script)
  Future<DriveSyncResult> syncEventCasesToDrive(
    EventModel event, {
    bool onlyPending = false,
  }) async {
    final eventCases = getCasesForEvent(event.id);
    final targetCases = onlyPending
        ? eventCases.where((c) => !c.isSyncedToDrive).toList()
        : eventCases;

    if (targetCases.isEmpty) {
      return DriveSyncResult(
        success: true,
        message: 'Todas las fichas del evento ya están sincronizadas con Drive.',
        syncedCount: 0,
      );
    }

    final result = await DriveSyncService.syncCasesToDrive(
      event: event,
      cases: targetCases,
    );

    if (result.success) {
      await markCasesAsSynced(
        event.id,
        onlyIds: targetCases.map((c) => c.id).toSet(),
      );
    }

    return result;
  }

  // --- BORRADORES TEMPORALES ---
  Map<String, dynamic>? getDraft(String eventId) => _storage.loadCaseDraft(eventId);

  Future<void> saveDraft(String eventId, Map<String, dynamic> data) =>
      _storage.saveCaseDraft(eventId, data);

  Future<void> clearDraft(String eventId) => _storage.clearCaseDraft(eventId);
}
