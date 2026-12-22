import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:intl/intl.dart';
import 'package:provider/provider.dart';
import '../../models/case_model.dart';
import '../../models/event_model.dart';
import '../../models/user_model.dart';
import '../../services/auth_service.dart';
import '../../services/case_service.dart';
import '../../services/event_service.dart';
import '../../services/firestore_sync_service.dart';
import '../../theme/app_theme.dart';
import '../../widgets/app_header.dart';
import '../../widgets/motion_components.dart';
import 'case_form_screen.dart';

class CasesHubScreen extends StatefulWidget {
  final String? initialEventId;
  final void Function(EventModel event, CaseModel? existingCase)? onOpenCaseForm;

  const CasesHubScreen({
    super.key,
    this.initialEventId,
    this.onOpenCaseForm,
  });

  @override
  State<CasesHubScreen> createState() => _CasesHubScreenState();
}

class _CasesHubScreenState extends State<CasesHubScreen> {
  String? _selectedEventId;
  String _searchQuery = '';
  bool _isSyncingDrive = false;
  bool _isRefreshingCases = false;

  Future<void> _refreshCases() async {
    if (_isRefreshingCases) return;
    setState(() => _isRefreshingCases = true);
    HapticFeedback.lightImpact();

    final firestoreSync = context.read<FirestoreSyncService?>();
    final ok = firestoreSync != null ? await firestoreSync.refreshCases() : true;
    if (!mounted) return;
    setState(() => _isRefreshingCases = false);

    final err = firestoreSync?.lastSyncError;
    ScaffoldMessenger.of(context).showSnackBar(
      SnackBar(
        content: Text(
          ok
              ? '✓ Fichas actualizadas desde la nube'
              : '⚠️ Error al sincronizar fichas${err != null ? ': $err' : ''}',
        ),
        backgroundColor: ok ? AppTheme.emeraldDark : AppTheme.warningOrange,
      ),
    );
  }

  Future<void> _confirmAndDeleteCase(
    CaseModel caseItem,
    CaseService caseService,
    UserModel currentUser,
  ) async {
    if (!currentUser.canDeleteCases) return;
    final confirmed = await showDialog<bool>(
      context: context,
      builder: (ctx) => AlertDialog(
        title: const Text('Eliminar ficha de caso'),
        content: const Text(
          '¿Seguro que querés eliminar esta ficha? Se borrará de la app y de Firestore.',
        ),
        actions: [
          TextButton(
            onPressed: () => Navigator.of(ctx).pop(false),
            child: const Text('Cancelar'),
          ),
          FilledButton(
            style: FilledButton.styleFrom(backgroundColor: AppTheme.errorRed),
            onPressed: () => Navigator.of(ctx).pop(true),
            child: const Text('Eliminar'),
          ),
        ],
      ),
    );
    if (confirmed != true || !mounted) return;
    HapticFeedback.mediumImpact();
    final ok = await caseService.deleteCase(caseItem.id, currentUser);
    if (!mounted) return;
    ScaffoldMessenger.of(context).showSnackBar(
      SnackBar(
        content: Text(
          ok
              ? 'Ficha de caso eliminada'
              : 'No tenés permisos para eliminar esta ficha',
        ),
        backgroundColor: ok ? AppTheme.emeraldDark : AppTheme.errorRed,
      ),
    );
  }

  Future<void> _syncToDrive(
    EventModel event,
    CaseService caseService,
  ) async {
    if (_isSyncingDrive) return;
    setState(() => _isSyncingDrive = true);
    HapticFeedback.lightImpact();

    final result = await caseService.syncEventCasesToDrive(event);
    if (!mounted) return;
    setState(() => _isSyncingDrive = false);

    ScaffoldMessenger.of(context).showSnackBar(
      SnackBar(
        content: Text(result.message),
        backgroundColor:
            result.success ? AppTheme.emeraldDark : AppTheme.errorRed,
      ),
    );
  }

  @override
  void initState() {
    super.initState();
    _selectedEventId = widget.initialEventId;
  }

  @override
  void didUpdateWidget(covariant CasesHubScreen oldWidget) {
    super.didUpdateWidget(oldWidget);
    if (widget.initialEventId != oldWidget.initialEventId &&
        widget.initialEventId != null) {
      _selectedEventId = widget.initialEventId;
    }
  }

  EventModel? _determineDefaultEvent(List<EventModel> events) {
    if (events.isEmpty) return null;

    // 1. Si ya hay uno seleccionado y existe en la lista, conservarlo
    if (_selectedEventId != null) {
      final match = events.where((e) => e.id == _selectedEventId).toList();
      if (match.isNotEmpty) return match.first;
    }

    // 2. Si hay un evento actual (iniciado o fecha de hoy), seleccionarlo por defecto
    final now = DateTime.now();
    try {
      final active = events.firstWhere(
        (e) =>
            e.hasStarted ||
            (e.date.year == now.year &&
                e.date.month == now.month &&
                e.date.day == now.day),
      );
      return active;
    } catch (_) {}

    // 3. Fallback: el más reciente
    return events.first;
  }

  String _formatHabilitationMessage(EventModel event) {
    final now = DateTime.now();
    final isToday = event.date.year == now.year &&
        event.date.month == now.month &&
        event.date.day == now.day;
    final timeStr = event.doorsOpenTime.isNotEmpty
        ? event.doorsOpenTime
        : event.startTime;

    if (isToday) {
      return 'Fichas habilitadas hoy a las $timeStr hs';
    } else {
      try {
        final dateFormatted =
            DateFormat('EEEE d \'de\' MMMM', 'es').format(event.date);
        return 'Fichas habilitadas el $dateFormatted a las $timeStr hs';
      } catch (_) {
        return 'Fichas habilitadas el ${event.date.day}/${event.date.month}/${event.date.year} a las $timeStr hs';
      }
    }
  }

  @override
  Widget build(BuildContext context) {
    final eventService = context.watch<EventService>();
    final caseService = context.watch<CaseService>();
    final authService = context.watch<AuthService>();
    final theme = Theme.of(context);
    final primary = AppTheme.primaryColor(context);
    final events = eventService.events;
    final currentUser = authService.currentUser;

    final selectedEvent = _determineDefaultEvent(events);
    if (selectedEvent != null && _selectedEventId != selectedEvent.id) {
      _selectedEventId = selectedEvent.id;
    }

    final allCases = selectedEvent != null
        ? caseService.getCasesForEvent(selectedEvent.id)
        : <CaseModel>[];

    final isUserConfirmed = currentUser != null &&
        selectedEvent != null &&
        selectedEvent.isUserConfirmed(currentUser.id);
    final canAddCases =
        selectedEvent != null && selectedEvent.hasStarted && isUserConfirmed;

    final filteredCases = allCases.where((c) {
      final q = _searchQuery.trim().toLowerCase();
      if (q.isEmpty) return true;
      return c.personName.toLowerCase().contains(q) ||
          c.interventionType.toLowerCase().contains(q) ||
          c.symptoms.toLowerCase().contains(q) ||
          c.substances.any((s) => s.toLowerCase().contains(q));
    }).toList();

    return Scaffold(
      backgroundColor: Colors.transparent,
      appBar: AppBar(
        title: const AppHeaderTitle(title: 'Casos'),
        actions: [
          IconButton(
            style: AppTheme.headerIconButtonStyle(context),
            tooltip: 'Actualizar fichas',
            onPressed: _isRefreshingCases ? null : _refreshCases,
            icon: _isRefreshingCases
                ? const SizedBox(
                    width: 18,
                    height: 18,
                    child: CircularProgressIndicator(strokeWidth: 2),
                  )
                : const Icon(Icons.refresh_rounded, size: 20),
          ),
          const SizedBox(width: 4),
          if (canAddCases)
            Tooltip(
              message: 'Nuevo Caso',
              child: FilledButton.icon(
                style: AppTheme.headerActionButtonStyle(context),
                icon: const Icon(Icons.add_rounded, size: 18),
                label: const Text('Nuevo Caso'),
                onPressed: () {
                  HapticFeedback.lightImpact();
                  if (widget.onOpenCaseForm != null) {
                    widget.onOpenCaseForm!(selectedEvent, null);
                  } else {
                    Navigator.of(context).push(
                      MaterialPageRoute(
                        builder: (_) => CaseFormScreen(event: selectedEvent),
                      ),
                    );
                  }
                },
              ),
            ),
        ],
      ),
      body: Align(
        alignment: Alignment.topCenter,
        child: ConstrainedBox(
          constraints: const BoxConstraints(maxWidth: 840),
          child: Column(
            children: [
              // Panel de Selección de Evento
              Padding(
                padding: const EdgeInsets.fromLTRB(16, 12, 16, 8),
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    // Selector de Evento Dropdown / Picker
                    if (events.isEmpty)
                      Container(
                        padding: const EdgeInsets.all(16),
                        decoration: BoxDecoration(
                          color: AppTheme.surfaceContainer(context),
                          borderRadius: BorderRadius.circular(16),
                          border: Border.all(
                            color: AppTheme.borderColor(context),
                          ),
                        ),
                        child: Row(
                          children: [
                            const Icon(
                              Icons.info_outline_rounded,
                              size: 20,
                              color: AppTheme.warningOrange,
                            ),
                            const SizedBox(width: 12),
                            Expanded(
                              child: Text(
                                'No hay eventos disponibles. Creá un evento primero para registrar casos.',
                                style: TextStyle(
                                  fontSize: 14,
                                  fontWeight: FontWeight.w500,
                                  color: AppTheme.textSecondaryColor(context),
                                ),
                              ),
                            ),
                          ],
                        ),
                      )
                    else
                      Container(
                        padding: const EdgeInsets.symmetric(
                            horizontal: 16, vertical: 4),
                        decoration: BoxDecoration(
                          color: AppTheme.surfaceContainer(context),
                          borderRadius: BorderRadius.circular(16),
                          border: Border.all(
                            color: AppTheme.borderColor(context),
                          ),
                        ),
                        child: DropdownButtonHideUnderline(
                          child: DropdownButton<String>(
                            value: selectedEvent?.id,
                            isExpanded: true,
                            icon: Icon(
                              Icons.unfold_more_rounded,
                              color: primary,
                            ),
                            dropdownColor: theme.colorScheme.surface,
                            borderRadius: BorderRadius.circular(16),
                            items: events.map((ev) {
                              final isCurrent = ev.hasStarted ||
                                  (ev.date.day == DateTime.now().day &&
                                      ev.date.month == DateTime.now().month &&
                                      ev.date.year == DateTime.now().year);
                              return DropdownMenuItem<String>(
                                value: ev.id,
                                child: Row(
                                  children: [
                                    Icon(
                                      isCurrent
                                          ? Icons.bolt_rounded
                                          : Icons.event_available_rounded,
                                      size: 18,
                                      color: isCurrent
                                          ? primary
                                          : AppTheme.textSecondaryColor(context),
                                    ),
                                    const SizedBox(width: 8),
                                    Expanded(
                                      child: Text(
                                        ev.name,
                                        style: TextStyle(
                                          fontWeight: isCurrent
                                              ? FontWeight.w700
                                              : FontWeight.w500,
                                          fontSize: 14,
                                          color: AppTheme.textPrimaryColor(context),
                                        ),
                                        overflow: TextOverflow.ellipsis,
                                      ),
                                    ),
                                    if (isCurrent)
                                      Container(
                                        margin: const EdgeInsets.only(left: 8),
                                        padding: const EdgeInsets.symmetric(
                                            horizontal: 8, vertical: 4),
                                        decoration: BoxDecoration(
                                          color: primary.withValues(alpha: 0.16),
                                          borderRadius:
                                              BorderRadius.circular(8),
                                        ),
                                        child: Text(
                                          'ACTUAL',
                                          style: TextStyle(
                                            fontSize: 12,
                                            fontWeight: FontWeight.w900,
                                            color: primary,
                                          ),
                                        ),
                                      ),
                                  ],
                                ),
                              );
                            }).toList(),
                            onChanged: (newId) {
                              if (newId != null) {
                                HapticFeedback.selectionClick();
                                setState(() => _selectedEventId = newId);
                              }
                            },
                          ),
                        ),
                      ),

                    // Barra de búsqueda rápida y resumen Drive
                    if (allCases.isNotEmpty) ...[
                      const SizedBox(height: 12),
                      TextField(
                        onChanged: (val) => setState(() => _searchQuery = val),
                        decoration: InputDecoration(
                          hintText:
                              'Buscar por persona, síntoma o sustancia...',
                          prefixIcon: const Icon(Icons.search_rounded, size: 20),
                          suffixIcon: _searchQuery.isNotEmpty
                              ? IconButton(
                                  icon: const Icon(Icons.clear_rounded, size: 18),
                                  tooltip: 'Limpiar búsqueda',
                                  onPressed: () =>
                                      setState(() => _searchQuery = ''),
                                )
                              : null,
                          isDense: true,
                          contentPadding: const EdgeInsets.symmetric(
                              horizontal: 16, vertical: 12),
                        ),
                      ),
                      const SizedBox(height: 8),
                      Row(
                        mainAxisAlignment: MainAxisAlignment.spaceBetween,
                        children: [
                          Text(
                            'Total registrados: ${allCases.length}',
                            style: TextStyle(
                              fontSize: 12,
                              color: AppTheme.textSecondaryColor(context),
                              fontWeight: FontWeight.w700,
                            ),
                          ),
                          if (selectedEvent != null)
                            TextButton.icon(
                              onPressed: _isSyncingDrive
                                  ? null
                                  : () => _syncToDrive(
                                        selectedEvent,
                                        caseService,
                                      ),
                              icon: _isSyncingDrive
                                  ? const SizedBox(
                                      width: 16,
                                      height: 16,
                                      child: CircularProgressIndicator(
                                        strokeWidth: 2,
                                      ),
                                    )
                                  : const Icon(
                                      Icons.add_to_drive_rounded,
                                      size: 16,
                                    ),
                              label: Text(
                                caseService.getPendingSyncCount(selectedEvent.id) >
                                        0
                                    ? 'Subir a Drive (${caseService.getPendingSyncCount(selectedEvent.id)})'
                                    : 'Actualizar Drive',
                                style: const TextStyle(fontSize: 12),
                              ),
                            ),
                        ],
                      ),
                    ],
                  ],
                ),
              ),

              // Lista de casos
              Expanded(
                child: events.isEmpty
                    ? Center(
                        child: Text(
                          'Creá un evento para comenzar.',
                          style: TextStyle(
                            color: AppTheme.textSecondaryColor(context),
                            fontSize: 14,
                            fontWeight: FontWeight.w500,
                          ),
                        ),
                      )
                    : filteredCases.isEmpty
                        ? Center(
                            child: Padding(
                              padding: const EdgeInsets.all(24),
                              child: Column(
                                mainAxisAlignment: MainAxisAlignment.center,
                                children: [
                                  Icon(
                                    Icons.medical_information_outlined,
                                    size: 52,
                                    color: AppTheme.textSecondaryColor(context)
                                        .withValues(alpha: 0.45),
                                  ),
                                  const SizedBox(height: 12),
                                  Text(
                                    _searchQuery.isNotEmpty
                                        ? 'No se encontraron casos que coincidan.'
                                        : 'Aún no hay casos registrados para este evento.',
                                    style: TextStyle(
                                      color: AppTheme.textSecondaryColor(context),
                                      fontSize: 14,
                                      fontWeight: FontWeight.w500,
                                    ),
                                    textAlign: TextAlign.center,
                                  ),
                                  if (_searchQuery.isEmpty &&
                                      selectedEvent != null) ...[
                                    if (canAddCases) ...[
                                      const SizedBox(height: 16),
                                      OutlinedButton.icon(
                                        icon: const Icon(Icons.add_rounded, size: 18),
                                        label: const Text('Registrar Primer Caso'),
                                        onPressed: () {
                                          HapticFeedback.lightImpact();
                                          if (widget.onOpenCaseForm != null) {
                                            widget.onOpenCaseForm!(
                                                selectedEvent, null);
                                          } else {
                                            Navigator.of(context).push(
                                              MaterialPageRoute(
                                                builder: (_) => CaseFormScreen(
                                                    event: selectedEvent),
                                              ),
                                            );
                                          }
                                        },
                                      ),
                                    ] else ...[
                                      const SizedBox(height: 16),
                                      Container(
                                        padding: const EdgeInsets.symmetric(
                                          horizontal: 16,
                                          vertical: 10,
                                        ),
                                        decoration: BoxDecoration(
                                          color: AppTheme.surfaceContainer(context),
                                          borderRadius: BorderRadius.circular(12),
                                          border: Border.all(
                                            color: AppTheme.borderColor(context),
                                          ),
                                        ),
                                        child: Row(
                                          mainAxisSize: MainAxisSize.min,
                                          children: [
                                            const Icon(
                                              Icons.lock_clock_outlined,
                                              size: 18,
                                              color: AppTheme.warningOrange,
                                            ),
                                            const SizedBox(width: 8),
                                            Flexible(
                                              child: Text(
                                                selectedEvent.hasStarted &&
                                                        !isUserConfirmed
                                                    ? 'Solo el staff confirmado en este evento puede crear fichas.'
                                                    : _formatHabilitationMessage(
                                                        selectedEvent),
                                                style: TextStyle(
                                                  fontSize: 12,
                                                  fontWeight: FontWeight.w500,
                                                  color: AppTheme.textSecondaryColor(
                                                      context),
                                                ),
                                              ),
                                            ),
                                          ],
                                        ),
                                      ),
                                    ],
                                  ],
                                ],
                              ),
                            ),
                          )
                        : RefreshIndicator(
                            onRefresh: _refreshCases,
                            child: ListView.builder(
                              physics: const AlwaysScrollableScrollPhysics(),
                              padding: const EdgeInsets.fromLTRB(16, 8, 16, 112),
                              itemCount: filteredCases.length,
                              itemBuilder: (context, index) {
                              final caseItem = filteredCases[index];
                              return StaggeredEntrance(
                                index: index,
                                child: _CaseItemCard(
                                  caseItem: caseItem,
                                  currentUserId: currentUser?.id ?? '',
                                  isSyncing: _isSyncingDrive,
                                  onSyncTap: selectedEvent != null
                                      ? () => _syncToDrive(
                                            selectedEvent,
                                            caseService,
                                          )
                                      : null,
                                  onDeleteTap: (currentUser?.canDeleteCases ?? false)
                                      ? () => _confirmAndDeleteCase(
                                            caseItem,
                                            caseService,
                                            currentUser!,
                                          )
                                      : null,
                                  onEdit: () {
                                    HapticFeedback.selectionClick();
                                    if (widget.onOpenCaseForm != null) {
                                      widget.onOpenCaseForm!(
                                          selectedEvent!, caseItem);
                                    } else {
                                      Navigator.of(context).push(
                                        MaterialPageRoute(
                                          builder: (_) => CaseFormScreen(
                                            event: selectedEvent!,
                                            existingCase: caseItem,
                                          ),
                                        ),
                                      );
                                    }
                                  },
                                ),
                              );
                            },
                            ),
                          ),
              ),
            ],
          ),
        ),
      ),
    );
  }
}

class _CaseItemCard extends StatelessWidget {
  final CaseModel caseItem;
  final String currentUserId;
  final bool isSyncing;
  final VoidCallback? onSyncTap;
  final VoidCallback? onDeleteTap;
  final VoidCallback onEdit;

  const _CaseItemCard({
    required this.caseItem,
    required this.currentUserId,
    this.isSyncing = false,
    this.onSyncTap,
    this.onDeleteTap,
    required this.onEdit,
  });

  Color _getInterventionColor(BuildContext context, String type) {
    final lower = type.toLowerCase();
    if (lower.contains('derivación') || lower.contains('intoxicación')) {
      return AppTheme.errorRed;
    }
    if (lower.contains('primeros auxilios') ||
        lower.contains('baja de presión')) {
      return AppTheme.warningOrange;
    }
    if (lower.contains('hidratación')) {
      return AppTheme.cyanAccent;
    }
    return AppTheme.primaryColor(context);
  }

  @override
  Widget build(BuildContext context) {
    final badgeColor = _getInterventionColor(context, caseItem.interventionType);
    final timeStr = DateFormat('HH:mm').format(caseItem.timestamp);

    return PressableScale(
      onTap: onEdit,
      targetScale: 0.98,
      child: Card(
        margin: const EdgeInsets.only(bottom: 12),
        child: Padding(
          padding: const EdgeInsets.all(16),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Row(
                mainAxisAlignment: MainAxisAlignment.spaceBetween,
                children: [
                  Row(
                    children: [
                      Container(
                        padding: const EdgeInsets.symmetric(
                            horizontal: 8, vertical: 4),
                        decoration: BoxDecoration(
                          color: badgeColor.withValues(alpha: 0.14),
                          borderRadius: BorderRadius.circular(8),
                          border: Border.all(
                              color: badgeColor.withValues(alpha: 0.4)),
                        ),
                        child: Text(
                          caseItem.resolution.toUpperCase(),
                          style: TextStyle(
                            fontSize: 12,
                            fontWeight: FontWeight.w700,
                            color: badgeColor,
                          ),
                        ),
                      ),
                      const SizedBox(width: 8),
                      Text(
                        '$timeStr hs',
                        style: TextStyle(
                          fontSize: 12,
                          fontWeight: FontWeight.w500,
                          color: AppTheme.textSecondaryColor(context),
                        ),
                      ),
                    ],
                  ),
                  Row(
                    mainAxisSize: MainAxisSize.min,
                    children: [
                      _DriveSyncBadge(
                        isSynced: caseItem.isSyncedToDrive,
                        isSyncing: isSyncing,
                        onSyncTap: onSyncTap,
                      ),
                      if (onDeleteTap != null) ...[
                        const SizedBox(width: 8),
                        Tooltip(
                          message: 'Eliminar ficha',
                          child: InkWell(
                            onTap: onDeleteTap,
                            borderRadius: BorderRadius.circular(8),
                            child: Container(
                              padding: const EdgeInsets.all(6),
                              decoration: BoxDecoration(
                                color: AppTheme.errorRed.withValues(alpha: 0.14),
                                borderRadius: BorderRadius.circular(8),
                                border: Border.all(
                                  color:
                                      AppTheme.errorRed.withValues(alpha: 0.4),
                                ),
                              ),
                              child: const Icon(
                                Icons.delete_outline_rounded,
                                size: 16,
                                color: AppTheme.errorRed,
                              ),
                            ),
                          ),
                        ),
                      ],
                      const SizedBox(width: 8),
                      if (caseItem.isComplexCase)
                        Container(
                          margin: const EdgeInsets.only(right: 8),
                          padding: const EdgeInsets.symmetric(
                              horizontal: 8, vertical: 4),
                          decoration: BoxDecoration(
                            color: AppTheme.errorRed.withValues(alpha: 0.16),
                            borderRadius: BorderRadius.circular(8),
                          ),
                          child: const Text(
                            'COMPLEJO',
                            style: TextStyle(
                              fontSize: 10,
                              fontWeight: FontWeight.w900,
                              color: AppTheme.errorRed,
                            ),
                          ),
                        ),
                      Icon(
                        Icons.chevron_right_rounded,
                        size: 20,
                        color: AppTheme.textSecondaryColor(context),
                      ),
                    ],
                  ),
                ],
              ),
              const SizedBox(height: 8),
              Text(
                '${caseItem.gender} • ${caseItem.ageRange} • ${caseItem.moment} (${caseItem.duration})',
                style: TextStyle(
                  fontSize: 15,
                  fontWeight: FontWeight.w800,
                  color: AppTheme.textPrimaryColor(context),
                ),
              ),
              if (caseItem.symptoms.isNotEmpty) ...[
                const SizedBox(height: 4),
                Text(
                  caseItem.symptoms,
                  maxLines: 2,
                  overflow: TextOverflow.ellipsis,
                  style: TextStyle(
                    fontSize: 13,
                    fontWeight: FontWeight.w500,
                    color: AppTheme.textSecondaryColor(context),
                  ),
                ),
              ],
              if (caseItem.substances.isNotEmpty) ...[
                const SizedBox(height: 8),
                Wrap(
                  spacing: 6,
                  runSpacing: 4,
                  children: caseItem.substanceEntries.entries.map((entry) {
                    final label = entry.value.isNotEmpty
                        ? '${entry.key} (${entry.value})'
                        : entry.key;
                    return Container(
                      padding: const EdgeInsets.symmetric(
                          horizontal: 8, vertical: 3),
                      decoration: BoxDecoration(
                        color: AppTheme.surfaceContainer(context),
                        borderRadius: BorderRadius.circular(8),
                        border: Border.all(color: AppTheme.borderColor(context)),
                      ),
                      child: Text(
                        label,
                        style: TextStyle(
                          fontSize: 11,
                          fontWeight: FontWeight.w500,
                          color: AppTheme.textPrimaryColor(context),
                        ),
                      ),
                    );
                  }).toList(),
                ),
              ],
            ],
          ),
        ),
      ),
    );
  }
}

class _DriveSyncBadge extends StatelessWidget {
  final bool isSynced;
  final bool isSyncing;
  final VoidCallback? onSyncTap;

  const _DriveSyncBadge({
    required this.isSynced,
    this.isSyncing = false,
    this.onSyncTap,
  });

  @override
  Widget build(BuildContext context) {
    if (isSynced) {
      return Tooltip(
        message: 'Sincronizado con Google Drive',
        child: Container(
          padding: const EdgeInsets.all(6),
          decoration: BoxDecoration(
            color: AppTheme.emeraldDark.withValues(alpha: 0.14),
            borderRadius: BorderRadius.circular(8),
            border: Border.all(
              color: AppTheme.emeraldDark.withValues(alpha: 0.4),
            ),
          ),
          child: const Icon(
            Icons.cloud_done_rounded,
            size: 16,
            color: AppTheme.emeraldDark,
          ),
        ),
      );
    }

    return Tooltip(
      message: 'Pendiente — tocar para sincronizar con Google Drive',
      child: InkWell(
        onTap: isSyncing ? null : onSyncTap,
        borderRadius: BorderRadius.circular(8),
        child: Container(
          padding: const EdgeInsets.all(6),
          decoration: BoxDecoration(
            color: AppTheme.warningOrange.withValues(alpha: 0.14),
            borderRadius: BorderRadius.circular(8),
            border: Border.all(
              color: AppTheme.warningOrange.withValues(alpha: 0.45),
            ),
          ),
          child: isSyncing
              ? const SizedBox(
                  width: 16,
                  height: 16,
                  child: CircularProgressIndicator(
                    strokeWidth: 2,
                    color: AppTheme.warningOrange,
                  ),
                )
              : const Icon(
                  Icons.cloud_upload_rounded,
                  size: 16,
                  color: AppTheme.warningOrange,
                ),
        ),
      ),
    );
  }
}
